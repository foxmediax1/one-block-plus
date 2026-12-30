package net.foxmediax.oneblockplus.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.foxmediax.oneblockplus.core.CinematicApocalypsePulseManager;

@Mixin(CinematicApocalypsePulseManager.class)
public abstract class CinematicLightningCraterMixin {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int CRATER_RADIUS = 2;

    @Inject(
            method = "spawnLightningAtSurface",
            at = @At("RETURN")
    )
    private static void oneblockplus$createImpactCrater(
            ServerLevel level,
            int x,
            int z,
            CallbackInfoReturnable<Boolean> cir
    ) {

        if (!Boolean.TRUE.equals(cir.getReturnValue())) {
            return;
        }

        /*
         * Не повреждаем центральную площадку маяка.
         */
        int centerDx = x - CENTER_X;
        int centerDz = z - CENTER_Z;

        if (centerDx * centerDx + centerDz * centerDz <= 100) {
            return;
        }

        BlockPos.MutableBlockPos position =
                new BlockPos.MutableBlockPos();

        int removedBlocks = 0;

        BlockState particleState =
                Blocks.STONE.defaultBlockState();

        for (int dx = -CRATER_RADIUS;
             dx <= CRATER_RADIUS;
             dx++) {

            for (int dz = -CRATER_RADIUS;
                 dz <= CRATER_RADIUS;
                 dz++) {

                double distanceSquared =
                        dx * dx + dz * dz;

                if (distanceSquared > 4.5D) {
                    continue;
                }

                int blockX = x + dx;
                int blockZ = z + dz;

                int surfaceY =
                        level.getHeight(
                                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                blockX,
                                blockZ
                        ) - 1;

                int depth =
                        distanceSquared <= 0.5D
                                ? 2
                                : 1;

                for (int depthOffset = 0;
                     depthOffset < depth;
                     depthOffset++) {

                    int blockY =
                            surfaceY - depthOffset;

                    if (blockY <= level.getMinY()) {
                        continue;
                    }

                    position.set(
                            blockX,
                            blockY,
                            blockZ
                    );

                    BlockState state =
                            level.getBlockState(position);

                    if (state.isAir()
                            || state.is(Blocks.BEDROCK)
                            || state.is(Blocks.BEACON)
                            || state.is(Blocks.IRON_BLOCK)
                            || level.getBlockEntity(position) != null) {

                        continue;
                    }

                    particleState = state;

                    if (level.setBlock(
                            position,
                            Blocks.AIR.defaultBlockState(),
                            2
                    )) {

                        removedBlocks++;
                    }
                }
            }
        }

        if (removedBlocks > 0) {

            sendParticles(
                    level,
                    new BlockParticleOption(
                            ParticleTypes.BLOCK,
                            particleState
                    ),
                    x + 0.5D,
                    level.getHeight(
                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            x,
                            z
                    ),
                    z + 0.5D,
                    16,
                    0.55D,
                    0.35D,
                    0.55D,
                    0.08D
            );

            sendParticles(
                    level,
                    ParticleTypes.CLOUD,
                    x + 0.5D,
                    level.getHeight(
                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            x,
                            z
                    ),
                    z + 0.5D,
                    12,
                    0.65D,
                    0.15D,
                    0.65D,
                    0.045D
            );
        }
    }

    private static <T extends ParticleOptions> void sendParticles(
            ServerLevel level,
            T particle,
            double x,
            double y,
            double z,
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
                x,
                y,
                z,
                count,
                spreadX,
                spreadY,
                spreadZ,
                speed
        );
    }
}