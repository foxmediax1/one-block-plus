package net.foxmediax.oneblockplus.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.core.CinematicMeteorManager;

import java.util.List;

public final class CinematicNarrationHud {

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    private static final int SUBTITLE_FADE_TICKS = 8;

    /*
     * ЗАКАТ.
     */
    private static final int SUNSET_START_TICK = 600;

    private static final int SUNSET_END_TICK = 700;

    private static final int SUNSET_TIME_RATE = 110;

    /*
     * ЗАТЕМНЕНИЕ.
     */
    private static final int BLACK_FADE_START_TICK = 850;

    private static final int BLACK_FADE_DURATION_TICKS = 200;

    /*
     * Полное затемнение заканчивается на 1050-м тике.
     * После этого изображение постепенно возвращается.
     */
    private static final int BLACK_HOLD_END_TICK = 1050;

    private static final int IMAGE_RESTORE_DURATION_TICKS = 50;

    /*
     * КАТАСТРОФА.
     */
    private static final int DISASTER_START_TICK = 1070;

    /*
     * Метеориты появляются уже после восстановления изображения.
     */
    private static final int METEOR_START_TICK = 1105;

    /*
     * Эндермены появляются после завершения трёх попаданий.
     */
    private static final int ENDERMEN_START_TICK = 1280;

    private static final int ENDERMEN_DESTROY_ONE_TICK = 1330;

    private static final int ENDERMEN_DESTROY_TWO_TICK = 1420;

    /*
     * РЕПЛИКИ РАССКАЗЧИКА.
     */
    private static final List<NarrationCue> CUES = List.of(

            new NarrationCue(
                    12,
                    110,
                    "Эх... Мир прекрасен...."
            ),

            new NarrationCue(
                    180,
                    340,
                    "Уже как много миллионов лет, жизнь в этом мире процветает."
            ),

            new NarrationCue(
                    390,
                    550,
                    "И будет продолжать процветать!"
            ),

            new NarrationCue(
                    1000,
                    1105,
                    "Но их счастье продлилось не долго."
            ),

            new NarrationCue(
                    1105,
                    1275,
                    "С неба начали падать метеориты."
            ),

            new NarrationCue(
                    1280,
                    1450,
                    "А Эндер-мены стали разрушать всё на своём пути..."
            )
    );

    private static volatile long sceneStartTimeNanos;

    private static boolean previousActive;

    private static boolean sunsetStarted;

    private static boolean sunsetFinished;

    private static boolean disasterStarted;

    private static boolean meteorShowerStarted;

    private static boolean endermenSpawned;

    private static boolean endermenDestroyedOne;

    private static boolean endermenDestroyedTwo;

    private CinematicNarrationHud() {
    }

    private record NarrationCue(
            int startTick,
            int endTick,
            String text
    ) {
    }

    public static void register() {

        OneBlockPlus.LOGGER.info(
                "Cinematic narration Mixin renderer initialized."
        );
    }

    /**
     * Синхронизация сценария с камерой.
     */
    public static void tick(
            boolean cinematicActive
    ) {

        /*
         * ЗАПУСК СЦЕНЫ.
         */
        if (cinematicActive && !previousActive) {

            sceneStartTimeNanos =
                    System.nanoTime();

            sunsetStarted = false;

            sunsetFinished = false;

            disasterStarted = false;

            meteorShowerStarted = false;

            endermenSpawned = false;

            endermenDestroyedOne = false;

            endermenDestroyedTwo = false;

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
         * ОСНОВНАЯ ВРЕМЕННАЯ ШКАЛА.
         */
        if (cinematicActive && sceneStartTimeNanos > 0L) {

            double elapsedTicks =
                    (System.nanoTime() - sceneStartTimeNanos)
                            / NANOS_PER_TICK;

            /*
             * ЗАКАТ.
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

            /*
             * НАЧАЛО КАТАСТРОФЫ.
             */
            if (!disasterStarted
                    && elapsedTicks >= DISASTER_START_TICK) {

                disasterStarted = true;

                executeServerCommands(
                        "function one-block-plus:cinematic/intro/disaster_start"
                );

                OneBlockPlus.LOGGER.info(
                        "Cinematic disaster started."
                );
            }

            /*
             * МЕТЕОРИТНЫЙ ДОЖДЬ.
             */
            if (!meteorShowerStarted
                    && elapsedTicks >= METEOR_START_TICK) {

                meteorShowerStarted = true;

                startMeteorShower();

                OneBlockPlus.LOGGER.info(
                        "Cinematic Java meteor shower started."
                );
            }

            /*
             * ПОЯВЛЕНИЕ ЭНДЕРМЕНОВ.
             */
            if (!endermenSpawned
                    && elapsedTicks >= ENDERMEN_START_TICK) {

                endermenSpawned = true;

                executeServerCommands(
                        "function one-block-plus:cinematic/intro/endermen_arrive"
                );

                OneBlockPlus.LOGGER.info(
                        "Cinematic Endermen arrival started."
                );
            }

            /*
             * ПЕРВОЕ РАЗРУШЕНИЕ.
             */
            if (!endermenDestroyedOne
                    && elapsedTicks >= ENDERMEN_DESTROY_ONE_TICK) {

                endermenDestroyedOne = true;

                executeServerCommands(
                        "function one-block-plus:cinematic/intro/endermen_destroy_one"
                );

                OneBlockPlus.LOGGER.info(
                        "Cinematic first Endermen destruction event."
                );
            }

            /*
             * ВТОРОЕ РАЗРУШЕНИЕ.
             */
            if (!endermenDestroyedTwo
                    && elapsedTicks >= ENDERMEN_DESTROY_TWO_TICK) {

                endermenDestroyedTwo = true;

                executeServerCommands(
                        "function one-block-plus:cinematic/intro/endermen_destroy_two"
                );

                OneBlockPlus.LOGGER.info(
                        "Cinematic second Endermen destruction event."
                );
            }
        }

        /*
         * ЗАВЕРШЕНИЕ СЦЕНЫ.
         */
        if (!cinematicActive && previousActive) {

            /*
             * Восстанавливаем нормальную скорость времени,
             * если сцена была прервана во время заката.
             */
            if (sunsetStarted && !sunsetFinished) {

                executeServerCommands(
                        "time rate 1",
                        "gamerule minecraft:advance_time false"
                );

                sunsetFinished = true;
            }

            /*
             * Останавливаем оставшиеся метеориты.
             */
            stopMeteorShower();

            /*
             * Убираем временных мобов.
             * Повреждённые постройки остаются.
             */
            if (disasterStarted) {

                executeServerCommands(
                        "function one-block-plus:cinematic/intro/disaster_cleanup"
                );
            }

            sceneStartTimeNanos = 0L;

            OneBlockPlus.LOGGER.info(
                    "Cinematic narration timeline finished."
            );
        }

        previousActive = cinematicActive;
    }

    /**
     * Запускает метеоритный менеджер
     * непосредственно в измерении катсцены.
     */
    private static void startMeteorShower() {

        Minecraft client =
                Minecraft.getInstance();

        MinecraftServer server =
                client.getSingleplayerServer();

        if (server == null || client.level == null) {

            OneBlockPlus.LOGGER.warn(
                    "Cannot start meteors: integrated server or client level unavailable."
            );

            return;
        }

        var dimensionKey =
                client.level.dimension();

        server.execute(() -> {

            ServerLevel level =
                    server.getLevel(dimensionKey);

            if (level == null) {

                OneBlockPlus.LOGGER.error(
                        "Cannot start meteors: cinematic dimension is unavailable."
                );

                return;
            }

            CinematicMeteorManager.start(level);
        });
    }

    /**
     * Останавливает метеориты при досрочном завершении сцены.
     */
    private static void stopMeteorShower() {

        Minecraft client =
                Minecraft.getInstance();

        MinecraftServer server =
                client.getSingleplayerServer();

        if (server == null || client.level == null) {
            return;
        }

        var dimensionKey =
                client.level.dimension();

        server.execute(() -> {

            ServerLevel level =
                    server.getLevel(dimensionKey);

            if (level != null) {
                CinematicMeteorManager.stop(level);
            }
        });
    }

    /**
     * Выполняет серверные команды
     * в измерении текущей катсцены.
     */
    private static void executeServerCommands(
            String... commands
    ) {

        Minecraft client =
                Minecraft.getInstance();

        MinecraftServer server =
                client.getSingleplayerServer();

        if (server == null || client.level == null) {

            OneBlockPlus.LOGGER.warn(
                    "Cannot execute cinematic commands: integrated server or client level unavailable."
            );

            return;
        }

        var dimensionKey =
                client.level.dimension();

        server.execute(() -> {

            ServerLevel targetLevel =
                    server.getLevel(dimensionKey);

            if (targetLevel == null) {

                OneBlockPlus.LOGGER.error(
                        "Cannot execute cinematic commands: dimension {} is unavailable.",
                        dimensionKey.identifier()
                );

                return;
            }

            var source =
                    server.createCommandSourceStack()
                            .withLevel(targetLevel);

            for (String command : commands) {

                server.getCommands().performPrefixedCommand(
                        source,
                        command
                );
            }
        });
    }

    /**
     * Рендеринг через CinematicNarrationHudMixin.
     */
    public static void render(
            GuiGraphicsExtractor graphics,
            DeltaTracker deltaTracker
    ) {

        long startTime =
                sceneStartTimeNanos;

        if (startTime <= 0L) {
            return;
        }

        Minecraft client =
                Minecraft.getInstance();

        double elapsedTicks =
                (System.nanoTime() - startTime)
                        / NANOS_PER_TICK;

        int screenWidth =
                client.getWindow().getGuiScaledWidth();

        int screenHeight =
                client.getWindow().getGuiScaledHeight();

        /*
         * ЗАТЕМНЕНИЕ ЭКРАНА.
         */
        int blackAlpha =
                calculateBlackAlpha(elapsedTicks);

        if (blackAlpha > 0) {

            graphics.fill(
                    0,
                    0,
                    screenWidth,
                    screenHeight,
                    withAlpha(
                            0x000000,
                            blackAlpha
                    )
            );
        }

        if (client.player == null || client.level == null) {
            return;
        }

        /*
         * АКТИВНАЯ РЕПЛИКА.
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

        int alpha =
                calculateSubtitleAlpha(
                        elapsedTicks,
                        activeCue
                );

        if (alpha <= 0) {
            return;
        }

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

        int left =
                centerX - panelWidth / 2;

        int right =
                centerX + panelWidth / 2;

        int top =
                screenHeight - 82;

        int bottom =
                top + 58;

        /*
         * Фон панели.
         */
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

        /*
         * Золотая верхняя полоса.
         */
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

        /*
         * Имя рассказчика.
         */
        String speaker =
                "РАССКАЗЧИК";

        graphics.text(
                client.font,
                speaker,
                centerX - client.font.width(speaker) / 2,
                top + 8,
                withAlpha(
                        0xE7C77E,
                        alpha
                )
        );

        /*
         * Текущая реплика.
         */
        graphics.text(
                client.font,
                activeCue.text(),
                centerX - client.font.width(activeCue.text()) / 2,
                top + 29,
                withAlpha(
                        0xFFFFFF,
                        alpha
                )
        );
    }

    /**
     * Затемнение и постепенное возвращение изображения.
     */
    private static int calculateBlackAlpha(
            double elapsedTicks
    ) {

        int fadeEnd =
                BLACK_FADE_START_TICK
                        + BLACK_FADE_DURATION_TICKS;

        if (elapsedTicks < BLACK_FADE_START_TICK) {
            return 0;
        }

        /*
         * Переход в чёрный.
         */
        if (elapsedTicks <= fadeEnd) {

            double progress =
                    Math.clamp(
                            (elapsedTicks - BLACK_FADE_START_TICK)
                                    / BLACK_FADE_DURATION_TICKS,
                            0.0D,
                            1.0D
                    );

            return (int) (
                    255.0D * smoothStep(progress)
            );
        }

        /*
         * Удержание полностью чёрного экрана.
         */
        if (elapsedTicks < BLACK_HOLD_END_TICK) {
            return 255;
        }

        /*
         * Постепенное возвращение изображения.
         */
        double restoreProgress =
                Math.clamp(
                        (elapsedTicks - BLACK_HOLD_END_TICK)
                                / IMAGE_RESTORE_DURATION_TICKS,
                        0.0D,
                        1.0D
                );

        return (int) (
                255.0D * (1.0D - smoothStep(restoreProgress))
        );
    }

    private static double smoothStep(
            double value
    ) {

        return value * value * (3.0D - 2.0D * value);
    }

    /**
     * Плавное появление и исчезновение субтитров.
     */
    private static int calculateSubtitleAlpha(
            double elapsedTicks,
            NarrationCue cue
    ) {

        double fadeIn =
                Math.clamp(
                        (elapsedTicks - cue.startTick())
                                / SUBTITLE_FADE_TICKS,
                        0.0D,
                        1.0D
                );

        double fadeOut =
                Math.clamp(
                        (cue.endTick() - elapsedTicks)
                                / SUBTITLE_FADE_TICKS,
                        0.0D,
                        1.0D
                );

        return (int) (
                255.0D * Math.min(
                        fadeIn,
                        fadeOut
                )
        );
    }

    /**
     * Добавляет альфа-канал к цвету.
     */
    private static int withAlpha(
            int color,
            int alpha
    ) {

        return (alpha << 24)
                | (color & 0x00FFFFFF);
    }
}