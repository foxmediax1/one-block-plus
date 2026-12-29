package net.foxmediax.oneblockplus.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.minecraft.resources.ResourceKey;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.level.Level;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.foxmediax.oneblockplus.core.CinematicMeteorManager;
import net.foxmediax.oneblockplus.core.CinematicEndermanRampageManager;
import net.foxmediax.oneblockplus.core.CinematicBedrockClusterManager;
import net.foxmediax.oneblockplus.core.CinematicOneBlockAnimationManager;
import net.foxmediax.oneblockplus.core.CinematicApocalypseWorldManager;

import java.util.List;
import java.util.function.Consumer;

public final class CinematicNarrationHud {

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    private static final int SUBTITLE_FADE_TICKS = 8;

    /*
     * Полностью непрозрачный чёрный экран.
     */
    private static final int BLACK_SCREEN_ALPHA = 255;

    /*
     * ==================================================
     * ЗАКАТ
     * ==================================================
     */

    /*
     * Начальный облёт теперь занимает 1320 тиков.
     * Закат начинается на отметке 66 секунд.
     */
    private static final int SUNSET_START_TICK = 1320;
    private static final int SUNSET_END_TICK = 1920;
    private static final int SUNSET_TIME_RATE = 20;

    /*
     * ==================================================
     * ПЕРВОЕ ЗАТЕМНЕНИЕ
     * ==================================================
     */

    private static final int BLACK_FADE_START_TICK = 1920;
    private static final int BLACK_FADE_DURATION_TICKS = 40;
    private static final int BLACK_HOLD_END_TICK = 2300;
    private static final int IMAGE_RESTORE_DURATION_TICKS = 40;

    /*
     * ==================================================
     * КАТАСТРОФА
     * ==================================================
     */

    private static final int DISASTER_START_TICK = 2300;
    private static final int METEOR_START_TICK = 2500;
    private static final int ENDERMEN_START_TICK = 2700;

    private static final int METEOR_WAVE_INTERVAL_TICKS = 115;

    /*
     * ==================================================
     * БЕДРОК И ЗАРАЖЕНИЕ
     * ==================================================
     */

    private static final int BEDROCK_CLUSTER_START_TICK = 3500;

    /*
     * Запрос бедроковой волны отправляется после
     * запланированного завершения второго удара.
     */
    private static final int BEDROCK_INFECTION_START_TICK = 4700;

    private static final int SCULK_SPREAD_START_TICK = 4860;
    private static final int BEDROCK_SLAM_START_TICK = 4600;

    /*
     * Общий менеджер подготавливается в начале катастрофы.
     * Фактическое разрушение начнётся после второго удара.
     */
    private static final int WORLD_SHATTER_START_TICK =
            DISASTER_START_TICK;

    /*
     * Останавливаем только визуальный бедроковый массив.
     * Глобальные волны продолжаются после разрушения.
     */
    private static final int BEDROCK_CLUSTER_STOP_TICK = 5000;

    /*
     * ==================================================
     * ПЕРЕХОД В ПУСТОТУ
     * ==================================================
     */

    private static final int VOID_FADE_START_TICK = 6160;
    private static final int VOID_FADE_DURATION_TICKS = 40;
    private static final int VOID_HOLD_END_TICK = 6580;
    private static final int VOID_REVEAL_DURATION_TICKS = 40;

    /*
     * ==================================================
     * ОДИНОЧНЫЙ БЛОК
     * ==================================================
     */

    private static final int ONE_BLOCK_REVEAL_START_TICK = 6580;

    /*
     * ==================================================
     * ФИНАЛЬНАЯ МОЛНИЯ
     * ==================================================
     */

    private static final int FINAL_TRANSITION_START_TICK = 7260;
    private static final int FINAL_FLASH_DURATION_TICKS = 120;
    private static final int FINAL_REVEAL_DURATION_TICKS = 20;

    /*
     * ==================================================
     * ЗВУКИ ВО ВРЕМЯ ЗАТЕМНЕНИЯ
     * ==================================================
     */

    private static final int VOID_THUNDER_START_TICK = 6380;

    /*
     * ==================================================
     * РЕПЛИКИ РАССКАЗЧИКА
     * ==================================================
     */

    private static final List<NarrationCue> CUES =
            List.of(

                    new NarrationCue(
                            24,
                            200,
                            "Эх... Мир прекрасен...."
                    ),

                    new NarrationCue(
                            250,
                            480,
                            "Уже как много миллионов лет, жизнь в этом мире процветает."
                    ),

                    new NarrationCue(
                            1080,
                            1280,
                            "И будет продолжать процветать!"
                    ),

                    new NarrationCue(
                            2300,
                            2500,
                            "Но их счастье продлилось не долго."
                    ),

                    new NarrationCue(
                            2500,
                            2700,
                            "С неба начали падать метеориты."
                    ),

                    new NarrationCue(
                            2700,
                            3100,
                            "А Эндер-мены стали разрушать всё на своём пути..."
                    ),

                    new NarrationCue(
                            3500,
                            3620,
                            "И вдруг неожиданно с неба падает бедрок..."
                    ),

                    new NarrationCue(
                            4800,
                            5200,
                            "И весь мир исчезает с моментальной скоростью...."
                    ),

                    new NarrationCue(
                            5800,
                            5960,
                            "Вот таким образом и начинается ваша история...."
                    ),

                    new NarrationCue(
                            6780,
                            6860,
                            "Хм.... Так то лучше будет!"
                    ),

                    new NarrationCue(
                            6860,
                            6940,
                            "Но.... что-то тут не хватает?"
                    ),

                    new NarrationCue(
                            7020,
                            7100,
                            "...."
                    ),

                    new NarrationCue(
                            7180,
                            7260,
                            "Ноч, выпускай!"
                    )
            );

    private static volatile long sceneStartTimeNanos;

    private static boolean previousActive;

    private static int nextMeteorWaveTick;

    /*
     * Состояние заката.
     */
    private static boolean sunsetStarted;
    private static boolean sunsetFinished;

    /*
     * Состояние катастрофы.
     */
    private static boolean disasterStarted;
    private static boolean meteorShowerStarted;
    private static boolean endermanRampageStarted;

    /*
     * Состояние бедрока и скалка.
     */
    private static boolean bedrockInfectionStarted;
    private static boolean bedrockClusterStarted;
    private static boolean sculkSpreadStarted;
    private static boolean bedrockSlamStarted;

    /*
     * Состояние разрушения мира.
     */
    private static boolean worldShatterStarted;
    private static boolean bedrockClusterStopped;

    /*
     * Состояние одиночного блока.
     */
    private static boolean oneBlockRevealStarted;

    /*
     * Состояние звуков.
     */
    private static boolean voidThunderStarted;

    /*
     * Измерение текущей кат-сцены.
     */
    private static ResourceKey<Level> sceneDimensionKey;

    /*
     * Финальная вспышка.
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
                "Cinematic narration renderer initialized."
        );
    }

    /*
     * ==================================================
     * ОСНОВНАЯ ВРЕМЕННАЯ ШКАЛА
     * ==================================================
     */

    public static void tick(boolean cinematicActive) {

        /*
         * --------------------------------------------------
         * НАЧАЛО КАТ-СЦЕНЫ
         * --------------------------------------------------
         */

        if (cinematicActive && !previousActive) {

            sceneStartTimeNanos =
                    System.nanoTime();

            sunsetStarted = false;
            sunsetFinished = false;

            disasterStarted = false;
            meteorShowerStarted = false;
            endermanRampageStarted = false;

            bedrockInfectionStarted = false;
            bedrockClusterStarted = false;
            sculkSpreadStarted = false;
            bedrockSlamStarted = false;

            worldShatterStarted = false;
            bedrockClusterStopped = false;

            oneBlockRevealStarted = false;
            voidThunderStarted = false;

            nextMeteorWaveTick = 0;

            finalTransitionTriggered = false;

            finalTransitionStartNanos = 0L;
            finalTransitionRevealStartNanos = 0L;

            Minecraft client =
                    Minecraft.getInstance();

            sceneDimensionKey =
                    client.level == null
                            ? null
                            : client.level.dimension();

            executeServerCommands(
                    "time set 1000",
                    "time rate 1",
                    "gamerule minecraft:advance_time false",
                    "weather clear"
            );

            OneBlockPlus.LOGGER.info(
                    "Cinematic story timeline started."
            );
        }

        /*
         * --------------------------------------------------
         * ОСНОВНАЯ ПОСЛЕДОВАТЕЛЬНОСТЬ
         * --------------------------------------------------
         */

        if (cinematicActive && sceneStartTimeNanos > 0L) {

            double elapsedTicks =
                    (System.nanoTime() - sceneStartTimeNanos)
                            / NANOS_PER_TICK;

            /*
             * ==============================================
             * ЗАКАТ
             * ==============================================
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
                        "time set 13000",
                        "gamerule minecraft:advance_time false"
                );

                OneBlockPlus.LOGGER.info(
                        "Cinematic sunset completed."
                );
            }

            /*
             * ==============================================
             * НАЧАЛО КАТАСТРОФЫ
             * ==============================================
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
             * ==============================================
             * ПЕРВАЯ ВОЛНА МЕТЕОРИТОВ
             * ==============================================
             */

            if (!meteorShowerStarted
                    && elapsedTicks >= METEOR_START_TICK) {

                meteorShowerStarted = true;

                startMeteorShower();

                nextMeteorWaveTick =
                        METEOR_START_TICK
                                + METEOR_WAVE_INTERVAL_TICKS;

                OneBlockPlus.LOGGER.info(
                        "Cinematic meteor shower started."
                );
            }

            /*
             * ==============================================
             * ПОВТОРНЫЕ ВОЛНЫ МЕТЕОРИТОВ
             * ==============================================
             */

            if (meteorShowerStarted
                    && !bedrockInfectionStarted
                    && nextMeteorWaveTick > 0
                    && elapsedTicks >= nextMeteorWaveTick
                    && elapsedTicks < BEDROCK_INFECTION_START_TICK) {

                startMeteorShower();

                nextMeteorWaveTick =
                        (int) Math.floor(elapsedTicks)
                                + METEOR_WAVE_INTERVAL_TICKS;

                OneBlockPlus.LOGGER.info(
                        "Cinematic meteor wave restarted. Next wave at tick {}.",
                        nextMeteorWaveTick
                );
            }

            /*
             * ==============================================
             * ПОГРОМ ЭНДЕРМЕНОВ
             * ==============================================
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
             * ==============================================
             * ПАДЕНИЕ БЕДРОКОВОГО МАССИВА
             * ==============================================
             *
             * На этом этапе запускается только визуальный массив.
             * Глобальное заражение пока не начинается.
             */

            if (!bedrockClusterStarted
                    && elapsedTicks >= BEDROCK_CLUSTER_START_TICK) {

                bedrockClusterStarted = true;

                startBedrockCluster();

                OneBlockPlus.LOGGER.info(
                        "Cinematic bedrock cluster started."
                );
            }

            /*
             * ==============================================
             * ЗАПРОС ГЛОБАЛЬНОЙ ВОЛНЫ БЕДРОКА
             * ==============================================
             *
             * Запрос сохраняется менеджером.
             * Фактическое распространение начнётся после
             * второго удара и завершения очистки мира.
             */

            if (!bedrockInfectionStarted
                    && elapsedTicks >= BEDROCK_INFECTION_START_TICK) {

                bedrockInfectionStarted = true;

                stopMeteorShower();

                startBedrockInfection();

                OneBlockPlus.LOGGER.info(
                        "Global bedrock infection requested."
                );
            }

            /*
             * ==============================================
             * ЗАПРОС ГЛОБАЛЬНОЙ ВОЛНЫ СКАЛКА
             * ==============================================
             *
             * Она начнётся после завершения бедроковой волны.
             */

            if (!sculkSpreadStarted
                    && elapsedTicks >= SCULK_SPREAD_START_TICK) {

                sculkSpreadStarted = true;

                startSculkSpread();

                OneBlockPlus.LOGGER.info(
                        "Global sculk spread requested."
                );
            }

            /*
             * ==============================================
             * ПОВТОРНЫЙ УДАР БЕДРОКОВОГО МАССИВА
             * ==============================================
             */

            if (!bedrockSlamStarted
                    && elapsedTicks >= BEDROCK_SLAM_START_TICK) {

                bedrockSlamStarted = true;

                beginBedrockSlam();

                OneBlockPlus.LOGGER.info(
                        "Cinematic bedrock slam started."
                );
            }

            /*
             * ==============================================
             * ПОДГОТОВКА РАЗРУШЕНИЯ МИРА
             * ==============================================
             *
             * Здесь общий менеджер только подготавливает
             * последовательность и кеш высот.
             *
             * Фактическое разрушение запускается серверным
             * событием после завершения второго удара.
             */

            if (!worldShatterStarted
                    && elapsedTicks >= WORLD_SHATTER_START_TICK) {

                worldShatterStarted = true;

                executeServerCommands(
                        "time set 18000",
                        "weather thunder 600"
                );

                startWorldShatter();

                OneBlockPlus.LOGGER.info(
                        "Cinematic apocalypse sequence prepared. Waiting for the second bedrock impact."
                );
            }

            /*
             * ==============================================
             * ОСТАНОВКА ВИЗУАЛЬНОГО МАССИВА
             * ==============================================
             *
             * Глобальные волны не останавливаются здесь.
             * Они продолжаются до завершения обработки области
             * или до финальной молнии.
             */

            if (!bedrockClusterStopped
                    && elapsedTicks >= BEDROCK_CLUSTER_STOP_TICK) {

                bedrockClusterStopped = true;

                stopBedrockCluster();

                OneBlockPlus.LOGGER.info(
                        "Cinematic bedrock cluster stopped. Global corruption waves continue independently."
                );
            }

            /*
             * ==============================================
             * ЗВУКИ ВО ВРЕМЯ ПЕРЕХОДА В ПУСТОТУ
             * ==============================================
             */

            if (!voidThunderStarted
                    && elapsedTicks >= VOID_THUNDER_START_TICK) {

                voidThunderStarted = true;

                executeServerCommands(
                        "playsound minecraft:entity.lightning_bolt.thunder master @a -18 64 0 4 0.7",
                        "playsound minecraft:entity.generic.explode master @a -18 48 0 3 0.6",
                        "playsound minecraft:entity.ender_dragon.growl master @a -18 64 0 2 0.5"
                );

                OneBlockPlus.LOGGER.info(
                        "Void thunder and explosion sounds played."
                );
            }

            /*
             * ==============================================
             * ОДИНОЧНЫЙ БЛОК
             * ==============================================
             */

            if (!oneBlockRevealStarted
                    && elapsedTicks >= ONE_BLOCK_REVEAL_START_TICK) {

                oneBlockRevealStarted = true;

                executeServerCommands(
                        "function one-block-plus:cinematic/intro/reveal_one_block"
                );

                startOneBlockAnimation();

                OneBlockPlus.LOGGER.info(
                        "Cinematic One Block reveal started."
                );
            }

            /*
             * ==============================================
             * ФИНАЛЬНАЯ МОЛНИЯ
             * ==============================================
             */

            if (!finalTransitionTriggered
                    && elapsedTicks >= FINAL_TRANSITION_START_TICK) {

                finalTransitionTriggered = true;

                finalTransitionStartNanos =
                        System.nanoTime();

                /*
                 * Останавливаем очистку обеих областей,
                 * распространение бедрока и скалка.
                 *
                 * Вызов ставится в очередь сервера до команды
                 * финального эффекта молнии.
                 */
                stopWorldShatter();

                executeServerCommands(
                        "function one-block-plus:cinematic/intro/reveal_one_block_finale"
                );

                OneBlockPlus.LOGGER.info(
                        "Cinematic final lightning flash started. World destruction and corruption stopped."
                );
            }
        }

        /*
         * --------------------------------------------------
         * ЗАВЕРШЕНИЕ СЦЕНЫ
         * --------------------------------------------------
         */

        if (!cinematicActive && previousActive) {

            if (sunsetStarted && !sunsetFinished) {

                executeServerCommands(
                        "time rate 1",
                        "gamerule minecraft:advance_time false"
                );

                sunsetFinished = true;
            }

            stopMeteorShower();
            stopEndermanRampage();

            stopBedrockInfection();
            stopBedrockCluster();
            stopSculkSpread();

            stopWorldShatter();
            stopOneBlockAnimation();

            if (disasterStarted) {

                executeServerCommands(
                        "function one-block-plus:cinematic/intro/disaster_cleanup"
                );
            }

            if (finalTransitionTriggered) {

                finalTransitionRevealStartNanos =
                        System.nanoTime();

            } else {

                finalTransitionStartNanos = 0L;
                finalTransitionRevealStartNanos = 0L;
            }

            sceneStartTimeNanos = 0L;
            sceneDimensionKey = null;

            OneBlockPlus.LOGGER.info(
                    "Cinematic narration timeline finished."
            );
        }

        previousActive = cinematicActive;
    }

    /*
     * ==================================================
     * ВЫПОЛНЕНИЕ ДЕЙСТВИЙ В ИЗМЕРЕНИИ КАТ-СЦЕНЫ
     * ==================================================
     */

    private static void runOnSceneLevel(
            Consumer<ServerLevel> action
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

            ServerLevel level =
                    server.getLevel(dimensionKey);

            if (level != null) {
                action.accept(level);
            }
        });
    }

    /*
     * ==================================================
     * МЕТЕОРИТЫ
     * ==================================================
     */

    private static void startMeteorShower() {

        runOnSceneLevel(
                CinematicMeteorManager::start
        );
    }

    private static void stopMeteorShower() {

        runOnSceneLevel(
                CinematicMeteorManager::stop
        );
    }

    /*
     * ==================================================
     * ЭНДЕРМЕНЫ
     * ==================================================
     */

    private static void startEndermanRampage() {

        runOnSceneLevel(
                CinematicEndermanRampageManager::start
        );
    }

    private static void stopEndermanRampage() {

        runOnSceneLevel(
                CinematicEndermanRampageManager::stop
        );
    }

    /*
     * ==================================================
     * ГЛОБАЛЬНОЕ БЕДРОКОВОЕ ЗАРАЖЕНИЕ
     * ==================================================
     */

    private static void startBedrockInfection() {

        runOnSceneLevel(
                CinematicApocalypseWorldManager::requestBedrock
        );
    }

    private static void stopBedrockInfection() {

        runOnSceneLevel(
                CinematicApocalypseWorldManager::stopBedrock
        );
    }

    /*
     * ==================================================
     * ВИЗУАЛЬНЫЙ БЕДРОКОВЫЙ МАССИВ
     * ==================================================
     */

    private static void startBedrockCluster() {

        runOnSceneLevel(
                CinematicBedrockClusterManager::start
        );
    }

    private static void beginBedrockSlam() {

        runOnSceneLevel(
                CinematicBedrockClusterManager::beginSlam
        );
    }

    private static void stopBedrockCluster() {

        runOnSceneLevel(
                CinematicBedrockClusterManager::stop
        );
    }

    /*
     * ==================================================
     * ГЛОБАЛЬНОЕ РАСПРОСТРАНЕНИЕ СКАЛКА
     * ==================================================
     */

    private static void startSculkSpread() {

        runOnSceneLevel(
                CinematicApocalypseWorldManager::requestSculk
        );
    }

    private static void stopSculkSpread() {

        runOnSceneLevel(
                CinematicApocalypseWorldManager::stopSculk
        );
    }

    /*
     * ==================================================
     * РАЗРУШЕНИЕ МИРА
     * ==================================================
     */

    private static void startWorldShatter() {

        runOnSceneLevel(
                CinematicApocalypseWorldManager::start
        );
    }

    private static void stopWorldShatter() {

        runOnSceneLevel(
                CinematicApocalypseWorldManager::stop
        );
    }

    /*
     * ==================================================
     * АНИМАЦИЯ ОДИНОЧНОГО БЛОКА
     * ==================================================
     */

    private static void startOneBlockAnimation() {

        runOnSceneLevel(
                CinematicOneBlockAnimationManager::start
        );
    }

    private static void stopOneBlockAnimation() {

        runOnSceneLevel(
                CinematicOneBlockAnimationManager::stop
        );
    }

    /*
     * ==================================================
     * КОМАНДЫ СЕРВЕРА
     * ==================================================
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

                server.getCommands()
                        .performPrefixedCommand(
                                source,
                                command
                        );
            }
        });
    }

    /*
     * ==================================================
     * РЕНДЕРИНГ
     * ==================================================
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
     * Рисует затемнение и реплики рассказчика.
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
                    withAlpha(
                            0x000000,
                            blackAlpha
                    )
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
                calculateSubtitleAlpha(
                        elapsedTicks,
                        activeCue
                );

        if (alpha <= 0) {
            return;
        }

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
     * Финальная белая вспышка.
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

        long revealStart =
                finalTransitionRevealStartNanos;

        int whiteAlpha;

        /*
         * До возврата игрока в основной мир
         * белый экран остаётся полностью непрозрачным.
         */
        if (revealStart <= 0L) {

            whiteAlpha = 255;

        } else {

            double revealTicks =
                    (System.nanoTime() - revealStart)
                            / NANOS_PER_TICK;

            if (revealTicks >= FINAL_REVEAL_DURATION_TICKS) {

                finalTransitionStartNanos = 0L;
                finalTransitionRevealStartNanos = 0L;
                finalTransitionTriggered = false;

                return;
            }

            double progress =
                    Math.clamp(
                            revealTicks / FINAL_REVEAL_DURATION_TICKS,
                            0.0D,
                            1.0D
                    );

            whiteAlpha =
                    (int) (
                            255.0D
                                    * (1.0D - smoothStep(progress))
                    );
        }

        if (whiteAlpha > 0) {

            graphics.fill(
                    0,
                    0,
                    screenWidth,
                    screenHeight,
                    withAlpha(
                            0xFFFFFF,
                            whiteAlpha
                    )
            );
        }
    }

    /**
     * Рассчитывает первое и второе затемнение.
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
                            BLACK_SCREEN_ALPHA
                                    * smoothStep(progress)
                    );

        } else if (elapsedTicks < BLACK_HOLD_END_TICK) {

            initialAlpha = BLACK_SCREEN_ALPHA;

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
                            BLACK_SCREEN_ALPHA
                                    * (1.0D - smoothStep(restoreProgress))
                    );
        }

        /*
         * Второе затемнение после исчезновения мира.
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
                            BLACK_SCREEN_ALPHA
                                    * smoothStep(progress)
                    );

        } else if (elapsedTicks < VOID_HOLD_END_TICK) {

            voidAlpha = BLACK_SCREEN_ALPHA;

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
                            BLACK_SCREEN_ALPHA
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

    /**
     * Плавная кривая перехода.
     */
    private static double smoothStep(double value) {
        return value * value
                * (3.0D - 2.0D * value);
    }

    /**
     * Плавное появление и исчезновение реплик.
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