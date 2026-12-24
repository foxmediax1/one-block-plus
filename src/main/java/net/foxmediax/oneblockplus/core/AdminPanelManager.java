
package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.network.AdminPanelActionPayload;
import net.foxmediax.oneblockplus.network.AdminPanelStatePayload;
import net.foxmediax.oneblockplus.world.OneBlockWorldInstaller;

import java.util.Comparator;
import java.util.List;

public final class AdminPanelManager {

    private static final String BLOCK_TAG = "ija-a4-block";

    private static final String COUNTER_OBJECTIVE =
            "ija-a4-counter";

    private static final String MODE_OBJECTIVE =
            "oneblockplus-mode";

    private static final String MODE_PLAYER =
            "#mode";

    private static final int MODE_UNAVAILABLE = -2;

    private static final int[] PHASE_START_COUNTERS = {
            0,
            48,
            283,
            674,
            1151,
            1704,
            2329,
            3075,
            3815,
            4590,
            5368,
            6249
    };

    private AdminPanelManager() {
    }

    /**
     * Регистрирует сетевые пакеты панели.
     */
    public static void register() {

        OneBlockWorldInstaller.registerFullResetLifecycle();

        PayloadTypeRegistry.serverboundPlay().register(
                AdminPanelActionPayload.TYPE,
                AdminPanelActionPayload.STREAM_CODEC
        );

        PayloadTypeRegistry.clientboundPlay().register(
                AdminPanelStatePayload.TYPE,
                AdminPanelStatePayload.STREAM_CODEC
        );

        ServerPlayNetworking.registerGlobalReceiver(
                AdminPanelActionPayload.TYPE,
                (payload, context) -> context.server().execute(
                        () -> handleAction(
                                context.player(),
                                payload
                        )
                )
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ admin panel manager registered."
        );
    }

    /**
     * Обрабатывает все действия панели.
     */
    private static void handleAction(
            ServerPlayer player,
            AdminPanelActionPayload payload
    ) {

        try {

            MinecraftServer server = player.level().getServer();

            if (server == null) {
                return;
            }

            CommandSourceStack source =
                    player.createCommandSourceStack();

            boolean isAdmin =
                    server.isSingleplayerOwner(player.nameAndId())
                            || server.getPlayerList().isOp(player.nameAndId());

            if (!isAdmin) {

                sendState(
                        player,
                        false,
                        "Для доступа к панели требуются права оператора."
                );

                return;
            }

            String action = payload.action();

            ServerLevel level = server.overworld();

            /*
             * Запрос состояния панели.
             */
            if ("status".equals(action)) {

                if (containsOneBlockMarker(level)) {

                    OneBlockState state =
                            OneBlockState.get(level);

                    ensureModeObjective(
                            source,
                            level,
                            state
                    );
                }

                sendState(
                        player,
                        true,
                        "Административная панель готова."
                );

                return;
            }

            /*
             * Кик игрока не требует наличия маркера One Block.
             */
            if ("kick".equals(action)) {

                kickPlayer(
                        player,
                        payload.target()
                );

                return;
            }

            /*
             * Остальные действия работают только в мире One Block+.
             */
            if (!containsOneBlockMarker(level)) {

                sendState(
                        player,
                        true,
                        "В этом мире не найден активный One Block."
                );

                return;
            }

            OneBlockState state =
                    OneBlockState.get(level);

            ensureModeObjective(
                    source,
                    level,
                    state
            );

            switch (action) {

                case "start" -> {

                    setMode(
                            source,
                            state,
                            OneBlockState.MODE_RUNNING
                    );

                    sendState(
                            player,
                            true,
                            "Режим запущен."
                    );
                }

                case "pause" -> {

                    setMode(
                            source,
                            state,
                            OneBlockState.MODE_PAUSED
                    );

                    sendState(
                            player,
                            true,
                            "Режим приостановлен. Прогресс сохранён."
                    );
                }

                case "stop" -> {

                    setMode(
                            source,
                            state,
                            OneBlockState.MODE_STOPPED
                    );

                    sendState(
                            player,
                            true,
                            "Режим остановлен. Прогресс сохранён."
                    );
                }

                case "next" -> changePhase(
                        player,
                        source,
                        level,
                        state,
                        true
                );

                case "previous" -> changePhase(
                        player,
                        source,
                        level,
                        state,
                        false
                );

                case "toggle_blocks_hud" -> {

                    boolean enabled =
                            !state.isBlockCounterVisible();

                    state.setBlockCounterVisible(enabled);

                    /*
                     * Убираем уже отображённый текст сразу,
                     * не дожидаясь следующего обновления HUD.
                     */
                    if (!enabled) {

                        for (ServerPlayer onlinePlayer : level.players()) {
                            onlinePlayer.sendOverlayMessage(
                                    Component.empty()
                            );
                        }
                    }

                    sendState(
                            player,
                            true,
                            enabled
                                    ? "Отображение счётчика блоков включено."
                                    : "Отображение счётчика блоков отключено."
                    );
                }

                case "toggle_command_feedback" -> {

                    boolean enabled =
                            !state.isCommandFeedbackEnabled();

                    state.setCommandFeedbackEnabled(enabled);

                    /*
                     * Управляем сообщениями о выполнении команд
                     * и функций в игровом чате.
                     */
                    runCommand(
                            source,
                            "gamerule minecraft:send_command_feedback "
                                    + enabled
                    );

                    sendState(
                            player,
                            true,
                            enabled
                                    ? "Отладка выполнения команд включена."
                                    : "Отладка выполнения команд отключена."
                    );
                }

                case "restart" -> restartMode(
                        player,
                        server
                );

                default -> sendState(
                        player,
                        true,
                        "Неизвестное действие."
                );
            }

        } catch (RuntimeException exception) {

            OneBlockPlus.LOGGER.error(
                    "Failed to process admin panel action: {}",
                    payload.action(),
                    exception
            );

            sendState(
                    player,
                    true,
                    "Не удалось выполнить действие. Проверь журнал игры."
            );
        }
    }

    /**
     * Устанавливает состояние режима.
     */
    private static void setMode(
            CommandSourceStack source,
            OneBlockState state,
            int mode
    ) {

        state.setModeStatus(mode);

        int scoreboardValue =
                mode == OneBlockState.MODE_RUNNING ? 1 : 0;

        runCommand(
                source,
                "scoreboard players set "
                        + MODE_PLAYER
                        + " "
                        + MODE_OBJECTIVE
                        + " "
                        + scoreboardValue
        );
    }

    /**
     * Подготавливает scoreboard режима.
     */
    private static void ensureModeObjective(
            CommandSourceStack source,
            ServerLevel level,
            OneBlockState state
    ) {

        Scoreboard scoreboard = level.getScoreboard();

        if (scoreboard.getObjective(MODE_OBJECTIVE) == null) {

            runCommand(
                    source,
                    "scoreboard objectives add "
                            + MODE_OBJECTIVE
                            + " dummy"
            );
        }

        int initialValue =
                state.isModeRunning() ? 1 : 0;

        runCommand(
                source,
                "execute unless score "
                        + MODE_PLAYER
                        + " "
                        + MODE_OBJECTIVE
                        + " matches -2147483648..2147483647 run scoreboard players set "
                        + MODE_PLAYER
                        + " "
                        + MODE_OBJECTIVE
                        + " "
                        + initialValue
        );
    }

    /**
     * Переключает фазу.
     */
    private static void changePhase(
            ServerPlayer player,
            CommandSourceStack source,
            ServerLevel level,
            OneBlockState state,
            boolean next
    ) {

        Entity marker = findBlockMarker(level);

        if (marker == null) {

            sendState(
                    player,
                    true,
                    "Не найден маркер бесконечного блока."
            );

            return;
        }

        int currentCounter = getCounter(
                level,
                marker,
                state
        );

        int currentPhase =
                getCurrentPhaseIndex(currentCounter);

        int targetPhase = next
                ? currentPhase + 1
                : currentPhase - 1;

        if (targetPhase < 0) {

            sendState(
                    player,
                    true,
                    "Это уже первая фаза."
            );

            return;
        }

        if (targetPhase >= PHASE_START_COUNTERS.length) {

            sendState(
                    player,
                    true,
                    "Это уже последняя доступная фаза."
            );

            return;
        }

        int targetCounter =
                PHASE_START_COUNTERS[targetPhase];

        setPhaseCounter(
                source,
                state,
                targetCounter
        );

        String message = next
                ? "Выполнен переход на следующую фазу."
                : "Выполнен переход на предыдущую фазу.";

        sendState(
                player,
                true,
                message
        );
    }

    /**
     * Определяет текущую фазу по счётчику.
     */
    private static int getCurrentPhaseIndex(int counter) {

        int result = 0;

        for (int i = 0; i < PHASE_START_COUNTERS.length; i++) {

            if (counter >= PHASE_START_COUNTERS[i]) {
                result = i;
            } else {
                break;
            }
        }

        return result;
    }

    /**
     * Получает актуальное значение счётчика блока.
     */
    private static int getCounter(
            ServerLevel level,
            Entity marker,
            OneBlockState state
    ) {

        Objective objective =
                level.getScoreboard().getObjective(
                        COUNTER_OBJECTIVE
                );

        if (objective == null) {
            return state.getBlockCounter();
        }

        ReadOnlyScoreInfo score =
                level.getScoreboard().getPlayerScoreInfo(
                        marker,
                        objective
                );

        return score == null
                ? state.getBlockCounter()
                : score.value();
    }

    /**
     * Переводит режим на указанное значение счётчика.
     */
    private static void setPhaseCounter(
            CommandSourceStack source,
            OneBlockState state,
            int counter
    ) {

        runCommand(
                source,
                "function ija-one-block:generated/helper/45 {score:"
                        + counter
                        + "}"
        );

        state.setBlockCounter(counter);

        state.setUpgradeSecondsLeft(0);

        state.setUpgradeSecondClock(0);
    }

    /**
     * Выполняет полный перезапуск карты.
     */
    private static void restartMode(
            ServerPlayer player,
            MinecraftServer server
    ) {

        if (server.isDedicatedServer()
                || !server.isSingleplayer()) {

            sendState(
                    player,
                    true,
                    "Полный рестарт карты доступен только в одиночном мире."
            );

            return;
        }

        sendState(
                player,
                true,
                "Подготовка полного рестарта. Мир будет закрыт. После возвращения в меню открой его снова."
        );

        boolean scheduled =
                OneBlockWorldInstaller.requestFullRestart(server);

        if (!scheduled) {

            sendState(
                    player,
                    true,
                    "Не удалось запустить полный рестарт. Мир не был изменён."
            );
        }
    }

    /**
     * Отключает выбранного игрока.
     */
    private static void kickPlayer(
            ServerPlayer admin,
            String targetName
    ) {

        if (targetName == null || targetName.isBlank()) {

            sendState(
                    admin,
                    true,
                    "Игрок не выбран."
            );

            return;
        }

        MinecraftServer server = admin.level().getServer();

        if (server == null) {
            return;
        }

        ServerPlayer target =
                server.getPlayerList().getPlayerByName(
                        targetName.trim()
                );

        if (target == null) {

            sendState(
                    admin,
                    true,
                    "Игрок не найден или уже вышел."
            );

            return;
        }

        target.connection.disconnect(
                Component.literal(
                        "Kicked by a One Block+ administrator."
                )
        );

        sendState(
                admin,
                true,
                "Игрок " + targetName + " отключён."
        );
    }

    /**
     * Находит маркер бесконечного блока.
     */
    private static Entity findBlockMarker(ServerLevel level) {

        for (Entity entity : level.getAllEntities()) {

            if (entity == null) {
                continue;
            }

            if (entity.getType() == EntityType.MARKER
                    && entity.entityTags().contains(BLOCK_TAG)) {

                return entity;
            }
        }

        return null;
    }

    private static boolean containsOneBlockMarker(
            ServerLevel level
    ) {
        return findBlockMarker(level) != null;
    }

    /**
     * Отправляет состояние панели клиенту.
     */
    private static void sendState(
            ServerPlayer player,
            boolean authorized,
            String message
    ) {

        MinecraftServer server = player.level().getServer();

        if (server == null) {
            return;
        }

        ServerLevel level = server.overworld();

        boolean oneBlockWorld =
                containsOneBlockMarker(level);

        int mode = MODE_UNAVAILABLE;

        boolean blockCounterVisible = false;
        boolean commandFeedbackEnabled = true;

        if (oneBlockWorld) {

            OneBlockState state =
                    OneBlockState.get(level);

            mode = state.getModeStatus();

            blockCounterVisible =
                    state.isBlockCounterVisible();

            commandFeedbackEnabled =
                    state.isCommandFeedbackEnabled();
        }

        List<String> onlinePlayers =
                server.getPlayerList()
                        .getPlayers()
                        .stream()
                        .map(p -> p.getGameProfile().name())
                        .sorted(Comparator.naturalOrder())
                        .toList();

        String players = String.join(
                ",",
                onlinePlayers
        );

        ServerPlayNetworking.send(
                player,
                new AdminPanelStatePayload(
                        authorized,
                        mode,
                        players,
                        message == null ? "" : message,
                        blockCounterVisible,
                        commandFeedbackEnabled
                )
        );
    }

    /**
     * Выполняет команду от имени администратора.
     */
    private static void runCommand(
            CommandSourceStack source,
            String command
    ) {

        source.getServer()
                .getCommands()
                .performPrefixedCommand(
                        source,
                        command
                );
    }
}
