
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
import java.util.Map;

public final class WelcomeScreen extends ApricityScreen {

    private static final String HTML_PATH =
            "screens/welcome.html";

    private static final String YOUTUBE_URL =
            "https://www.youtube.com/@FoxMediaX_prod";

    private static final int MAX_STEP = 10;

    private static final int LANGUAGE_TRIGGER_BASE = 32;

    private static final long FINISH_DELAY_MS = 700L;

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

    /*
     * Полная структура перевода приветственного экрана.
     */
    private record Translation(
            String title,
            String headerSubtitle,
            String welcomeHeading,
            String paragraphOne,
            String paragraphTwo,
            String featuresHeading,
            String[] features,
            String authorHeading,
            String progressHeading,
            String progressPrompt,
            String progressSaving,
            String progressCompleted,
            String loadingTitle,
            String loadingSubtitle,
            String footerNote,
            String startButton,
            String continueButton,
            String savingButton,
            String completedButton,
            String languageLabel,
            String languageMenuTitle,
            String languageMenuNote,
            String automaticLanguageLabel
    ) {
    }

    /*
     * Все 21 поддерживаемых языка.
     * Режим auto использует язык Minecraft.
     */
    private static final Map<String, Translation> TRANSLATIONS =
            Map.ofEntries(

                    Map.entry("en", new Translation(
                            "One Block+",
                            "New adventures in One Block+!",
                            "Welcome to One Block+!",
                            "One Block+ is an independent game project with its own world, atmosphere, and adventures.",
                            "Explore this world's secrets, unlock new levels, master the game mechanics, and develop your island step by step.",
                            "WHAT AWAITS YOU:",
                            new String[]{
                                    "Adventures and world exploration",
                                    "A story-driven adventure",
                                    "Interesting gameplay mechanics",
                                    "An amazing gameplay experience and much more"
                            },
                            "PROJECT CREATOR:",
                            "YOUR PROGRESS:",
                            "Press the button to continue.",
                            "Saving your progress...",
                            "Introduction completed. Enjoy the game!",
                            "PREPARING",
                            "Loading your adventure...",
                            "ENJOY YOUR ADVENTURE",
                            "START GAME",
                            "CONTINUE",
                            "SAVING...",
                            "COMPLETED · 10/10",
                            "LANGUAGE",
                            "SELECT LANGUAGE",
                            "The selected language applies to the One Block+ world.",
                            "Automatic"
                    )),

                    Map.entry("ru", new Translation(
                            "Один Блок+",
                            "Новые приключения в мире One Block+!",
                            "Добро пожаловать в проект «Один Блок+»!",
                            "Один Блок+ — самостоятельный игровой проект с собственным миром, атмосферой и приключениями.",
                            "Исследуйте секреты этого мира, открывайте новые уровни, осваивайте игровые механики и развивайте свой остров шаг за шагом.",
                            "ЧТО ВАС ЖДЁТ:",
                            new String[]{
                                    "Приключения и исследование мира",
                                    "Сюжетная история",
                                    "Интересные игровые механики",
                                    "Классные эмоции от игры и многое другое"
                            },
                            "АВТОР ПРОЕКТА:",
                            "ВАШ ПРОГРЕСС:",
                            "Нажмите кнопку, чтобы продолжить.",
                            "Сохраняем прогресс...",
                            "Знакомство завершено. Приятной игры!",
                            "ПОДГОТОВКА",
                            "Загружаем ваше приключение...",
                            "ПРИЯТНОЙ ИГРЫ",
                            "НАЧАТЬ ИГРУ",
                            "ПРОДОЛЖИТЬ",
                            "СОХРАНЕНИЕ...",
                            "ЗАВЕРШЕНО · 10/10",
                            "ЯЗЫК",
                            "ВЫБЕРИТЕ ЯЗЫК",
                            "Выбранный язык применяется к миру One Block+.",
                            "Автоматически"
                    )),

                    Map.entry("cs", new Translation(
                            "Jeden blok+",
                            "Nová dobrodružství v One Block+!",
                            "Vítejte v projektu One Block+!",
                            "One Block+ je samostatný herní projekt s vlastním světem, atmosférou a dobrodružstvím.",
                            "Objevujte tajemství tohoto světa, odemykejte nové úrovně, poznávejte herní mechaniky a postupně rozvíjejte svůj ostrov.",
                            "CO VÁS ČEKÁ:",
                            new String[]{
                                    "Dobrodružství a objevování světa",
                                    "Příběhové dobrodružství",
                                    "Zajímavé herní mechanismy",
                                    "Skvělý herní zážitek a mnoho dalšího"
                            },
                            "AUTOR PROJEKTU:",
                            "VÁŠ POKROK:",
                            "Pokračujte kliknutím na tlačítko.",
                            "Ukládání postupu...",
                            "Úvod je dokončen. Užijte si hru!",
                            "PŘÍPRAVA",
                            "Připravujeme vaše dobrodružství...",
                            "UŽIJTE SI DOBRODRUŽSTVÍ",
                            "ZAČÍT HRU",
                            "POKRAČOVAT",
                            "UKLÁDÁNÍ...",
                            "DOKONČENO · 10/10",
                            "JAZYK",
                            "VYBERTE JAZYK",
                            "Vybraný jazyk se použije ve světě One Block+.",
                            "Automaticky"
                    )),

                    Map.entry("da", new Translation(
                            "Én blok+",
                            "Nye eventyr i One Block+!",
                            "Velkommen til One Block+!",
                            "One Block+ er et selvstændigt spilprojekt med sin egen verden, atmosfære og eventyr.",
                            "Udforsk denne verdens hemmeligheder, lås op for nye niveauer, lær spillets mekanikker at kende, og udvikl din ø trin for trin.",
                            "DETTE VENTER DIG:",
                            new String[]{
                                    "Eventyr og udforskning af verden",
                                    "Et historiedrevet eventyr",
                                    "Spændende spilmekanikker",
                                    "En fantastisk spiloplevelse og meget mere"
                            },
                            "PROJEKTETS SKABER:",
                            "DIT FREMSKRIDT:",
                            "Tryk på knappen for at fortsætte.",
                            "Gemmer dit fremskridt...",
                            "Introduktionen er fuldført. God fornøjelse!",
                            "FORBEREDER",
                            "Forbereder dit eventyr...",
                            "GOD FORNØJELSE",
                            "START SPILLET",
                            "FORTSÆT",
                            "GEMMER...",
                            "FULDFØRT · 10/10",
                            "SPROG",
                            "VÆLG SPROG",
                            "Det valgte sprog bruges i One Block+-verdenen.",
                            "Automatisk"
                    )),

                    Map.entry("de", new Translation(
                            "Ein Block+",
                            "Neue Abenteuer in One Block+!",
                            "Willkommen beim Projekt One Block+!",
                            "One Block+ ist ein eigenständiges Spielprojekt mit einer eigenen Welt, Atmosphäre und Abenteuern.",
                            "Entdecke die Geheimnisse dieser Welt, schalte neue Level frei, lerne die Spielmechaniken kennen und entwickle deine Insel Schritt für Schritt.",
                            "DAS ERWARTET DICH:",
                            new String[]{
                                    "Abenteuer und Erkundung der Welt",
                                    "Eine spannende Geschichte",
                                    "Interessante Spielmechaniken",
                                    "Ein großartiges Spielerlebnis und vieles mehr"
                            },
                            "PROJEKTENTWICKLER:",
                            "DEIN FORTSCHRITT:",
                            "Drücke die Taste, um fortzufahren.",
                            "Fortschritt wird gespeichert...",
                            "Einführung abgeschlossen. Viel Spaß beim Spielen!",
                            "VORBEREITUNG",
                            "Dein Abenteuer wird vorbereitet...",
                            "VIEL SPASS BEIM SPIELEN",
                            "SPIEL STARTEN",
                            "FORTFAHREN",
                            "SPEICHERN...",
                            "ABGESCHLOSSEN · 10/10",
                            "SPRACHE",
                            "SPRACHE AUSWÄHLEN",
                            "Die ausgewählte Sprache wird in der One Block+-Welt verwendet.",
                            "Automatisch"
                    )),

                    Map.entry("es", new Translation(
                            "Un Bloque+",
                            "¡Nuevas aventuras en One Block+!",
                            "¡Te damos la bienvenida a One Block+!",
                            "One Block+ es un proyecto de juego independiente con su propio mundo, ambiente y aventuras.",
                            "Explora los secretos de este mundo, desbloquea nuevos niveles, descubre las mecánicas del juego y desarrolla tu isla paso a paso.",
                            "¿QUÉ TE ESPERA?",
                            new String[]{
                                    "Aventuras y exploración del mundo",
                                    "Una historia llena de aventuras",
                                    "Interesantes mecánicas de juego",
                                    "Una experiencia increíble y mucho más"
                            },
                            "CREADOR DEL PROYECTO:",
                            "TU PROGRESO:",
                            "Pulsa el botón para continuar.",
                            "Guardando tu progreso...",
                            "Introducción completada. ¡Disfruta del juego!",
                            "PREPARANDO",
                            "Preparando tu aventura...",
                            "DISFRUTA DE TU AVENTURA",
                            "EMPEZAR A JUGAR",
                            "CONTINUAR",
                            "GUARDANDO...",
                            "COMPLETADO · 10/10",
                            "IDIOMA",
                            "SELECCIONAR IDIOMA",
                            "El idioma seleccionado se aplicará al mundo de One Block+.",
                            "Automático"
                    )),

                    Map.entry("fa", new Translation(
                            "وان بلوک+",
                            "ماجراجویی‌های جدید در وان بلوک پلاس!",
                            "به پروژه وان بلوک پلاس خوش آمدید!",
                            "وان بلوک پلاس یک پروژه بازی مستقل با دنیای اختصاصی، فضای منحصربه‌فرد و ماجراجویی‌های خودش است.",
                            "رازهای این دنیا را کشف کنید، مراحل جدید را باز کنید، با مکانیک‌های بازی آشنا شوید و جزیره خود را قدم به قدم گسترش دهید.",
                            "چه چیزهایی در انتظار شماست؟",
                            new String[]{
                                    "ماجراجویی و کاوش در دنیا",
                                    "یک داستان ماجراجویانه",
                                    "مکانیک‌های جذاب بازی",
                                    "تجربه‌ای لذت‌بخش و چیزهای بسیار بیشتر"
                            },
                            "سازنده پروژه:",
                            "پیشرفت شما:",
                            "برای ادامه روی دکمه بزنید.",
                            "در حال ذخیره پیشرفت...",
                            "معرفی به پایان رسید. از بازی لذت ببرید!",
                            "در حال آماده‌سازی",
                            "ماجراجویی شما در حال آماده‌سازی است...",
                            "از ماجراجویی خود لذت ببرید",
                            "شروع بازی",
                            "ادامه",
                            "در حال ذخیره...",
                            "تکمیل شد · ۱۰/۱۰",
                            "زبان",
                            "انتخاب زبان",
                            "زبان انتخاب‌شده در دنیای وان بلوک پلاس اعمال می‌شود.",
                            "خودکار"
                    )),

                    Map.entry("fr", new Translation(
                            "Un Bloc+",
                            "De nouvelles aventures dans One Block+ !",
                            "Bienvenue dans le projet One Block+ !",
                            "One Block+ est un projet de jeu indépendant avec son propre monde, son atmosphère et ses aventures.",
                            "Explorez les secrets de ce monde, débloquez de nouveaux niveaux, découvrez les mécaniques du jeu et développez votre île étape par étape.",
                            "CE QUI VOUS ATTEND :",
                            new String[]{
                                    "Aventures et exploration du monde",
                                    "Une histoire pleine d'aventures",
                                    "Des mécaniques de jeu intéressantes",
                                    "Une expérience de jeu exceptionnelle et bien plus"
                            },
                            "CRÉATEUR DU PROJET :",
                            "VOTRE PROGRESSION :",
                            "Appuyez sur le bouton pour continuer.",
                            "Enregistrement de votre progression...",
                            "Présentation terminée. Bon jeu !",
                            "PRÉPARATION",
                            "Préparation de votre aventure...",
                            "PROFITEZ DE VOTRE AVENTURE",
                            "COMMENCER",
                            "CONTINUER",
                            "ENREGISTREMENT...",
                            "TERMINÉ · 10/10",
                            "LANGUE",
                            "CHOISIR UNE LANGUE",
                            "La langue choisie sera utilisée dans le monde One Block+.",
                            "Automatique"
                    )),

                    Map.entry("he", new Translation(
                            "בלוק אחד+",
                            "הרפתקאות חדשות ב-One Block+!",
                            "ברוכים הבאים לפרויקט One Block+!",
                            "One Block+ הוא פרויקט משחק עצמאי עם עולם משלו, אווירה ייחודית והרפתקאות.",
                            "גלו את סודות העולם, פתחו שלבים חדשים, הכירו את מכניקות המשחק ופתחו את האי שלכם צעד אחר צעד.",
                            "מה מחכה לכם?",
                            new String[]{
                                    "הרפתקאות וחקירת העולם",
                                    "סיפור מלא בהרפתקאות",
                                    "מכניקות משחק מעניינות",
                                    "חוויית משחק נהדרת ועוד הרבה יותר"
                            },
                            "יוצר הפרויקט:",
                            "ההתקדמות שלכם:",
                            "לחצו על הכפתור כדי להמשיך.",
                            "שומר את ההתקדמות...",
                            "ההיכרות הסתיימה. תהנו מהמשחק!",
                            "מתכונן",
                            "מכין את ההרפתקה שלכם...",
                            "תהנו מההרפתקה",
                            "התחילו לשחק",
                            "המשך",
                            "שומר...",
                            "הושלם · 10/10",
                            "שפה",
                            "בחירת שפה",
                            "השפה שנבחרה תחול על עולם One Block+.",
                            "אוטומטי"
                    )),

                    Map.entry("hu", new Translation(
                            "Egy Blokk+",
                            "Új kalandok a One Block+ világában!",
                            "Üdvözlünk a One Block+ projektben!",
                            "A One Block+ egy önálló játékprojekt saját világgal, hangulattal és kalandokkal.",
                            "Fedezd fel a világ titkait, oldj fel új szinteket, ismerd meg a játékmechanikákat, és fejleszd a szigetedet lépésről lépésre.",
                            "EZ VÁR RÁD:",
                            new String[]{
                                    "Kalandok és a világ felfedezése",
                                    "Történetközpontú kaland",
                                    "Érdekes játékmechanikák",
                                    "Nagyszerű játékélmény és még sok más"
                            },
                            "A PROJEKT KÉSZÍTŐJE:",
                            "HALADÁSOD:",
                            "A folytatáshoz nyomd meg a gombot.",
                            "Haladás mentése...",
                            "A bemutató befejeződött. Jó játékot!",
                            "ELŐKÉSZÍTÉS",
                            "A kaland előkészítése...",
                            "JÓ KALANDOZÁST",
                            "JÁTÉK INDÍTÁSA",
                            "FOLYTATÁS",
                            "MENTÉS...",
                            "KÉSZ · 10/10",
                            "NYELV",
                            "NYELV KIVÁLASZTÁSA",
                            "A kiválasztott nyelv a One Block+ világában lesz használva.",
                            "Automatikus"
                    )),

                    Map.entry("it", new Translation(
                            "Un Blocco+",
                            "Nuove avventure in One Block+!",
                            "Benvenuto nel progetto One Block+!",
                            "One Block+ è un progetto di gioco indipendente con un mondo, un'atmosfera e avventure tutte sue.",
                            "Esplora i segreti di questo mondo, sblocca nuovi livelli, scopri le meccaniche di gioco e sviluppa la tua isola passo dopo passo.",
                            "COSA TI ASPETTA:",
                            new String[]{
                                    "Avventure ed esplorazione del mondo",
                                    "Una storia ricca di avventure",
                                    "Meccaniche di gioco interessanti",
                                    "Un'esperienza di gioco fantastica e molto altro"
                            },
                            "CREATORE DEL PROGETTO:",
                            "I TUOI PROGRESSI:",
                            "Premi il pulsante per continuare.",
                            "Salvataggio dei progressi...",
                            "Introduzione completata. Buon divertimento!",
                            "PREPARAZIONE",
                            "Preparazione della tua avventura...",
                            "BUONA AVVENTURA",
                            "INIZIA A GIOCARE",
                            "CONTINUA",
                            "SALVATAGGIO...",
                            "COMPLETATO · 10/10",
                            "LINGUA",
                            "SELEZIONA LA LINGUA",
                            "La lingua selezionata verrà usata nel mondo One Block+.",
                            "Automatico"
                    )),

                    Map.entry("ja", new Translation(
                            "ワンブロック+",
                            "One Block+で新たな冒険を！",
                            "One Block+プロジェクトへようこそ！",
                            "One Block+は、独自の世界、雰囲気、冒険を楽しめる独立したゲームプロジェクトです。",
                            "この世界の秘密を探り、新しいレベルを解放し、ゲームの仕組みを学びながら、島を少しずつ発展させましょう。",
                            "これから待っているもの：",
                            new String[]{
                                    "冒険と世界の探索",
                                    "物語が楽しめる冒険",
                                    "多彩なゲームシステム",
                                    "素晴らしいゲーム体験とさらなる楽しみ"
                            },
                            "プロジェクト制作者：",
                            "進行状況：",
                            "続けるにはボタンを押してください。",
                            "進行状況を保存しています...",
                            "紹介は完了しました。ゲームをお楽しみください！",
                            "準備中",
                            "冒険の準備をしています...",
                            "冒険を楽しんでください",
                            "ゲームを始める",
                            "続ける",
                            "保存中...",
                            "完了 · 10/10",
                            "言語",
                            "言語を選択",
                            "選択した言語はOne Block+のワールドに適用されます。",
                            "自動"
                    )),

                    Map.entry("ko", new Translation(
                            "원 블록+",
                            "One Block+에서 새로운 모험을 시작하세요!",
                            "One Block+ 프로젝트에 오신 것을 환영합니다!",
                            "One Block+는 고유한 세계와 분위기, 모험을 제공하는 독립적인 게임 프로젝트입니다.",
                            "이 세계의 비밀을 탐험하고, 새로운 레벨을 해제하고, 게임 메커니즘을 익히며 섬을 하나씩 발전시켜 보세요.",
                            "여러분을 기다리는 콘텐츠:",
                            new String[]{
                                    "모험과 세계 탐험",
                                    "이야기가 있는 모험",
                                    "흥미로운 게임 메커니즘",
                                    "멋진 게임 경험과 더 많은 콘텐츠"
                            },
                            "프로젝트 제작자:",
                            "진행 상황:",
                            "계속하려면 버튼을 누르세요.",
                            "진행 상황을 저장하는 중...",
                            "소개가 완료되었습니다. 즐겁게 플레이하세요!",
                            "준비 중",
                            "모험을 준비하고 있습니다...",
                            "즐거운 모험 되세요",
                            "게임 시작",
                            "계속하기",
                            "저장 중...",
                            "완료 · 10/10",
                            "언어",
                            "언어 선택",
                            "선택한 언어는 One Block+ 월드에 적용됩니다.",
                            "자동"
                    )),

                    Map.entry("nl", new Translation(
                            "Eén Blok+",
                            "Nieuwe avonturen in One Block+!",
                            "Welkom bij het One Block+-project!",
                            "One Block+ is een onafhankelijk gameproject met een eigen wereld, sfeer en avonturen.",
                            "Ontdek de geheimen van deze wereld, speel nieuwe levels vrij, leer de spelmechanismen kennen en ontwikkel je eiland stap voor stap.",
                            "DIT STAAT JE TE WACHTEN:",
                            new String[]{
                                    "Avonturen en het verkennen van de wereld",
                                    "Een verhaal vol avontuur",
                                    "Interessante spelmechanismen",
                                    "Een geweldige spelervaring en nog veel meer"
                            },
                            "PROJECTMAKER:",
                            "JE VOORTGANG:",
                            "Druk op de knop om verder te gaan.",
                            "Voortgang opslaan...",
                            "De introductie is voltooid. Veel plezier!",
                            "VOORBEREIDEN",
                            "Je avontuur wordt voorbereid...",
                            "VEEL PLEZIER MET JE AVONTUUR",
                            "START SPEL",
                            "VERDERGAAN",
                            "OPSLAAN...",
                            "VOLTOOID · 10/10",
                            "TAAL",
                            "TAAL KIEZEN",
                            "De geselecteerde taal wordt toegepast op de One Block+-wereld.",
                            "Automatisch"
                    )),

                    Map.entry("pl", new Translation(
                            "Jeden Blok+",
                            "Nowe przygody w One Block+!",
                            "Witamy w projekcie One Block+!",
                            "One Block+ to niezależny projekt gry z własnym światem, atmosferą i przygodami.",
                            "Odkrywaj sekrety tego świata, odblokowuj nowe poziomy, poznawaj mechaniki gry i rozwijaj swoją wyspę krok po kroku.",
                            "CO NA CIEBIE CZEKA:",
                            new String[]{
                                    "Przygody i odkrywanie świata",
                                    "Przygodowa historia",
                                    "Ciekawe mechaniki rozgrywki",
                                    "Świetna zabawa i wiele więcej"
                            },
                            "TWÓRCA PROJEKTU:",
                            "TWÓJ POSTĘP:",
                            "Naciśnij przycisk, aby kontynuować.",
                            "Zapisywanie postępu...",
                            "Wprowadzenie ukończone. Miłej gry!",
                            "PRZYGOTOWANIE",
                            "Przygotowujemy Twoją przygodę...",
                            "MIŁEJ PRZYGODY",
                            "ROZPOCZNIJ GRĘ",
                            "KONTYNUUJ",
                            "ZAPISYWANIE...",
                            "UKOŃCZONO · 10/10",
                            "JĘZYK",
                            "WYBIERZ JĘZYK",
                            "Wybrany język zostanie zastosowany w świecie One Block+.",
                            "Automatycznie"
                    )),

                    Map.entry("pt", new Translation(
                            "Um Bloco+",
                            "Novas aventuras em One Block+!",
                            "Boas-vindas ao projeto One Block+!",
                            "One Block+ é um projeto de jogo independente com seu próprio mundo, atmosfera e aventuras.",
                            "Explore os segredos deste mundo, desbloqueie novos níveis, conheça as mecânicas do jogo e desenvolva sua ilha passo a passo.",
                            "O QUE TE ESPERA:",
                            new String[]{
                                    "Aventuras e exploração do mundo",
                                    "Uma história cheia de aventuras",
                                    "Mecânicas de jogo interessantes",
                                    "Uma experiência incrível e muito mais"
                            },
                            "CRIADOR DO PROJETO:",
                            "SEU PROGRESSO:",
                            "Pressione o botão para continuar.",
                            "Salvando seu progresso...",
                            "Introdução concluída. Bom jogo!",
                            "PREPARANDO",
                            "Preparando sua aventura...",
                            "APROVEITE SUA AVENTURA",
                            "COMEÇAR A JOGAR",
                            "CONTINUAR",
                            "SALVANDO...",
                            "CONCLUÍDO · 10/10",
                            "IDIOMA",
                            "SELECIONE O IDIOMA",
                            "O idioma selecionado será aplicado ao mundo One Block+.",
                            "Automático"
                    )),

                    Map.entry("sk", new Translation(
                            "Jeden blok+",
                            "Nové dobrodružstvá v One Block+!",
                            "Vitajte v projekte One Block+!",
                            "One Block+ je samostatný herný projekt s vlastným svetom, atmosférou a dobrodružstvami.",
                            "Objavujte tajomstvá tohto sveta, odomykajte nové úrovne, spoznávajte herné mechaniky a postupne rozvíjajte svoj ostrov.",
                            "ČO VÁS ČAKÁ:",
                            new String[]{
                                    "Dobrodružstvá a objavovanie sveta",
                                    "Príbehové dobrodružstvo",
                                    "Zaujímavé herné mechaniky",
                                    "Skvelý herný zážitok a mnoho ďalšieho"
                            },
                            "TVORCA PROJEKTU:",
                            "VÁŠ POKROK:",
                            "Pokračujte stlačením tlačidla.",
                            "Ukladanie vášho pokroku...",
                            "Úvod je dokončený. Užite si hru!",
                            "PRÍPRAVA",
                            "Pripravujeme vaše dobrodružstvo...",
                            "UŽITE SI DOBRODRUŽSTVO",
                            "ZAČAŤ HRU",
                            "POKRAČOVAŤ",
                            "UKLADANIE...",
                            "DOKONČENÉ · 10/10",
                            "JAZYK",
                            "VYBERTE JAZYK",
                            "Vybraný jazyk sa použije vo svete One Block+.",
                            "Automaticky"
                    )),

                    Map.entry("tr", new Translation(
                            "Tek Blok+",
                            "One Block+'ta yeni maceralar!",
                            "One Block+ projesine hoş geldin!",
                            "One Block+, kendine ait dünyası, atmosferi ve maceraları olan bağımsız bir oyun projesidir.",
                            "Bu dünyanın sırlarını keşfet, yeni seviyelerin kilidini aç, oyun mekaniklerini öğren ve adanı adım adım geliştir.",
                            "SENİ NELER BEKLİYOR?",
                            new String[]{
                                    "Maceralar ve dünyayı keşfetme",
                                    "Hikâye odaklı bir macera",
                                    "İlginç oyun mekanikleri",
                                    "Harika bir oyun deneyimi ve çok daha fazlası"
                            },
                            "PROJE GELİŞTİRİCİSİ:",
                            "İLERLEMEN:",
                            "Devam etmek için düğmeye bas.",
                            "İlerlemen kaydediliyor...",
                            "Tanıtım tamamlandı. İyi eğlenceler!",
                            "HAZIRLANIYOR",
                            "Maceran hazırlanıyor...",
                            "MACERANIN TADINI ÇIKAR",
                            "OYUNA BAŞLA",
                            "DEVAM ET",
                            "KAYDEDİLİYOR...",
                            "TAMAMLANDI · 10/10",
                            "DİL",
                            "DİL SEÇ",
                            "Seçilen dil One Block+ dünyasında kullanılacaktır.",
                            "Otomatik"
                    )),

                    Map.entry("uk", new Translation(
                            "Один Блок+",
                            "Нові пригоди у світі One Block+!",
                            "Ласкаво просимо до проєкту One Block+!",
                            "One Block+ — це незалежний ігровий проєкт із власним світом, атмосферою та пригодами.",
                            "Досліджуйте таємниці цього світу, відкривайте нові рівні, опановуйте ігрові механіки та розвивайте свій острів крок за кроком.",
                            "ЩО НА ВАС ЧЕКАЄ:",
                            new String[]{
                                    "Пригоди та дослідження світу",
                                    "Пригодницька сюжетна історія",
                                    "Цікаві ігрові механіки",
                                    "Чудовий ігровий досвід і багато іншого"
                            },
                            "АВТОР ПРОЄКТУ:",
                            "ВАШ ПРОГРЕС:",
                            "Натисніть кнопку, щоб продовжити.",
                            "Збереження прогресу...",
                            "Знайомство завершено. Приємної гри!",
                            "ПІДГОТОВКА",
                            "Готуємо вашу пригоду...",
                            "ПРИЄМНОЇ ПРИГОДИ",
                            "ПОЧАТИ ГРУ",
                            "ПРОДОВЖИТИ",
                            "ЗБЕРЕЖЕННЯ...",
                            "ЗАВЕРШЕНО · 10/10",
                            "МОВА",
                            "ВИБЕРІТЬ МОВУ",
                            "Вибрана мова застосовується у світі One Block+.",
                            "Автоматично"
                    )),

                    Map.entry("zhs", new Translation(
                            "一个方块+",
                            "在 One Block+ 开启全新冒险！",
                            "欢迎来到 One Block+ 项目！",
                            "One Block+ 是一个独立的游戏项目，拥有自己的世界、氛围和冒险内容。",
                            "探索这个世界的秘密，解锁新的关卡，熟悉游戏机制，一步一步发展你的岛屿。",
                            "精彩内容：",
                            new String[]{
                                    "冒险与世界探索",
                                    "充满故事的冒险",
                                    "有趣的游戏机制",
                                    "精彩的游戏体验以及更多内容"
                            },
                            "项目作者：",
                            "你的进度：",
                            "点击按钮继续。",
                            "正在保存进度...",
                            "介绍已完成。祝你游戏愉快！",
                            "正在准备",
                            "正在准备你的冒险...",
                            "祝你冒险愉快",
                            "开始游戏",
                            "继续",
                            "正在保存...",
                            "已完成 · 10/10",
                            "语言",
                            "选择语言",
                            "所选语言将应用于 One Block+ 世界。",
                            "自动"
                    )),

                    Map.entry("zht", new Translation(
                            "一個方塊+",
                            "在 One Block+ 展開全新冒險！",
                            "歡迎來到 One Block+ 專案！",
                            "One Block+ 是一個獨立的遊戲專案，擁有自己的世界、氛圍與冒險內容。",
                            "探索這個世界的秘密，解鎖新的關卡，熟悉遊戲機制，一步一步發展你的島嶼。",
                            "精彩內容：",
                            new String[]{
                                    "冒險與世界探索",
                                    "充滿故事的冒險",
                                    "有趣的遊戲機制",
                                    "精彩的遊戲體驗以及更多內容"
                            },
                            "專案作者：",
                            "你的進度：",
                            "按下按鈕以繼續。",
                            "正在儲存進度...",
                            "介紹已完成。祝你遊戲愉快！",
                            "正在準備",
                            "正在準備你的冒險...",
                            "祝你冒險愉快",
                            "開始遊戲",
                            "繼續",
                            "正在儲存...",
                            "已完成 · 10/10",
                            "語言",
                            "選擇語言",
                            "選擇的語言將套用於 One Block+ 世界。",
                            "自動"
                    ))
            );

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

        if (continueButton == null
                || authorLink == null
                || languageButton == null
                || languageClose == null
                || languageMenu == null) {

            return false;
        }

        continueButton.addEventListener(
                "click",
                this::handleContinue
        );

        authorLink.addEventListener(
                "click",
                this::handleAuthorLink
        );

        languageButton.addEventListener(
                "click",
                this::handleLanguageToggle
        );

        languageClose.addEventListener(
                "click",
                this::handleLanguageClose
        );

        /*
         * Подключаем обработчики ко всем 22 языкам.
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

        // Обновляем только прогресс и основную кнопку.
        // Остальные элементы интерфейса не трогаем.
        updateProgressDisplay();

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
         * Существующая система выбора языка:
         *
         * 32 = auto
         * 33 = cs
         * ...
         * 53 = zht
         */
        minecraft.getConnection().sendCommand(
                "trigger ija-a4-trigger set " + triggerValue
        );

        /*
         * Переключаем локализацию интерфейса сразу.
         * Сервер сохраняет язык через datapack.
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

        boolean languageChanged = newLanguage != null
                && !newLanguage.equals(language);

        progress = Math.max(
                0,
                Math.min(MAX_STEP, newProgress)
        );

        if (languageChanged) {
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

        // Полный интерфейс обновляем только при реальной смене языка.
        // Обычное обновление прогресса не должно перерисовывать экран.
        if (languageChanged) {
            updateDocument();
        } else {
            updateProgressDisplay();
        }
    }

    /**
     * Возвращает перевод текущего языка.
     *
     * При неподдерживаемом языке используется английский.
     */
    private Translation texts() {

        return TRANSLATIONS.getOrDefault(
                resolvedLanguage(),
                TRANSLATIONS.get("en")
        );
    }

    /**
     * Обновляет содержимое HTML-документа.
     */
    private void updateDocument() {

        Document document = getLinkedDocument();

        if (document == null || !document.isActive()) {
            return;
        }

        Translation text = texts();

        setText(document, "screen-title", text.title());

        setText(document, "header-subtitle", text.headerSubtitle());

        setText(document, "welcome-heading", text.welcomeHeading());

        setText(document, "paragraph-one", text.paragraphOne());

        setText(document, "paragraph-two", text.paragraphTwo());

        setText(document, "features-heading", text.featuresHeading());

        String[] featureTexts = text.features();

        for (int i = 0; i < featureTexts.length; i++) {

            setText(
                    document,
                    "feature-" + (i + 1),
                    featureTexts[i]
            );
        }

        setText(document, "author-heading", text.authorHeading());

        setText(document, "author-link", "FoxMediaX");

        setText(document, "progress-heading", text.progressHeading());

        setText(document, "loading-title", text.loadingTitle());

        setText(document, "loading-subtitle", text.loadingSubtitle());

        setText(document, "footer-note", text.footerNote());

        /*
         * Обновляем кнопку выбора языка.
         */
        Element languageButton =
                document.getElementById("language-button");

        if (languageButton != null) {

            languageButton.setTextContent(
                    languageButtonText()
            );
        }

        /*
         * Переводим меню локализации.
         */
        setText(
                document,
                "language-menu-title",
                text.languageMenuTitle()
        );

        setText(
                document,
                "language-menu-note",
                text.languageMenuNote()
        );

        setText(
                document,
                "language-auto",
                text.automaticLanguageLabel()
        );

        /*
         * Выделяем текущий язык.
         */
        updateLanguageOptions(document);

        /*
         * Обновляем направление текста для RTL-языков.
         */
        document.body.setAttribute(
                "dir",
                isRightToLeftLanguage() ? "rtl" : "ltr"
        );

        /*
         * Отдельно обновляем только элементы прогресса.
         */
        updateProgressDisplay(document);

        /*
         * Восстанавливаем состояние после Hot Reload.
         */
        updateLanguageMenuState(document);

        updateReadyState();
    }

    /**
     * Обновляет только элементы, связанные с прогрессом.
     * Не затрагивает кнопку языка, меню и остальную панель.
     */
    private void updateProgressDisplay() {

        Document document = getLinkedDocument();

        if (document == null || !document.isActive()) {
            return;
        }

        updateProgressDisplay(document);
    }

    private void updateProgressDisplay(Document document) {

        if (document == null || !document.isActive()) {
            return;
        }

        Translation text = texts();

        setText(
                document,
                "progress-description",
                progressDescription()
        );

        setText(
                document,
                "step-count",
                progress + "/10"
        );

        /*
         * Обновляем основную кнопку.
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
         * Обновляем ширину полосы прогресса.
         */
        Element progressBar =
                document.getElementById("progress-bar");

        if (progressBar != null) {

            progressBar.setAttribute(
                    "style",
                    "width: " + (progress * 10) + "%;"
            );
        }
    }

    /**
     * Подсвечивает выбранную локализацию.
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
     * Обновляет открытое или закрытое состояние меню.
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
     * Возвращает код выбранного языка.
     */
    private String selectedLanguageCode() {

        if (language == null || language.isBlank()) {
            return "auto";
        }

        return language.toLowerCase(Locale.ROOT);
    }

    /**
     * Текст кнопки переключения локализации.
     */
    private String languageButtonText() {

        return texts().languageLabel()
                + " · "
                + selectedLanguageCode().toUpperCase(Locale.ROOT)
                + " ▼";
    }

    /**
     * Текст основной кнопки.
     */
    private String buttonText() {

        Translation text = texts();

        if (pending) {
            return text.savingButton();
        }

        if (progress >= MAX_STEP) {
            return text.completedButton();
        }

        if (progress > 0) {

            return text.continueButton()
                    + " · "
                    + progress
                    + "/10";
        }

        return text.startButton();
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

    private String progressDescription() {

        Translation text = texts();

        if (pending) {
            return text.progressSaving();
        }

        if (progress >= MAX_STEP) {
            return text.progressCompleted();
        }

        return text.progressPrompt();
    }

    /**
     * Определяет фактический язык Minecraft.
     */
    private String resolvedLanguage() {

        String code = selectedLanguageCode();

        /*
         * В режиме auto используем язык Minecraft.
         */
        if (code.equals("auto")) {

            code = Minecraft.getInstance()
                    .getLanguageManager()
                    .getSelected()
                    .toLowerCase(Locale.ROOT);
        }

        /*
         * Обрабатываем китайские варианты.
         */
        if (code.equals("zh_cn")
                || code.equals("zh_sg")) {

            return "zhs";
        }

        if (code.equals("zh_tw")
                || code.equals("zh_hk")
                || code.equals("zh_mo")) {

            return "zht";
        }

        /*
         * Убираем региональный суффикс:
         * de_de -> de
         * en_us -> en
         * pt_br -> pt
         */
        int separator = code.indexOf('_');

        if (separator >= 0) {
            code = code.substring(0, separator);
        }

        return code;
    }

    /**
     * Проверяет необходимость направления справа налево.
     */
    private boolean isRightToLeftLanguage() {

        String code = resolvedLanguage();

        return code.equals("fa")
                || code.equals("he");
    }
}
