package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.core.CinematicAAAParticlesManager;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Заменяет только крупные взрывные вспышки кат-сцены.
 *
 * Обычные частицы Minecraft остаются ванильными:
 * огонь, лава, дым, портал, блоковые обломки и искры.
 */
@Mixin(ServerLevel.class)
public abstract class CinematicParticleReplacementMixin {

    @Inject(
            method = "sendParticles(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDIDDDD)I",
            at = @At("HEAD"),
            cancellable = true
    )
    private <T extends ParticleOptions> void oneblockplus$replaceCinematicExplosions(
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

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        /*
         * Не трогаем обычные частицы.
         * В частности, FLAME и BLOCK теперь
         * отображаются оригинальными средствами Minecraft.
         */
        if (particle.getType() != ParticleTypes.FLASH
                && particle.getType() != ParticleTypes.EXPLOSION_EMITTER) {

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