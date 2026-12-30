package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.core.CinematicCameraShakeState;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CinematicCameraShakeMixin {

    @Inject(
            method = "position",
            at = @At("RETURN"),
            cancellable = true
    )
    private void oneblockplus$applyImpactShake(
            CallbackInfoReturnable<Vec3> cir
    ) {

        Camera camera =
                (Camera) (Object) this;

        Entity cameraEntity =
                camera.entity();

        if (cameraEntity == null
                || !cameraEntity.level().dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            return;
        }

        Vec3 offset =
                CinematicCameraShakeState.sampleOffset();

        if (offset.lengthSqr() < 0.000001D) {
            return;
        }

        cir.setReturnValue(
                cir.getReturnValue().add(offset)
        );
    }
}