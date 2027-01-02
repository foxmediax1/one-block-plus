package net.foxmediax.oneblockplus.client;

import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Общий сэмплер кинематографического маршрута.
 *
 * Используется и серверным контроллером камеры, и клиентской
 * интерполяцией, чтобы алгоритм PCHIP существовал в одном месте.
 */
public final class CinematicRouteSampler {

    private CinematicRouteSampler() {
    }

    public record Pose(
            Vec3 position,
            float yaw,
            float pitch
    ) {
    }

    /**
     * Возвращает позу камеры на указанном тике маршрута.
     * null — если маршрут пуст или время вышло за его пределы.
     */
    public static Pose sample(
            List<CinematicCameraController.Keyframe> path,
            double elapsedTicks
    ) {

        if (path == null || path.size() < 2) {
            return null;
        }

        float[] yawAngles = new float[path.size()];
        float[] pitchAngles = new float[path.size()];

        for (int i = 0; i < path.size(); i++) {

            Pose point = toPose(path.get(i));
            pitchAngles[i] = point.pitch();

            yawAngles[i] = (i == 0)
                    ? point.yaw()
                    : unwrapAngle(yawAngles[i - 1], point.yaw());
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

                Vec3 startVelocity = calculatePositionTangent(path, i - 1);
                Vec3 endVelocity = calculatePositionTangent(path, i);

                Vec3 position = hermite(
                        from.position(),
                        to.position(),
                        startVelocity.scale(duration),
                        endVelocity.scale(duration),
                        progress
                );

                float yaw = (float) hermite(
                        yawAngles[i - 1],
                        yawAngles[i],
                        calculateScalarTangent(yawAngles, path, i - 1) * duration,
                        calculateScalarTangent(yawAngles, path, i) * duration,
                        progress
                );

                float pitch = (float) hermite(
                        pitchAngles[i - 1],
                        pitchAngles[i],
                        calculateScalarTangent(pitchAngles, path, i - 1) * duration,
                        calculateScalarTangent(pitchAngles, path, i) * duration,
                        progress
                );

                pitch = Math.clamp(pitch, -89.9F, 89.9F);

                return new Pose(position, yaw, pitch);
            }

            segmentStart = segmentEnd;
        }

        return null;
    }

    /**
     * Позиция камеры на тике маршрута.
     * За пределами маршрута возвращает последнюю точку.
     */
    public static Vec3 samplePosition(
            List<CinematicCameraController.Keyframe> path,
            double elapsedTicks
    ) {

        Pose pose = sample(path, elapsedTicks);

        if (pose != null) {
            return pose.position();
        }

        if (path == null || path.isEmpty()) {
            return Vec3.ZERO;
        }

        return path.getLast().position();
    }

    public static Pose toPose(
            CinematicCameraController.Keyframe keyframe
    ) {

        Vec3 direction = keyframe.lookAt().subtract(keyframe.position());

        if (direction.lengthSqr() < 0.000001D) {
            return new Pose(keyframe.position(), 0.0F, 0.0F);
        }

        direction = direction.normalize();

        double horizontalLength = Math.sqrt(
                direction.x * direction.x + direction.z * direction.z
        );

        float pitch = (float) -Math.toDegrees(
                Math.atan2(direction.y, horizontalLength)
        );

        float yaw = (float) Math.toDegrees(
                Math.atan2(-direction.x, direction.z)
        );

        return new Pose(keyframe.position(), yaw, pitch);
    }

    private static Vec3 calculatePositionTangent(
            List<CinematicCameraController.Keyframe> path,
            int index
    ) {

        int lastIndex = path.size() - 1;

        if (index <= 0) {
            double duration = path.get(1).durationTicks();
            if (duration <= 0.0D) return Vec3.ZERO;

            return path.get(1).position()
                    .subtract(path.get(0).position())
                    .scale(1.0D / duration);
        }

        if (index >= lastIndex) {
            double duration = path.get(index).durationTicks();
            if (duration <= 0.0D) return Vec3.ZERO;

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
                monotoneTangent(previousDelta.x, nextDelta.x, previousDuration, nextDuration),
                monotoneTangent(previousDelta.y, nextDelta.y, previousDuration, nextDuration),
                monotoneTangent(previousDelta.z, nextDelta.z, previousDuration, nextDuration)
        );
    }

    private static double calculateScalarTangent(
            float[] values,
            List<CinematicCameraController.Keyframe> path,
            int index
    ) {

        int lastIndex = values.length - 1;

        if (index <= 0) {
            double duration = path.get(1).durationTicks();
            if (duration <= 0.0D) return 0.0D;
            return (values[1] - values[0]) / duration;
        }

        if (index >= lastIndex) {
            double duration = path.get(index).durationTicks();
            if (duration <= 0.0D) return 0.0D;
            return (values[index] - values[index - 1]) / duration;
        }

        double previousDuration = path.get(index).durationTicks();
        double nextDuration = path.get(index + 1).durationTicks();

        if (previousDuration <= 0.0D || nextDuration <= 0.0D) {
            return 0.0D;
        }

        double previousDelta =
                (values[index] - values[index - 1]) / previousDuration;

        double nextDelta =
                (values[index + 1] - values[index]) / nextDuration;

        return monotoneTangent(
                previousDelta,
                nextDelta,
                previousDuration,
                nextDuration
        );
    }

    private static double monotoneTangent(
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

    private static Vec3 hermite(
            Vec3 start,
            Vec3 end,
            Vec3 startTangent,
            Vec3 endTangent,
            double t
    ) {

        return new Vec3(
                hermite(start.x, end.x, startTangent.x, endTangent.x, t),
                hermite(start.y, end.y, startTangent.y, endTangent.y, t),
                hermite(start.z, end.z, startTangent.z, endTangent.z, t)
        );
    }

    private static double hermite(
            double start,
            double end,
            double startTangent,
            double endTangent,
            double t
    ) {

        double t2 = t * t;
        double t3 = t2 * t;

        double h00 = 2.0D * t3 - 3.0D * t2 + 1.0D;
        double h10 = t3 - 2.0D * t2 + t;
        double h01 = -2.0D * t3 + 3.0D * t2;
        double h11 = t3 - t2;

        return h00 * start
                + h10 * startTangent
                + h01 * end
                + h11 * endTangent;
    }

    private static float unwrapAngle(
            float previousAngle,
            float currentAngle
    ) {

        float difference = (currentAngle - previousAngle) % 360.0F;

        if (difference >= 180.0F) difference -= 360.0F;
        if (difference < -180.0F) difference += 360.0F;

        return previousAngle + difference;
    }
}
