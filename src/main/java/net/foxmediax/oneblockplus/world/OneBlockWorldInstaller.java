package net.foxmediax.oneblockplus.world;

import net.fabricmc.loader.api.FabricLoader;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.WorldDataConfiguration;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;

import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

import java.util.ArrayList;
import java.util.List;

import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import java.util.zip.ZipFile;

public final class OneBlockWorldInstaller {

    private static final String ARCHIVE_RESOURCE =
            "/oneblock-world.zip";

    private static final String ARCHIVE_ROOT =
            "OneBlock by IJAMinecraft (26.1)/";

    public static final String DATAPACK_ID =
            "file/ija-one-block.zip";

    private OneBlockWorldInstaller() {
    }

    /**
     * Подготавливает оригинальную карту
     * внутри нового сохранения Minecraft.
     */
    public static void prepareNewWorld(
            String worldFolderName
    ) throws IOException {

        Path savesDirectory = FabricLoader.getInstance()
                .getGameDir()
                .resolve("saves")
                .toAbsolutePath()
                .normalize();

        if (worldFolderName == null
                || worldFolderName.isBlank()
                || worldFolderName.contains("/")
                || worldFolderName.contains("\\")) {

            throw new IOException(
                    "Invalid OneBlock world folder name."
            );
        }

        Path worldDirectory = savesDirectory
                .resolve(worldFolderName)
                .normalize();

        if (!worldDirectory.startsWith(savesDirectory)) {
            throw new IOException(
                    "World directory is outside saves directory."
            );
        }

        // Не допускаем перезапись существующего сохранения.
        if (Files.exists(worldDirectory.resolve("level.dat"))) {
            throw new IOException(
                    "Target world already exists: " + worldDirectory
            );
        }

        Files.createDirectories(worldDirectory);

        try (InputStream archive =
                     OneBlockWorldInstaller.class
                             .getResourceAsStream(ARCHIVE_RESOURCE)) {

            if (archive == null) {
                throw new IOException(
                        "Missing original OneBlock archive: "
                                + ARCHIVE_RESOURCE
                );
            }

            extractWorldArchive(
                    archive,
                    worldDirectory
            );
        }

        Path datapack = worldDirectory.resolve(
                "datapacks/ija-one-block.zip"
        );

        Path resourcepack = worldDirectory.resolve(
                "resourcepacks/resources.zip"
        );

        validateWorldFiles(
                datapack,
                resourcepack
        );

        // Исправляем обратную связь команд.
        patchOriginalDataPack(datapack);

        OneBlockPlus.LOGGER.info(
                "OneBlock template prepared for new world: {}",
                worldDirectory
        );
    }

    /**
     * Извлекает данные оригинального мира,
     * не перенося старый level.dat и старый seed.
     *
     * World generation будет создан Minecraft
     * самостоятельно из выбранного World Preset.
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

                if (!entryName.startsWith(ARCHIVE_ROOT)) {
                    zip.closeEntry();
                    continue;
                }

                String relativePath =
                        entryName.substring(ARCHIVE_ROOT.length());

                if (relativePath.isEmpty()
                        || relativePath.equals("level.dat")
                        || relativePath.equals("level.dat_old")
                        || relativePath.equals(
                        "data/minecraft/world_gen_settings.dat"
                )) {

                    zip.closeEntry();
                    continue;
                }

                Path output = safeRoot
                        .resolve(relativePath)
                        .normalize();

                if (!output.startsWith(safeRoot)) {
                    throw new IOException(
                            "Invalid archive entry: " + entryName
                    );
                }

                if (entry.isDirectory()) {

                    Files.createDirectories(output);

                } else {

                    Files.createDirectories(output.getParent());

                    Files.copy(
                            zip,
                            output,
                            StandardCopyOption.REPLACE_EXISTING
                    );
                }

                zip.closeEntry();
            }
        }
    }

    /**
     * Добавляет оригинальный datapack
     * в список активных datapack нового мира.
     */
    public static void enableOriginalDataPack(
            WorldCreationUiState uiState
    ) {

        WorldCreationContext context =
                uiState.getSettings();

        WorldDataConfiguration configuration =
                context.dataConfiguration();

        DataPackConfig oldPacks =
                configuration.dataPacks();

        List<String> enabled =
                new ArrayList<>(oldPacks.getEnabled());

        List<String> disabled =
                new ArrayList<>(oldPacks.getDisabled());

        if (!enabled.contains(DATAPACK_ID)) {
            enabled.add(DATAPACK_ID);
        }

        disabled.remove(DATAPACK_ID);

        DataPackConfig newPacks =
                new DataPackConfig(enabled, disabled);

        WorldDataConfiguration newConfiguration =
                new WorldDataConfiguration(
                        newPacks,
                        configuration.enabledFeatures()
                );

        WorldCreationContext updatedContext =
                new WorldCreationContext(
                        context.options(),
                        context.datapackDimensions(),
                        context.selectedDimensions(),
                        context.worldgenRegistries(),
                        context.dataPackResources(),
                        newConfiguration,
                        context.initialWorldCreationOptions()
                );

        uiState.setSettings(updatedContext);

        OneBlockPlus.LOGGER.info(
                "Original OneBlock datapack enabled for new world."
        );
    }

    /**
     * Проверяет оригинальные datapack и resource pack.
     */
    private static void validateWorldFiles(
            Path datapack,
            Path resourcepack
    ) throws IOException {

        if (!Files.isRegularFile(datapack)) {
            throw new IOException(
                    "Original OneBlock datapack is missing."
            );
        }

        if (!Files.isRegularFile(resourcepack)) {
            throw new IOException(
                    "Original OneBlock resourcepack is missing."
            );
        }

        try (ZipFile zip = new ZipFile(datapack.toFile())) {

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

        try (ZipFile zip = new ZipFile(resourcepack.toFile())) {

            requireZipEntry(
                    zip,
                    "pack.mcmeta"
            );

            requireZipEntry(
                    zip,
                    "assets/minecraft/lang/ru_ru.json"
            );

            requireZipEntry(
                    zip,
                    "assets/minecraft/lang/en_us.json"
            );
        }
    }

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
     * Включает отображение обратной связи команд игрока.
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
                        "Original OneBlock main.mcfunction not found."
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

            }

        } finally {

            Files.deleteIfExists(temporaryFile);
        }
    }

    /**
     * Копирует оригинальный датапак во временную папку,
     * которую использует экран создания мира Minecraft.
     */
    public static void stageOriginalDataPack(
            String worldFolderName,
            Path temporaryDataPackDirectory
    ) throws IOException {

        Path worldDirectory = FabricLoader.getInstance()
                .getGameDir()
                .resolve("saves")
                .resolve(worldFolderName);

        Path sourceDataPack = worldDirectory
                .resolve("datapacks")
                .resolve("ija-one-block.zip");

        if (!Files.isRegularFile(sourceDataPack)) {
            throw new IOException(
                    "Original OneBlock datapack is missing: "
                            + sourceDataPack
            );
        }

        Files.createDirectories(temporaryDataPackDirectory);

        Path stagedDataPack = temporaryDataPackDirectory
                .resolve("ija-one-block.zip");

        // Передаём ZIP во временный репозиторий Minecraft.
        Files.copy(
                sourceDataPack,
                stagedDataPack,
                StandardCopyOption.REPLACE_EXISTING
        );

        // Удаляем исходную копию, чтобы Minecraft
        // мог самостоятельно скопировать ZIP в новое сохранение.
        Files.delete(sourceDataPack);

        OneBlockPlus.LOGGER.info(
                "Original OneBlock datapack staged successfully: {}",
                stagedDataPack
        );
    }
}