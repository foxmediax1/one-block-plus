
package net.foxmediax.oneblockplus.client;

import com.sighs.apricityui.event.Event;
import com.sighs.apricityui.init.Document;
import com.sighs.apricityui.init.Element;
import com.sighs.apricityui.screen.ApricityScreen;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;

import net.foxmediax.oneblockplus.network.AdminPanelActionPayload;
import net.foxmediax.oneblockplus.network.AdminPanelStatePayload;

public final class AdminPanelScreen extends ApricityScreen {

    private static final String HTML_PATH =
            "screens/admin_panel.html";

    private static final int MODE_UNAVAILABLE = -2;

    private boolean authorized;

    private int mode = MODE_UNAVAILABLE;

    private String players = "";

    private String message = "Подключение к серверу...";

    private boolean blockCounterVisible = false;

    private boolean commandFeedbackEnabled = true;

    private boolean kickDialogOpen;

    private boolean restartDialogOpen;

    private Document boundDocument;

    private long boundGeneration = -1L;

    public AdminPanelScreen() {

        super(HTML_PATH);

        /*
         * Не останавливаем интегрированный сервер,
         * пока открыта панель управления.
         */
        setPauseGame(false);

        setShowDefaultBackground(false);
    }

    @Override
    protected void init() {

        super.init();

        bindDocumentEvents();

        updateDocument();

        requestServerState();
    }

    @Override
    public void tick() {

        super.tick();

        boolean documentRefreshed =
                bindDocumentEvents();

        if (documentRefreshed) {
            updateDocument();
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    /**
     * Подключает обработчики событий к текущему DOM.
     */
    private boolean bindDocumentEvents() {

        Document document = getLinkedDocument();

        if (document == null || !document.isActive()) {
            return false;
        }

        long generation =
                document.getRefreshGeneration();

        if (boundDocument == document
                && boundGeneration == generation) {

            return false;
        }

        Element closeButton =
                document.getElementById("close-button");

        Element startButton =
                document.getElementById("action-start");

        Element pauseButton =
                document.getElementById("action-pause");

        Element stopButton =
                document.getElementById("action-stop");

        Element previousButton =
                document.getElementById("action-previous");

        Element nextButton =
                document.getElementById("action-next");

        Element kickButton =
                document.getElementById("action-kick");

        Element restartButton =
                document.getElementById("action-restart");

        Element blockCounterToggle =
                document.getElementById("toggle-block-counter");

        Element commandFeedbackToggle =
                document.getElementById("toggle-command-feedback");

        Element kickCloseHeader =
                document.getElementById("kick-close-header");

        Element kickCloseFooter =
                document.getElementById("kick-close-footer");

        Element kickRefresh =
                document.getElementById("kick-refresh");

        Element restartConfirm =
                document.getElementById("restart-confirm");

        Element restartCancel =
                document.getElementById("restart-cancel");

        if (closeButton == null
                || startButton == null
                || pauseButton == null
                || stopButton == null
                || previousButton == null
                || nextButton == null
                || kickButton == null
                || restartButton == null
                || blockCounterToggle == null
                || commandFeedbackToggle == null
                || kickCloseHeader == null
                || kickCloseFooter == null
                || kickRefresh == null
                || restartConfirm == null
                || restartCancel == null) {

            return false;
        }

        closeButton.addEventListener(
                "click",
                this::handleClose
        );

        startButton.addEventListener(
                "click",
                event -> sendAction(event, "start", "")
        );

        pauseButton.addEventListener(
                "click",
                event -> sendAction(event, "pause", "")
        );

        stopButton.addEventListener(
                "click",
                event -> sendAction(event, "stop", "")
        );

        previousButton.addEventListener(
                "click",
                event -> sendAction(event, "previous", "")
        );

        nextButton.addEventListener(
                "click",
                event -> sendAction(event, "next", "")
        );

        kickButton.addEventListener(
                "click",
                this::handleKickOpen
        );

        restartButton.addEventListener(
                "click",
                this::handleRestartOpen
        );

        blockCounterToggle.addEventListener(
                "click",
                event -> sendAction(
                        event,
                        "toggle_blocks_hud",
                        ""
                )
        );

        commandFeedbackToggle.addEventListener(
                "click",
                event -> sendAction(
                        event,
                        "toggle_command_feedback",
                        ""
                )
        );

        kickCloseHeader.addEventListener(
                "click",
                this::handleKickClose
        );

        kickCloseFooter.addEventListener(
                "click",
                this::handleKickClose
        );

        kickRefresh.addEventListener(
                "click",
                event -> sendAction(event, "status", "")
        );

        restartConfirm.addEventListener(
                "click",
                this::handleRestartConfirm
        );

        restartCancel.addEventListener(
                "click",
                this::handleRestartCancel
        );

        boundDocument = document;

        boundGeneration = generation;

        return true;
    }

    /**
     * Обновляет данные, полученные от сервера.
     */
    public void updateServerState(
            AdminPanelStatePayload payload
    ) {

        authorized = payload.authorized();

        mode = payload.mode();

        players = payload.players();

        message = payload.message();

        blockCounterVisible =
                payload.blockCounterVisible();

        commandFeedbackEnabled =
                payload.commandFeedbackEnabled();

        updateDocument();
    }

    /**
     * Отправляет запрос состояния сервера.
     */
    private void requestServerState() {

        sendAction(
                null,
                "status",
                ""
        );
    }

    /**
     * Отправляет административное действие.
     */
    private void sendAction(
            Event event,
            String action,
            String target
    ) {

        if (event != null) {
            event.preventDefault();
        }

        Minecraft minecraft =
                Minecraft.getInstance();

        if (minecraft.getConnection() == null) {

            message = "Нет соединения с сервером.";

            updateDocument();

            return;
        }

        if (!action.equals("status") && !authorized) {
            return;
        }

        ClientPlayNetworking.send(
                new AdminPanelActionPayload(
                        action,
                        target == null ? "" : target
                )
        );

        if (!action.equals("status")) {

            message = "Отправлена команда: " + action;

            updateDocument();
        }
    }

    /**
     * Закрывает административную панель.
     */
    private void handleClose(Event event) {

        event.preventDefault();

        Minecraft.getInstance().setScreen(null);
    }

    /**
     * Открывает список игроков.
     */
    private void handleKickOpen(Event event) {

        event.preventDefault();

        if (!authorized) {
            return;
        }

        kickDialogOpen = true;

        restartDialogOpen = false;

        updateDocument();

        requestServerState();
    }

    /**
     * Закрывает список игроков.
     */
    private void handleKickClose(Event event) {

        event.preventDefault();

        kickDialogOpen = false;

        updateDocument();
    }

    /**
     * Открывает подтверждение перезапуска.
     */
    private void handleRestartOpen(Event event) {

        event.preventDefault();

        if (!authorized) {
            return;
        }

        kickDialogOpen = false;

        restartDialogOpen = true;

        updateDocument();
    }

    /**
     * Подтверждает перезапуск режима.
     */
    private void handleRestartConfirm(Event event) {

        event.preventDefault();

        if (!authorized) {
            return;
        }

        restartDialogOpen = false;

        sendAction(
                null,
                "restart",
                ""
        );
    }

    /**
     * Отменяет перезапуск.
     */
    private void handleRestartCancel(Event event) {

        event.preventDefault();

        restartDialogOpen = false;

        updateDocument();
    }

    /**
     * Обновляет интерфейс.
     */
    private void updateDocument() {

        Document document = getLinkedDocument();

        if (document == null || !document.isActive()) {
            return;
        }

        /*
         * Статус режима.
         */
        setText(
                document,
                "mode-status",
                getModeLabel()
        );

        setText(
                document,
                "status-message",
                message
        );

        Element status =
                document.getElementById("mode-status");

        if (status != null) {

            String statusClass = "mode-status";

            if (!authorized) {

                statusClass += " denied";

            } else if (mode == 1) {

                statusClass += " running";

            } else if (mode == 0) {

                statusClass += " paused";

            } else if (mode == -1) {

                statusClass += " stopped";
            }

            status.setAttribute(
                    "class",
                    statusClass
            );
        }

        /*
         * Блокируем действия, если нет прав оператора.
         */
        String[] actionButtons = {
                "action-start",
                "action-pause",
                "action-stop",
                "action-previous",
                "action-next",
                "action-kick",
                "action-restart"
        };

        for (String id : actionButtons) {

            Element button =
                    document.getElementById(id);

            if (button == null) {
                continue;
            }

            if (authorized) {

                button.removeAttribute("disabled");

            } else {

                button.setAttribute("disabled", "");
            }
        }

        /*
         * Переключатели настроек.
         *
         * Они доступны только администраторам
         * в активном One Block+ мире.
         */
        boolean settingsAvailable =
                authorized && mode != MODE_UNAVAILABLE;

        updateToggle(
                document,
                "toggle-block-counter",
                "block-counter-toggle-state",
                blockCounterVisible,
                settingsAvailable
        );

        updateToggle(
                document,
                "toggle-command-feedback",
                "command-feedback-toggle-state",
                commandFeedbackEnabled,
                settingsAvailable
        );

        /*
         * Состояние окон.
         */
        Element kickDialog =
                document.getElementById("kick-dialog");

        if (kickDialog != null) {

            kickDialog.setAttribute(
                    "class",
                    kickDialogOpen
                            ? "dialog-overlay open"
                            : "dialog-overlay"
            );
        }

        Element restartDialog =
                document.getElementById("restart-dialog");

        if (restartDialog != null) {

            restartDialog.setAttribute(
                    "class",
                    restartDialogOpen
                            ? "dialog-overlay open"
                            : "dialog-overlay"
            );
        }

        updatePlayerList(document);
    }

    /**
     * Обновляет внешний вид и доступность тумблера.
     */
    private void updateToggle(
            Document document,
            String buttonId,
            String stateId,
            boolean enabled,
            boolean available
    ) {

        Element button =
                document.getElementById(buttonId);

        if (button != null) {

            button.setAttribute(
                    "class",
                    enabled
                            ? "setting-toggle on"
                            : "setting-toggle off"
            );

            if (available) {

                button.removeAttribute("disabled");

            } else {

                button.setAttribute("disabled", "");
            }
        }

        setText(
                document,
                stateId,
                enabled ? "ВКЛ" : "ВЫКЛ"
        );
    }

    /**
     * Создаёт кнопки игроков в окне кика.
     */
    private void updatePlayerList(Document document) {

        Element playerList =
                document.getElementById("player-list");

        if (playerList == null) {
            return;
        }

        playerList.setTextContent("");

        if (!authorized) {

            playerList.setTextContent(
                    "Недостаточно прав."
            );

            return;
        }

        if (players == null || players.isBlank()) {

            playerList.setTextContent(
                    "Нет игроков в сети."
            );

            return;
        }

        String[] names = players.split(",");

        boolean foundPlayer = false;

        for (String value : names) {

            String playerName = value.trim();

            if (playerName.isEmpty()) {
                continue;
            }

            foundPlayer = true;

            Element playerButton =
                    document.createElement("button");

            playerButton.setAttribute(
                    "class",
                    "player-entry"
            );

            playerButton.setAttribute(
                    "type",
                    "button"
            );

            playerButton.setAttribute(
                    "title",
                    "Отключить " + playerName
            );

            playerButton.setTextContent(
                    playerName
            );

            playerButton.addEventListener(
                    "click",
                    event -> {

                        event.preventDefault();

                        kickDialogOpen = false;

                        sendAction(
                                null,
                                "kick",
                                playerName
                        );
                    }
            );

            playerList.appendChild(
                    playerButton
            );
        }

        if (!foundPlayer) {

            playerList.setTextContent(
                    "Нет игроков в сети."
            );
        }
    }

    /**
     * Текст статуса режима.
     */
    private String getModeLabel() {

        if (!authorized) {
            return "ACCESS DENIED";
        }

        return switch (mode) {

            case 1 -> "● РЕЖИМ ЗАПУЩЕН";

            case 0 -> "Ⅱ РЕЖИМ НА ПАУЗЕ";

            case -1 -> "■ РЕЖИМ ОСТАНОВЛЕН";

            case MODE_UNAVAILABLE -> "ONE BLOCK НЕ НАЙДЕН";

            default -> "СОСТОЯНИЕ НЕИЗВЕСТНО";
        };
    }

    private void setText(
            Document document,
            String id,
            String value
    ) {

        Element element =
                document.getElementById(id);

        if (element != null) {
            element.setTextContent(value);
        }
    }
}
