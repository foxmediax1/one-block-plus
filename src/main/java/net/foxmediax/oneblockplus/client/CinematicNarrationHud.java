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
import net.foxmediax.oneblockplus.core.CinematicBedrockInfectionManager;
import net.foxmediax.oneblockplus.core.CinematicWorldShatterManager;
import net.foxmediax.oneblockplus.core.CinematicBedrockClusterManager;
import net.foxmediax.oneblockplus.core.CinematicSculkSpreadManager;
import net.foxmediax.oneblockplus.core.CinematicOneBlockAnimationManager;
import net.foxmediax.oneblockplus.core.CinematicUnderworldCleanupManager;

import java.util.List;
import java.util.function.Consumer;

public final class CinematicNarrationHud {

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    private static final int SUBTITLE_FADE_TICKS = 8;

    /*
     * --------------------------------------------------
     * ЗАКАТ
     * --------------------------------------------------
     */

    private static final int SUNSET_START_TICK = 1880;

    private static final int SUNSET_END_TICK = 3080;

    /*
     * За 1200 реальных тиков время мира должно пройти
     * примерно 12000 игровых тиков.
     */
    private static final int SUNSET_TIME_RATE = 10;

    /*
     * --------------------------------------------------
     * ПЕРВОЕ ЗАТЕМНЕНИЕ
     * --------------------------------------------------
     */

    private static final int BLACK_FADE_START_TICK = 3080;

    private static final int BLACK_FADE_DURATION_TICKS = 20;

    private static final int BLACK_HOLD_END_TICK = 3460;

    private static final int IMAGE_RESTORE_DURATION_TICKS = 20;

    /*
     * --------------------------------------------------
     * КАТАСТРОФА
     * --------------------------------------------------
     */

    private static final int DISASTER_START_TICK = 3460;

    private static final int METEOR_START_TICK = 3660;

    private static final int ENDERMEN_START_TICK = 3860;

    /*
     * --------------------------------------------------
     * БЕДРОК И ЗАРАЖЕНИЕ
     * --------------------------------------------------
     */

    private static final int BEDROCK_INFECTION_START_TICK = 4660;

    private static final int SCULK_SPREAD_START_TICK = 4960;

    private static final int BEDROCK_SLAM_START_TICK = 5760;

    private static final int WORLD_SHATTER_START_TICK = 5960;

    private static final int UNDERWORLD_CLEANUP_START_TICK = 6080;

    private static final int BEDROCK_CLUSTER_STOP_TICK = 6160;

    /*
     * --------------------------------------------------
     * ПЕРЕХОД В ПУСТОТУ
     * --------------------------------------------------
     */

    private static final int VOID_FADE_START_TICK = 6320;

    private static final int VOID_FADE_DURATION_TICKS = 20;

    /*
     * Чёрный экран удерживается до 7540 тиков.
     * После первоначального затемнения это ровно 60 секунд.
     */
    private static final int VOID_HOLD_END_TICK = 7540;

    private static final int VOID_REVEAL_DURATION_TICKS = 20;

    /*
     * --------------------------------------------------
     * ОДИНОЧНЫЙ БЛОК
     * --------------------------------------------------
     */

    private static final int ONE_BLOCK_REVEAL_START_TICK = 7540;

    /*
     * --------------------------------------------------
     * ФИНАЛЬНАЯ МОЛНИЯ
     * --------------------------------------------------
     */

    private static final int FINAL_TRANSITION_START_TICK = 8460;

    /*
     * Белая вспышка длится 6 секунд.
     */
    private static final int FINAL_FLASH_DURATION_TICKS = 120;

    /*
     * После возврата белый экран плавно исчезает.
     */
    private static final int FINAL_REVEAL_DURATION_TICKS = 20;

    /*
     * --------------------------------------------------
     * ЗВУКИ ВО ВРЕМЯ ЗАТЕМНЕНИЯ
     * --------------------------------------------------
     */

    private static final int VOID_THUNDER_START_TICK = 6740;

    /*
     * --------------------------------------------------
     * РЕПЛИКИ РАССКАЗЧИКА
     * --------------------------------------------------
     */

    private static final List<NarrationCue> CUES =
            List.of(

                    /*
                     * Первое появление деревни.
                     */
                    new NarrationCue(
                            24,
                            200,
                            "Эх... Мир прекрасен...."
                    ),

                    /*
                     * Дорожки и повседневная жизнь.
                     */
                    new NarrationCue(
                            250,
                            480,
                            "Уже как много миллионов лет, жизнь в этом мире процветает."
                    ),

                    /*
                     * Камера отдаляется от деревни.
                     */
                    new NarrationCue(
                            1530,
                            1780,
                            "И будет продолжать процветать!"
                    ),

                    /*
                     * Начало катастрофы.
                     */
                    new NarrationCue(
                            3460,
                            3660,
                            "Но их счастье продлилось не долго."
                    ),

                    /*
                     * Падение метеоритов.
                     */
                    new NarrationCue(
                            3660,
                            3860,
                            "С неба начали падать метеориты."
                    ),

                    /*
                     * Эндермены уничтожают дома.
                     */
                    new NarrationCue(
                            3860,
                            4260,
                            "А Эндер-мены стали разрушать всё на своём пути..."
                    ),

                    /*
                     * Появление бедрокового массива.
                     */
                    new NarrationCue(
                            4660,
                            4780,
                            "И вдруг неожиданно с неба падает бедрок..."
                    ),

                    /*
                     * Заражение мира.
                     */
                    new NarrationCue(
                            4960,
                            5360,
                            "И весь мир исчезает с моментальной скоростью...."
                    ),

                    /*
                     * Мир исчезает.
                     */
                    new NarrationCue(
                            6160,
                            6320,
                            "Вот таким образом и начинается ваша история...."
                    ),

                    /*
                     * Появление одиночного блока.
                     */
                    new NarrationCue(
                            7740,
                            7820,
                            "Хм.... Так то лучше будет!"
                    ),

                    new NarrationCue(
                            7820,
                            7900,
                            "Но.... что-то тут не хватает?"
                    ),

                    /*
                     * Короткая реплика после тишины.
                     */
                    new NarrationCue(
                            8100,
                            8180,
                            "...."
                    ),

                    /*
                     * Финальная команда.
                     */
                    new NarrationCue(
                            8380,
                            8460,
                            "Ноч, выпускай!"
                    )
            );

    private static volatile long sceneStartTimeNanos;

    private static boolean previousActive;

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
     * Состояние бедрокового заражения.
     */
    private static boolean bedrockInfectionStarted;

    private static boolean bedrockClusterStarted;

    private static boolean sculkSpreadStarted;

    private static boolean bedrockSlamStarted;

    /*
     * Состояние разрушения мира.
     */
    private static boolean worldShatterStarted;

    private static boolean underworldCleanupStarted;

    private static boolean bedrockClusterStopped;

    /*
     * Состояние одиночного блока.
     */
    private static boolean oneBlockRevealStarted;

    /*
     * Звуки во время финального затемнения.
     */
    private static boolean voidThunderStarted;

    /*
     * Измерение, в котором запущена сцена.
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

    /**
     * Главная временная шкала сцены.
     */
    public static void tick(
            boolean cinematicActive
    ) {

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
            underworldCleanupStarted = false;
            bedrockClusterStopped = false;

            oneBlockRevealStarted = false;

            voidThunderStarted = false;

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
         * ОСНОВНАЯ ВРЕМЕННАЯ ШКАЛА
         * --------------------------------------------------
         */

        if (cinematicActive && sceneStartTimeNanos > 0L) {

            double elapsedTicks =
                    (System.nanoTime() - sceneStartTimeNanos)
                            / NANOS_PER_TICK;

            /*
             * --------------------------------------------------
             * ЗАКАТ И ПЕРЕХОД В НОЧЬ
             * --------------------------------------------------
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
             * --------------------------------------------------
             * НАЧАЛО КАТАСТРОФЫ
             * --------------------------------------------------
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
             * --------------------------------------------------
             * МЕТЕОРИТНЫЙ ДОЖДЬ
             * --------------------------------------------------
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
             * --------------------------------------------------
             * ПОГРОМ ЭНДЕРМЕНОВ
             * --------------------------------------------------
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
             * --------------------------------------------------
             * ПАДЕНИЕ БЕДРОКОВОГО МАССИВА
             * И НАЧАЛО ЗАРАЖЕНИЯ
             * --------------------------------------------------
             */

            if (!bedrockInfectionStarted
                    && elapsedTicks >= BEDROCK_INFECTION_START_TICK) {

                bedrockInfectionStarted = true;

                startBedrockInfection();

                OneBlockPlus.LOGGER.info(
                        "Cinematic bedrock infection started."
                );
            }

            if (!bedrockClusterStarted
                    && elapsedTicks >= BEDROCK_INFECTION_START_TICK) {

                bedrockClusterStarted = true;

                startBedrockCluster();

                OneBlockPlus.LOGGER.info(
                        "Cinematic bedrock cluster started."
                );
            }

            /*
             * --------------------------------------------------
             * РАСПРОСТРАНЕНИЕ СКАЛКА
             * --------------------------------------------------
             */

            if (!sculkSpreadStarted
                    && elapsedTicks >= SCULK_SPREAD_START_TICK) {

                sculkSpreadStarted = true;

                startSculkSpread();

                OneBlockPlus.LOGGER.info(
                        "Cinematic sculk spread started."
                );
            }

            /*
             * --------------------------------------------------
             * ПОДЪЁМ И УДАР БЕДРОКОВОГО МАССИВА
             * --------------------------------------------------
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
             * --------------------------------------------------
             * РАЗРУШЕНИЕ МИРА
             * --------------------------------------------------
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
                        "Cinematic world shatter started."
                );
            }

            /*
             * --------------------------------------------------
             * УДАЛЕНИЕ НИЖНЕГО СЛОЯ ТЕРРИТОРИИ
             * --------------------------------------------------
             */

            if (!underworldCleanupStarted
                    && elapsedTicks >= UNDERWORLD_CLEANUP_START_TICK) {

                underworldCleanupStarted = true;

                startUnderworldCleanup();

                OneBlockPlus.LOGGER.info(
                        "Cinematic underworld cleanup started."
                );
            }

            /*
             * --------------------------------------------------
             * ОСТАНОВКА БЕДРОКОВОГО МАССИВА
             * --------------------------------------------------
             */

            if (!bedrockClusterStopped
                    && elapsedTicks >= BEDROCK_CLUSTER_STOP_TICK) {

                bedrockClusterStopped = true;

                stopBedrockCluster();

                stopBedrockInfection();

                stopSculkSpread();

                OneBlockPlus.LOGGER.info(
                        "Cinematic bedrock effects stopped."
                );
            }

            /*
             * --------------------------------------------------
             * ЗАТЕМНЕНИЕ И ПЕРЕХОД В ПУСТОТУ
             * --------------------------------------------------
             */

            if (elapsedTicks >= VOID_FADE_START_TICK
                    && elapsedTicks < VOID_HOLD_END_TICK) {

                /*
                 * Затемнение экрана выполняется в renderScene().
                 * Дополнительный эффект темноты помогает
                 * убрать остаточное освещение мира.
                 */
                if (Math.abs(
                        elapsedTicks - VOID_FADE_START_TICK
                ) < 1.0D) {

                    executeServerCommands(
                            "effect give @a minecraft:darkness 60 0 true"
                    );
                }
            }

            /*
             * --------------------------------------------------
             * МОЛНИИ И ВЗРЫВЫ ЧЕРЕЗ 20 СЕКУНД
             * ПОСЛЕ НАЧАЛА ФИНАЛЬНОЙ ТЕМНОТЫ
             * --------------------------------------------------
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
             * --------------------------------------------------
             * ПОЯВЛЕНИЕ ОДИНОЧНОГО БЛОКА
             * --------------------------------------------------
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
             * --------------------------------------------------
             * ФИНАЛЬНАЯ МОЛНИЯ
             * --------------------------------------------------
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
                        "Cinematic final lightning flash started."
                );
            }
        }

        /*
         * --------------------------------------------------
         * ЗАВЕРШЕНИЕ СЦЕНЫ
         * --------------------------------------------------
         */

        if (!cinematicActive && previousActive) {

            /*
             * Восстанавливаем нормальную скорость времени.
             */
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

            stopUnderworldCleanup();

            stopOneBlockAnimation();

            if (disasterStarted) {

                executeServerCommands(
                        "function one-block-plus:cinematic/intro/disaster_cleanup"
                );
            }

            if (finalTransitionTriggered) {

                /*
                 * Камера завершилась после шестисекундной
                 * белой вспышки и возвращения игрока.
                 *
                 * Начинаем плавно убирать белый экран.
                 */
                finalTransitionRevealStartNanos =
                        System.nanoTime();

            } else {

                finalTransitionStartNanos = 0L;

                finalTransitionRevealStartNanos = 0L;
            }

            sceneStartTimeNanos = 0L;

            /*
             * Команды остановки уже поставлены в очередь
             * для правильного измерения.
             */
            sceneDimensionKey = null;

            OneBlockPlus.LOGGER.info(
                    "Cinematic narration timeline finished."
            );
        }

        previousActive = cinematicActive;
    }

    /**
     * Выполняет действие в измерении текущей кат-сцены.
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
     * --------------------------------------------------
     * МЕТЕОРИТЫ
     * --------------------------------------------------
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
     * --------------------------------------------------
     * ЭНДЕРМЕНЫ
     * --------------------------------------------------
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
     * --------------------------------------------------
     * БЕДРОКОВОЕ ЗАРАЖЕНИЕ
     * --------------------------------------------------
     */

    private static void startBedrockInfection() {

        runOnSceneLevel(
                CinematicBedrockInfectionManager::start
        );
    }

    private static void stopBedrockInfection() {

        runOnSceneLevel(
                CinematicBedrockInfectionManager::stop
        );
    }

    /*
     * --------------------------------------------------
     * БЕДРОКОВЫЙ МАССИВ
     * --------------------------------------------------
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
     * --------------------------------------------------
     * СКАЛК
     * --------------------------------------------------
     */

    private static void startSculkSpread() {

        runOnSceneLevel(
                CinematicSculkSpreadManager::start
        );
    }

    private static void stopSculkSpread() {

        runOnSceneLevel(
                CinematicSculkSpreadManager::stop
        );
    }

    /*
     * --------------------------------------------------
     * РАЗРУШЕНИЕ МИРА
     * --------------------------------------------------
     */

    private static void startWorldShatter() {

        runOnSceneLevel(
                CinematicWorldShatterManager::start
        );
    }

    private static void stopWorldShatter() {

        runOnSceneLevel(
                CinematicWorldShatterManager::stop
        );
    }

    /*
     * --------------------------------------------------
     * УДАЛЕНИЕ НИЖНЕЙ ТЕРРИТОРИИ
     * --------------------------------------------------
     */

    private static void startUnderworldCleanup() {

        runOnSceneLevel(
                CinematicUnderworldCleanupManager::start
        );
    }

    private static void stopUnderworldCleanup() {

        runOnSceneLevel(
                CinematicUnderworldCleanupManager::stop
        );
    }

    /*
     * --------------------------------------------------
     * АНИМАЦИЯ ОДИНОЧНОГО БЛОКА
     * --------------------------------------------------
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

    /**
     * Выполняет команды в измерении кат-сцены.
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
     * Рендерит затемнение и реплики рассказчика.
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
     *
     * Белый экран сохраняется на протяжении 120 тиков.
     * После возврата игрока в основной мир он плавно
     * исчезает, открывая игровой экран.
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

        long revealStart =
                finalTransitionRevealStartNanos;

        int whiteAlpha;

        if (revealStart <= 0L) {

            double transitionTicks =
                    (now - transitionStart)
                            / NANOS_PER_TICK;

            if (transitionTicks < FINAL_FLASH_DURATION_TICKS) {

                whiteAlpha = 255;

            } else {

                /*
                 * Камера должна завершить маршрут
                 * одновременно с концом вспышки.
                 *
                 * В случае задержки сохраняем белый экран,
                 * пока игрок не будет возвращён.
                 */
                whiteAlpha = 255;
            }

        } else {

            double revealTicks =
                    (now - revealStart)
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

    private static int withAlpha(
            int color,
            int alpha
    ) {

        return (alpha << 24)
                | (color & 0x00FFFFFF);
    }
}