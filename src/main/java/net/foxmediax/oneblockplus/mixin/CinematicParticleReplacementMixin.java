package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.core.CinematicAAAParticlesManager;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Заменяет ванильные частицы кат-сцены на AAA Particles.
 */
@Mixin(ServerLevel.class)
public abstract class CinematicParticleReplacementMixin {

    @Inject(
            method = "sendParticles(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDIDDDD)I",
            at = @At("HEAD"),
            cancellable = true
    )
    private <T extends ParticleOptions> void oneblockplus$replaceCinematicParticles(
            T particle,
            boolean overrideLimiter,
            boolean alwaysShow,
            double x,
            double y,
            double z,
            int count,
            double spreadX,
            double spreadY,
            double spreadZ,
            double speed,
            CallbackInfoReturnable<Integer> cir
    ) {

        ServerLevel level =
                (ServerLevel) (Object) this;

        // Не затрагиваем обычные измерения Minecraft.
        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        boolean replaced =
                CinematicAAAParticlesManager.replaceVanillaParticle(
                        level,
                        particle,
                        new Vec3(x, y, z),
                        count,
                        spreadX,
                        spreadY,
                        spreadZ,
                        speed
                );

        if (replaced) {
            cir.setReturnValue(0);
        }
    }
}