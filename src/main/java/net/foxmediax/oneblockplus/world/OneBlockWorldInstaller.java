
package net.foxmediax.oneblockplus.world;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.core.WelcomeManager;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class OneBlockWorldInstaller {

    private static final String ARCHIVE_RESOURCE =
            "/oneblock-world.zip";

    private static final String ARCHIVE_ROOT =
            "OneBlock by IJAMinecraft (26.1)/";

    /*
     * Файлы и папки, которые нельзя удалять
     * при полном перезапуске карты.
     *
     * Остальное содержимое папки мира будет заменено
     * содержимым исходного архива.
     */
    private static final Set<String> PRESERVED_ROOT_ENTRIES =
            Set.of(
                    "level.dat",
                    "level.dat_old",
                    "session.lock",
                    "uid.dat",
                    "datapacks",
                    "resourcepacks",
                    "serverconfig",
                    WelcomeManager.WORLD_MARKER_FILE
            );

    private static final Map<MinecraftServer, Path> PENDING_FULL_RESTARTS =
            new ConcurrentHashMap<>();

    private static final String[] REQUIRED_RESOURCES = {
            "/data/ija-one-block/function/main.mcfunction",
            "/data/ija-one-block/function/loop.mcfunction",
            "/data/ija-one-block/function/events/on-load.mcfunction",
            "/data/ija-one-block/function/infinite-block/create.mcfunction",
            "/data/minecraft/tags/function/load.json",
            "/data/minecraft/tags/function/tick.json"
    };

    private OneBlockWorldInstaller() {
    }

    /**
     * Регистрирует обработчик завершения сервера.
     *
     * Восстановление файлов происходит только после того,
     * как Minecraft завершил сохранение и выгрузку мира.
     */
    public static void registerFullResetLifecycle() {

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {

            Path worldDirectory =
                    PENDING_FULL_RESTARTS.remove(server);

            if (worldDirectory == null) {
                return;
            }

            try {

                restoreExistingWorld(worldDirectory);

                OneBlockPlus.LOGGER.info(
                        "Full One Block+ world reset completed: {}",
                        worldDirectory
                );

            } catch (IOException exception) {

                OneBlockPlus.LOGGER.error(
                        "Failed to restore One Block+ world: {}",
                        worldDirectory,
                        exception
                );
            }
        });
    }

    /**
     * Запрашивает полный рестарт одиночного мира.
     */
    public static boolean requestFullRestart(
            MinecraftServer server
    ) {

        if (server == null
                || server.isDedicatedServer()
                || !server.isSingleplayer()) {

            return false;
        }

        Path worldDirectory = server.getWorldPath(
                LevelResource.ROOT
        ).toAbsolutePath().normalize();

        if (!Files.isRegularFile(
                worldDirectory.resolve("level.dat")
        )) {

            return false;
        }

        try {

            /*
             * Сохраняем мир перед закрытием.
             */
            server.saveEverything(
                    true,
                    true,
                    true
            );

            /*
             * Запоминаем путь до остановки сервера.
             */
            PENDING_FULL_RESTARTS.put(
                    server,
                    worldDirectory
            );

            /*
             * После остановки сработает SERVER_STOPPED.
             */
            server.halt(false);

            return true;

        } catch (RuntimeException exception) {

            PENDING_FULL_RESTARTS.remove(server);

            OneBlockPlus.LOGGER.error(
                    "Could not start full One Block+ restart.",
                    exception
            );

            return false;
        }
    }

    /**
     * Полностью восстанавливает содержимое мира.
     *
     * Сохраняются:
     * - level.dat;
     * - настройки генерации;
     * - datapacks;
     * - resourcepacks;
     * - настройки сервера;
     * - идентификатор мира;
     * - состояние приветственного экрана.
     *
     * Все остальные данные заменяются исходными.
     */
    private static void restoreExistingWorld(
            Path worldDirectory
    ) throws IOException {

        Path safeRoot = worldDirectory
                .toAbsolutePath()
                .normalize();

        if (!Files.isRegularFile(
                safeRoot.resolve("level.dat")
        )) {

            throw new IOException(
                    "The target world does not contain level.dat."
            );
        }

        Path parent = safeRoot.getParent();

        if (parent == null) {
            throw new IOException(
                    "Invalid world directory."
            );
        }

        validateBundledResources();

        /*
         * Подготавливаем временную папку.
         * До завершения распаковки текущий мир не меняется.
         */
        Path temporaryDirectory = Files.createTempDirectory(
                parent,
                "oneblockplus-full-reset-"
        );

        Path templateDirectory =
                temporaryDirectory.resolve("template");

        Path backupDirectory =
                temporaryDirectory.resolve("backup");

        Files.createDirectories(templateDirectory);
        Files.createDirectories(backupDirectory);

        boolean keepTemporaryDirectory = false;

        try {

            /*
             * Распаковываем исходную карту.
             */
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
                        templateDirectory
                );
            }

            /*
             * Проверяем структуру исходных измерений.
             *
             * Архив намеренно не содержит региональных файлов.
             * Исходный мир использует пустую плоскую генерацию,
             * а стартовый блок создаётся datapack-функциями.
             */
            Path templateOverworld =
                    templateDirectory.resolve(
                            "dimensions/minecraft/overworld"
                    );

            Path templateNether =
                    templateDirectory.resolve(
                            "dimensions/minecraft/the_nether"
                    );

            Path templateEnd =
                    templateDirectory.resolve(
                            "dimensions/minecraft/the_end"
                    );

            if (!Files.isDirectory(templateOverworld)
                    || !Files.isDirectory(templateNether)
                    || !Files.isDirectory(templateEnd)) {

                throw new IOException(
                        "The original world archive has incomplete dimension data."
                );
            }

            /*
             * Сохраняем настройки генерации.
             * Архив не содержит этот файл.
             */
            Path originalWorldGenSettings =
                    safeRoot.resolve(
                            "data/minecraft/world_gen_settings.dat"
                    );

            Path preservedWorldGenSettings =
                    temporaryDirectory.resolve(
                            "world_gen_settings.dat"
                    );

            if (Files.isRegularFile(originalWorldGenSettings)) {

                Files.copy(
                        originalWorldGenSettings,
                        preservedWorldGenSettings,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

            List<String> backedUpEntries =
                    new ArrayList<>();

            List<String> installedEntries =
                    new ArrayList<>();

            /*
             * Этап 1.
             *
             * Убираем ВСЁ содержимое папки мира,
             * кроме явно сохранённых файлов и папок.
             *
             * Это гарантирует удаление регионов, чанков,
             * построек, сущностей, контейнеров и старых данных
             * независимо от расположения этих файлов.
             */
            try {

                List<Path> currentEntries;

                try (Stream<Path> entries = Files.list(safeRoot)) {
                    currentEntries = entries.toList();
                }

                for (Path currentPath : currentEntries) {

                    String name = currentPath
                            .getFileName()
                            .toString();

                    if (PRESERVED_ROOT_ENTRIES.contains(name)) {
                        continue;
                    }

                    Path backupPath =
                            backupDirectory.resolve(name);

                    Files.move(
                            currentPath,
                            backupPath,
                            StandardCopyOption.REPLACE_EXISTING
                    );

                    backedUpEntries.add(name);
                }

                /*
                 * Этап 2.
                 *
                 * Устанавливаем все исходные файлы карты.
                 */
                List<Path> templateEntries;

                try (Stream<Path> entries =
                             Files.list(templateDirectory)) {

                    templateEntries = entries.toList();
                }

                for (Path sourcePath : templateEntries) {

                    String name = sourcePath
                            .getFileName()
                            .toString();

                    Path destinationPath =
                            safeRoot.resolve(name);

                    Files.move(
                            sourcePath,
                            destinationPath,
                            StandardCopyOption.REPLACE_EXISTING
                    );

                    installedEntries.add(name);
                }

                /*
                 * Этап 3.
                 *
                 * Возвращаем настройки генерации мира.
                 */
                if (Files.isRegularFile(
                        preservedWorldGenSettings
                )) {

                    Path restoredWorldGenSettings =
                            safeRoot.resolve(
                                    "data/minecraft/world_gen_settings.dat"
                            );

                    Files.createDirectories(
                            restoredWorldGenSettings.getParent()
                    );

                    Files.copy(
                            preservedWorldGenSettings,
                            restoredWorldGenSettings,
                            StandardCopyOption.REPLACE_EXISTING
                    );
                }

                /*
                 * Проверяем, что основные данные карты на месте.
                 */
                if (!Files.isDirectory(
                        safeRoot.resolve("dimensions")
                ) || !Files.isDirectory(
                        safeRoot.resolve("data")
                )) {

                    throw new IOException(
                            "The restored world is missing required map data."
                    );
                }

                OneBlockPlus.LOGGER.info(
                        "One Block+ original world files restored."
                );

            } catch (IOException commitException) {

                /*
                 * В случае ошибки возвращаем прежнее содержимое мира.
                 */
                IOException rollbackException =
                        rollbackWorldRestore(
                                safeRoot,
                                backupDirectory,
                                backedUpEntries,
                                installedEntries
                        );

                if (rollbackException != null) {

                    keepTemporaryDirectory = true;

                    commitException.addSuppressed(
                            rollbackException
                    );

                    OneBlockPlus.LOGGER.error(
                            "World reset rollback failed. Backup retained at: {}",
                            temporaryDirectory,
                            rollbackException
                    );
                }

                throw commitException;
            }

        } finally {

            /*
             * При успешном восстановлении резервная копия удаляется.
             * Если откат не удался, она остаётся на диске.
             */
            if (!keepTemporaryDirectory) {

                try {

                    deleteRecursively(
                            temporaryDirectory
                    );

                } catch (IOException cleanupException) {

                    OneBlockPlus.LOGGER.warn(
                            "Could not remove temporary reset directory: {}",
                            temporaryDirectory,
                            cleanupException
                    );
                }
            }
        }
    }

    /**
     * Откатывает частично выполненное восстановление мира.
     */
    private static IOException rollbackWorldRestore(
            Path worldRoot,
            Path backupRoot,
            List<String> backedUpEntries,
            List<String> installedEntries
    ) {

        IOException firstFailure = null;

        /*
         * Удаляем уже установленные исходные файлы.
         */
        for (String name : installedEntries) {

            try {

                deleteRecursively(
                        worldRoot.resolve(name)
                );

            } catch (IOException exception) {

                if (firstFailure == null) {
                    firstFailure = exception;
                } else {
                    firstFailure.addSuppressed(exception);
                }
            }
        }

        /*
         * Возвращаем прежнее содержимое.
         */
        for (String name : backedUpEntries) {

            Path backupPath =
                    backupRoot.resolve(name);

            if (!Files.exists(backupPath)) {
                continue;
            }

            try {

                Files.move(
                        backupPath,
                        worldRoot.resolve(name),
                        StandardCopyOption.REPLACE_EXISTING
                );

            } catch (IOException exception) {

                if (firstFailure == null) {
                    firstFailure = exception;
                } else {
                    firstFailure.addSuppressed(exception);
                }
            }
        }

        return firstFailure;
    }

    /**
     * Рекурсивное удаление файла или папки.
     */
    private static void deleteRecursively(
            Path path
    ) throws IOException {

        if (!Files.exists(path)) {
            return;
        }

        try (Stream<Path> paths = Files.walk(path)) {

            for (Path current : paths
                    .sorted(Comparator.reverseOrder())
                    .toList()) {

                Files.deleteIfExists(current);
            }
        }
    }

    /**
     * Подготавливает файлы OneBlock+ при создании нового мира.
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

        if (!worldDirectory.startsWith(savesDirectory)
                || worldDirectory.equals(savesDirectory)) {

            throw new IOException(
                    "World directory is outside saves directory."
            );
        }

        if (Files.exists(worldDirectory.resolve("level.dat"))) {

            throw new IOException(
                    "Target world already exists: " + worldDirectory
            );
        }

        validateBundledResources();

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

        /*
         * Новый формат маркера.
         *
         * Он означает, что приветственный экран ещё ожидает
         * первого показа в только что созданном мире.
         */
        Files.writeString(
                worldDirectory.resolve(
                        WelcomeManager.WORLD_MARKER_FILE
                ),
                "welcome-pending-v2",
                StandardCharsets.UTF_8
        );

        OneBlockPlus.LOGGER.info(
                "Original OneBlock world data prepared: {}",
                worldDirectory
        );
    }

    /**
     * Проверяет наличие исходных ресурсов.
     */
    private static void validateBundledResources()
            throws IOException {

        for (String resource : REQUIRED_RESOURCES) {
            requireResource(resource);
        }

        requireResourceContains(
                "/data/minecraft/tags/function/load.json",
                "ija-one-block:main"
        );

        requireResourceContains(
                "/data/minecraft/tags/function/tick.json",
                "ija-one-block:loop"
        );

        OneBlockPlus.LOGGER.info(
                "Original OneBlock resources verified."
        );
    }

    private static void requireResource(
            String resource
    ) throws IOException {

        if (OneBlockWorldInstaller.class.getResource(resource) == null) {

            throw new IOException(
                    "Missing bundled OneBlock resource: " + resource
            );
        }
    }

    private static void requireResourceContains(
            String resource,
            String expectedText
    ) throws IOException {

        try (InputStream input =
                     OneBlockWorldInstaller.class
                             .getResourceAsStream(resource)) {

            if (input == null) {

                throw new IOException(
                        "Missing bundled OneBlock resource: " + resource
                );
            }

            String content = new String(
                    input.readAllBytes(),
                    StandardCharsets.UTF_8
            );

            if (!content.contains(expectedText)) {

                throw new IOException(
                        "Invalid bundled resource: " + resource
                );
            }
        }
    }

    /**
     * Распаковывает исходный мир из ZIP-архива.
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
                        || relativePath.equals("session.lock")
                        || relativePath.equals("README.txt")
                        || relativePath.equals(
                        "data/minecraft/world_gen_settings.dat"
                )
                        || relativePath.startsWith("datapacks/")
                        || relativePath.startsWith("resourcepacks/")) {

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

                    Files.createDirectories(
                            output.getParent()
                    );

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
}
