package net.foxmediax.oneblockplus.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.foxmediax.oneblockplus.core.CinematicMeteorManager;
import net.foxmediax.oneblockplus.core.CinematicEndermanRampageManager;
import net.foxmediax.oneblockplus.core.CinematicBedrockInfectionManager;
import net.foxmediax.oneblockplus.core.CinematicWorldShatterManager;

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

    private static final int BLACK_HOLD_END_TICK = 1050;

    private static final int IMAGE_RESTORE_DURATION_TICKS = 50;

    /*
     * КАТАСТРОФА.
     */
    private static final int DISASTER_START_TICK = 1070;

    private static final int METEOR_START_TICK = 1105;

    /*
     * Эндермены появляются после попаданий метеоритов.
     */
    private static final int ENDERMEN_START_TICK = 1280;

    /*
     * ПАДЕНИЕ БЕДРОКА И НАЧАЛО ЗАРАЖЕНИЯ.
     */
    /*
     * ПАДЕНИЕ БЕДРОКА И НАЧАЛО ЗАРАЖЕНИЯ.
     */
    private static final int BEDROCK_INFECTION_START_TICK = 1450;

    /*
     * ПОДЪЁМ И РАЗРУШЕНИЕ МИРА.
     */
    private static final int WORLD_SHATTER_START_TICK = 1740;

    /*
     * ИСЧЕЗНОВЕНИЕ МИРА И ПЕРЕХОД В ПУСТОТУ.
     */
    private static final int VOID_FADE_START_TICK = 1860;

    private static final int VOID_FADE_DURATION_TICKS = 12;

    private static final int VOID_HOLD_END_TICK = 2072;

    private static final int VOID_REVEAL_DURATION_TICKS = 30;

    /*
     * РАСКРЫТИЕ ПОСЛЕДНЕГО БЛОКА.
     */
    private static final int ONE_BLOCK_REVEAL_START_TICK =
            VOID_HOLD_END_TICK;

    /*
     * ФИНАЛЬНЫЙ ПЕРЕХОД В ИГРОВОЙ МИР.
     */
    private static final int FINAL_TRANSITION_START_TICK = 2255;

    private static final int FINAL_FLASH_DURATION_TICKS = 3;

    private static final int FINAL_FADE_TO_BLACK_DURATION_TICKS = 12;

    private static final int FINAL_FADE_IN_DURATION_TICKS = 60;

    /*
     * Реплики рассказчика.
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
            ),

            new NarrationCue(
                    1450,
                    1531,
                    "Но сама земля начала превращаться во что-то ужасное..."
            ),

            new NarrationCue(
                    1531,
                    1740,
                    "Но даже среди руин оставалась надежда..."
            ),

            new NarrationCue(
                    1740,
                    1860,
                    "И вскоре от этого мира не осталось ничего..."
            ),

            new NarrationCue(
                    1865,
                    2010,
                    "Вот таким образом и начинается ваша история...."
            ),

            new NarrationCue(
                    2105,
                    2185,
                    "Хм.... Так то лучше будет!"
            ),

            new NarrationCue(
                    2185,
                    2215,
                    "......"
            ),

            new NarrationCue(
                    2215,
                    2255,
                    "Выпускай!"
            )
    );

    private static volatile long sceneStartTimeNanos;

    private static boolean previousActive;

    private static boolean sunsetStarted;

    private static boolean sunsetFinished;

    private static boolean disasterStarted;

    private static boolean meteorShowerStarted;

    private static boolean endermanRampageStarted;

    private static boolean bedrockInfectionStarted;

    private static boolean worldShatterStarted;

    /*
     * Флаг раскрытия последнего блока.
     */
    private static boolean oneBlockRevealStarted;

    /*
     * Измерение, в котором запущена сцена.
     *
     * Важно: после возврата игрока в основной мир
     * команды очистки всё равно должны выполняться
     * в cinematic_world.
     */
    private static ResourceKey<Level> sceneDimensionKey;

    /*
     * Состояние финальной вспышки и раскрытия игрового мира.
     */
    private static boolean finalTransitionTriggered;

    private static long finalTransitionStartNanos;

    private static long finalTransitionRevealStartNanos;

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

            endermanRampageStarted = false;

            oneBlockRevealStarted = false;

            finalTransitionTriggered = false;

            finalTransitionStartNanos = 0L;

            finalTransitionRevealStartNanos = 0L;

            bedrockInfectionStarted = false;
            worldShatterStarted = false;

            Minecraft startClient =
                    Minecraft.getInstance();

            sceneDimensionKey =
                    startClient.level == null
                            ? null
                            : startClient.level.dimension();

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
                        "Cinematic meteor shower started."
                );
            }

            /*
             * ПОГРОМ ЭНДЕРМЕНОВ.
             *
             * Вместо фиксированных fill-команд
             * запускается Java-менеджер, который
             * разрушает реальные найденные здания.
             */
            if (!endermanRampageStarted
                    && elapsedTicks >= ENDERMEN_START_TICK) {

                endermanRampageStarted = true;

                startEndermanRampage();

                OneBlockPlus.LOGGER.info(
                        "Cinematic Enderman rampage started."
                );
            }

            /*
             * ЗАРАЖЕНИЕ БЕДРОКОМ.
             *
             * После разрушения деревни появляется падающее ядро,
             * которое заражает землю и оставшиеся постройки.
             */
            if (!bedrockInfectionStarted
                    && elapsedTicks >= BEDROCK_INFECTION_START_TICK) {

                bedrockInfectionStarted = true;

                startBedrockInfection();

                OneBlockPlus.LOGGER.info(
                        "Cinematic bedrock infection started."
                );
            }

            /*
             * ПОДЪЁМ И РАЗРУШЕНИЕ МИРА.
             *
             * Блоки поднимаются и разлетаются,
             * после чего территория исчезает.
             */
            if (!worldShatterStarted
                    && elapsedTicks >= WORLD_SHATTER_START_TICK) {

                worldShatterStarted = true;

                startWorldShatter();

                OneBlockPlus.LOGGER.info(
                        "Cinematic world shatter started."
                );
            }

            /*
             * ВТОРАЯ СЮЖЕТНАЯ СЦЕНА.
             *
             * После разрушения деревни раскрывается
             * одинокий парящий блок травы.
             */
            if (!oneBlockRevealStarted
                    && elapsedTicks >= ONE_BLOCK_REVEAL_START_TICK) {

                oneBlockRevealStarted = true;

                executeServerCommands(
                        "function one-block-plus:cinematic/intro/reveal_one_block"
                );

                OneBlockPlus.LOGGER.info(
                        "Cinematic One Block reveal started."
                );
            }

            /*
             * ФИНАЛЬНЫЙ ПЕРЕХОД.
             *
             * Вспышка запускается в конце последнего кадра,
             * после чего экран остаётся чёрным до возврата
             * в основной игровой мир.
             */
            if (!finalTransitionTriggered
                    && elapsedTicks >= FINAL_TRANSITION_START_TICK) {

                finalTransitionTriggered = true;

                finalTransitionStartNanos =
                        System.nanoTime();

                executeServerCommands(
                        "function one-block-plus:cinematic/intro/reveal_one_block_finale"
                );

                OneBlockPlus.LOGGER.info(
                        "Cinematic final world transition started."
                );
            }
        }

        /*
         * ЗАВЕРШЕНИЕ СЦЕНЫ.
         */
        if (!cinematicActive && previousActive) {

            /*
             * Возвращаем нормальную скорость игровых часов.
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
             * Останавливаем эндерменов и их скрипт разрушения.
             */
            stopEndermanRampage();

            stopBedrockInfection();
            stopWorldShatter();

            /*
             * Убираем временных мобов старой системы
             * и ускорение жителей.
             *
             * disaster_cleanup также вызывает
             * очистку временного последнего блока.
             */
            if (disasterStarted) {

                executeServerCommands(
                        "function one-block-plus:cinematic/intro/disaster_cleanup"
                );
            }

            oneBlockRevealStarted = false;

            if (finalTransitionTriggered) {

                finalTransitionRevealStartNanos =
                        System.nanoTime();

            } else {

                finalTransitionStartNanos = 0L;

                finalTransitionRevealStartNanos = 0L;
            }

            /*
             * Команды очистки уже поставлены в очередь
             * для sceneDimensionKey, поэтому можно сбросить ключ.
             */
            sceneDimensionKey = null;

            sceneStartTimeNanos = 0L;

            OneBlockPlus.LOGGER.info(
                    "Cinematic narration timeline finished."
            );
        }

        previousActive = cinematicActive;
    }

    /**
     * Запускает метеоритный менеджер.
     */
    private static void startMeteorShower() {

        Minecraft client =
                Minecraft.getInstance();

        MinecraftServer server =
                client.getSingleplayerServer();

        ResourceKey<Level> dimensionKey =
                sceneDimensionKey;

        if (server == null || dimensionKey == null) {

            OneBlockPlus.LOGGER.warn(
                    "Cannot start meteors: server or scene dimension unavailable."
            );

            return;
        }

        server.execute(() -> {

            ServerLevel level =
                    server.getLevel(dimensionKey);

            if (level != null) {
                CinematicMeteorManager.start(level);
            }
        });
    }

    /**
     * Запускает Java-сценарий разрушения деревни эндерменами.
     */
    private static void startEndermanRampage() {

        Minecraft client =
                Minecraft.getInstance();

        MinecraftServer server =
                client.getSingleplayerServer();

        ResourceKey<Level> dimensionKey =
                sceneDimensionKey;

        if (server == null || dimensionKey == null) {
            return;
        }

        server.execute(() -> {

            ServerLevel level =
                    server.getLevel(dimensionKey);

            if (level != null) {
                CinematicEndermanRampageManager.start(level);
            }
        });
    }

    /**
     * Останавливает метеориты.
     */
    private static void stopMeteorShower() {

        Minecraft client =
                Minecraft.getInstance();

        MinecraftServer server =
                client.getSingleplayerServer();

        ResourceKey<Level> dimensionKey =
                sceneDimensionKey;

        if (server == null || dimensionKey == null) {
            return;
        }

        server.execute(() -> {

            ServerLevel level =
                    server.getLevel(dimensionKey);

            if (level != null) {
                CinematicMeteorManager.stop(level);
            }
        });
    }

    /**
     * Останавливает эндерменов и удаляет их временные сущности.
     */
    private static void stopEndermanRampage() {

        Minecraft client =
                Minecraft.getInstance();

        MinecraftServer server =
                client.getSingleplayerServer();

        ResourceKey<Level> dimensionKey =
                sceneDimensionKey;

        if (server == null || dimensionKey == null) {
            return;
        }

        server.execute(() -> {

            ServerLevel level =
                    server.getLevel(dimensionKey);

            if (level != null) {
                CinematicEndermanRampageManager.stop(level);
            }
        });
    }

    /**
     * Запускает заражение бедроком.
     */
    private static void startBedrockInfection() {

        Minecraft client =
                Minecraft.getInstance();

        MinecraftServer server =
                client.getSingleplayerServer();

        ResourceKey<Level> dimensionKey =
                sceneDimensionKey;

        if (server == null || dimensionKey == null) {

            OneBlockPlus.LOGGER.warn(
                    "Cannot start bedrock infection: server or scene dimension unavailable."
            );

            return;
        }

        server.execute(() -> {

            ServerLevel level =
                    server.getLevel(dimensionKey);

            if (level != null) {

                CinematicBedrockInfectionManager.start(level);
            }
        });
    }

    /**
     * Останавливает заражение бедроком.
     */
    private static void stopBedrockInfection() {

        Minecraft client =
                Minecraft.getInstance();

        MinecraftServer server =
                client.getSingleplayerServer();

        ResourceKey<Level> dimensionKey =
                sceneDimensionKey;

        if (server == null || dimensionKey == null) {
            return;
        }

        server.execute(() -> {

            ServerLevel level =
                    server.getLevel(dimensionKey);

            if (level != null) {

                CinematicBedrockInfectionManager.stop(level);
            }
        });
    }

    /**
     * Запускает подъём и исчезновение мира.
     */
    private static void startWorldShatter() {

        Minecraft client =
                Minecraft.getInstance();

        MinecraftServer server =
                client.getSingleplayerServer();

        ResourceKey<Level> dimensionKey =
                sceneDimensionKey;

        if (server == null || dimensionKey == null) {

            OneBlockPlus.LOGGER.warn(
                    "Cannot start world shatter: server or scene dimension unavailable."
            );

            return;
        }

        server.execute(() -> {

            ServerLevel level =
                    server.getLevel(dimensionKey);

            if (level != null) {

                CinematicWorldShatterManager.start(level);
            }
        });
    }

    /**
     * Останавливает разрушение мира.
     */
    private static void stopWorldShatter() {

        Minecraft client =
                Minecraft.getInstance();

        MinecraftServer server =
                client.getSingleplayerServer();

        ResourceKey<Level> dimensionKey =
                sceneDimensionKey;

        if (server == null || dimensionKey == null) {
            return;
        }

        server.execute(() -> {

            ServerLevel level =
                    server.getLevel(dimensionKey);

            if (level != null) {

                CinematicWorldShatterManager.stop(level);
            }
        });
    }

    /**
     * Выполняет серверные команды
     * в измерении текущей кат-сцены.
     */
    private static void executeServerCommands(
            String... commands
    ) {

        Minecraft client =
                Minecraft.getInstance();

        MinecraftServer server =
                client.getSingleplayerServer();

        ResourceKey<Level> dimensionKey =
                sceneDimensionKey;

        if (server == null || dimensionKey == null) {
            return;
        }

        server.execute(() -> {

            ServerLevel targetLevel =
                    server.getLevel(dimensionKey);

            if (targetLevel == null) {
                return;
            }

            var source =
                    server.createCommandSourceStack()
                            .withLevel(targetLevel);

            for (String command : commands) {
                server.getCommands().performPrefixedCommand(source, command);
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

        Minecraft client =
                Minecraft.getInstance();

        int screenWidth =
                client.getWindow().getGuiScaledWidth();

        int screenHeight =
                client.getWindow().getGuiScaledHeight();

        long startTime =
                sceneStartTimeNanos;

        if (startTime > 0L) {

            renderScene(
                    graphics,
                    client,
                    startTime,
                    screenWidth,
                    screenHeight
            );
        }

        renderFinalTransition(
                graphics,
                screenWidth,
                screenHeight
        );
    }

    /**
     * Рендерит затемнение и реплики основной кат-сцены.
     */
    private static void renderScene(
            GuiGraphicsExtractor graphics,
            Minecraft client,
            long startTime,
            int screenWidth,
            int screenHeight
    ) {

        double elapsedTicks =
                (System.nanoTime() - startTime)
                        / NANOS_PER_TICK;

        int blackAlpha =
                calculateBlackAlpha(elapsedTicks);

        if (blackAlpha > 0) {

            graphics.fill(
                    0,
                    0,
                    screenWidth,
                    screenHeight,
                    withAlpha(0x000000, blackAlpha)
            );
        }

        if (client.player == null || client.level == null) {
            return;
        }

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
                calculateSubtitleAlpha(elapsedTicks, activeCue);

        if (alpha <= 0) {
            return;
        }

        /*
         * Отображение диалога через новый визуальный рендерер.
         *
         * Временная шкала и управление репликами остаются
         * в CinematicNarrationHud.
         */
        NarratorDialogueRenderer.render(
                graphics,
                client,
                activeCue.text(),
                alpha,
                screenWidth,
                screenHeight
        );
    }

    /**
     * Финальная вспышка, затемнение и раскрытие стартового острова.
     */
    private static void renderFinalTransition(
            GuiGraphicsExtractor graphics,
            int screenWidth,
            int screenHeight
    ) {

        long transitionStart =
                finalTransitionStartNanos;

        if (transitionStart <= 0L) {
            return;
        }

        long now =
                System.nanoTime();

        int whiteAlpha = 0;
        int blackAlpha = 0;

        long revealStart =
                finalTransitionRevealStartNanos;

        if (revealStart <= 0L) {

            double transitionTicks =
                    (now - transitionStart) / NANOS_PER_TICK;

            if (transitionTicks < FINAL_FLASH_DURATION_TICKS) {

                whiteAlpha = 255;

            } else {

                double fadeProgress =
                        Math.clamp(
                                (transitionTicks - FINAL_FLASH_DURATION_TICKS)
                                        / FINAL_FADE_TO_BLACK_DURATION_TICKS,
                                0.0D,
                                1.0D
                        );

                blackAlpha =
                        (int) (255.0D * smoothStep(fadeProgress));
            }

        } else {

            double revealTicks =
                    (now - revealStart) / NANOS_PER_TICK;

            if (revealTicks >= FINAL_FADE_IN_DURATION_TICKS) {

                finalTransitionStartNanos = 0L;
                finalTransitionRevealStartNanos = 0L;
                finalTransitionTriggered = false;

                return;
            }

            double revealProgress =
                    Math.clamp(
                            revealTicks / FINAL_FADE_IN_DURATION_TICKS,
                            0.0D,
                            1.0D
                    );

            blackAlpha =
                    (int) (
                            255.0D * (1.0D - smoothStep(revealProgress))
                    );
        }

        if (whiteAlpha > 0) {

            graphics.fill(
                    0,
                    0,
                    screenWidth,
                    screenHeight,
                    withAlpha(0xFFFFFF, whiteAlpha)
            );
        }

        if (blackAlpha > 0) {

            graphics.fill(
                    0,
                    0,
                    screenWidth,
                    screenHeight,
                    withAlpha(0x000000, blackAlpha)
            );
        }
    }

    /**
     * Затемнение вступительной сцены и переход в пустоту.
     */
    private static int calculateBlackAlpha(
            double elapsedTicks
    ) {

        /*
         * Первое затемнение перед катастрофой.
         */
        int initialAlpha;

        int initialFadeEnd =
                BLACK_FADE_START_TICK
                        + BLACK_FADE_DURATION_TICKS;

        if (elapsedTicks < BLACK_FADE_START_TICK) {

            initialAlpha = 0;

        } else if (elapsedTicks <= initialFadeEnd) {

            double progress =
                    Math.clamp(
                            (elapsedTicks - BLACK_FADE_START_TICK)
                                    / BLACK_FADE_DURATION_TICKS,
                            0.0D,
                            1.0D
                    );

            initialAlpha =
                    (int) (
                            255.0D * smoothStep(progress)
                    );

        } else if (elapsedTicks < BLACK_HOLD_END_TICK) {

            initialAlpha = 255;

        } else {

            double restoreProgress =
                    Math.clamp(
                            (elapsedTicks - BLACK_HOLD_END_TICK)
                                    / IMAGE_RESTORE_DURATION_TICKS,
                            0.0D,
                            1.0D
                    );

            initialAlpha =
                    (int) (
                            255.0D
                                    * (1.0D - smoothStep(restoreProgress))
                    );
        }

        /*
         * Второе затемнение после полного разрушения мира.
         */
        int voidAlpha;

        int voidFadeEnd =
                VOID_FADE_START_TICK
                        + VOID_FADE_DURATION_TICKS;

        int voidRevealEnd =
                VOID_HOLD_END_TICK
                        + VOID_REVEAL_DURATION_TICKS;

        if (elapsedTicks < VOID_FADE_START_TICK) {

            voidAlpha = 0;

        } else if (elapsedTicks <= voidFadeEnd) {

            double progress =
                    Math.clamp(
                            (elapsedTicks - VOID_FADE_START_TICK)
                                    / VOID_FADE_DURATION_TICKS,
                            0.0D,
                            1.0D
                    );

            voidAlpha =
                    (int) (
                            255.0D * smoothStep(progress)
                    );

        } else if (elapsedTicks < VOID_HOLD_END_TICK) {

            voidAlpha = 255;

        } else if (elapsedTicks < voidRevealEnd) {

            double progress =
                    Math.clamp(
                            (elapsedTicks - VOID_HOLD_END_TICK)
                                    / VOID_REVEAL_DURATION_TICKS,
                            0.0D,
                            1.0D
                    );

            voidAlpha =
                    (int) (
                            255.0D
                                    * (1.0D - smoothStep(progress))
                    );

        } else {

            voidAlpha = 0;
        }

        return Math.max(
                initialAlpha,
                voidAlpha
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
                255.0D * Math.min(fadeIn, fadeOut)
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