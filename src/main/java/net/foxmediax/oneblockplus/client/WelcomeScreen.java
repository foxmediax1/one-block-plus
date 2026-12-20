
package net.foxmediax.oneblockplus.client;

import com.sighs.apricityui.event.Event;
import com.sighs.apricityui.init.Document;
import com.sighs.apricityui.init.Element;
import com.sighs.apricityui.screen.ApricityScreen;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

import net.foxmediax.oneblockplus.network.WelcomeProgressPayload;

import java.net.URI;
import java.util.Locale;

public final class WelcomeScreen extends ApricityScreen {

    private static final String HTML_PATH =
            "screens/welcome.html";

    private static final String YOUTUBE_URL =
            "https://www.youtube.com/@FoxMediaX_prod";

    private static final int MAX_STEP = 10;

    /*
     * Значения соответствуют существующим языкам datapack.
     *
     * auto = 32
     * cs   = 33
     * ...
     * zht  = 53
     */
    private static final int LANGUAGE_TRIGGER_BASE = 32;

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

    private static final long FINISH_DELAY_MS = 700L;

    private int progress;

    private String language;

    private boolean ready = true;

    private boolean pending = false;

    private boolean languageMenuOpen = false;

    private long completedAt = -1L;

    /*
     * Документ и поколение DOM,
     * к которым подключены обработчики.
     */
    private Document boundDocument;

    private long boundGeneration = -1L;

    public WelcomeScreen(
            int initialStep,
            String language
    ) {

        super(HTML_PATH);

        this.progress = Math.max(
                0,
                Math.min(MAX_STEP, initialStep)
        );

        this.language = language == null
                ? "auto"
                : language;

        setPauseGame(true);

        setShowDefaultBackground(false);

        if (progress >= MAX_STEP) {
            completedAt = System.currentTimeMillis();
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    protected void init() {

        super.init();

        bindDocumentEvents();

        updateDocument();
    }

    /**
     * Проверяет обновление HTML-документа.
     *
     * После Hot Reload восстанавливает состояние
     * интерфейса и повторно подключает события.
     */
    @Override
    public void tick() {

        super.tick();

        boolean documentRefreshed = bindDocumentEvents();

        if (documentRefreshed) {
            updateDocument();
        }

        /*
         * После подтверждения сервером шага 10/10
         * закрываем приветственное окно.
         */
        if (completedAt >= 0L
                && System.currentTimeMillis() - completedAt
                >= FINISH_DELAY_MS) {

            Minecraft minecraft = Minecraft.getInstance();

            if (minecraft.screen == this) {
                minecraft.setScreen(null);
            }
        }
    }

    /**
     * Подключает обработчики событий к текущему DOM.
     *
     * Возвращает true, если обнаружен и подключён
     * новый документ или новое поколение DOM.
     */
    private boolean bindDocumentEvents() {

        Document document = getLinkedDocument();

        if (document == null || !document.isActive()) {
            return false;
        }

        long generation = document.getRefreshGeneration();

        if (boundDocument == document
                && boundGeneration == generation) {

            return false;
        }

        Element continueButton =
                document.getElementById("continue-button");

        Element authorLink =
                document.getElementById("author-link");

        Element languageButton =
                document.getElementById("language-button");

        Element languageClose =
                document.getElementById("language-close");

        Element languageMenu =
                document.getElementById("language-menu");

        /*
         * Если документ ещё не загрузил необходимые
         * элементы, попробуем подключить события позже.
         */
        if (continueButton == null
                || authorLink == null
                || languageButton == null
                || languageClose == null
                || languageMenu == null) {

            return false;
        }

        /*
         * Основная кнопка приветствия.
         */
        continueButton.addEventListener(
                "click",
                this::handleContinue
        );

        /*
         * Ссылка на YouTube.
         */
        authorLink.addEventListener(
                "click",
                this::handleAuthorLink
        );

        /*
         * Открытие и закрытие меню языков.
         */
        languageButton.addEventListener(
                "click",
                this::handleLanguageToggle
        );

        languageClose.addEventListener(
                "click",
                this::handleLanguageClose
        );

        /*
         * Подключаем 22 кнопки выбора языка.
         *
         * Значения триггеров соответствуют datapack:
         * 32–53.
         */
        for (int i = 0; i < LANGUAGES.length; i++) {

            final String languageCode = LANGUAGES[i];

            final int triggerValue =
                    LANGUAGE_TRIGGER_BASE + i;

            Element languageOption =
                    document.getElementById(
                            "language-" + languageCode
                    );

            if (languageOption == null) {
                continue;
            }

            languageOption.addEventListener(
                    "click",
                    event -> handleLanguageSelection(
                            event,
                            languageCode,
                            triggerValue
                    )
            );
        }

        boundDocument = document;
        boundGeneration = generation;

        return true;
    }

    /**
     * Обработка нажатия кнопки приветствия.
     */
    private void handleContinue(Event event) {

        if (!ready || pending || progress >= MAX_STEP) {
            return;
        }

        int nextStep = progress + 1;

        progress = nextStep;

        pending = true;

        updateDocument();

        /*
         * Сервер проверяет шаг и сохраняет прогресс.
         */
        ClientPlayNetworking.send(
                new WelcomeProgressPayload(nextStep)
        );
    }

    /**
     * Открытие YouTube-канала проекта.
     */
    private void handleAuthorLink(Event event) {

        event.preventDefault();

        if (!ready) {
            return;
        }

        try {

            Util.getPlatform().openUri(
                    URI.create(YOUTUBE_URL)
            );

        } catch (RuntimeException exception) {

            // Ошибка браузера не закрывает приветствие.
        }
    }

    /**
     * Открывает или закрывает меню языков.
     */
    private void handleLanguageToggle(Event event) {

        event.preventDefault();

        languageMenuOpen = !languageMenuOpen;

        updateLanguageMenuState();
    }

    /**
     * Закрывает меню языков.
     */
    private void handleLanguageClose(Event event) {

        event.preventDefault();

        languageMenuOpen = false;

        updateLanguageMenuState();
    }

    /**
     * Выбирает язык и отправляет существующий datapack-триггер.
     *
     * Сервер сохраняет выбранную локализацию в
     * storage ija-one-block:lang.
     */
    private void handleLanguageSelection(
            Event event,
            String selectedLanguage,
            int triggerValue
    ) {

        event.preventDefault();

        if (!ready) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player == null
                || minecraft.getConnection() == null) {

            return;
        }

        /*
         * Используем существующую систему локализации datapack.
         *
         * Например:
         * trigger ija-a4-trigger set 48 — русский;
         * trigger ija-a4-trigger set 36 — английский;
         * trigger ija-a4-trigger set 32 — автоматический.
         */
        minecraft.getConnection().sendCommand(
                "trigger ija-a4-trigger set " + triggerValue
        );

        /*
         * Обновляем язык интерфейса сразу,
         * не дожидаясь следующего ответа сервера.
         */
        language = selectedLanguage;

        languageMenuOpen = false;

        updateDocument();
    }

    /**
     * Обновление прогресса после ответа сервера.
     */
    public void updateProgress(
            int newProgress,
            String newLanguage
    ) {

        progress = Math.max(
                0,
                Math.min(MAX_STEP, newProgress)
        );

        if (newLanguage != null) {
            language = newLanguage;
        }

        pending = false;

        if (progress >= MAX_STEP) {

            if (completedAt < 0L) {
                completedAt = System.currentTimeMillis();
            }

        } else {

            completedAt = -1L;
        }

        updateDocument();
    }

    /**
     * Обновляет содержимое HTML-документа.
     */
    private void updateDocument() {

        Document document = getLinkedDocument();

        if (document == null || !document.isActive()) {
            return;
        }

        setText(document, "screen-title", titleText());

        setText(document, "header-subtitle", headerSubtitle());

        setText(document, "welcome-heading", welcomeHeading());

        setText(document, "paragraph-one", paragraphOne());

        setText(document, "paragraph-two", paragraphTwo());

        setText(document, "features-heading", featuresHeading());

        String[] featureTexts = features();

        for (int i = 0; i < featureTexts.length; i++) {

            setText(
                    document,
                    "feature-" + (i + 1),
                    featureTexts[i]
            );
        }

        setText(document, "author-heading", authorHeading());

        setText(document, "author-link", "FoxMediaX");

        setText(document, "progress-heading", progressHeading());

        setText(document, "progress-description", progressDescription());

        setText(document, "step-count", progress + "/10");

        setText(document, "loading-title", loadingTitle());

        setText(document, "loading-subtitle", loadingSubtitle());

        setText(document, "footer-note", footerNote());

        /*
         * Обновляем кнопку продолжения.
         */
        Element button =
                document.getElementById("continue-button");

        if (button != null) {

            button.setTextContent(buttonText());

            if (pending || progress >= MAX_STEP) {

                button.setAttribute("disabled", "");

            } else {

                button.removeAttribute("disabled");
            }

            button.setAttribute(
                    "class",
                    buttonClass()
            );
        }

        /*
         * Обновляем текущий язык в кнопке.
         */
        Element languageButton =
                document.getElementById("language-button");

        if (languageButton != null) {
            languageButton.setTextContent(languageButtonText());
        }

        /*
         * Обновляем заголовок меню и пояснение.
         */
        setText(
                document,
                "language-menu-title",
                languageMenuTitle()
        );

        setText(
                document,
                "language-menu-note",
                languageMenuNote()
        );

        setText(
                document,
                "language-auto",
                automaticLanguageLabel()
        );

        /*
         * Обновляем выделение выбранного языка.
         */
        updateLanguageOptions(document);

        /*
         * Обновляем полосу прогресса.
         */
        Element progressBar =
                document.getElementById("progress-bar");

        if (progressBar != null) {

            progressBar.setAttribute(
                    "style",
                    "width: " + (progress * 10) + "%;"
            );
        }

        /*
         * Восстанавливаем состояние после Hot Reload.
         */
        updateLanguageMenuState(document);

        updateReadyState();
    }

    /**
     * Подсвечивает выбранный язык.
     */
    private void updateLanguageOptions(Document document) {

        String selectedLanguage = selectedLanguageCode();

        for (String code : LANGUAGES) {

            Element option =
                    document.getElementById("language-" + code);

            if (option == null) {
                continue;
            }

            option.setAttribute(
                    "class",
                    code.equals(selectedLanguage)
                            ? "language-option selected"
                            : "language-option"
            );
        }
    }

    /**
     * Восстанавливает открытое или закрытое состояние меню.
     */
    private void updateLanguageMenuState() {

        Document document = getLinkedDocument();

        if (document == null || !document.isActive()) {
            return;
        }

        updateLanguageMenuState(document);
    }

    private void updateLanguageMenuState(Document document) {

        Element menu =
                document.getElementById("language-menu");

        if (menu == null) {
            return;
        }

        menu.setAttribute(
                "class",
                languageMenuOpen
                        ? "language-menu open"
                        : "language-menu"
        );
    }

    /**
     * Восстанавливает правильное состояние страницы.
     */
    private void updateReadyState() {

        Document document = getLinkedDocument();

        if (document == null
                || !document.isActive()
                || document.body == null) {

            return;
        }

        document.body.setAttribute(
                "class",
                ready
                        ? "welcome-body ready"
                        : "welcome-body"
        );
    }

    private void setText(
            Document document,
            String id,
            String value
    ) {

        Element element = document.getElementById(id);

        if (element != null) {
            element.setTextContent(value);
        }
    }

    /**
     * Возвращает текущий код выбранной локализации.
     */
    private String selectedLanguageCode() {

        if (language == null || language.isBlank()) {
            return "auto";
        }

        return language.toLowerCase(Locale.ROOT);
    }

    /**
     * Текст кнопки выбора языка.
     */
    private String languageButtonText() {

        String code = selectedLanguageCode()
                .toUpperCase(Locale.ROOT);

        return isRussian()
                ? "ЯЗЫК · " + code + " ▼"
                : "LANGUAGE · " + code + " ▼";
    }

    private String languageMenuTitle() {

        return isRussian()
                ? "ВЫБЕРИТЕ ЯЗЫК"
                : "SELECT LANGUAGE";
    }

    private String languageMenuNote() {

        return isRussian()
                ? "Выбранный язык применяется к миру One Block+."
                : "The selected language applies to the One Block+ world.";
    }

    private String automaticLanguageLabel() {

        return isRussian()
                ? "Автоматически"
                : "Automatic";
    }

    private String buttonClass() {

        if (pending) {
            return "action-button pending";
        }

        if (progress >= MAX_STEP) {
            return "action-button completed";
        }

        return "action-button";
    }

    private String buttonText() {

        if (pending) {

            return isRussian()
                    ? "СОХРАНЕНИЕ..."
                    : "SAVING...";
        }

        if (progress >= MAX_STEP) {

            return isRussian()
                    ? "ЗАВЕРШЕНО · 10/10"
                    : "COMPLETED · 10/10";
        }

        if (progress > 0) {

            return isRussian()
                    ? "ПРОДОЛЖИТЬ · " + progress + "/10"
                    : "CONTINUE · " + progress + "/10";
        }

        return switch (resolvedLanguage()) {

            case "cs" -> "ZAČÍT HRU";
            case "da" -> "START SPILLET";
            case "de" -> "SPIEL STARTEN";
            case "es" -> "EMPEZAR";
            case "fa" -> "شروع بازی";
            case "fr" -> "COMMENCER";
            case "he" -> "התחל משחק";
            case "hu" -> "JÁTÉK INDÍTÁSA";
            case "it" -> "INIZIA";
            case "ja" -> "ゲームを始める";
            case "ko" -> "게임 시작";
            case "nl" -> "START SPEL";
            case "pl" -> "ROZPOCZNIJ";
            case "pt" -> "COMEÇAR";
            case "ru" -> "НАЧАТЬ ИГРУ";
            case "sk" -> "ZAČAŤ HRU";
            case "tr" -> "OYUNA BAŞLA";
            case "uk" -> "ПОЧАТИ ГРУ";
            case "zhs" -> "开始游戏";
            case "zht" -> "開始遊戲";

            default -> "START GAME";
        };
    }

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

    private String headerSubtitle() {

        return isRussian()
                ? "Новые приключения в мире SkyBlock'а!"
                : "A News Adventures for world SkyBlock!";
    }

    private String welcomeHeading() {

        return isRussian()
                ? "Добро пожаловать на Один Блок+ !"
                : "Welcome to the One Block+ !";
    }

    private String paragraphOne() {

        return isRussian()
                ? "Один Блок+ - это самостоятельный игровой проект с собственным миром, атмосферой и приключением."
                : "One Block+ - an independent game project with its own world, atmosphere, and adventure.";
    }

    private String paragraphTwo() {

        return isRussian()
                ? "Исследуйте секреты этого мира, открывайте новые уровни, осваивайте игровые механики и развивайте свой остров шаг за шагом."
                : "Explore the secrets of this world, unlock new levels, master the game mechanics, and develop your island step by step.";
    }

    private String featuresHeading() {

        return isRussian()
                ? "Что вас ждёт:"
                : "What awaits you:";
    }

    private String[] features() {

        if (isRussian()) {

            return new String[]{
                    "Приключения и исследование мира",
                    "Сюжетная история",
                    "Интересные игровые механики",
                    "Классные эмоции от игры и многое другое"
            };
        }

        return new String[]{
                "Adventures and world exploration",
                "Plot-driven story",
                "Interesting gameplay mechanics",
                "Awesome emotions from the game and much more."
        };
    }

    private String authorHeading() {

        return isRussian()
                ? "АВТОР ПРОЕКТА:"
                : "PROJECT CREATOR:";
    }

    private String progressHeading() {

        return isRussian()
                ? "ВАШ ПРОГРЕСС:"
                : "YOUR PROGRESS:";
    }

    private String progressDescription() {

        if (pending) {

            return isRussian()
                    ? "Сохраняем прогресс..."
                    : "Saving your progress...";
        }

        if (progress >= MAX_STEP) {

            return isRussian()
                    ? "Знакомство завершено. Приятной игры!"
                    : "Introduction completed. Enjoy the game!";
        }

        return isRussian()
                ? "Нажмите кнопку, чтобы продолжить"
                : "Press the button to continue";
    }

    private String loadingTitle() {

        return isRussian()
                ? "ПОДГОТОВКА"
                : "PREPARING";
    }

    private String loadingSubtitle() {

        return isRussian()
                ? "Загружаем ваше приключение..."
                : "Preparing your adventure...";
    }

    private String footerNote() {

        return isRussian()
                ? "ПРИЯТНОЙ ИГРЫ"
                : "ENJOY YOUR ADVENTURE";
    }

    private boolean isRussian() {
        return "ru".equals(resolvedLanguage());
    }

    /**
     * Определяет фактический язык Minecraft,
     * если выбран автоматический режим.
     */
    private String resolvedLanguage() {

        String code = selectedLanguageCode();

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
