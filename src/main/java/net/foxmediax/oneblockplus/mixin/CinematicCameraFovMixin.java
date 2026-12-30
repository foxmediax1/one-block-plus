package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Camera;

import net.foxmediax.oneblockplus.client.CinematicCameraFovController;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CinematicCameraFovMixin {

    @Inject(
            method = "calculateFov(F)F",
            at = @At("RETURN"),
            cancellable = true
    )
    private void oneblockplus$applyCinematicFov(
            float partialTicks,
            CallbackInfoReturnable<Float> cir
    ) {

        Camera camera =
                (Camera) (Object) this;

        float multiplier =
                CinematicCameraFovController.getMultiplier(
                        camera.entity()
                );

        if (multiplier == 1.0F) {
            return;
        }

        float adjustedFov =
                Math.clamp(
                        cir.getReturnValue() * multiplier,
                        35.0F,
                        120.0F
                );

        cir.setReturnValue(adjustedFov);
    }
}