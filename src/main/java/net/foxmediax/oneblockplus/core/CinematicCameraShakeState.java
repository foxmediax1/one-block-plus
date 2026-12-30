package net.foxmediax.oneblockplus.core;

import net.minecraft.world.phys.Vec3;

public final class CinematicCameraShakeState {

    private static volatile long startNanos;

    private static volatile long durationNanos;

    private static volatile float intensity;

    private CinematicCameraShakeState() {
    }

    public static void trigger(
            int durationTicks,
            float strength
    ) {

        startNanos =
                System.nanoTime();

        durationNanos =
                Math.max(
                        1L,
                        durationTicks
                ) * 50_000_000L;

        intensity =
                Math.clamp(
                        strength,
                        0.0F,
                        1.5F
                );
    }

    public static Vec3 sampleOffset() {

        long start =
                startNanos;

        if (start <= 0L) {
            return Vec3.ZERO;
        }

        long elapsed =
                System.nanoTime() - start;

        long duration =
                durationNanos;

        if (elapsed < 0L || elapsed >= duration) {
            return Vec3.ZERO;
        }

        double progress =
                elapsed / (double) duration;

        double time =
                elapsed / 1_000_000_000.0D;

        double envelope =
                Math.pow(
                        1.0D - progress,
                        2.0D
                );

        double strength =
                intensity * envelope;

        double x =
                (
                        Math.sin(time * 57.0D)
                                + Math.sin(time * 83.0D) * 0.45D
                ) * strength * 0.32D;

        double y =
                (
                        Math.sin(time * 71.0D)
                                + Math.sin(time * 43.0D) * 0.40D
                ) * strength * 0.22D;

        double z =
                (
                        Math.sin(time * 61.0D)
                                + Math.sin(time * 97.0D) * 0.45D
                ) * strength * 0.28D;

        return new Vec3(
                x,
                y,
                z
        );
    }
}