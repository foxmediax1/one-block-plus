package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.core.CinematicWorldSurfaceCache;
import net.foxmediax.oneblockplus.core.CinematicWideWorldCorruptionManager;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

@Mixin(CinematicWideWorldCorruptionManager.class)
public abstract class CinematicBedrockSurfaceCoverageMixin {

    @Shadow
    @Final
    private static Map<?, ?> BEDROCK_SESSIONS;

    @Unique
    private static boolean oneblockplus$processingBedrock;

    @Inject(
            method = "processSessions",
            at = @At("HEAD")
    )
    private static void oneblockplus$detectBedrockWave(
            Map<?, ?> sessions,
            CallbackInfo ci
    ) {

        oneblockplus$processingBedrock =
                sessions == BEDROCK_SESSIONS;
    }

    @Inject(
            method = "processSessions",
            at = @At("RETURN")
    )
    private static void oneblockplus$finishBedrockWaveDetection(
            Map<?, ?> sessions,
            CallbackInfo ci
    ) {

        oneblockplus$processingBedrock = false;
    }

    @Inject(
            method = "spreadChunk",
            at = @At("TAIL")
    )
    private static void oneblockplus$coverEntireSurface(
            @Coerce Object session,
            @Coerce Object chunk,
            CallbackInfo ci
    ) {

        if (!oneblockplus$processingBedrock) {
            return;
        }

        ServerLevel level =
                ((CinematicWideWorldCorruptionSessionAccessor) session)
                        .oneblockplus$getLevel();

        CinematicWideWorldCorruptionChunkAccessor coordinates =
                (CinematicWideWorldCorruptionChunkAccessor) chunk;

        int chunkX =
                coordinates.oneblockplus$getX();

        int chunkZ =
                coordinates.oneblockplus$getZ();

        /*
         * Сохраняем исходные высоты до замены блоков.
         */
        CinematicWorldSurfaceCache.captureChunk(
                level,
                chunkX,
                chunkZ
        );

        int minX =
                chunkX * 16;

        int minZ =
                chunkZ * 16;

        int minY =
                level.getMinY();

        int maxY =
                level.getMaxY() - 1;

        int changedBlocks = 0;

        BlockPos.MutableBlockPos position =
                new BlockPos.MutableBlockPos();

        /*
         * Покрываем каждый столбец от исходной поверхности
         * до самого верхнего блока постройки или дерева.
         */
        for (int x = minX; x < minX + 16; x++) {

            for (int z = minZ; z < minZ + 16; z++) {

                int groundHeight =
                        CinematicWorldSurfaceCache.getGroundSurfaceY(
                                level,
                                x,
                                z
                        );

                int highestHeight =
                        CinematicWorldSurfaceCache.getHighestBlockY(
                                level,
                                x,
                                z
                        );

                int bottomY =
                        Math.max(
                                minY,
                                groundHeight - 1
                        );

                int topY =
                        Math.min(
                                maxY,
                                highestHeight - 1
                        );

                if (topY < bottomY) {
                    continue;
                }

                for (int y = bottomY; y <= topY; y++) {

                    position.set(x, y, z);

                    if (level.getBlockState(position)
                            .is(Blocks.BEDROCK)) {
                        continue;
                    }

                    if (level.setBlock(
                            position,
                            Blocks.BEDROCK.defaultBlockState(),
                            2
                    )) {

                        changedBlocks++;
                    }
                }
            }
        }

        /*
         * Убиваем животных, жителей, зомби и остальных
         * живых существ внутри обработанного чанка.
         * Игрока не затрагиваем.
         */
        AABB chunkBounds =
                new AABB(
                        minX,
                        minY,
                        minZ,
                        minX + 16.0D,
                        level.getMaxY(),
                        minZ + 16.0D
                );

        List<LivingEntity> livingEntities =
                level.getEntitiesOfClass(
                        LivingEntity.class,
                        chunkBounds,
                        entity ->
                                !(entity instanceof Player)
                                        && !entity.isRemoved()
                );

        int removedEntities = 0;

        for (LivingEntity entity : livingEntities) {

            entity.kill(level);

            /*
             * Защита от существ, которые могут пережить
             * стандартный вызов kill().
             */
            if (entity.isAlive()) {
                entity.discard();
            }

            removedEntities++;
        }

        OneBlockPlus.LOGGER.info(
                "Bedrock surface coverage completed for chunk ({}, {}). Changed blocks: {}, removed living entities: {}.",
                chunkX,
                chunkZ,
                changedBlocks,
                removedEntities
        );
    }
}