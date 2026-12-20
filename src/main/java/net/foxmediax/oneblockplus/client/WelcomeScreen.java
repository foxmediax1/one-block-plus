package net.foxmediax.oneblockplus.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;

import net.foxmediax.oneblockplus.network.WelcomeProgressPayload;

import java.net.URI;
import java.util.List;
import java.util.Locale;

public final class WelcomeScreen extends Screen {

    private static final String YOUTUBE_URL =
            "https://www.youtube.com/@FoxMediaX_prod";

    private static final int APPEAR_DELAY_MS = 5000;
    private static final int FINISH_DELAY_MS = 700;

    private static final int MAX_STEP = 10;

    private static final int PANEL_BACKGROUND = 0xF0101624;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int LIGHT_TEXT = 0xFFE5E9F0;
    private static final int MUTED_TEXT = 0xFFADB7C5;
    private static final int GOLD = 0xFFFFD879;
    private static final int LINK_COLOR = 0xFF83D8FF;

    private int progress;
    private String language;

    private final long openedAt;

    private boolean pending;
    private long completedAt = -1L;

    private int buttonLeft;
    private int buttonTop;
    private int buttonRight;
    private int buttonBottom;

    private int linkLeft;
    private int linkTop;
    private int linkRight;
    private int linkBottom;

    public WelcomeScreen(
            int initialStep,
            String language
    ) {

        super(Component.literal("One Block+"));

        this.progress = Math.max(
                0,
                Math.min(MAX_STEP, initialStep)
        );

        this.language = language == null
                ? "auto"
                : language;

        this.openedAt = System.currentTimeMillis();
    }

    /**
     * Экран блокирует управление и ставит одиночную игру на паузу.
     */
    @Override
    public boolean isPauseScreen() {
        return true;
    }

    /**
     * Запрещаем закрывать приветствие клавишей Escape.
     */
    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void onClose() {
        // Закрытие разрешается только после подтверждения 10/10.
    }

    /**
     * Получаем подтверждённый сервером прогресс.
     */
    public void updateProgress(
            int newProgress,
            String newLanguage
    ) {

        progress = Math.max(
                0,
                Math.min(MAX_STEP, newProgress)
        );

        language = newLanguage == null
                ? language
                : newLanguage;

        pending = false;

        if (progress == MAX_STEP) {

            if (completedAt < 0L) {
                completedAt = System.currentTimeMillis();
            }

        } else {

            completedAt = -1L;
        }
    }

    @Override
    public void tick() {

        super.tick();

        if (progress == MAX_STEP
                && completedAt >= 0L
                && System.currentTimeMillis() - completedAt >= FINISH_DELAY_MS) {

            Minecraft.getInstance().setScreen(null);
        }
    }

    /**
     * Фон блокирует обзор и управление в течение приветствия.
     */
    @Override
    public void extractBackground(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        graphics.fill(
                0,
                0,
                width,
                height,
                0xEF080C13
        );
    }

    @Override
    public void extractRenderState(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        super.extractRenderState(
                graphics,
                mouseX,
                mouseY,
                partialTick
        );

        if (!welcomeVisible()) {

            graphics.centeredText(
                    font,
                    loadingText(),
                    width / 2,
                    height / 2,
                    MUTED_TEXT
            );

            return;
        }

        drawPanel(
                graphics,
                mouseX,
                mouseY
        );
    }

    private boolean welcomeVisible() {

        return System.currentTimeMillis() - openedAt
                >= APPEAR_DELAY_MS;
    }

    /**
     * Полная отрисовка приветственного окна.
     */
    private void drawPanel(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY
    ) {

        int panelWidth = Math.min(
                860,
                width - 32
        );

        int panelHeight = Math.min(
                620,
                height - 24
        );

        int panelX = (width - panelWidth) / 2;
        int panelY = (height - panelHeight) / 2;

        /*
         * Основная поверхность.
         */
        graphics.fill(
                panelX,
                panelY,
                panelX + panelWidth,
                panelY + panelHeight,
                PANEL_BACKGROUND
        );

        /*
         * Двойная белая рамка.
         */
        graphics.outline(
                panelX,
                panelY,
                panelWidth,
                panelHeight,
                WHITE
        );

        graphics.outline(
                panelX + 5,
                panelY + 5,
                panelWidth - 10,
                panelHeight - 10,
                0xFF8995A5
        );

        /*
         * Декоративные штрихи сверху и снизу.
         */
        drawDashLine(
                graphics,
                panelX + 24,
                panelY + 12,
                panelWidth - 48
        );

        drawDashLine(
                graphics,
                panelX + 24,
                panelY + panelHeight - 13,
                panelWidth - 48
        );

        /*
         * Заголовок.
         */
        graphics.centeredText(
                font,
                titleText(),
                width / 2,
                panelY + 24,
                MUTED_TEXT
        );

        graphics.horizontalLine(
                panelX + 28,
                panelX + panelWidth - 28,
                panelY + 52,
                0xFFB8C2D0
        );

        /*
         * Содержимое.
         */
        int bodyX = panelX + 38;
        int bodyWidth = panelWidth - 76;

        int y = panelY + 70;

        y = drawWrapped(
                graphics,
                welcomeHeading(),
                bodyX,
                y,
                bodyWidth,
                GOLD,
                true
        );

        y += 7;

        y = drawWrapped(
                graphics,
                paragraphOne(),
                bodyX,
                y,
                bodyWidth,
                LIGHT_TEXT,
                false
        );

        y += 6;

        y = drawWrapped(
                graphics,
                paragraphTwo(),
                bodyX,
                y,
                bodyWidth,
                MUTED_TEXT,
                false
        );

        y += 9;

        graphics.text(
                font,
                featuresHeading(),
                bodyX,
                y,
                GOLD
        );

        y += 13;

        for (String feature : features()) {

            graphics.text(
                    font,
                    feature,
                    bodyX + 8,
                    y,
                    LIGHT_TEXT
            );

            y += 12;
        }

        y += 6;

        graphics.centeredText(
                font,
                authorHeading(),
                width / 2,
                y,
                MUTED_TEXT
        );

        y += 13;

        /*
         * Ссылка FoxMediaX.
         */
        String authorLink = "FoxMediaX — YouTube";

        int linkWidth = font.width(authorLink);

        linkLeft = width / 2 - linkWidth / 2;
        linkTop = y;
        linkRight = linkLeft + linkWidth;
        linkBottom = y + font.lineHeight;

        boolean hoveringLink =
                mouseX >= linkLeft
                        && mouseX <= linkRight
                        && mouseY >= linkTop
                        && mouseY <= linkBottom;

        graphics.text(
                font,
                Component.literal(authorLink)
                        .withStyle(
                                Style.EMPTY
                                        .withUnderlined(true)
                        ),
                linkLeft,
                y,
                hoveringLink
                        ? WHITE
                        : LINK_COLOR
        );

        /*
         * Разделитель перед кнопкой.
         */
        int separatorY =
                panelY + panelHeight - 91;

        drawDashLine(
                graphics,
                panelX + 40,
                separatorY,
                panelWidth - 80
        );

        /*
         * Кнопка.
         */
        int buttonWidth = Math.min(
                310,
                panelWidth - 100
        );

        int buttonHeight = 38;

        buttonLeft = width / 2 - buttonWidth / 2;
        buttonRight = buttonLeft + buttonWidth;

        buttonTop = panelY + panelHeight - 70;
        buttonBottom = buttonTop + buttonHeight;

        boolean hoveringButton =
                mouseX >= buttonLeft
                        && mouseX <= buttonRight
                        && mouseY >= buttonTop
                        && mouseY <= buttonBottom;

        int buttonColor;

        if (pending) {

            buttonColor = 0xFF323B49;

        } else if (hoveringButton) {

            buttonColor = 0xFF34445A;

        } else {

            buttonColor = 0xFF263344;
        }

        graphics.fill(
                buttonLeft,
                buttonTop,
                buttonRight,
                buttonBottom,
                buttonColor
        );

        graphics.outline(
                buttonLeft,
                buttonTop,
                buttonWidth,
                buttonHeight,
                WHITE
        );

        graphics.centeredText(
                font,
                buttonText(),
                width / 2,
                buttonTop + 14,
                WHITE
        );
    }

    /**
     * Рисует короткие декоративные штрихи.
     */
    private void drawDashLine(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int lineWidth
    ) {

        int end = x + lineWidth;

        for (int currentX = x;
             currentX < end;
             currentX += 13) {

            graphics.fill(
                    currentX,
                    y,
                    Math.min(currentX + 7, end),
                    y + 2,
                    WHITE
            );
        }
    }

    /**
     * Рисует текст с переносом по ширине.
     */
    private int drawWrapped(
            GuiGraphicsExtractor graphics,
            String text,
            int x,
            int y,
            int maxWidth,
            int color,
            boolean centered
    ) {

        List<FormattedCharSequence> lines =
                font.split(
                        Component.literal(text),
                        maxWidth
                );

        for (FormattedCharSequence line : lines) {

            if (centered) {

                graphics.centeredText(
                        font,
                        line,
                        width / 2,
                        y,
                        color
                );

            } else {

                graphics.text(
                        font,
                        line,
                        x,
                        y,
                        color
                );
            }

            y += 12;
        }

        return y;
    }

    /**
     * Обрабатывает клики только по ссылке и кнопке.
     * Остальные действия мыши поглощаются экраном.
     */
    @Override
    public boolean mouseClicked(
            MouseButtonEvent event,
            boolean doubleClick
    ) {

        if (event.button() != 0 || !welcomeVisible()) {
            return true;
        }

        int mouseX = (int) event.x();
        int mouseY = (int) event.y();

        /*
         * Открытие YouTube.
         */
        if (mouseX >= linkLeft
                && mouseX <= linkRight
                && mouseY >= linkTop
                && mouseY <= linkBottom) {

            try {

                Util.getPlatform().openUri(
                        URI.create(YOUTUBE_URL)
                );

            } catch (RuntimeException exception) {

                // Не закрываем экран, если браузер не открылся.
            }

            return true;
        }

        /*
         * Нажатие «Начать игру» или следующий шаг.
         */
        if (mouseX >= buttonLeft
                && mouseX <= buttonRight
                && mouseY >= buttonTop
                && mouseY <= buttonBottom
                && !pending
                && progress < MAX_STEP) {

            int nextStep = progress + 1;

            /*
             * Оптимистично меняем надпись кнопки.
             * Сервер подтвердит шаг отдельным пакетом.
             */
            progress = nextStep;
            pending = true;

            ClientPlayNetworking.send(
                    new WelcomeProgressPayload(nextStep)
            );
        }

        return true;
    }

    /**
     * Блокируем клавиатурное управление до завершения приветствия.
     */
    @Override
    public boolean keyPressed(KeyEvent event) {
        return true;
    }

    /**
     * Заголовок меняется по языку мира.
     */
    private String titleText() {

        return switch (resolvedLanguage()) {
            case "cs" -> "Jeden blok+";
            case "da" -> "Én blok+";
            case "de" -> "Ein Block+";
            case "en" -> "One Block+";
            case "es" -> "Un Bloque+";
            case "fa" -> "یک بلوک+";
            case "fr" -> "Un Bloc+";
            case "he" -> "בלוק אחד+";
            case "hu" -> "Egy Blokk+";
            case "it" -> "Un Blocco+";
            case "ja" -> "ワンブロック+";
            case "ko" -> "원 블록+";
            case "nl" -> "Eén Blok+";
            case "pl" -> "Jeden Blok+";
            case "pt" -> "Um Bloco+";
            case "ru" -> "Один Блок+";
            case "sk" -> "Jeden Blok+";
            case "tr" -> "Tek Blok+";
            case "uk" -> "Один Блок+";
            case "zhs" -> "一个方块+";
            case "zht" -> "一個方塊+";
            default -> "One Block+";
        };
    }

    private String buttonText() {

        if (progress > 0) {
            return progress + "/10";
        }

        return switch (resolvedLanguage()) {
            case "cs" -> "Začít hru";
            case "da" -> "Start spillet";
            case "de" -> "Spiel starten";
            case "es" -> "Empezar a jugar";
            case "fa" -> "شروع بازی";
            case "fr" -> "Commencer";
            case "he" -> "התחל משחק";
            case "hu" -> "Játék indítása";
            case "it" -> "Inizia il gioco";
            case "ja" -> "ゲームを始める";
            case "ko" -> "게임 시작";
            case "nl" -> "Start spel";
            case "pl" -> "Rozpocznij grę";
            case "pt" -> "Começar jogo";
            case "ru" -> "Начать игру";
            case "sk" -> "Začať hru";
            case "tr" -> "Oyuna başla";
            case "uk" -> "Почати гру";
            case "zhs" -> "开始游戏";
            case "zht" -> "開始遊戲";
            default -> "Start game";
        };
    }

    private String welcomeHeading() {

        return isRussian()
                ? "Добро пожаловать на проект «Один Блок+»!"
                : "Welcome to the One Block+ project!";
    }

    private String paragraphOne() {

        return isRussian()
                ? "Один Блок+ — самостоятельный проект, вдохновлённый популярной картой «One Block in Minecraft» от IJAMinecraft."
                : "One Block+ is an independent project inspired by the popular map "
                + "“One Block in Minecraft” by IJAMinecraft.";
    }

    private String paragraphTwo() {

        return isRussian()
                ? "Проект развивается как отдельная реализация: со своими механиками, сюжетом и игровыми решениями. Это не официальная версия оригинальной карты и не представляет её первоначального автора."
                : "It is developed as a separate experience with its own mechanics, story, "
                + "and gameplay features. It is not an official release of the original map "
                + "and is not affiliated with its creator.";
    }

    private String featuresHeading() {

        return isRussian()
                ? "Что вас ждёт:"
                : "What awaits you:";
    }

    private String[] features() {

        if (isRussian()) {

            return new String[]{
                    "1. Крутые приключения",
                    "2. Сюжет",
                    "3. Интересные механики",
                    "4. Улучшенное ощущение от игры и многое другое"
            };
        }

        return new String[]{
                "1. Exciting adventures",
                "2. A story",
                "3. Interesting mechanics",
                "4. An improved gameplay experience and much more"
        };
    }

    private String authorHeading() {

        return isRussian()
                ? "Автор проекта:"
                : "Project creator:";
    }

    private String loadingText() {

        return isRussian()
                ? "Подготовка..."
                : "Preparing...";
    }

    private boolean isRussian() {
        return "ru".equals(resolvedLanguage());
    }

    /**
     * Язык datapack имеет приоритет.
     * Для auto используется язык самого Minecraft.
     */
    private String resolvedLanguage() {

        String code = language.toLowerCase(Locale.ROOT);

        if (code.equals("auto")) {

            code = Minecraft.getInstance()
                    .getLanguageManager()
                    .getSelected()
                    .toLowerCase(Locale.ROOT);
        }

        if (code.equals("zh_cn")
                || code.equals("zh_sg")) {

            return "zhs";
        }

        if (code.equals("zh_tw")
                || code.equals("zh_hk")
                || code.equals("zh_mo")) {

            return "zht";
        }

        int separator = code.indexOf('_');

        if (separator >= 0) {
            code = code.substring(0, separator);
        }

        return code;
    }
}