package net.foxmediax.oneblockplus.core.vfx;

import net.foxmediax.oneblockplus.core.CinematicAAAParticlesManager;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;

public final class Vfx {

    private Vfx() {
    }

    /*
     * ==============================================
     * STATIC DOME
     * ==============================================
     */

    public static void dome(
            ServerLevel level,
            Vec3 center,
            float radius,
            int color,
            int lifetime
    ) {

        float scale =
                0.75F + Math.min(
                        1.2F,
                        radius * 0.025F
                );

        CinematicAAAParticlesManager.playEnergyDome(
                level,
                center,
                radius,
                color,
                scale
        );
    }

    /*
     * ==============================================
     * EMITTER BUILDER
     * ==============================================
     */

    public static EmitterBuilder emitter() {
        return new EmitterBuilder();
    }

    public static final class EmitterBuilder {

        private ShapeSpec shape;

        private int count = 40;

        private int lifetime = 30;

        private float speed = 0.08F;

        private float startSize = 0.12F;

        private float endSize;

        private Easings sizeEasing =
                Easings.EASE_OUT_QUAD;

        private Easings gradientEasing =
                Easings.LINEAR;

        private int[] colors =
                new int[]{0xFFFFFF, 0xBCEEFF};

        private boolean orbit;

        private int trailLength;

        private EmitterBuilder() {
        }

        public EmitterBuilder shape(ShapeSpec shape) {

            this.shape = shape;

            return this;
        }

        public EmitterBuilder count(int count) {

            this.count = Math.max(1, count);

            return this;
        }

        public EmitterBuilder lifetime(int lifetime) {

            this.lifetime = Math.max(1, lifetime);

            return this;
        }

        public EmitterBuilder speed(float speed) {

            this.speed = Math.max(0.0F, speed);

            return this;
        }

        public EmitterBuilder size(
                float startSize,
                float endSize,
                Easings easing
        ) {

            this.startSize = Math.max(0.0F, startSize);
            this.endSize = Math.max(0.0F, endSize);

            this.sizeEasing =
                    easing == null
                            ? Easings.EASE_OUT_QUAD
                            : easing;

            return this;
        }

        public EmitterBuilder gradient(
                Easings easing,
                int... colors
        ) {

            this.gradientEasing =
                    easing == null
                            ? Easings.LINEAR
                            : easing;

            if (colors != null && colors.length > 0) {
                this.colors = Arrays.copyOf(
                        colors,
                        colors.length
                );
            }

            return this;
        }

        public EmitterBuilder orbit() {

            this.orbit = true;

            return this;
        }

        public EmitterBuilder trail(int trailLength) {

            this.trailLength =
                    Math.max(0, trailLength);

            return this;
        }

        /**
         * Запускает AAA-эффекты на месте прежнего Cascade-эмиттера.
         */
        public void play(
                ServerLevel level,
                Vec3 center
        ) {

            float radius =
                    shape == null
                            ? 4.0F
                            : shape.radius();

            int primaryColor =
                    colors.length == 0
                            ? 0xBCEEFF
                            : colors[0];

            float scale =
                    calculateScale(radius);

            boolean ring =
                    orbit
                            || (shape != null
                            && shape.shape() == ShapeSpec.Shape.RING);

            if (ring) {

                int points =
                        Math.max(
                                5,
                                Math.min(12, count / 10)
                        );

                CinematicAAAParticlesManager.playEnergyRing(
                        level,
                        center,
                        radius,
                        points,
                        scale,
                        primaryColor
                );

            } else {

                int points =
                        Math.max(
                                4,
                                Math.min(10, count / 20)
                        );

                CinematicAAAParticlesManager.playEnergySphere(
                        level,
                        center,
                        radius,
                        points,
                        scale,
                        primaryColor
                );
            }
        }

        private float calculateScale(float radius) {

            float result =
                    0.62F
                            + radius * 0.018F
                            + (float) Math.sqrt(count) * 0.035F
                            + startSize * 1.4F
                            + trailLength * 0.035F
                            + Math.min(0.2F, speed * 0.5F)
                            + Math.min(0.15F, lifetime * 0.002F);

            if (sizeEasing == Easings.LINEAR) {
                result += endSize * 0.2F;
            }

            if (gradientEasing == Easings.EASE_OUT_QUAD) {
                result += 0.05F;
            }

            return Math.max(
                    0.45F,
                    Math.min(2.8F, result)
            );
        }
    }

    /*
     * ==============================================
     * BEAM BUILDER
     * ==============================================
     */

    public static BeamBuilder beam() {
        return new BeamBuilder();
    }

    public static final class BeamBuilder {

        private int color = 0xBCEEFF;

        private float width = 0.12F;

        private float arc = 0.3F;

        private int segments = 8;

        private BeamBuilder() {
        }

        public BeamBuilder color(int color) {

            this.color = color;

            return this;
        }

        public BeamBuilder width(float width) {

            this.width = Math.max(0.01F, width);

            return this;
        }

        public BeamBuilder arc(float arc) {

            this.arc = Math.max(0.0F, arc);

            return this;
        }

        public BeamBuilder segments(int segments) {

            this.segments = Math.max(1, segments);

            return this;
        }

        /**
         * Заменяет старый Cascade Beam направленной AAA-молнией.
         */
        public void play(
                ServerLevel level,
                Vec3 from,
                Vec3 to
        ) {

            double distance =
                    from.distanceTo(to);

            float scale =
                    width * 4.0F
                            + arc * 0.35F
                            + (float) distance * 0.008F
                            + segments * 0.008F;

            scale = Math.max(
                    0.55F,
                    Math.min(2.2F, scale)
            );

            CinematicAAAParticlesManager.playDirectionalLightning(
                    level,
                    from,
                    to,
                    scale
            );
        }
    }
}