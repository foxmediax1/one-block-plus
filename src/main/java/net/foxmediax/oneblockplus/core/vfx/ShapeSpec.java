package net.foxmediax.oneblockplus.core.vfx;

/**
 * Описание формы для AAA-моста.
 */
public record ShapeSpec(
        Shape shape,
        float radius
) {

    public enum Shape {
        RING,
        SPHERE
    }

    public static ShapeSpec ring(float radius) {

        return new ShapeSpec(
                Shape.RING,
                Math.max(0.1F, radius)
        );
    }

    public static ShapeSpec sphere(float radius) {

        return new ShapeSpec(
                Shape.SPHERE,
                Math.max(0.1F, radius)
        );
    }
}