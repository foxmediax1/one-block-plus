package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.network.WelcomeProgressPayload;
import net.foxmediax.oneblockplus.network.WelcomeScreenPayload;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

public final class WelcomeManager {

    public static final String WORLD_MARKER_FILE =
            ".one-block-plus-welcome-enabled";

    private static final String PENDING_MARKER_VALUE =
            "welcome-pending-v2";

    private static final String LEGACY_MARKER_VALUE =
            "welcome-v1";

    private static final String WELCOME_OBJECTIVE =
            "oneblockplus-welcome-step";

    private static final int MAX_STEP = 10;

    private static final double SPAWN_X = 0.5D;
    private static final double SPAWN_Y = 61.3D;
    private static final double SPAWN_Z = 0.5D;

    private static final float SPAWN_YAW = 90.0F;
    private static final float SPAWN_PITCH = 50.0F;

    private static final String[] LANGUAGES = {
            "auto",
            "cs",
            "da",
            "de",
            "en",
            "es",
            "fa",
            "fr",
            "he",
            "hu",
            "it",
            "ja",
            "ko",
            "nl",
            "pl",
            "pt",
            "ru",
            "sk",
            "tr",
            "uk",
            "zhs",
            "zht"
    };

    private static boolean missingObjectiveLogged;

    private WelcomeManager() {
    }

    /**
     * Регистрирует оба типа пакетов и обработчик нажатий.
     */
    public static void register() {

        PayloadTypeRegistry.clientboundPlay().register(
                WelcomeScreenPayload.TYPE,
                WelcomeScreenPayload.STREAM_CODEC
        );

        PayloadTypeRegistry.serverboundPlay().register(
                WelcomeProgressPayload.TYPE,
                WelcomeProgressPayload.STREAM_CODEC
        );

        ServerPlayNetworking.registerGlobalReceiver(
                WelcomeProgressPayload.TYPE,
                (payload, context) -> handleProgress(
                        context.player(),
                        payload.step()
                )
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ welcome manager registered."
        );
    }

    /**
     * Проверяет, ожидает ли мир первого показа приветствия.
     *
     * Старые маркеры welcome-v1 удаляются автоматически:
     * в уже существующих мирах экран больше не открывается.
     */
    public static boolean isWelcomeWorld(
            ServerLevel level
    ) {

        try {

            Path worldRoot =
                    level.getServer()
                            .getWorldPath(LevelResource.ROOT);

            Path marker =
                    worldRoot.resolve(WORLD_MARKER_FILE);

            if (!Files.isRegularFile(marker)) {
                return false;
            }

            String markerValue =
                    Files.readString(
                            marker,
                            StandardCharsets.UTF_8
                    ).trim();

            /*
             * Только новый маркер разрешает первое приветствие.
             */
            if (PENDING_MARKER_VALUE.equals(markerValue)) {
                return true;
            }

            /*
             * Старые миры уже использовали прежнюю систему.
             * Не показываем им приветствие повторно.
             */
            if (LEGACY_MARKER_VALUE.equals(markerValue)) {

                Files.deleteIfExists(marker);

                OneBlockPlus.LOGGER.info(
                        "Legacy welcome marker removed. Welcome UI will not reopen."
                );
            }

            return false;

        } catch (IOException | RuntimeException exception) {

            OneBlockPlus.LOGGER.error(
                    "Failed to check welcome world marker.",
                    exception
            );

            return false;
        }
    }

    /**
     * Проверяет возможность показа приветственного экрана.
     */
    public static boolean isWelcomeUiAvailable(
            ServerPlayer player,
            ServerLevel level,
            Scoreboard scoreboard
    ) {

        if (!isWelcomeWorld(level)) {
            return false;
        }

        if (scoreboard.getObjective(WELCOME_OBJECTIVE) == null) {
            return false;
        }

        return ServerPlayNetworking.canSend(
                player,
                WelcomeScreenPayload.TYPE
        );
    }

    /**
     * Подготавливает нового игрока к приветствию.
     */
    public static void prepareForWelcome(
            ServerPlayer player,
            ServerLevel level
    ) {

        Scoreboard scoreboard =
                level.getScoreboard();

        if (!isWelcomeUiAvailable(
                player,
                level,
                scoreboard
        )) {
            return;
        }

        int progress =
                getProgress(
                        scoreboard,
                        player
                );

        /*
         * Если прогресс уже завершён, навсегда отключаем
         * приветствие для этого мира.
         */
        if (progress >= MAX_STEP) {

            markWelcomeCompleted(level);

            return;
        }

        freezeAtSpawn(
                player,
                level
        );
    }

    /**
     * Отправляет клиенту приветственный экран.
     *
     * Экран может быть открыт только при наличии
     * маркера первого показа.
     */
    public static boolean tryBegin(
            ServerPlayer player,
            ServerLevel level,
            Scoreboard scoreboard
    ) {

        if (!isWelcomeUiAvailable(
                player,
                level,
                scoreboard
        )) {
            return false;
        }

        int progress =
                getProgress(
                        scoreboard,
                        player
                );

        if (progress >= MAX_STEP) {

            markWelcomeCompleted(level);

            return false;
        }

        freezeAtSpawn(
                player,
                level
        );

        ServerPlayNetworking.send(
                player,
                new WelcomeScreenPayload(
                        progress,
                        getSelectedLanguage(level)
                )
        );

        OneBlockPlus.LOGGER.info(
                "Welcome screen opened for player {} at step {}/{}.",
                player.getName().getString(),
                progress,
                MAX_STEP
        );

        return true;
    }

    /**
     * Переводит игрока в наблюдателя и фиксирует его на стартовой позиции.
     */
    private static void freezeAtSpawn(
            ServerPlayer player,
            ServerLevel level
    ) {

        player.setGameMode(GameType.SPECTATOR);

        player.setDeltaMovement(Vec3.ZERO);

        player.teleportTo(
                level,
                SPAWN_X,
                SPAWN_Y,
                SPAWN_Z,
                Set.of(),
                SPAWN_YAW,
                SPAWN_PITCH,
                true
        );
    }

    /**
     * Проверяет и сохраняет следующий шаг приветствия.
     */
    private static void handleProgress(
            ServerPlayer player,
            int requestedStep
    ) {

        ServerLevel level =
                player.level();

        if (!isWelcomeWorld(level)) {
            return;
        }

        Scoreboard scoreboard =
                level.getScoreboard();

        Objective objective =
                scoreboard.getObjective(WELCOME_OBJECTIVE);

        if (objective == null) {
            logMissingObjective();
            return;
        }

        if (!ServerPlayNetworking.canSend(
                player,
                WelcomeScreenPayload.TYPE
        )) {
            return;
        }

        int currentStep =
                getProgress(
                        scoreboard,
                        player
                );

        /*
         * Игрок может подтвердить только следующий шаг.
         */
        if (currentStep >= MAX_STEP
                || requestedStep != currentStep + 1
                || requestedStep > MAX_STEP) {

            ServerPlayNetworking.send(
                    player,
                    new WelcomeScreenPayload(
                            currentStep,
                            getSelectedLanguage(level)
                    )
            );

            return;
        }

        /*
         * Последний шаг запускает вступительную кат-сцену.
         *
         * Прогресс 10/10 пока не сохраняется окончательно.
         * Если запуск сцены не удастся, игрок сможет повторить
         * последний шаг без потери предыдущего прогресса.
         */
        if (requestedStep == MAX_STEP) {

            boolean started =
                    CinematicDimensionManager.beginWelcomeIntro(
                            player
                    );

            if (!started) {

                ServerPlayNetworking.send(
                        player,
                        new WelcomeScreenPayload(
                                currentStep,
                                getSelectedLanguage(level)
                        )
                );

                return;
            }

            /*
             * Клиент показывает состояние завершения
             * и закрывает приветственное окно.
             */
            ServerPlayNetworking.send(
                    player,
                    new WelcomeScreenPayload(
                            MAX_STEP,
                            getSelectedLanguage(level)
                    )
            );

            OneBlockPlus.LOGGER.info(
                    "Welcome screen reached final step. Cinematic intro requested for {}.",
                    player.getName().getString()
            );

            return;
        }

        /*
         * Обычные шаги 1–9 сохраняются сразу.
         */
        ScoreAccess score =
                scoreboard.getOrCreatePlayerScore(
                        player,
                        objective
                );

        score.set(requestedStep);

        ServerPlayNetworking.send(
                player,
                new WelcomeScreenPayload(
                        requestedStep,
                        getSelectedLanguage(level)
                )
        );
    }

    /**
     * Окончательно завершает приветствие после успешной кат-сцены.
     */
    public static void completeAfterCinematic(
            ServerPlayer player
    ) {

        ServerLevel level =
                player.level();

        Scoreboard scoreboard =
                level.getScoreboard();

        Objective objective =
                scoreboard.getObjective(WELCOME_OBJECTIVE);

        if (objective != null) {

            scoreboard.getOrCreatePlayerScore(
                    player,
                    objective
            ).set(MAX_STEP);

        } else {

            logMissingObjective();
        }

        /*
         * Только после успешного вступления отключаем
         * повторный показ приветственного окна.
         */
        markWelcomeCompleted(level);

        /*
         * Создаём новый стартовый блок, обнуляем фазу,
         * счётчики и время суток. Настройки мира сохраняются.
         */
        OneBlockMapResetManager.resetAfterCinematic(
                player
        );

        OneBlockPlus.LOGGER.info(
                "Player {} completed the welcome screen and cinematic intro.",
                player.getName().getString()
        );
    }

    /**
     * Возвращает приветственное окно, если кат-сцена не запустилась.
     *
     * Прогресс остаётся на последнем успешно сохранённом шаге.
     */
    public static void resumeAfterCinematicFailure(
            ServerPlayer player
    ) {

        ServerLevel level =
                player.level();

        player.setGameMode(
                GameType.SPECTATOR
        );

        int progress =
                getProgress(
                        level.getScoreboard(),
                        player
                );

        if (!ServerPlayNetworking.canSend(
                player,
                WelcomeScreenPayload.TYPE
        )) {
            return;
        }

        ServerPlayNetworking.send(
                player,
                new WelcomeScreenPayload(
                        progress,
                        getSelectedLanguage(level)
                )
        );

        OneBlockPlus.LOGGER.warn(
                "Cinematic intro failed. Welcome screen restored for {}.",
                player.getName().getString()
        );
    }

    /**
     * Отключает повторный показ приветствия в этом мире.
     */
    private static void markWelcomeCompleted(
            ServerLevel level
    ) {

        try {

            Path worldRoot =
                    level.getServer()
                            .getWorldPath(LevelResource.ROOT);

            Path marker =
                    worldRoot.resolve(WORLD_MARKER_FILE);

            Files.deleteIfExists(marker);

            OneBlockPlus.LOGGER.info(
                    "Welcome UI permanently completed for this world."
            );

        } catch (IOException | RuntimeException exception) {

            OneBlockPlus.LOGGER.error(
                    "Failed to persist welcome completion.",
                    exception
            );
        }
    }

    /**
     * Читает сохранённый прогресс игрока.
     */
    private static int getProgress(
            Scoreboard scoreboard,
            ServerPlayer player
    ) {

        Objective objective =
                scoreboard.getObjective(WELCOME_OBJECTIVE);

        if (objective == null) {
            return 0;
        }

        ReadOnlyScoreInfo info =
                scoreboard.getPlayerScoreInfo(
                        player,
                        objective
                );

        if (info == null) {
            return 0;
        }

        return Math.max(
                0,
                Math.min(MAX_STEP, info.value())
        );
    }

    /**
     * Получает выбранный в datapack язык.
     */
    private static String getSelectedLanguage(
            ServerLevel level
    ) {

        CompoundTag languageData =
                level.getServer()
                        .getCommandStorage()
                        .get(
                                Identifier.fromNamespaceAndPath(
                                        "ija-one-block",
                                        "lang"
                                )
                        );

        for (String language : LANGUAGES) {

            if (languageData.contains(language)) {
                return language;
            }
        }

        return "auto";
    }

    private static void logMissingObjective() {

        if (missingObjectiveLogged) {
            return;
        }

        OneBlockPlus.LOGGER.error(
                "Welcome manager: scoreboard objective {} is missing.",
                WELCOME_OBJECTIVE
        );

        missingObjectiveLogged = true;
    }
}