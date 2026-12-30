package net.foxmediax.oneblockplus.mixin;

import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.core.CinematicAAAParticlesManager;
import net.foxmediax.oneblockplus.core.CinematicCameraShakeState;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;
import net.foxmediax.oneblockplus.core.CinematicApocalypseWorldManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicApocalypseWorldManager.class)
public abstract class CinematicBedrockImpactMixin {

    @Inject(
            method = "beginDestruction",
            at = @At("HEAD")
    )
    private static void oneblockplus$bedrockGroundImpact(
            ServerLevel level,
            CallbackInfo ci
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        int surfaceY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        -18,
                        0
                );

        Vec3 impact =
                new Vec3(
                        -17.5D,
                        surfaceY + 0.7D,
                        0.5D
                );

        /*
         * Мощная тряска от повторного удара.
         */
        CinematicCameraShakeState.trigger(
                46,
                1.15F
        );

        /*
         * Основная взрывная волна AAA Particles.
         */
        CinematicAAAParticlesManager.playBigExplosion(
                level,
                impact,
                1.45F
        );

        CinematicAAAParticlesManager.playBlueExplosion(
                level,
                impact,
                2.6F
        );

        /*
         * Дополнительные молнии вокруг точки удара.
         */
        CinematicAAAParticlesManager.spawnLightning(
                level,
                impact.add(-3.0D, 2.0D, 0.0D),
                1.0F
        );

        CinematicAAAParticlesManager.spawnLightning(
                level,
                impact.add(3.0D, 1.5D, 2.0D),
                1.0F
        );

        CinematicAAAParticlesManager.spawnLightning(
                level,
                impact.add(0.0D, 3.0D, -3.0D),
                1.1F
        );
    }
}