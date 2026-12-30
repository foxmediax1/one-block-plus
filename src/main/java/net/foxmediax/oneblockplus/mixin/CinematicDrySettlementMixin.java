package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.core.CinematicWorldBuildManager;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CinematicWorldBuildManager.class)
public abstract class CinematicDrySettlementMixin {

    private static final int PAD_MIN_X = -64;
    private static final int PAD_MAX_X = 47;

    private static final int PAD_MIN_Z = -48;
    private static final int PAD_MAX_Z = 47;

    private static final int BLEND_WIDTH = 12;

    private static final int[][] HOUSE_CENTERS = {
            {-58, -26},
            {-38, -43},
            {-14, -38},
            {22, -16},
            {-61, -44},
            {-61, 4},
            {8, -31},
            {20, 7},
            {10, 29},
            {-45, 26},
            {-14, 30},
            {-62, 35},
            {31, -43},
            {32, 30},
            {-26, 37}
    };

    private CinematicDrySettlementMixin() {
    }

    /*
     * ==============================================
     * ОТКЛЮЧЕНИЕ ISLAND MODE
     * ==============================================
     */

    @Inject(
            method = "isWaterAroundSettlement",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void oneblockplus$disableIslandMode(
            ServerLevel level,
            CallbackInfoReturnable<Boolean> cir
    ) {

        cir.setReturnValue(false);
    }

    /*
     * ==============================================
     * ЗАМЕНА ВЫРАВНИВАНИЯ КОЛОНОК
     * ==============================================
     */

    @Redirect(
            method = "flattenSurface",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/foxmediax/oneblockplus/core/CinematicWorldBuildManager;flattenColumn(Lnet/minecraft/server/level/ServerLevel;IIIZ)V"
            )
    )
    private static void oneblockplus$flattenDryColumn(
            ServerLevel level,
            int x,
            int z,
            int originalTargetY,
            boolean waterColumn
    ) {

        int targetY =
                blendTargetWithNaturalTerrain(
                        level,
                        x,
                        z,
                        originalTargetY
                );

        flattenWithoutWater(
                level,
                x,
                z,
                targetY
        );
    }

    /*
     * ==============================================
     * ПЛАВНЫЙ ПЕРЕХОД К ЕСТЕСТВЕННОМУ РЕЛЬЕФУ
     * ==============================================
     */

    private static int blendTargetWithNaturalTerrain(
            ServerLevel level,
            int x,
            int z,
            int originalTargetY
    ) {

        int distanceToEdge =
                Math.min(
                        Math.min(
                                x - PAD_MIN_X,
                                PAD_MAX_X - x
                        ),
                        Math.min(
                                z - PAD_MIN_Z,
                                PAD_MAX_Z - z
                        )
                );

        /*
         * Дома, ферма и пасека не должны попадать
         * под наклонный склон.
         */
        if (isHouseProtected(x, z)
                || distanceToEdge >= BLEND_WIDTH) {

            return originalTargetY;
        }

        int naturalGroundY =
                level.getHeight(
                        Heightmap.Types.OCEAN_FLOOR,
                        x,
                        z
                ) - 1;

        double progress =
                Math.clamp(
                        distanceToEdge / (double) BLEND_WIDTH,
                        0.0D,
                        1.0D
                );

        double smooth =
                progress * progress
                        * (3.0D - 2.0D * progress);

        return (int) Math.round(
                naturalGroundY
                        + (originalTargetY - naturalGroundY)
                        * smooth
        );
    }

    private static boolean isHouseProtected(
            int x,
            int z
    ) {

        for (int[] center : HOUSE_CENTERS) {

            int dx = x - center[0];
            int dz = z - center[1];

            if (dx * dx + dz * dz <= 10 * 10) {
                return true;
            }
        }

        boolean farm =
                x >= -6 && x <= 6
                        && z >= -20 && z <= -5;

        boolean apiary =
                x >= -18 && x <= 14
                        && z >= 17 && z <= 31;

        return farm || apiary;
    }

    /*
     * ==============================================
     * СУХОЕ ВЫРАВНИВАНИЕ ОДНОЙ КОЛОНКИ
     * ==============================================
     */

    private static void flattenWithoutWater(
            ServerLevel level,
            int x,
            int z,
            int targetY
    ) {

        int minY =
                level.getMinY();

        int maxY =
                level.getMaxY();

        if (targetY <= minY || targetY >= maxY - 2) {
            return;
        }

        /*
         * Высота твёрдого основания, без воды.
         */
        int groundTopY =
                level.getHeight(
                        Heightmap.Types.OCEAN_FLOOR,
                        x,
                        z
                ) - 1;

        groundTopY =
                Math.max(
                        minY,
                        groundTopY
                );

        /*
         * Поднимаем низкие участки.
         * Если раньше там была вода, она не восстанавливается.
         */
        if (groundTopY < targetY - 1) {

            int fillStart =
                    Math.max(
                            minY + 1,
                            groundTopY + 1
                    );

            int stoneEnd =
                    targetY - 4;

            for (int y = fillStart;
                 y <= stoneEnd;
                 y++) {

                level.setBlock(
                        new BlockPos(x, y, z),
                        Blocks.STONE.defaultBlockState(),
                        2
                );
            }

            int dirtStart =
                    Math.max(
                            fillStart,
                            targetY - 3
                    );

            for (int y = dirtStart;
                 y < targetY;
                 y++) {

                level.setBlock(
                        new BlockPos(x, y, z),
                        Blocks.DIRT.defaultBlockState(),
                        2
                );
            }
        }

        /*
         * Удаляем воду, лишние блоки и деревья выше
         * установленной высоты.
         */
        int motionTop =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        x,
                        z
                );

        int clearTop =
                Math.max(
                        targetY + 48,
                        motionTop + 16
                );

        clearTop =
                Math.min(
                        clearTop,
                        maxY - 1
                );

        for (int y = targetY + 1;
             y <= clearTop;
             y++) {

            BlockPos position =
                    new BlockPos(x, y, z);

            if (!level.getBlockState(position).isAir()) {

                level.setBlock(
                        position,
                        Blocks.AIR.defaultBlockState(),
                        2
                );
            }
        }

        level.setBlock(
                new BlockPos(x, targetY, z),
                Blocks.GRASS_BLOCK.defaultBlockState(),
                3
        );
    }
}