package net.foxmediax.oneblockplus.client;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class CinematicCameraRoutePolisher {

    private static final int VILLAGE_ROUTE_END_TICK = 5000;

    private static final int MIN_ORBIT_DURATION = 120;

    /*
     * Последняя точка имеет угол 0:
     * камера возвращается в исходное положение.
     */
    private static final double[] ORBIT_ANGLES = {
            0.018D,
            0.038D,
            0.052D,
            0.034D,
            0.0D
    };

    private CinematicCameraRoutePolisher() {
    }

    public static List<CinematicCameraController.Keyframe> polish(
            List<CinematicCameraController.Keyframe> original
    ) {

        if (original.size() < 2) {
            return List.copyOf(original);
        }

        List<CinematicCameraController.Keyframe> result =
                new ArrayList<>();

        result.add(original.getFirst());

        int elapsedTicks = 0;
        int orbitIndex = 0;

        for (int i = 1; i < original.size(); i++) {

            CinematicCameraController.Keyframe previous =
                    original.get(i - 1);

            CinematicCameraController.Keyframe current =
                    original.get(i);

            boolean isLongHold =
                    current.durationTicks() >= MIN_ORBIT_DURATION;

            boolean isSamePosition =
                    samePosition(
                            previous.position(),
                            current.position()
                    );

            boolean isVillageScene =
                    elapsedTicks < VILLAGE_ROUTE_END_TICK
                            && current.position().y > 0.0D
                            && Math.abs(current.position().x) < 160.0D
                            && Math.abs(current.position().z) < 160.0D;

            if (!isLongHold
                    || !isSamePosition
                    || !isVillageScene) {

                result.add(current);

                elapsedTicks +=
                        current.durationTicks();

                continue;
            }

            double direction =
                    orbitIndex % 2 == 0
                            ? 1.0D
                            : -1.0D;

            orbitIndex++;

            int totalDuration =
                    current.durationTicks();

            int segmentBase =
                    totalDuration / ORBIT_ANGLES.length;

            int remainder =
                    totalDuration % ORBIT_ANGLES.length;

            for (int segment = 0;
                 segment < ORBIT_ANGLES.length;
                 segment++) {

                int segmentDuration =
                        segmentBase
                                + (segment < remainder ? 1 : 0);

                double angle =
                        ORBIT_ANGLES[segment] * direction;

                Vec3 position =
                        orbitAroundFocus(
                                current.position(),
                                current.lookAt(),
                                angle
                        );

                result.add(
                        new CinematicCameraController.Keyframe(
                                position,
                                current.lookAt(),
                                segmentDuration
                        )
                );
            }

            elapsedTicks += totalDuration;
        }

        return List.copyOf(result);
    }

    private static boolean samePosition(
            Vec3 first,
            Vec3 second
    ) {

        return first.distanceToSqr(second) < 0.0001D;
    }

    private static Vec3 orbitAroundFocus(
            Vec3 basePosition,
            Vec3 focus,
            double angle
    ) {

        Vec3 relative =
                basePosition.subtract(focus);

        double cos =
                Math.cos(angle);

        double sin =
                Math.sin(angle);

        double rotatedX =
                relative.x * cos
                        - relative.z * sin;

        double rotatedZ =
                relative.x * sin
                        + relative.z * cos;

        double verticalOffset =
                Math.sin(angle * 2.0D) * 0.35D;

        return new Vec3(
                focus.x + rotatedX,
                focus.y + relative.y + verticalOffset,
                focus.z + rotatedZ
        );
    }
}