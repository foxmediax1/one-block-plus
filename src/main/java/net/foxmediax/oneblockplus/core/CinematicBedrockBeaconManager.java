package net.foxmediax.oneblockplus.core;

import net.minecraft.core.BlockPos;

import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.resources.ResourceKey;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CinematicBedrockBeaconManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int PLATFORM_RADIUS = 8;

    private static final int STRUCTURE_HEIGHT_OFFSET = 16;

    private static final Map<
            ResourceKey<Level>,
            List<BlockPos>
            > STRUCTURES = new HashMap<>();

    private CinematicBedrockBeaconManager() {
    }

    /**
     * Превращает бедроковое скопление
     * в структуру с маяком.
     */
    public static void transform(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        /*
         * Удаляем старую конструкцию, если она есть.
         */
        clear(level);

        /*
         * Сначала создаём эффект преобразования.
         */
        Vec3 oldCenter =
                new Vec3(
                        CENTER_X + 0.5D,
                        level.getHeight(
                                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                CENTER_X,
                                CENTER_Z
                        ) + 2.0D,
                        CENTER_Z + 0.5D
                );

        sendParticles(
                level,
                ColorParticleOption.create(
                        ParticleTypes.FLASH,
                        0xA8D9FF
                ),
                oldCenter,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                oldCenter,
                180,
                6.0D,
                4.0D,
                6.0D,
                0.35D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                oldCenter,
                120,
                5.0D,
                3.0D,
                5.0D,
                0.2D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                oldCenter,
                100,
                4.0D,
                4.0D,
                4.0D,
                0.12D
        );

        sendParticles(
                level,
                ParticleTypes.SOUL_FIRE_FLAME,
                oldCenter,
                70,
                4.0D,
                3.0D,
                4.0D,
                0.08D
        );

        /*
         * Убираем прежние BlockDisplay скопления.
         */
        CinematicBedrockClusterManager.stop(level);

        /*
         * Определяем максимальную исходную высоту
         * четырёх чанков, на которых будет стоять структура.
         *
         * Это гарантирует, что последующая очистка
         * поверхности не уничтожит маяк.
         */
        int minChunkX =
                Math.floorDiv(
                        CENTER_X - PLATFORM_RADIUS,
                        16
                );

        int maxChunkX =
                Math.floorDiv(
                        CENTER_X + PLATFORM_RADIUS,
                        16
                );

        int minChunkZ =
                Math.floorDiv(
                        CENTER_Z - PLATFORM_RADIUS,
                        16
                );

        int maxChunkZ =
                Math.floorDiv(
                        CENTER_Z + PLATFORM_RADIUS,
                        16
                );

        int highestOriginalY =
                level.getSeaLevel();

        for (int chunkX = minChunkX;
             chunkX <= maxChunkX;
             chunkX++) {

            for (int chunkZ = minChunkZ;
                 chunkZ <= maxChunkZ;
                 chunkZ++) {

                if (!level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }

                int minX =
                        chunkX * 16;

                int minZ =
                        chunkZ * 16;

                for (int x = minX; x < minX + 16; x++) {

                    for (int z = minZ; z < minZ + 16; z++) {

                        highestOriginalY = Math.max(
                                highestOriginalY,
                                CinematicWorldSurfaceCache.getHighestBlockY(
                                        level,
                                        x,
                                        z
                                )
                        );
                    }
                }
            }
        }

        /*
         * Поднимаем основание выше самой высокой постройки
         * в четырёх окружающих чанках.
         */
        int platformY =
                Math.min(
                        level.getMaxY() - 12,
                        highestOriginalY + STRUCTURE_HEIGHT_OFFSET
                );

        List<BlockPos> placedBlocks =
                new ArrayList<>(512);

        /*
         * ==================================================
         * БЕДРОКОВАЯ ПЛАТФОРМА
         * ==================================================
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
         * ==================================================
         * ЧЕТЫРЕ БЕДРОКОВЫЕ ОПОРЫ
         * ==================================================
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
         * ==================================================
         * ПИРАМИДА МАЯКА
         * ==================================================
         *
         * Первый уровень: 9 x 9.
         * Второй уровень: 7 x 7.
         * Третий уровень: 5 x 5.
         * Четвёртый уровень: 3 x 3.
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
         * ==================================================
         * АКТИВИРУЕМЫЙ МАЯК
         * ==================================================
         *
         * Маяк ставится последним, когда вся пирамида
         * уже сформирована.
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
         * Оно пропускает луч и окрашивает его.
         */
        placeBlock(
                level,
                placedBlocks,
                CENTER_X,
                platformY + 6,
                CENTER_Z,
                Blocks.CYAN_STAINED_GLASS.defaultBlockState()
        );

        STRUCTURES.put(
                level.dimension(),
                List.copyOf(placedBlocks)
        );

        /*
         * Частицы уже вокруг новой структуры.
         */
        Vec3 beaconCenter =
                new Vec3(
                        CENTER_X + 0.5D,
                        platformY + 7.0D,
                        CENTER_Z + 0.5D
                );

        sendParticles(
                level,
                ColorParticleOption.create(
                        ParticleTypes.FLASH,
                        0xA8D9FF
                ),
                beaconCenter,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                beaconCenter,
                120,
                2.5D,
                2.0D,
                2.5D,
                0.08D
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                beaconCenter,
                180,
                3.0D,
                2.5D,
                3.0D,
                0.2D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                beaconCenter,
                100,
                2.0D,
                2.0D,
                2.0D,
                0.15D
        );

        playSound(
                level,
                beaconCenter,
                "minecraft:block.beacon.activate",
                4.0F,
                0.75F
        );

        OneBlockPlus.LOGGER.info(
                "Bedrock cluster transformed into a beacon structure. Platform Y: {}, placed blocks: {}.",
                platformY,
                placedBlocks.size()
        );
    }

    /**
     * Создаёт один уровень железной пирамиды.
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

    /**
     * Устанавливает блок и запоминает его координаты.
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

        if (level.setBlock(position, state, 3)) {

            placedBlocks.add(
                    position.immutable()
            );
        }
    }

    /**
     * Удаляет ранее созданную структуру.
     *
     * Используется при повторном запуске кат-сцены
     * или при её аварийном завершении.
     */
    public static void clear(ServerLevel level) {

        List<BlockPos> blocks =
                STRUCTURES.remove(level.dimension());

        if (blocks == null) {
            return;
        }

        for (BlockPos position : blocks) {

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
                "Previous cinematic beacon structure removed. Blocks: {}.",
                blocks.size()
        );
    }

    private static <T extends ParticleOptions> void sendParticles(
            ServerLevel level,
            T particle,
            Vec3 position,
            int count,
            double spreadX,
            double spreadY,
            double spreadZ,
            double speed
    ) {

        level.sendParticles(
                particle,
                true,
                true,
                position.x,
                position.y,
                position.z,
                count,
                spreadX,
                spreadY,
                spreadZ,
                speed
        );
    }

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