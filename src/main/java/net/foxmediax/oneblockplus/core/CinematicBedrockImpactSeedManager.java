package net.foxmediax.oneblockplus.core;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.foxmediax.oneblockplus.core.vfx.Easings;
import net.foxmediax.oneblockplus.core.vfx.ShapeSpec;
import net.foxmediax.oneblockplus.core.vfx.Vfx;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class CinematicBedrockImpactSeedManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private CinematicBedrockImpactSeedManager() {
    }

    /*
     * ==============================================
     * СОЗДАНИЕ ОЧАГА ЗАРАЖЕНИЯ
     * ==============================================
     */

    public static void createAt(
            ServerLevel level,
            Vec3 impact
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        int centerX =
                (int) Math.floor(impact.x);

        int centerZ =
                (int) Math.floor(impact.z);

        /*
         * Не повреждаем будущую площадку маяка.
         */
        if (Math.abs(centerX - CENTER_X) <= 10
                && Math.abs(centerZ - CENTER_Z) <= 10) {
            return;
        }

        if (Math.abs(centerX - CENTER_X) > 40
                || Math.abs(centerZ - CENTER_Z) > 40) {
            return;
        }

        int[][] pattern = {
                {0, 0},
                {1, 0},
                {-1, 0},
                {0, 1},
                {0, -1},
                {1, 1},
                {-1, -1},
                {1, -1},
                {-1, 1}
        };

        int placedBlocks = 0;

        BlockPos centerPosition = null;

        for (int[] offset : pattern) {

            int x =
                    centerX + offset[0];

            int z =
                    centerZ + offset[1];

            int chunkX =
                    Math.floorDiv(x, 16);

            int chunkZ =
                    Math.floorDiv(z, 16);

            if (!level.hasChunk(chunkX, chunkZ)) {
                continue;
            }

            /*
             * Высота первого свободного блока над поверхностью.
             * Бедрок размещается на этом уровне, поверх грунта.
             */
            int surfaceY =
                    level.getHeight(
                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            x,
                            z
                    );

            if (surfaceY <= level.getMinY()
                    || surfaceY >= level.getMaxY() - 1) {
                continue;
            }

            BlockPos position =
                    new BlockPos(
                            x,
                            surfaceY,
                            z
                    );

            if (level.getBlockEntity(position) != null) {
                continue;
            }

            if (level.getBlockState(position).is(Blocks.BEDROCK)) {
                continue;
            }

            if (level.setBlock(
                    position,
                    Blocks.BEDROCK.defaultBlockState(),
                    3
            )) {

                placedBlocks++;

                if (centerPosition == null) {
                    centerPosition = position;
                }
            }
        }

        if (placedBlocks == 0 || centerPosition == null) {
            return;
        }

        /*
         * Центральный выступ из бедрока.
         */
        BlockPos raised =
                centerPosition.above();

        if (level.getBlockState(raised).isAir()) {

            level.setBlock(
                    raised,
                    Blocks.BEDROCK.defaultBlockState(),
                    3
            );

            placedBlocks++;
        }

        Vec3 center =
                Vec3.atCenterOf(centerPosition);

        /*
         * Частицы реального материала — бедрока.
         */
        sendParticles(
                level,
                new BlockParticleOption(
                        ParticleTypes.BLOCK,
                        Blocks.BEDROCK.defaultBlockState()
                ),
                center,
                65,
                1.1D,
                0.65D,
                1.1D,
                0.12D
        );

        sendParticles(
                level,
                ParticleTypes.ASH,
                center,
                32,
                1.0D,
                0.7D,
                1.0D,
                0.035D
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                center,
                38,
                1.0D,
                0.8D,
                1.0D,
                0.12D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                center,
                28,
                0.8D,
                0.65D,
                0.8D,
                0.16D
        );

        /*
         * Энергетическая вспышка.
         */
        Vfx.emitter()
                .shape(ShapeSpec.sphere(1.5F))
                .count(60)
                .lifetime(38)
                .speed(0.13F)
                .size(
                        0.16F,
                        0.0F,
                        Easings.EASE_OUT_QUAD
                )
                .gradient(
                        Easings.LINEAR,
                        0x718B9B,
                        0xC5E7F5,
                        0xFFFFFF
                )
                .trail(3)
                .play(
                        level,
                        center
                );

        Vfx.dome(
                level,
                center,
                2.6F,
                0x8ADFFF,
                26
        );

        OneBlockPlus.LOGGER.info(
                "Bedrock impact infection seed created at {}, {}, {}. Blocks: {}.",
                centerPosition.getX(),
                centerPosition.getY(),
                centerPosition.getZ(),
                placedBlocks
        );
    }

    /*
     * ==============================================
     * ЧАСТИЦЫ
     * ==============================================
     */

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
}