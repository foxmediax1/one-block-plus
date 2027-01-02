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
import net.foxmediax.oneblockplus.core.CinematicApocalypseWorldManager;
import net.foxmediax.oneblockplus.core.CinematicFinaleDimensionManager;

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
     * Совместимый запрос после удара.
     * Фактическая волна запускается серверным событием
     * при завершении повторного удара.
     */
    private static final int BEDROCK_INFECTION_START_TICK = 4700;

    private static final int SCULK_SPREAD_START_TICK = 4860;
    private static final int BEDROCK_SLAM_START_TICK = 4600;

    /*
     * Менеджер готовит кеш в начале катастрофы.
     */
    private static final int WORLD_SHATTER_START_TICK =
            DISASTER_START_TICK;

    /*
     * Визуальный массив удаляется после преобразования.
     */
    private static final int BEDROCK_CLUSTER_STOP_TICK = 5000;

    /*
     * ==================================================
     * КРАТЕР БЕЗДНЫ И ДЕМОНИЧЕСКИЙ ГЛАЗ
     * ==================================================
     *
     * Камера подлетает к кратеру бездны, глаз открывается
     * во всю его ширину и засасывает камеру к себе.
     */

    /*
     * В момент, когда камера переносится к кратеру бездны,
     * уничтожение мира мгновенно останавливается.
     */
    private static final int ABYSS_DESTRUCTION_STOP_TICK = 6560;

    /*
     * Глаз открывается уже после того, как камера
     * оказалась над кратером и начала к нему приближаться.
     */
    private static final int ABYSS_EYE_START_TICK = 6640;
    private static final int ABYSS_SUCTION_START_TICK = 6700;

    /*
     * Переход в чёрный экран после засасывания.
     * Чёрный экран держится 10 секунд, внутри него
     * появляется реплика рассказчика.
     */
    private static final int ABYSS_BLACK_FADE_START_TICK = 6740;
    private static final int ABYSS_BLACK_FULL_TICK = 6780;
    private static final int ABYSS_BLACK_HOLD_END_TICK = 6960;
    private static final int ABYSS_BLACK_REVEAL_TICKS = 20;

    /*
     * ==================================================
     * ФИНАЛЬНЫЙ БЕЛЫЙ ЭКРАН
     * ==================================================
     *
     * Запускается молнией в камере в измерении oneblock_finale.
     * Удерживается 5 секунд, после чего игрок возвращается
     * в основной мир.
     */

    private static final int FINAL_WHITE_HOLD_TICKS = 100;
    private static final int FINAL_WHITE_REVEAL_TICKS = 20;

    /*
     * ==================================================
     * ЗВУКИ ВО ВРЕМЯ ПЕРЕХОДА В ПУСТОТУ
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
                            6820,
                            6920,
                            "Нет, так дело не пойдёт!"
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
     * Состояние кратера бездны.
     */
    private static boolean abyssCraterStarted;
    private static boolean abyssEyeStarted;
    private static boolean abyssSuctionStarted;

    /*
     * Состояние звуков.
     */
    private static boolean voidThunderStarted;

    /*
     * Измерение текущей кат-сцены.
     */
    private static ResourceKey<Level> sceneDimensionKey;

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

            abyssCraterStarted = false;
            abyssEyeStarted = false;
            abyssSuctionStarted = false;
            voidThunderStarted = false;

            nextMeteorWaveTick = 0;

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
             * Сам запуск волны происходит по событию
             * завершения физического удара.
             *
             * Этот вызов оставлен для совместимости.
             */

            if (!bedrockInfectionStarted
                    && elapsedTicks >= BEDROCK_INFECTION_START_TICK) {

                bedrockInfectionStarted = true;

                stopMeteorShower();

                startBedrockInfection();

                OneBlockPlus.LOGGER.info(
                        "Global bedrock infection confirmed."
                );
            }

            /*
             * ==============================================
             * ЗАПРОС СКАЛКА
             * ==============================================
             *
             * В новой последовательности скалк
             * не распространяется.
             */

            if (!sculkSpreadStarted
                    && elapsedTicks >= SCULK_SPREAD_START_TICK) {

                sculkSpreadStarted = true;

                startSculkSpread();

                OneBlockPlus.LOGGER.info(
                        "Sculk spread request skipped by the new cinematic sequence."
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
                        "Cinematic apocalypse sequence prepared. Waiting for the bedrock impact."
                );
            }

            /*
             * ==============================================
             * ОСТАНОВКА ВИЗУАЛЬНОГО МАССИВА
             * ==============================================
             */

            if (!bedrockClusterStopped
                    && elapsedTicks >= BEDROCK_CLUSTER_STOP_TICK) {

                bedrockClusterStopped = true;

                stopBedrockCluster();

                OneBlockPlus.LOGGER.info(
                        "Cinematic bedrock cluster stop requested."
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
             * КРАТЕР БЕЗДНЫ И ДЕМОНИЧЕСКИЙ ГЛАЗ
             * ==============================================
             */

            if (!abyssCraterStarted
                    && elapsedTicks >= ABYSS_DESTRUCTION_STOP_TICK) {

                abyssCraterStarted = true;

                /*
                 * Камера уже видит кратер бездны:
                 * прекращаем разрушение мира, чтобы оно
                 * не блокировало продолжение кат-сцены.
                 */
                stopWorldShatter();

                OneBlockPlus.LOGGER.info(
                        "Cinematic world destruction stopped at the abyss crater."
                );
            }

            if (!abyssEyeStarted
                    && elapsedTicks >= ABYSS_EYE_START_TICK) {

                abyssEyeStarted = true;

                executeServerCommands(
                        "playsound minecraft:entity.ender_dragon.growl master @a -18 40 0 4 0.45",
                        "playsound minecraft:entity.wither.spawn master @a -18 40 0 2 0.5"
                );

                OneBlockPlus.LOGGER.info(
                        "Cinematic abyss eye started opening."
                );
            }

            if (!abyssSuctionStarted
                    && elapsedTicks >= ABYSS_SUCTION_START_TICK) {

                abyssSuctionStarted = true;

                executeServerCommands(
                        "playsound minecraft:entity.ender_dragon.death master @a -18 35 0 4 0.6",
                        "playsound minecraft:entity.portal.travel master @a -18 35 0 3 0.5"
                );

                OneBlockPlus.LOGGER.info(
                        "Cinematic abyss eye started sucking the camera."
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

            if (disasterStarted) {

                executeServerCommands(
                        "function one-block-plus:cinematic/intro/disaster_cleanup"
                );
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

        /*
         * Демонический глаз в кратере бездны
         * рисуется под затемнением, чтобы чёрный экран
         * плавно перекрыл его.
         */
        CinematicAbyssEyeRenderer.render(
                graphics,
                screenWidth,
                screenHeight,
                elapsedTicks
        );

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
     * Финальный белый экран после молнии в камеру.
     *
     * Запускается серверным менеджером финального измерения.
     * Удерживается 5 секунд, после чего плавно исчезает,
     * когда игрок уже возвращён в основной мир.
     */
    private static void renderFinalTransition(
            GuiGraphicsExtractor graphics,
            int screenWidth,
            int screenHeight
    ) {

        long whiteStart =
                CinematicFinaleDimensionManager
                        .getFinalWhiteStartNanos();

        if (whiteStart <= 0L) {
            return;
        }

        double elapsedTicks =
                (System.nanoTime() - whiteStart)
                        / NANOS_PER_TICK;

        int whiteAlpha;

        if (elapsedTicks < FINAL_WHITE_HOLD_TICKS) {

            whiteAlpha = 255;

        } else if (elapsedTicks
                < FINAL_WHITE_HOLD_TICKS + FINAL_WHITE_REVEAL_TICKS) {

            double progress =
                    Math.clamp(
                            (elapsedTicks - FINAL_WHITE_HOLD_TICKS)
                                    / FINAL_WHITE_REVEAL_TICKS,
                            0.0D,
                            1.0D
                    );

            whiteAlpha =
                    (int) (
                            255.0D
                                    * (1.0D - smoothStep(progress))
                    );

        } else {

            CinematicFinaleDimensionManager.clearFinalWhiteScreen();

            return;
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
         * Второе затемнение: после того как демонический глаз
         * засосал камеру, экран уходит в чёрный на 10 секунд.
         */

        int abyssAlpha;

        int abyssFadeDuration =
                ABYSS_BLACK_FULL_TICK
                        - ABYSS_BLACK_FADE_START_TICK;

        int abyssRevealEnd =
                ABYSS_BLACK_HOLD_END_TICK
                        + ABYSS_BLACK_REVEAL_TICKS;

        if (elapsedTicks < ABYSS_BLACK_FADE_START_TICK) {

            abyssAlpha = 0;

        } else if (elapsedTicks <= ABYSS_BLACK_FULL_TICK) {

            double progress =
                    Math.clamp(
                            (elapsedTicks - ABYSS_BLACK_FADE_START_TICK)
                                    / abyssFadeDuration,
                            0.0D,
                            1.0D
                    );

            abyssAlpha =
                    (int) (
                            BLACK_SCREEN_ALPHA
                                    * smoothStep(progress)
                    );

        } else if (elapsedTicks < ABYSS_BLACK_HOLD_END_TICK) {

            abyssAlpha = BLACK_SCREEN_ALPHA;

        } else if (elapsedTicks < abyssRevealEnd) {

            double progress =
                    Math.clamp(
                            (elapsedTicks - ABYSS_BLACK_HOLD_END_TICK)
                                    / ABYSS_BLACK_REVEAL_TICKS,
                            0.0D,
                            1.0D
                    );

            abyssAlpha =
                    (int) (
                            BLACK_SCREEN_ALPHA
                                    * (1.0D - smoothStep(progress))
                    );

        } else {

            abyssAlpha = 0;
        }

        return Math.max(
                initialAlpha,
                abyssAlpha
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