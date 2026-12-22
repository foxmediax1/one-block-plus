package net.foxmediax.oneblockplus.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.server.MinecraftServer;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.List;

public final class CinematicNarrationHud {

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    private static final int SUBTITLE_FADE_TICKS = 8;

    /*
     * Переход к закату.
     *
     * Начинается на 260-м тике (13 секунд).
     * Завершается на 360-м тике (18 секунд).
     */
    private static final int SUNSET_START_TICK = 260;
    private static final int SUNSET_END_TICK = 360;

    private static final int SUNSET_TIME_RATE = 110;

    /*
     * Затемнение начинается на 421-м тике.
     * 250 тиков = 12,5 секунды.
     */
    private static final int BLACK_FADE_START_TICK = 421;
    private static final int BLACK_FADE_DURATION_TICKS = 250;

    /*
     * Возвращение изображения после завершения F7-теста.
     */
    private static final int IMAGE_RESTORE_DURATION_TICKS = 50;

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
            ),

            new NarrationCue(
                    432,
                    512,
                    "Но их счастье продлилось не долго."
            )
    );

    private static volatile long sceneStartTimeNanos;

    private static volatile long imageRestoreStartTimeNanos;

    private static boolean previousActive;

    private static boolean sunsetStarted;
    private static boolean sunsetFinished;

    private CinematicNarrationHud() {
    }

    private record NarrationCue(
            int startTick,
            int endTick,
            String text
    ) {
    }

    /**
     * Рендеринг выполняется через CinematicNarrationHudMixin.
     */
    public static void register() {

        OneBlockPlus.LOGGER.info(
                "Cinematic narration Mixin renderer initialized."
        );
    }

    /**
     * Синхронизация сценария с кинематографической камерой.
     */
    public static void tick(boolean cinematicActive) {

        /*
         * Начало сцены.
         */
        if (cinematicActive && !previousActive) {

            sceneStartTimeNanos = System.nanoTime();

            imageRestoreStartTimeNanos = 0L;

            sunsetStarted = false;
            sunsetFinished = false;

            /*
             * Сбрасываем время для повторяемого F7-теста.
             * Время останавливается на начале дня.
             */
            executeServerCommands(
                    "time set 1000",
                    "time rate 1",
                    "gamerule minecraft:advance_time false"
            );

            OneBlockPlus.LOGGER.info(
                    "Cinematic narration timeline started."
            );
        }

        /*
         * Обновление сценария во время камеры.
         */
        if (cinematicActive && sceneStartTimeNanos > 0L) {

            double elapsedTicks =
                    (System.nanoTime() - sceneStartTimeNanos)
                            / NANOS_PER_TICK;

            /*
             * Начинаем переход к закату.
             */
            if (!sunsetStarted
                    && elapsedTicks >= SUNSET_START_TICK) {

                sunsetStarted = true;

                executeServerCommands(
                        "gamerule minecraft:advance_time true",
                        "time rate " + SUNSET_TIME_RATE
                );

                OneBlockPlus.LOGGER.info(
                        "Cinematic sunset transition started."
                );
            }

            /*
             * Закат завершён.
             * Устанавливаем точное время и снова останавливаем часы.
             */
            if (sunsetStarted
                    && !sunsetFinished
                    && elapsedTicks >= SUNSET_END_TICK) {

                sunsetFinished = true;

                executeServerCommands(
                        "time rate 1",
                        "time set 12000",
                        "gamerule minecraft:advance_time false"
                );

                OneBlockPlus.LOGGER.info(
                        "Cinematic sunset transition completed."
                );
            }
        }

        /*
         * Камера закончила маршрут.
         */
        if (!cinematicActive && previousActive) {

            /*
             * Страховка: если катсцена была прервана
             * во время перехода к закату, снова останавливаем часы.
             */
            if (sunsetStarted && !sunsetFinished) {

                sunsetFinished = true;

                executeServerCommands(
                        "time rate 1",
                        "gamerule minecraft:advance_time false"
                );
            }

            double elapsedTicks =
                    sceneStartTimeNanos > 0L
                            ? (System.nanoTime() - sceneStartTimeNanos)
                            / NANOS_PER_TICK
                            : 0.0D;

            /*
             * Если камера дошла до конца маршрута уже после
             * завершения затемнения, начинаем плавно возвращать изображение.
             */
            if (elapsedTicks >= BLACK_FADE_START_TICK
                    + BLACK_FADE_DURATION_TICKS) {

                imageRestoreStartTimeNanos =
                        System.nanoTime();

            } else {

                sceneStartTimeNanos = 0L;

                imageRestoreStartTimeNanos = 0L;
            }

            OneBlockPlus.LOGGER.info(
                    "Cinematic narration camera segment finished."
            );
        }

        previousActive = cinematicActive;
    }

    /**
     * Выполнение команд на серверном потоке.
     */
    private static void executeServerCommands(
            String... commands
    ) {

        Minecraft client = Minecraft.getInstance();

        MinecraftServer server =
                client.getSingleplayerServer();

        if (server == null) {

            OneBlockPlus.LOGGER.warn(
                    "Cannot update cinematic world time: integrated server is unavailable."
            );

            return;
        }

        server.execute(() -> {

            var commandSource =
                    server.createCommandSourceStack();

            for (String command : commands) {

                server.getCommands().performPrefixedCommand(
                        commandSource,
                        command
                );
            }
        });
    }

    /**
     * Вызывается непосредственно из Gui.extractRenderState().
     */
    public static void render(
            GuiGraphicsExtractor graphics,
            DeltaTracker deltaTracker
    ) {

        long startTime = sceneStartTimeNanos;

        if (startTime <= 0L) {
            return;
        }

        Minecraft client = Minecraft.getInstance();

        double elapsedTicks =
                (System.nanoTime() - startTime) / NANOS_PER_TICK;

        int screenWidth =
                client.getWindow().getGuiScaledWidth();

        int screenHeight =
                client.getWindow().getGuiScaledHeight();

        /*
         * Сначала рассчитываем затемнение.
         */
        int blackAlpha =
                calculateBlackAlpha(
                        elapsedTicks,
                        System.nanoTime()
                );

        /*
         * Рисуем чёрный слой поверх игрового изображения.
         */
        if (blackAlpha > 0) {

            graphics.fill(
                    0,
                    0,
                    screenWidth,
                    screenHeight,
                    withAlpha(0x000000, blackAlpha)
            );
        }

        /*
         * После окончания затемнения и возврата изображения
         * больше ничего не рисуем.
         */
        if (sceneStartTimeNanos <= 0L) {
            return;
        }

        if (client.player == null || client.level == null) {
            return;
        }

        /*
         * Ищем активную реплику рассказчика.
         */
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

        int subtitleAlpha =
                calculateSubtitleAlpha(
                        elapsedTicks,
                        activeCue
                );

        if (subtitleAlpha <= 0) {
            return;
        }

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

        /*
         * Полупрозрачная панель.
         */
        graphics.fill(
                left,
                top,
                right,
                bottom,
                withAlpha(
                        0x101722,
                        subtitleAlpha * 190 / 255
                )
        );

        /*
         * Золотая верхняя линия.
         */
        graphics.fill(
                left,
                top,
                right,
                top + 2,
                withAlpha(
                        0xD6B66A,
                        subtitleAlpha
                )
        );

        String speaker = "РАССКАЗЧИК";

        /*
         * Имя рассказчика.
         */
        graphics.text(
                client.font,
                speaker,
                centerX - client.font.width(speaker) / 2,
                top + 8,
                withAlpha(
                        0xE7C77E,
                        subtitleAlpha
                )
        );

        /*
         * Текст реплики.
         */
        graphics.text(
                client.font,
                activeCue.text(),
                centerX - client.font.width(activeCue.text()) / 2,
                top + 29,
                withAlpha(
                        0xFFFFFF,
                        subtitleAlpha
                )
        );
    }

    /**
     * Плавное затемнение и последующее возвращение изображения.
     */
    private static int calculateBlackAlpha(
            double elapsedTicks,
            long currentTimeNanos
    ) {

        double fadeProgress = Math.clamp(
                (elapsedTicks - BLACK_FADE_START_TICK)
                        / BLACK_FADE_DURATION_TICKS,
                0.0D,
                1.0D
        );

        /*
         * Smoothstep — мягкий старт и завершение затемнения.
         */
        double easedFade =
                fadeProgress
                        * fadeProgress
                        * (3.0D - 2.0D * fadeProgress);

        int alpha =
                (int) (255.0D * easedFade);

        long restoreStart =
                imageRestoreStartTimeNanos;

        /*
         * После завершения маршрута возвращаем изображение.
         */
        if (restoreStart > 0L) {

            double restoreTicks =
                    (currentTimeNanos - restoreStart)
                            / NANOS_PER_TICK;

            double restoreProgress = Math.clamp(
                    restoreTicks / IMAGE_RESTORE_DURATION_TICKS,
                    0.0D,
                    1.0D
            );

            double easedRestore =
                    restoreProgress
                            * restoreProgress
                            * (3.0D - 2.0D * restoreProgress);

            alpha =
                    (int) (alpha * (1.0D - easedRestore));

            if (restoreProgress >= 1.0D) {

                sceneStartTimeNanos = 0L;
                imageRestoreStartTimeNanos = 0L;

                return 0;
            }
        }

        return Math.clamp(alpha, 0, 255);
    }

    /**
     * Плавное появление и исчезновение реплик.
     */
    private static int calculateSubtitleAlpha(
            double elapsedTicks,
            NarrationCue cue
    ) {

        double fadeIn = Math.clamp(
                (elapsedTicks - cue.startTick())
                        / SUBTITLE_FADE_TICKS,
                0.0D,
                1.0D
        );

        double fadeOut = Math.clamp(
                (cue.endTick() - elapsedTicks)
                        / SUBTITLE_FADE_TICKS,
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