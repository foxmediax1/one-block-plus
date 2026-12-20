package net.foxmediax.oneblockplus.world;

import net.fabricmc.loader.api.FabricLoader;
import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.core.WelcomeManager;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

public final class OneBlockWorldInstaller {

    private static final String ARCHIVE_RESOURCE =
            "/oneblock-world.zip";

    private static final String ARCHIVE_ROOT =
            "OneBlock by IJAMinecraft (26.1)/";

    private static final List<String> RESET_PATHS = List.of(
            "region",
            "entities",
            "poi",
            "DIM-1",
            "DIM1",
            "dimensions",
            "data",
            "playerdata",
            "advancements",
            "stats"
    );

    private static final Set<String> PLAYER_DATA_PATHS = Set.of(
            "playerdata",
            "advancements",
            "stats"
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

    /**
     * Регистрирует обработчик завершения сервера.
     *
     * Восстановление файлов выполняется только после закрытия мира,
     * когда Minecraft уже выгрузил все чанки.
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
     *
     * Возвращает false, если полный рестарт выполнить нельзя.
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
             * Сначала сохраняем весь мир.
             */
            server.saveEverything(
                    true,
                    true,
                    true
            );

            /*
             * Запоминаем путь до закрытия сервера.
             */
            PENDING_FULL_RESTARTS.put(
                    server,
                    worldDirectory
            );

            /*
             * Закрываем интегрированный сервер.
             * После закрытия сработает SERVER_STOPPED.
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
     * Восстанавливает исходное содержимое мира из встроенного архива.
     *
     * level.dat и datapacks сохраняются.
     * Чанки, scoreboard и данные прогресса заменяются исходными.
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
         * Подготавливаем исходный мир отдельно.
         * Текущие файлы ещё не затрагиваются.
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
             * Распаковываем исходную карту во временную папку.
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
             * Архив OneBlock+ намеренно не содержит файлов регионов.
             * Он содержит исходную структуру измерений и их метаданные.
             *
             * При полном рестарте старые чанки удаляются, а исходные
             * чанки создаются заново при загрузке мира.
             */
            Path templateOverworld =
                    templateDirectory.resolve("dimensions/minecraft/overworld");

            Path templateNether =
                    templateDirectory.resolve("dimensions/minecraft/the_nether");

            Path templateEnd =
                    templateDirectory.resolve("dimensions/minecraft/the_end");

            if (!Files.isDirectory(templateOverworld)
                    || !Files.isDirectory(templateNether)
                    || !Files.isDirectory(templateEnd)) {

                throw new IOException(
                        "The original world archive has incomplete dimension data."
                );
            }

            List<String> backedUpPaths = new ArrayList<>();
            List<String> installedPaths = new ArrayList<>();

            /*
             * Заменяем данные мира.
             *
             * Сначала перемещаем текущие данные в резервную папку.
             * Затем устанавливаем исходные данные из архива.
             */
            try {

                /*
                 * world_gen_settings.dat намеренно исключён из распаковки архива.
                 * Сохраняем текущие настройки генерации, чтобы не потерять
                 * параметры исходного мира.
                 */
                Path originalWorldGenSettings =
                        safeRoot.resolve("data/minecraft/world_gen_settings.dat");

                Path preservedWorldGenSettings =
                        temporaryDirectory.resolve("world_gen_settings.dat");

                if (Files.isRegularFile(originalWorldGenSettings)) {

                    Files.copy(
                            originalWorldGenSettings,
                            preservedWorldGenSettings,
                            StandardCopyOption.REPLACE_EXISTING
                    );
                }

                for (String relativePath : RESET_PATHS) {

                    Path currentPath =
                            safeRoot.resolve(relativePath);

                    if (!Files.exists(currentPath)) {
                        continue;
                    }

                    Files.move(
                            currentPath,
                            backupDirectory.resolve(relativePath),
                            StandardCopyOption.REPLACE_EXISTING
                    );

                    backedUpPaths.add(relativePath);
                }

                for (String relativePath : RESET_PATHS) {

                    /*
                     * Данные игроков не восстанавливаем из архива.
                     * Их папки должны остаться пустыми/отсутствовать.
                     */
                    if (PLAYER_DATA_PATHS.contains(relativePath)) {
                        continue;
                    }

                    Path sourcePath =
                            templateDirectory.resolve(relativePath);

                    if (!Files.exists(sourcePath)) {
                        continue;
                    }

                    Files.move(
                            sourcePath,
                            safeRoot.resolve(relativePath),
                            StandardCopyOption.REPLACE_EXISTING
                    );

                    installedPaths.add(relativePath);

                    /*
                     * Возвращаем сохранённые настройки генерации мира.
                     */
                    if (Files.isRegularFile(preservedWorldGenSettings)) {

                        Path restoredWorldGenSettings =
                                safeRoot.resolve("data/minecraft/world_gen_settings.dat");

                        Files.createDirectories(
                                restoredWorldGenSettings.getParent()
                        );

                        Files.copy(
                                preservedWorldGenSettings,
                                restoredWorldGenSettings,
                                StandardCopyOption.REPLACE_EXISTING
                        );
                    }
                }

            } catch (IOException commitException) {

                /*
                 * Если восстановление не удалось,
                 * возвращаем прежние файлы мира.
                 */
                IOException rollbackException =
                        rollbackWorldRestore(
                                safeRoot,
                                backupDirectory,
                                backedUpPaths,
                                installedPaths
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
             * После успешного восстановления резервная копия больше
             * не нужна. При неудачном rollback сохраняем её на диске.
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
            List<String> backedUpPaths,
            List<String> installedPaths
    ) {

        IOException firstFailure = null;

        /*
         * Удаляем уже установленные исходные папки.
         */
        for (String relativePath : installedPaths) {

            try {

                deleteRecursively(
                        worldRoot.resolve(relativePath)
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
         * Возвращаем прежние данные.
         */
        for (String relativePath : backedUpPaths) {

            Path backupPath =
                    backupRoot.resolve(relativePath);

            if (!Files.exists(backupPath)) {
                continue;
            }

            try {

                Files.move(
                        backupPath,
                        worldRoot.resolve(relativePath),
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
     * Удаляет файл или папку вместе со всем содержимым.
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

    private OneBlockWorldInstaller() {
    }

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
         * Этот файл существует только в мирах,
         * созданных после добавления приветственного экрана.
         */
        Files.writeString(
                worldDirectory.resolve(
                        WelcomeManager.WORLD_MARKER_FILE
                ),
                "welcome-v1",
                StandardCharsets.UTF_8
        );

        OneBlockPlus.LOGGER.info(
                "Original OneBlock world data prepared: {}",
                worldDirectory
        );
    }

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
}