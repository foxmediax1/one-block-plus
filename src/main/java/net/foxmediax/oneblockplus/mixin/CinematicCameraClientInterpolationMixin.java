package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.client.CinematicCameraController;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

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

        Vec3 current =
                oneblockplus$samplePosition(path, elapsedTicks);

        Vec3 previous =
                oneblockplus$samplePosition(
                        path,
                        Math.max(0.0D, elapsedTicks - 1.0D)
                );

        if (current == null || previous == null) {
            return;
        }

        camera.xo = previous.x;
        camera.yo = previous.y;
        camera.zo = previous.z;

        camera.setPos(current.x, current.y, current.z);
    }

    @Unique
    private static Vec3 oneblockplus$samplePosition(
            List<CinematicCameraController.Keyframe> path,
            double elapsedTicks
    ) {

        if (path.size() < 2) {
            return null;
        }

        double segmentStart = 0.0D;

        for (int i = 1; i < path.size(); i++) {

            CinematicCameraController.Keyframe from = path.get(i - 1);
            CinematicCameraController.Keyframe to = path.get(i);

            double duration = to.durationTicks();

            if (duration <= 0.0D) {
                continue;
            }

            double segmentEnd = segmentStart + duration;

            if (elapsedTicks <= segmentEnd) {

                double progress = Math.clamp(
                        (elapsedTicks - segmentStart) / duration,
                        0.0D,
                        1.0D
                );

                Vec3 startVelocity =
                        oneblockplus$calculateClientPositionTangent(path, i - 1);

                Vec3 endVelocity =
                        oneblockplus$calculateClientPositionTangent(path, i);

                return oneblockplus$hermitePosition(
                        from.position(),
                        to.position(),
                        startVelocity.scale(duration),
                        endVelocity.scale(duration),
                        progress
                );
            }

            segmentStart = segmentEnd;
        }

        return path.get(path.size() - 1).position();
    }

    @Unique
    private static Vec3 oneblockplus$calculateClientPositionTangent(
            List<CinematicCameraController.Keyframe> path,
            int index
    ) {

        int lastIndex = path.size() - 1;

        if (index <= 0) {
            double duration = path.get(1).durationTicks();

            if (duration <= 0.0D) {
                return Vec3.ZERO;
            }

            return path.get(1).position()
                    .subtract(path.get(0).position())
                    .scale(1.0D / duration);
        }

        if (index >= lastIndex) {
            double duration = path.get(index).durationTicks();

            if (duration <= 0.0D) {
                return Vec3.ZERO;
            }

            return path.get(index).position()
                    .subtract(path.get(index - 1).position())
                    .scale(1.0D / duration);
        }

        double previousDuration = path.get(index).durationTicks();
        double nextDuration = path.get(index + 1).durationTicks();

        if (previousDuration <= 0.0D || nextDuration <= 0.0D) {
            return Vec3.ZERO;
        }

        Vec3 previousDelta = path.get(index).position()
                .subtract(path.get(index - 1).position())
                .scale(1.0D / previousDuration);

        Vec3 nextDelta = path.get(index + 1).position()
                .subtract(path.get(index).position())
                .scale(1.0D / nextDuration);

        return new Vec3(
                oneblockplus$monotoneTangent(
                        previousDelta.x, nextDelta.x,
                        previousDuration, nextDuration
                ),
                oneblockplus$monotoneTangent(
                        previousDelta.y, nextDelta.y,
                        previousDuration, nextDuration
                ),
                oneblockplus$monotoneTangent(
                        previousDelta.z, nextDelta.z,
                        previousDuration, nextDuration
                )
        );
    }

    @Unique
    private static double oneblockplus$monotoneTangent(
            double previousDelta,
            double nextDelta,
            double previousDuration,
            double nextDuration
    ) {

        if (previousDuration <= 0.0D
                || nextDuration <= 0.0D
                || previousDelta == 0.0D
                || nextDelta == 0.0D
                || Math.signum(previousDelta) != Math.signum(nextDelta)) {
            return 0.0D;
        }

        double weight1 = 2.0D * nextDuration + previousDuration;
        double weight2 = nextDuration + 2.0D * previousDuration;

        double denominator =
                weight1 / previousDelta + weight2 / nextDelta;

        if (Math.abs(denominator) < 0.0000001D) {
            return 0.0D;
        }

        return (weight1 + weight2) / denominator;
    }

    @Unique
    private static Vec3 oneblockplus$hermitePosition(
            Vec3 start,
            Vec3 end,
            Vec3 startTangent,
            Vec3 endTangent,
            double t
    ) {

        double t2 = t * t;
        double t3 = t2 * t;

        double h00 = 2.0D * t3 - 3.0D * t2 + 1.0D;
        double h10 = t3 - 2.0D * t2 + t;
        double h01 = -2.0D * t3 + 3.0D * t2;
        double h11 = t3 - t2;

        return new Vec3(
                h00 * start.x + h10 * startTangent.x
                        + h01 * end.x + h11 * endTangent.x,
                h00 * start.y + h10 * startTangent.y
                        + h01 * end.y + h11 * endTangent.y,
                h00 * start.z + h10 * startTangent.z
                        + h01 * end.z + h11 * endTangent.z
        );
    }
}
