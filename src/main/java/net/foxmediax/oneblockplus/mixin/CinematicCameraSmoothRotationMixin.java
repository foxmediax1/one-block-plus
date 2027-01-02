package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;

import net.foxmediax.oneblockplus.client.CinematicCameraController;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a second, critically damped rotation stage to the cinematic camera.
 * The route still determines the desired pose; this mixin only smooths the
 * yaw and pitch applied to the client-side camera entity.
 */
@Mixin(CinematicCameraController.class)
public abstract class CinematicCameraSmoothRotationMixin {

    /** Time needed for the camera to settle into a new horizontal direction. */
    @Unique
    private static final float oneblockplus$YAW_SMOOTH_TIME = 0.62F;

    /** A slightly faster response keeps vertical framing feeling deliberate. */
    @Unique
    private static final float oneblockplus$PITCH_SMOOTH_TIME = 0.48F;

    @Unique
    private static int oneblockplus$trackedCameraId = -1;

    @Unique
    private static boolean oneblockplus$initialized;

    @Unique
    private static float oneblockplus$smoothedYaw;

    @Unique
    private static float oneblockplus$smoothedPitch;

    @Unique
    private static float oneblockplus$yawVelocity;

    @Unique
    private static float oneblockplus$pitchVelocity;

    @Unique
    private static long oneblockplus$lastUpdateNanos;

    @Inject(
            method = "tick(Lnet/minecraft/client/Minecraft;)V",
            at = @At("HEAD")
    )
    private static void oneblockplus$resetRotationWhenInactive(
            Minecraft client,
            CallbackInfo ci
    ) {
        if (!CinematicCameraController.isActive()) {
            oneblockplus$resetState();
        }
    }

    @Inject(
            method = "tick(Lnet/minecraft/client/Minecraft;)V",
            at = @At("TAIL")
    )
    private static void oneblockplus$smoothCameraRotation(
            Minecraft client,
            CallbackInfo ci
    ) {
        if (!CinematicCameraController.isActive()) {
            oneblockplus$resetState();
            return;
        }

        Entity cameraEntity = client.getCameraEntity();

        if (!(cameraEntity instanceof Display.BlockDisplay camera)) {
            return;
        }

        long now = System.nanoTime();
        int cameraId = camera.getId();

        // Initialize on a new camera entity without introducing a startup snap.
        if (!oneblockplus$initialized
                || oneblockplus$trackedCameraId != cameraId) {

            oneblockplus$trackedCameraId = cameraId;
            oneblockplus$smoothedYaw = camera.getYRot();
            oneblockplus$smoothedPitch = camera.getXRot();
            oneblockplus$yawVelocity = 0.0F;
            oneblockplus$pitchVelocity = 0.0F;
            oneblockplus$lastUpdateNanos = now;
            oneblockplus$initialized = true;
            return;
        }

        float deltaTime = (now - oneblockplus$lastUpdateNanos) / 1_000_000_000.0F;
        oneblockplus$lastUpdateNanos = now;

        // Avoid instability after a pause or a long client frame.
        deltaTime = Math.clamp(deltaTime, 0.001F, 0.10F);

        float previousYaw = oneblockplus$smoothedYaw;
        float previousPitch = oneblockplus$smoothedPitch;

        // Always turn through the shortest angular distance (never wrap 359 -> 0 abruptly).
        float desiredYaw = previousYaw
                + oneblockplus$wrapDegrees(camera.getYRot() - previousYaw);
        float desiredPitch = Math.clamp(camera.getXRot(), -89.9F, 89.9F);

        oneblockplus$smoothedYaw = oneblockplus$smoothDamp(
                previousYaw,
                desiredYaw,
                oneblockplus$YAW_SMOOTH_TIME,
                deltaTime,
                true
        );

        oneblockplus$smoothedPitch = oneblockplus$smoothDamp(
                previousPitch,
                desiredPitch,
                oneblockplus$PITCH_SMOOTH_TIME,
                deltaTime,
                false
        );

        oneblockplus$smoothedPitch = Math.clamp(
                oneblockplus$smoothedPitch,
                -89.9F,
                89.9F
        );

        // Camera rendering interpolates previous -> current rotation each frame.
        camera.yRotO = previousYaw;
        camera.xRotO = previousPitch;
        camera.setYRot(oneblockplus$smoothedYaw);
        camera.setXRot(oneblockplus$smoothedPitch);
    }

    @Unique
    private static float oneblockplus$smoothDamp(
            float current,
            float target,
            float smoothTime,
            float deltaTime,
            boolean yaw
    ) {
        smoothTime = Math.max(0.0001F, smoothTime);

        float velocity = yaw
                ? oneblockplus$yawVelocity
                : oneblockplus$pitchVelocity;

        float omega = 2.0F / smoothTime;
        float x = omega * deltaTime;
        float exp = 1.0F / (
                1.0F
                        + x
                        + 0.48F * x * x
                        + 0.235F * x * x * x
        );

        float change = current - target;
        float temp = (velocity + omega * change) * deltaTime;
        float newVelocity = (velocity - omega * temp) * exp;
        float output = target + (change + temp) * exp;

        // Prevent overshooting when the target direction changes quickly.
        if ((target - current > 0.0F) == (output > target)) {
            output = target;
            newVelocity = 0.0F;
        }

        if (yaw) {
            oneblockplus$yawVelocity = newVelocity;
        } else {
            oneblockplus$pitchVelocity = newVelocity;
        }

        return output;
    }

    @Unique
    private static float oneblockplus$wrapDegrees(float angle) {
        angle %= 360.0F;

        if (angle >= 180.0F) {
            angle -= 360.0F;
        }

        if (angle < -180.0F) {
            angle += 360.0F;
        }

        return angle;
    }

    @Unique
    private static void oneblockplus$resetState() {
        oneblockplus$trackedCameraId = -1;
        oneblockplus$initialized = false;
        oneblockplus$smoothedYaw = 0.0F;
        oneblockplus$smoothedPitch = 0.0F;
        oneblockplus$yawVelocity = 0.0F;
        oneblockplus$pitchVelocity = 0.0F;
        oneblockplus$lastUpdateNanos = 0L;
    }
}
