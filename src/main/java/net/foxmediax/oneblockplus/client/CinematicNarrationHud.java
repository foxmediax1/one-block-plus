package net.foxmediax.oneblockplus.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.List;

public final class CinematicNarrationHud {

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    private static final int FADE_DURATION_TICKS = 8;

    private static final List<NarrationCue> CUES = List.of(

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
    private static boolean renderProbeLogged;

    private CinematicNarrationHud() {
    }

    private record NarrationCue(
            int startTick,
            int endTick,
            String text
    ) {
    }

    /**
     * Вызывается при инициализации клиента.
     * Рендеринг выполняется через CinematicNarrationHudMixin.
     */
    public static void register() {

        OneBlockPlus.LOGGER.info(
                "Cinematic narration Mixin renderer initialized."
        );
    }

    /**
     * Синхронизация таймера с кинематографической камерой.
     */
    public static void tick(boolean cinematicActive) {

        if (cinematicActive && !previousActive) {

            sceneStartTimeNanos = System.nanoTime();

            renderProbeLogged = false;

            OneBlockPlus.LOGGER.info(
                    "Cinematic narration timeline started."
            );
        }

        if (!cinematicActive && previousActive) {

            sceneStartTimeNanos = 0L;

            OneBlockPlus.LOGGER.info(
                    "Cinematic narration timeline stopped."
            );
        }

        previousActive = cinematicActive;
    }

    /**
     * Вызывается непосредственно из Gui.extractRenderState().
     */
    public static void render(
            GuiGraphicsExtractor graphics,
            DeltaTracker deltaTracker
    ) {

        Minecraft client = Minecraft.getInstance();

        long startTime = sceneStartTimeNanos;

        if (!renderProbeLogged) {

            renderProbeLogged = true;

            OneBlockPlus.LOGGER.info(
                    "Cinematic narration Mixin render entered. Timer: {}, Player: {}, Level: {}, HideGui: {}",
                    startTime > 0L,
                    client.player != null,
                    client.level != null,
                    client.options.hideGui
            );
        }

        if (startTime <= 0L) {
            return;
        }

        /*
         * Временный диагностический индикатор.
         */
        graphics.fill(
                10,
                10,
                250,
                32,
                0xD0101722
        );

        graphics.text(
                client.font,
                "NARRATION HUD ACTIVE",
                18,
                18,
                0xFFFFFFFF
        );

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

        int alpha = calculateAlpha(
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

        int centerX = screenWidth / 2;

        int panelWidth = Math.min(
                screenWidth - 32,
                Math.max(
                        320,
                        client.font.width(activeCue.text()) + 64
                )
        );

        int left = centerX - panelWidth / 2;
        int right = centerX + panelWidth / 2;

        int top = screenHeight - 82;
        int bottom = top + 58;

        // Тёмная полупрозрачная панель.
        graphics.fill(
                left,
                top,
                right,
                bottom,
                withAlpha(
                        0x101722,
                        alpha * 190 / 255
                )
        );

        // Золотая верхняя линия.
        graphics.fill(
                left,
                top,
                right,
                top + 2,
                withAlpha(
                        0xD6B66A,
                        alpha
                )
        );

        String speaker = "РАССКАЗЧИК";

        // Заголовок.
        graphics.text(
                client.font,
                speaker,
                centerX - client.font.width(speaker) / 2,
                top + 8,
                withAlpha(0xE7C77E, alpha)
        );

        // Реплика.
        graphics.text(
                client.font,
                activeCue.text(),
                centerX - client.font.width(activeCue.text()) / 2,
                top + 29,
                withAlpha(0xFFFFFF, alpha)
        );
    }

    private static int calculateAlpha(
            double elapsedTicks,
            NarrationCue cue
    ) {

        double fadeIn = Math.clamp(
                (elapsedTicks - cue.startTick())
                        / FADE_DURATION_TICKS,
                0.0D,
                1.0D
        );

        double fadeOut = Math.clamp(
                (cue.endTick() - elapsedTicks)
                        / FADE_DURATION_TICKS,
                0.0D,
                1.0D
        );

        return (int) (
                255.0D * Math.min(fadeIn, fadeOut)
        );
    }

    private static int withAlpha(
            int color,
            int alpha
    ) {

        return (alpha << 24)
                | (color & 0x00FFFFFF);
    }
}