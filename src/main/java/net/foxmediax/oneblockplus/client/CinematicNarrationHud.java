
package net.foxmediax.oneblockplus.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

public final class CinematicNarrationHud {

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    private static final int FADE_DURATION_TICKS = 8;

    private static final List<NarrationCue> CUES =
            List.of(

                    new NarrationCue(
                            12,
                            65,
                            "Эх... Мир прекрасен...."
                    ),

                    new NarrationCue(
                            78,
                            160,
                            "Уже как много миллионов лет, жизнь в этом мире процветает."
                    ),

                    new NarrationCue(
                            173,
                            245,
                            "И будет продолжать процветать!"
                    )
            );

    private static volatile long sceneStartTimeNanos;

    private static boolean previousActive;

    private static boolean registered;

    private CinematicNarrationHud() {
    }

    private record NarrationCue(
            int startTick,
            int endTick,
            String text
    ) {
    }

    /**
     * Регистрирует отдельный слой субтитров.
     *
     * Он не зависит от Options.hideGui,
     * поэтому остаётся видимым во время катсцены.
     */
    public static void register() {

        if (registered) {
            return;
        }

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath(
                        "one-block-plus",
                        "cinematic_narration"
                ),
                CinematicNarrationHud::render
        );

        registered = true;
    }

    /**
     * Отслеживает запуск и завершение катсцены.
     */
    public static void tick(
            boolean cinematicActive
    ) {

        if (cinematicActive && !previousActive) {

            sceneStartTimeNanos =
                    System.nanoTime();
        }

        if (!cinematicActive && previousActive) {

            sceneStartTimeNanos = 0L;
        }

        previousActive = cinematicActive;
    }

    /**
     * Отрисовывает текущую реплику рассказчика.
     */
    private static void render(
            GuiGraphics graphics,
            DeltaTracker deltaTracker
    ) {

        long startTime =
                sceneStartTimeNanos;

        if (startTime <= 0L) {
            return;
        }

        Minecraft client =
                Minecraft.getInstance();

        if (client.player == null || client.level == null) {
            return;
        }

        double elapsedTicks =
                (System.nanoTime() - startTime)
                        / NANOS_PER_TICK;

        NarrationCue activeCue = null;

        for (NarrationCue cue : CUES) {

            if (elapsedTicks >= cue.startTick()
                    && elapsedTicks < cue.endTick()) {

                activeCue = cue;
                break;
            }
        }

        if (activeCue == null) {
            return;
        }

        int alpha =
                calculateAlpha(
                        elapsedTicks,
                        activeCue
                );

        if (alpha <= 0) {
            return;
        }

        int screenWidth =
                client.getWindow().getGuiScaledWidth();

        int screenHeight =
                client.getWindow().getGuiScaledHeight();

        int centerX =
                screenWidth / 2;

        int panelWidth =
                Math.min(
                        screenWidth - 32,
                        Math.max(
                                320,
                                client.font.width(activeCue.text()) + 64
                        )
                );

        int panelHeight = 58;

        int left =
                centerX - panelWidth / 2;

        int top =
                screenHeight - 82;

        int right =
                centerX + panelWidth / 2;

        int bottom =
                top + panelHeight;

        /*
         * Полупрозрачная тёмная панель.
         */
        graphics.fill(
                left,
                top,
                right,
                bottom,
                withAlpha(0x101722, alpha * 170 / 255)
        );

        /*
         * Тонкая золотая линия сверху.
         */
        graphics.fill(
                left,
                top,
                right,
                top + 2,
                withAlpha(0xD6B66A, alpha)
        );

        /*
         * Имя рассказчика.
         */
        graphics.drawCenteredString(
                client.font,
                Component.literal("РАССКАЗЧИК"),
                centerX,
                top + 8,
                withAlpha(0xE7C77E, alpha)
        );

        /*
         * Основная реплика.
         */
        graphics.drawCenteredString(
                client.font,
                activeCue.text(),
                centerX,
                top + 29,
                withAlpha(0xFFFFFF, alpha)
        );
    }

    /**
     * Плавное появление и исчезновение реплик.
     */
    private static int calculateAlpha(
            double elapsedTicks,
            NarrationCue cue
    ) {

        double fadeIn =
                Math.clamp(
                        (elapsedTicks - cue.startTick())
                                / FADE_DURATION_TICKS,
                        0.0D,
                        1.0D
                );

        double fadeOut =
                Math.clamp(
                        (cue.endTick() - elapsedTicks)
                                / FADE_DURATION_TICKS,
                        0.0D,
                        1.0D
                );

        return (int) (
                255.0D * Math.min(fadeIn, fadeOut)
        );
    }

    /**
     * Формирует ARGB-цвет с заданной прозрачностью.
     */
    private static int withAlpha(
            int color,
            int alpha
    ) {

        return (alpha << 24) | (color & 0x00FFFFFF);
    }
}
