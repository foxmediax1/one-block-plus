
package net.foxmediax.oneblockplus.world;

import net.fabricmc.loader.api.FabricLoader;
import net.foxmediax.oneblockplus.OneBlockPlus;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class OneBlockWorldInstaller {

    private static final String ARCHIVE_RESOURCE =
            "/oneblock-world.zip";

    private static final String ARCHIVE_ROOT =
            "OneBlock by IJAMinecraft (26.1)/";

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
     * Подготавливает оригинальные данные карты
     * внутри нового сохранения Minecraft.
     *
     * Игровые функции и переводы берутся из ресурсов мода.
     * В сохранение переносятся только данные оригинального мира.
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

        // Проверяем, что основные ресурсы OneBlock
        // действительно встроены в мод.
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

        OneBlockPlus.LOGGER.info(
                "Original OneBlock world data prepared: {}",
                worldDirectory
        );
    }

    /**
     * Проверяет наличие оригинальных игровых ресурсов,
     * встроенных в мод.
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
     * Извлекает данные оригинального мира.
     *
     * Старые level.dat, настройки генерации,
     * session.lock, внешний datapack и resourcepack
     * не переносятся.
     *
     * Генерация измерений определяется выбранным пресетом.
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
