package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.client.CinematicCameraController;
import net.foxmediax.oneblockplus.client.CinematicRouteSampler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(CinematicCameraController.class)
public abstract class CinematicCameraClientInterpolationMixin {

    @Shadow
    private static volatile List<CinematicCameraController.Keyframe> clientKeyframes;

    @Shadow
    private static volatile long clientStartTimeNanos;

    @Inject(
            method = "tick(Lnet/minecraft/client/Minecraft;)V",
            at = @At("TAIL")
    )
    private static void oneblockplus$applyPreciseClientPosition(
            Minecraft client,
            CallbackInfo ci
    ) {

        if (!CinematicCameraController.isActive()
                || client.level == null) {
            return;
        }

        Entity entity = client.getCameraEntity();

        if (!(entity instanceof Display.BlockDisplay camera)) {
            return;
        }

        List<CinematicCameraController.Keyframe> path = clientKeyframes;
        long startTime = clientStartTimeNanos;

        if (path == null || path.size() < 2 || startTime <= 0L) {
            return;
        }

        double elapsedTicks =
                (System.nanoTime() - startTime) / 50_000_000.0D;

        Vec3 current = CinematicRouteSampler.samplePosition(
                path,
                elapsedTicks
        );

        Vec3 previous = CinematicRouteSampler.samplePosition(
                path,
                Math.max(0.0D, elapsedTicks - 1.0D)
        );

        /*
         * На жёсткой склейке (телепортации) не интерполируем
         * позицию между кадрами, чтобы переход был мгновенным.
         */
        if (previous.distanceToSqr(current) > 16.0D) {
            previous = current;
        }

        /*
         * setPos обнуляет предыдущую позицию (xo = x), поэтому
         * сначала задаём текущую позицию, а затем — прошлый кадр
         * для плавной интерполяции рендера.
         */
        camera.setPos(current.x, current.y, current.z);

        camera.xo = previous.x;
        camera.yo = previous.y;
        camera.zo = previous.z;
    }
}
