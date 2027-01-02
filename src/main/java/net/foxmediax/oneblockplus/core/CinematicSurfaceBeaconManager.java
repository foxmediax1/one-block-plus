package net.foxmediax.oneblockplus.core;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CinematicSurfaceBeaconManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int PLATFORM_RADIUS = 8;

    private static final Map<
            ResourceKey<Level>,
            BeaconSession
            > SESSIONS = new HashMap<>();

    private CinematicSurfaceBeaconManager() {
    }

    private static final class BeaconSession {

        private final int platformY;

        private final List<BlockPos> placedBlocks;

        private BeaconSession(
                int platformY,
                List<BlockPos> placedBlocks
        ) {

            this.platformY = platformY;
            this.placedBlocks = placedBlocks;
        }
    }

    /*
     * ==============================================
     * СОЗДАНИЕ МАЯКА
     * ==============================================
     */

    public static void transform(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        clear(level);

        /*
         * Убеждаемся, что исходная высота центра сохранена.
         */
        CinematicWorldSurfaceCache.captureChunk(
                level,
                Math.floorDiv(CENTER_X, 16),
                Math.floorDiv(CENTER_Z, 16)
        );

        int cachedSurfaceY =
                CinematicWorldSurfaceCache.getGroundSurfaceY(
                        level,
                        CENTER_X,
                        CENTER_Z
                );

        int currentSurfaceY =
                level.getHeight(
                        Heightmap.Types.OCEAN_FLOOR,
                        CENTER_X,
                        CENTER_Z
                );

        /*
         * Кеш сохраняет исходную поверхность до катастрофы.
         * Если кеш отсутствует, используем текущую высоту дна.
         */
        int platformY =
                cachedSurfaceY > level.getMinY()
                        ? cachedSurfaceY
                        : currentSurfaceY;

        platformY =
                Math.max(
                        level.getMinY() + 8,
                        Math.min(
                                level.getMaxY() - 12,
                                platformY
                        )
                );

        /*
         * Подготавливаем центральную площадку.
         * Удаляем постройки и препятствия над поверхностью,
         * но не трогаем землю под ней.
         */
        clearPlatformVolume(
                level,
                platformY
        );

        List<BlockPos> placedBlocks =
                new ArrayList<>(512);

        /*
         * ==========================================
         * БЕДРОКОВАЯ ПЛАТФОРМА
         * ==========================================
         */

        for (int offsetX = -PLATFORM_RADIUS;
             offsetX <= PLATFORM_RADIUS;
             offsetX++) {

            for (int offsetZ = -PLATFORM_RADIUS;
                 offsetZ <= PLATFORM_RADIUS;
                 offsetZ++) {

                placeBlock(
                        level,
                        placedBlocks,
                        CENTER_X + offsetX,
                        platformY,
                        CENTER_Z + offsetZ,
                        Blocks.BEDROCK.defaultBlockState()
                );
            }
        }

        /*
         * ==========================================
         * ЧЕТЫРЕ УГЛОВЫЕ ОПОРЫ
         * ==========================================
         */

        for (int offsetX : new int[]{-7, 7}) {

            for (int offsetZ : new int[]{-7, 7}) {

                for (int offsetY = 1;
                     offsetY <= 4;
                     offsetY++) {

                    placeBlock(
                            level,
                            placedBlocks,
                            CENTER_X + offsetX,
                            platformY + offsetY,
                            CENTER_Z + offsetZ,
                            Blocks.BEDROCK.defaultBlockState()
                    );
                }
            }
        }

        /*
         * ==========================================
         * ЖЕЛЕЗНАЯ ПИРАМИДА
         * ==========================================
         */

        placeIronLayer(
                level,
                placedBlocks,
                platformY + 1,
                4
        );

        placeIronLayer(
                level,
                placedBlocks,
                platformY + 2,
                3
        );

        placeIronLayer(
                level,
                placedBlocks,
                platformY + 3,
                2
        );

        placeIronLayer(
                level,
                placedBlocks,
                platformY + 4,
                1
        );

        /*
         * ==========================================
         * МАЯК
         * ==========================================
         */

        BlockPos beaconPosition =
                new BlockPos(
                        CENTER_X,
                        platformY + 5,
                        CENTER_Z
                );

        placeBlock(
                level,
                placedBlocks,
                beaconPosition.getX(),
                beaconPosition.getY(),
                beaconPosition.getZ(),
                Blocks.BEACON.defaultBlockState()
        );

        /*
         * Цветное стекло над маяком.
         * Луч будет окрашен в голубой цвет.
         */
        placeBlock(
                level,
                placedBlocks,
                CENTER_X,
                platformY + 6,
                CENTER_Z,
                Blocks.CYAN_STAINED_GLASS.defaultBlockState()
        );

        SESSIONS.put(
                level.dimension(),
                new BeaconSession(
                        platformY,
                        List.copyOf(placedBlocks)
                )
        );

        /*
         * Скопление бедрока, только что ударившее по поверхности,
         * красиво втягивается в маяк и исчезает.
         */
        CinematicBedrockClusterManager.convergeToBeacon(
                level,
                new Vec3(
                        CENTER_X + 0.5D,
                        platformY + 5.5D,
                        CENTER_Z + 0.5D
                ),
                45
        );

        /*
         * ==========================================
         * ЭФФЕКТ ПОЯВЛЕНИЯ МАЯКА
         * ==========================================
         */

        playTransformationEffect(
                level,
                platformY
        );

        OneBlockPlus.LOGGER.info(
                "Surface beacon created. Platform Y: {}, placed blocks: {}.",
                platformY,
                placedBlocks.size()
        );
    }

    /*
     * ==============================================
     * ПОДГОТОВКА ПЛОЩАДКИ
     * ==============================================
     */

    private static void clearPlatformVolume(
            ServerLevel level,
            int platformY
    ) {

        BlockPos.MutableBlockPos position =
                new BlockPos.MutableBlockPos();

        for (int x = CENTER_X - PLATFORM_RADIUS;
             x <= CENTER_X + PLATFORM_RADIUS;
             x++) {

            for (int z = CENTER_Z - PLATFORM_RADIUS;
                 z <= CENTER_Z + PLATFORM_RADIUS;
                 z++) {

                for (int y = platformY;
                     y < level.getMaxY();
                     y++) {

                    position.set(x, y, z);

                    if (level.getBlockState(position).isAir()) {
                        continue;
                    }

                    level.setBlock(
                            position,
                            Blocks.AIR.defaultBlockState(),
                            2
                    );
                }
            }
        }
    }

    /*
     * ==============================================
     * ЖЕЛЕЗНЫЕ СЛОИ
     * ==============================================
     */

    private static void placeIronLayer(
            ServerLevel level,
            List<BlockPos> placedBlocks,
            int y,
            int radius
    ) {

        for (int offsetX = -radius;
             offsetX <= radius;
             offsetX++) {

            for (int offsetZ = -radius;
                 offsetZ <= radius;
                 offsetZ++) {

                placeBlock(
                        level,
                        placedBlocks,
                        CENTER_X + offsetX,
                        y,
                        CENTER_Z + offsetZ,
                        Blocks.IRON_BLOCK.defaultBlockState()
                );
            }
        }
    }

    /*
     * ==============================================
     * УСТАНОВКА БЛОКОВ
     * ==============================================
     */

    private static void placeBlock(
            ServerLevel level,
            List<BlockPos> placedBlocks,
            int x,
            int y,
            int z,
            BlockState state
    ) {

        if (y < level.getMinY()
                || y >= level.getMaxY()) {
            return;
        }

        BlockPos position =
                new BlockPos(x, y, z);

        level.setBlock(
                position,
                state,
                3
        );

        placedBlocks.add(
                position.immutable()
        );
    }

    /*
     * ==============================================
     * ЭФФЕКТ ПОЯВЛЕНИЯ
     * ==============================================
     */

    private static void playTransformationEffect(
            ServerLevel level,
            int platformY
    ) {

        Vec3 groundCenter =
                new Vec3(
                        CENTER_X + 0.5D,
                        platformY + 0.6D,
                        CENTER_Z + 0.5D
                );

        Vec3 beaconCenter =
                new Vec3(
                        CENTER_X + 0.5D,
                        platformY + 7.0D,
                        CENTER_Z + 0.5D
                );

        /*
         * Главная голубая энергетическая вспышка.
         */
        CinematicAAAParticlesManager.playBlueExplosion(
                level,
                beaconCenter,
                2.3F
        );

        CinematicAAAParticlesManager.playBigExplosion(
                level,
                beaconCenter,
                0.85F
        );

        /*
         * Энергетическое кольцо вокруг основания.
         */
        CinematicAAAParticlesManager.playEnergyRing(
                level,
                groundCenter,
                8.5F,
                12,
                1.15F,
                0x78DFFF
        );

        /*
         * Купол энергии вокруг маяка.
         */
        CinematicAAAParticlesManager.playEnergyDome(
                level,
                beaconCenter,
                4.5F,
                0x78DFFF,
                1.0F
        );

        /*
         * Два визуальных разряда рядом с маяком.
         */
        CinematicAAAParticlesManager.spawnLightning(
                level,
                beaconCenter.add(-3.0D, 5.0D, 1.5D),
                1.0F
        );

        CinematicAAAParticlesManager.spawnLightning(
                level,
                beaconCenter.add(3.0D, 3.5D, -1.5D),
                1.0F
        );

        playSound(
                level,
                beaconCenter,
                "minecraft:block.beacon.activate",
                4.0F,
                0.75F
        );

        playSound(
                level,
                beaconCenter,
                "minecraft:entity.ender_dragon.growl",
                1.2F,
                1.15F
        );
    }

    /*
     * ==============================================
     * ОСВОБОЖДЕНИЕ НЕБА НАД МАЯКОМ
     * ==============================================
     */

    /**
     * Вызывается после разрушения мира.
     *
     * Земля и сама платформа остаются на месте,
     * а пространство над маяком очищается для луча.
     */
    public static void clearSkyAbove(
            ServerLevel level
    ) {

        BeaconSession session =
                SESSIONS.get(level.dimension());

        if (session == null) {
            return;
        }

        int startY =
                session.platformY + 7;

        int endY =
                level.getMaxY();

        BlockPos.MutableBlockPos position =
                new BlockPos.MutableBlockPos();

        for (int x = CENTER_X - PLATFORM_RADIUS;
             x <= CENTER_X + PLATFORM_RADIUS;
             x++) {

            for (int z = CENTER_Z - PLATFORM_RADIUS;
                 z <= CENTER_Z + PLATFORM_RADIUS;
                 z++) {

                for (int y = startY; y < endY; y++) {

                    position.set(x, y, z);

                    if (level.getBlockState(position).isAir()) {
                        continue;
                    }

                    level.setBlock(
                            position,
                            Blocks.AIR.defaultBlockState(),
                            2
                    );
                }
            }
        }
    }

    /*
     * ==============================================
     * ОЧИСТКА СТРУКТУРЫ
     * ==============================================
     */

    public static void clear(ServerLevel level) {

        BeaconSession session =
                SESSIONS.remove(level.dimension());

        if (session == null) {
            return;
        }

        for (BlockPos position : session.placedBlocks) {

            if (level.getBlockState(position).isAir()) {
                continue;
            }

            level.setBlock(
                    position,
                    Blocks.AIR.defaultBlockState(),
                    3
            );
        }

        OneBlockPlus.LOGGER.info(
                "Surface beacon structure removed. Blocks: {}.",
                session.placedBlocks.size()
        );
    }

    public static int getPlatformY(ServerLevel level) {

        BeaconSession session =
                SESSIONS.get(level.dimension());

        return session == null
                ? level.getMinY()
                : session.platformY;
    }

    public static boolean isActive(ServerLevel level) {

        return SESSIONS.containsKey(level.dimension());
    }

    /*
     * ==============================================
     * ЗВУК
     * ==============================================
     */

    private static void playSound(
            ServerLevel level,
            Vec3 position,
            String sound,
            float volume,
            float pitch
    ) {

        String command =
                String.format(
                        Locale.ROOT,
                        "playsound %s master @a %.2f %.2f %.2f %.2f %.2f",
                        sound,
                        position.x,
                        position.y,
                        position.z,
                        volume,
                        pitch
                );

        var source =
                level.getServer()
                        .createCommandSourceStack()
                        .withLevel(level)
                        .withPosition(position)
                        .withPermission(
                                PermissionSet.ALL_PERMISSIONS
                        );

        level.getServer()
                .getCommands()
                .performPrefixedCommand(
                        source,
                        command
                );
    }
}