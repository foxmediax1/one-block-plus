package net.foxmediax.oneblockplus.world;

import net.fabricmc.loader.api.FabricLoader;
import net.foxmediax.oneblockplus.OneBlockPlus;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipOutputStream;
import java.util.zip.ZipFile;

public final class OneBlockWorldInstaller {

    public static final String WORLD_NAME = "OneBlock";

    private static final String ARCHIVE_RESOURCE =
            "/oneblock-world.zip";

    private static final String ARCHIVE_ROOT =
            "OneBlock by IJAMinecraft (26.1)/";

    private static final String DATAPACK_ID =
            "file/ija-one-block.zip";

    private OneBlockWorldInstaller() {
    }

    /**
     * Устанавливает оригинальный мир OneBlock,
     * если он ещё не существует.
     */
    public static void installIfMissing() {

        Path gameDirectory =
                FabricLoader.getInstance().getGameDir();

        Path savesDirectory =
                gameDirectory.resolve("saves");

        Path worldDirectory =
                savesDirectory.resolve(WORLD_NAME);

        // Если мир уже существует, не трогаем его прогресс.
        if (Files.exists(worldDirectory)) {

            Path levelDat = worldDirectory.resolve("level.dat");

            Path datapack = worldDirectory.resolve(
                    "datapacks/ija-one-block.zip"
            );

            // Поддерживаем также ранее установленный мир:
            // если datapack ещё не активирован, активируем его.
            if (Files.isRegularFile(levelDat)
                    && Files.isRegularFile(datapack)) {

                try {
                    validateWorld(worldDirectory);

                    patchOriginalDataPack(datapack);

                    boolean changed =
                            enableOriginalDataPack(levelDat);

                    if (changed) {
                        OneBlockPlus.LOGGER.info(
                                "Original OneBlock datapack activated."
                        );
                    }

                } catch (IOException exception) {
                    OneBlockPlus.LOGGER.error(
                            "Failed to activate OneBlock datapack.",
                            exception
                    );
                }

            } else {
                OneBlockPlus.LOGGER.warn(
                        "The OneBlock folder already exists. "
                                + "It will not be overwritten: {}",
                        worldDirectory
                );
            }

            return;
        }

        Path temporaryDirectory = null;

        try {

            Files.createDirectories(savesDirectory);

            // Создаём временную папку, чтобы не оставить
            // частично установленный мир.
            temporaryDirectory = Files.createTempDirectory(
                    savesDirectory,
                    ".oneblock-install-"
            );

            // Извлекаем оригинальный архив.
            try (InputStream archive =
                         OneBlockWorldInstaller.class
                                 .getResourceAsStream(
                                         ARCHIVE_RESOURCE
                                 )) {

                if (archive == null) {
                    throw new IOException(
                            "Missing resource: " + ARCHIVE_RESOURCE
                    );
                }

                extractWorldArchive(
                        archive,
                        temporaryDirectory
                );
            }

            // Проверяем наличие обязательных файлов.
            validateWorld(temporaryDirectory);

// Исправляем обратную связь команд в оригинальном datapack.
            patchOriginalDataPack(
                    temporaryDirectory.resolve(
                            "datapacks/ija-one-block.zip"
                    )
            );

// Активируем оригинальный datapack.
            enableOriginalDataPack(
                    temporaryDirectory.resolve("level.dat")
            );

            // Перемещаем готовое сохранение в saves.
            try {
                Files.move(
                        temporaryDirectory,
                        worldDirectory,
                        StandardCopyOption.ATOMIC_MOVE
                );

            } catch (AtomicMoveNotSupportedException exception) {

                Files.move(
                        temporaryDirectory,
                        worldDirectory
                );
            }

            temporaryDirectory = null;

            OneBlockPlus.LOGGER.info(
                    "Original OneBlock world installed successfully: {}",
                    worldDirectory
            );

        } catch (FileAlreadyExistsException exception) {

            OneBlockPlus.LOGGER.info(
                    "OneBlock save already exists. Installation skipped."
            );

        } catch (IOException exception) {

            OneBlockPlus.LOGGER.error(
                    "Failed to install original OneBlock world.",
                    exception
            );

        } finally {

            // Удаляем временную папку после ошибки.
            if (temporaryDirectory != null) {
                try {
                    deleteRecursively(temporaryDirectory);
                } catch (IOException exception) {
                    OneBlockPlus.LOGGER.warn(
                            "Failed to clean temporary directory.",
                            exception
                    );
                }
            }
        }
    }

    /**
     * Извлекает оригинальное сохранение из ZIP.
     * Убирает внешний каталог карты из пути.
     */
    private static void extractWorldArchive(
            InputStream archive,
            Path destinationRoot
    ) throws IOException {

        Path safeRoot =
                destinationRoot.toAbsolutePath().normalize();

        try (ZipInputStream zip = new ZipInputStream(
                new BufferedInputStream(archive)
        )) {

            ZipEntry entry;

            while ((entry = zip.getNextEntry()) != null) {

                String entryName = entry.getName()
                        .replace('\\', '/');

                // Берём только содержимое папки оригинального мира.
                if (!entryName.startsWith(ARCHIVE_ROOT)) {
                    zip.closeEntry();
                    continue;
                }

                String relativePath =
                        entryName.substring(ARCHIVE_ROOT.length());

                // Не переносим пустую корневую папку
                // и старую блокировку сохранения.
                if (relativePath.isEmpty()
                        || relativePath.equals("session.lock")) {

                    zip.closeEntry();
                    continue;
                }

                Path output = safeRoot
                        .resolve(relativePath)
                        .normalize();

                // Защита от выхода за пределы папки сохранения.
                if (!output.startsWith(safeRoot)) {
                    throw new IOException(
                            "Invalid archive entry: " + entryName
                    );
                }

                if (entry.isDirectory()) {

                    Files.createDirectories(output);

                } else {

                    Files.createDirectories(output.getParent());

                    Files.copy(zip, output);
                }

                zip.closeEntry();
            }
        }
    }

    /**
     * Проверяет структуру оригинального мира,
     * datapack и resource pack.
     */
    private static void validateWorld(
            Path worldDirectory
    ) throws IOException {

        Path levelDat = worldDirectory.resolve("level.dat");

        Path dataPack = worldDirectory.resolve(
                "datapacks/ija-one-block.zip"
        );

        Path resourcePack = worldDirectory.resolve(
                "resourcepacks/resources.zip"
        );

        // Проверяем основные файлы сохранения.
        Path[] requiredFiles = {
                levelDat,
                dataPack,
                resourcePack
        };

        for (Path file : requiredFiles) {

            if (!Files.isRegularFile(file)) {
                throw new IOException(
                        "Required world file is missing: " + file
                );
            }
        }

        // Проверяем оригинальный datapack.
        try (ZipFile zip = new ZipFile(dataPack.toFile())) {

            String[] requiredEntries = {
                    "pack.mcmeta",
                    "data/minecraft/tags/function/load.json",
                    "data/minecraft/tags/function/tick.json",
                    "data/ija-one-block/function/main.mcfunction",
                    "data/ija-one-block/function/loop.mcfunction"
            };

            for (String entry : requiredEntries) {
                requireZipEntry(zip, entry);
            }

            // Проверяем точки входа.
            requireZipEntryContains(
                    zip,
                    "data/minecraft/tags/function/load.json",
                    "ija-one-block:main"
            );

            requireZipEntryContains(
                    zip,
                    "data/minecraft/tags/function/tick.json",
                    "ija-one-block:loop"
            );
        }

        // Проверяем оригинальный resource pack.
        try (ZipFile zip = new ZipFile(resourcePack.toFile())) {

            String[] requiredEntries = {
                    "pack.mcmeta",
                    "assets/minecraft/lang/ru_ru.json",
                    "assets/minecraft/lang/en_us.json"
            };

            for (String entry : requiredEntries) {
                requireZipEntry(zip, entry);
            }
        }

        OneBlockPlus.LOGGER.info(
                "Original OneBlock world integrity verified."
        );
    }

    /**
     * Проверяет существование файла внутри ZIP.
     */
    private static void requireZipEntry(
            ZipFile zip,
            String entryName
    ) throws IOException {

        if (zip.getEntry(entryName) == null) {
            throw new IOException(
                    "Missing ZIP entry: " + entryName
            );
        }
    }

    /**
     * Проверяет содержимое файла внутри ZIP.
     */
    private static void requireZipEntryContains(
            ZipFile zip,
            String entryName,
            String expectedText
    ) throws IOException {

        ZipEntry entry = zip.getEntry(entryName);

        if (entry == null) {
            throw new IOException(
                    "Missing ZIP entry: " + entryName
            );
        }

        try (InputStream input = zip.getInputStream(entry)) {

            String content = new String(
                    input.readAllBytes(),
                    StandardCharsets.UTF_8
            );

            if (!content.contains(expectedText)) {
                throw new IOException(
                        "Invalid ZIP entry content: " + entryName
                );
            }
        }
    }

    /**
     * Включает отображение результатов выполнения команд игрока
     * в оригинальном datapack OneBlock.
     */
    private static void patchOriginalDataPack(
            Path dataPackPath
    ) throws IOException {

        final String targetFunction =
                "data/ija-one-block/function/main.mcfunction";

        final String disabledCommand =
                "gamerule minecraft:send_command_feedback false";

        final String enabledCommand =
                "gamerule minecraft:send_command_feedback true";

        Path temporaryFile = Files.createTempFile(
                dataPackPath.getParent(),
                "ija-one-block-patched-",
                ".zip"
        );

        boolean functionFound = false;
        boolean changed = false;

        try {

            try (
                    ZipInputStream input = new ZipInputStream(
                            new BufferedInputStream(
                                    Files.newInputStream(dataPackPath)
                            )
                    );

                    ZipOutputStream output = new ZipOutputStream(
                            Files.newOutputStream(temporaryFile)
                    )
            ) {

                ZipEntry entry;

                while ((entry = input.getNextEntry()) != null) {

                    ZipEntry outputEntry =
                            new ZipEntry(entry.getName());

                    if (entry.getTime() >= 0) {
                        outputEntry.setTime(entry.getTime());
                    }

                    output.putNextEntry(outputEntry);

                    if (!entry.isDirectory()
                            && entry.getName().equals(targetFunction)) {

                        functionFound = true;

                        String content = new String(
                                input.readAllBytes(),
                                StandardCharsets.UTF_8
                        );

                        String patchedContent = content.replace(
                                disabledCommand,
                                enabledCommand
                        );

                        if (!patchedContent.equals(content)) {
                            changed = true;
                        }

                        output.write(
                                patchedContent.getBytes(
                                        StandardCharsets.UTF_8
                                )
                        );

                    } else {

                        input.transferTo(output);
                    }

                    output.closeEntry();
                    input.closeEntry();
                }
            }

            if (!functionFound) {
                throw new IOException(
                        "Original OneBlock main.mcfunction not found!"
                );
            }

            if (changed) {

                try {

                    Files.move(
                            temporaryFile,
                            dataPackPath,
                            StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE
                    );

                } catch (AtomicMoveNotSupportedException exception) {

                    Files.move(
                            temporaryFile,
                            dataPackPath,
                            StandardCopyOption.REPLACE_EXISTING
                    );
                }

                OneBlockPlus.LOGGER.info(
                        "OneBlock command feedback successfully enabled."
                );

            } else {

                Files.deleteIfExists(temporaryFile);

                OneBlockPlus.LOGGER.info(
                        "OneBlock command feedback is already enabled."
                );
            }

        } catch (IOException exception) {

            Files.deleteIfExists(temporaryFile);

            throw exception;
        }
    }

    /**
     * Включает оригинальный datapack в level.dat.
     *
     * @return true, если настройки действительно изменились.
     */
    private static boolean enableOriginalDataPack(
            Path levelDat
    ) throws IOException {

        CompoundTag root = NbtIo.readCompressed(
                levelDat,
                NbtAccounter.unlimitedHeap()
        );

        // В Minecraft 26.1 getCompound() возвращает Optional.
        CompoundTag data = root.getCompoundOrEmpty("Data");

        CompoundTag dataPacks =
                data.getCompoundOrEmpty("DataPacks");

        // В Minecraft 26.1 используется getListOrEmpty().
        ListTag enabled = dataPacks.getListOrEmpty("Enabled");
        ListTag disabled = dataPacks.getListOrEmpty("Disabled");

        StringTag packId = StringTag.valueOf(DATAPACK_ID);

        boolean changed = false;

        // Активируем оригинальный datapack.
        if (!enabled.contains(packId)) {
            enabled.add(packId);
            changed = true;
        }

        // Удаляем его из списка отключённых.
        if (disabled.remove(packId)) {
            changed = true;
        }

        if (!changed) {
            return false;
        }

        dataPacks.put("Enabled", enabled);
        dataPacks.put("Disabled", disabled);

        data.put("DataPacks", dataPacks);
        root.put("Data", data);

        Path temporaryFile = levelDat.resolveSibling(
                levelDat.getFileName() + ".oneblock.tmp"
        );

        try {
            NbtIo.writeCompressed(root, temporaryFile);

            Files.move(
                    temporaryFile,
                    levelDat,
                    StandardCopyOption.REPLACE_EXISTING
            );

        } finally {
            Files.deleteIfExists(temporaryFile);
        }

        return true;
    }

    /**
     * Рекурсивное удаление временной директории.
     */
    private static void deleteRecursively(
            Path directory
    ) throws IOException {

        if (!Files.exists(directory)) {
            return;
        }

        try (Stream<Path> paths = Files.walk(directory)) {

            for (Path path : paths
                    .sorted(Comparator.reverseOrder())
                    .toList()) {

                Files.deleteIfExists(path);
            }
        }
    }
}