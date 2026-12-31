package net.foxmediax.oneblockplus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import java.util.Set;

public final class OneBlockMenuBackground {

    public enum Scene {
        MEADOW,
        DUSK_FOREST,
        BIRCH_GROVE,
        VILLAGE,
        MOUNTAIN_MEADOW,
        SNOWY_TAIGA,
        STONE_HILLS,
        LUSH_CAVE,
        CHERRY_GROVE
    }

    private record Palette(
            int skyTop,
            int skyBottom,
            int cloud,
            int sun,
            int farHill,
            int middleHill,
            int nearHill,
            int ground,
            int dirt,
            int grass,
            int treeTrunk,
            int foliage,
            int foliageLight,
            int accent,
            int shadow,
            boolean night,
            boolean snowy,
            boolean cherry,
            boolean village,
            boolean floatingIsland
    ) {
    }

    private static final Set<String> CUSTOM_SCREENS = Set.of(
            "OneBlockMainMenuScreen",
            "OneBlockPauseMenuScreen",
            "OneBlockSettingsScreen",
            "OneBlockWorldSelectionScreen",
            "OneBlockStartupLoadingScreen",
            "CinematicLoadingScreen",
            "WelcomeScreen"
    );

    private static final Set<String> VANILLA_SCREENS = Set.of(
            "CreateWorldScreen",
            "EditWorldScreen",
            "OptimizeWorldScreen",
            "ExperimentsScreen",
            "JoinMultiplayerScreen",
            "MultiplayerScreen",
            "DirectJoinServerScreen",
            "ManageServerScreen",
            "EditServerScreen",
            "VideoSettingsScreen",
            "SoundOptionsScreen",
            "KeyBindsScreen",
            "LanguageSelectScreen",
            "AccessibilityOptionsScreen",
            "ChatOptionsScreen",
            "MouseSettingsScreen",
            "SkinCustomizationScreen",
            "PackSelectionScreen",
            "TelemetryInfoScreen",
            "WorldOptionsScreen",
            "WorldCreationGameRulesScreen"
    );

    private OneBlockMenuBackground() {
    }

    /**
     * Проверяет, следует ли заменить стандартный фон
     * у конкретной страницы Minecraft.
     *
     * Специальные экраны One Block+ рисуют фон самостоятельно.
     */
    public static boolean shouldRenderVanillaBackground(
            Screen screen
    ) {

        if (screen == null) {
            return false;
        }

        String name =
                screen.getClass().getSimpleName();

        if (CUSTOM_SCREENS.contains(name)) {
            return false;
        }

        if (name.equals("AdminPanelScreen")) {
            return true;
        }

        if (VANILLA_SCREENS.contains(name)) {
            return true;
        }

        return name.endsWith("OptionsScreen")
                || name.endsWith("SettingsScreen")
                || name.endsWith("ControlsScreen")
                || name.endsWith("CustomizationScreen");
    }

    /**
     * Определяет биом для стандартных экранов Minecraft.
     */
    public static Scene sceneFor(Screen screen) {

        if (screen == null) {
            return Scene.MEADOW;
        }

        String name =
                screen.getClass().getSimpleName();

        if (name.equals("CreateWorldScreen")
                || name.equals("WorldCreationGameRulesScreen")
                || name.equals("ExperimentsScreen")) {

            return Scene.MOUNTAIN_MEADOW;
        }

        if (name.equals("JoinMultiplayerScreen")
                || name.equals("MultiplayerScreen")
                || name.equals("DirectJoinServerScreen")
                || name.equals("ManageServerScreen")
                || name.equals("EditServerScreen")) {

            return Scene.SNOWY_TAIGA;
        }

        if (name.equals("VideoSettingsScreen")) {
            return Scene.STONE_HILLS;
        }

        if (name.equals("SoundOptionsScreen")) {
            return Scene.LUSH_CAVE;
        }

        if (name.equals("KeyBindsScreen")
                || name.equals("MouseSettingsScreen")) {

            return Scene.BIRCH_GROVE;
        }

        if (name.equals("LanguageSelectScreen")) {
            return Scene.CHERRY_GROVE;
        }

        if (name.equals("AccessibilityOptionsScreen")) {
            return Scene.MEADOW;
        }

        if (name.equals("ChatOptionsScreen")
                || name.equals("TelemetryInfoScreen")) {

            return Scene.DUSK_FOREST;
        }

        if (name.equals("SkinCustomizationScreen")) {
            return Scene.VILLAGE;
        }

        if (name.equals("PackSelectionScreen")) {
            return Scene.MOUNTAIN_MEADOW;
        }

        if (name.equals("AdminPanelScreen")) {
            return Scene.VILLAGE;
        }

        if (name.equals("EditWorldScreen")
                || name.equals("OptimizeWorldScreen")
                || name.equals("WorldOptionsScreen")) {

            return Scene.BIRCH_GROVE;
        }

        return Scene.MEADOW;
    }

    /**
     * Основная отрисовка сцены.
     */
    public static void render(
            Screen screen,
            GuiGraphicsExtractor graphics,
            Scene scene
    ) {

        if (screen == null || scene == null) {
            return;
        }

        int width = screen.width;
        int height = screen.height;

        if (width <= 0 || height <= 0) {
            return;
        }

        Palette palette =
                paletteFor(scene);

        long time =
                OneBlockUiAnimations.nowMillis();

        int unit =
                Math.max(
                        2,
                        Math.min(
                                6,
                                Math.min(width / 145, height / 82)
                        )
                );

        /*
         * Небо.
         */
        graphics.fillGradient(
                0,
                0,
                width,
                height,
                palette.skyTop(),
                palette.skyBottom()
        );

        /*
         * Солнце или луна.
         */
        drawCelestialBody(
                graphics,
                width,
                height,
                unit,
                palette
        );

        /*
         * Облака.
         */
        drawClouds(
                graphics,
                width,
                height,
                unit,
                palette,
                time
        );

        /*
         * Дальние горы и холмы.
         */
        int farBase =
                Math.round(height * 0.70F);

        drawStepHill(
                graphics,
                width / 5,
                farBase,
                Math.round(width * 0.30F),
                Math.round(height * 0.23F),
                unit,
                palette.farHill()
        );

        drawStepHill(
                graphics,
                width * 3 / 5,
                farBase + unit * 2,
                Math.round(width * 0.36F),
                Math.round(height * 0.19F),
                unit,
                palette.farHill()
        );

        drawStepHill(
                graphics,
                width - unit * 4,
                farBase + unit,
                Math.round(width * 0.25F),
                Math.round(height * 0.16F),
                unit,
                palette.farHill()
        );

        /*
         * Средний слой ландшафта.
         */
        drawStepHill(
                graphics,
                width / 4,
                Math.round(height * 0.76F),
                Math.round(width * 0.35F),
                Math.round(height * 0.16F),
                unit,
                palette.middleHill()
        );

        drawStepHill(
                graphics,
                width * 3 / 4,
                Math.round(height * 0.77F),
                Math.round(width * 0.36F),
                Math.round(height * 0.17F),
                unit,
                palette.middleHill()
        );

        /*
         * Земля и трава.
         */
        int groundY =
                Math.round(height * 0.74F);

        drawGround(
                graphics,
                width,
                height,
                groundY,
                unit,
                palette
        );

        /*
         * Деревья на заднем плане.
         */
        drawTree(
                graphics,
                width / 10,
                groundY + unit * 2,
                unit * 10,
                unit,
                palette
        );

        drawTree(
                graphics,
                width * 3 / 10,
                groundY + unit,
                unit * 8,
                unit,
                palette
        );

        drawTree(
                graphics,
                width * 7 / 10,
                groundY + unit * 2,
                unit * 9,
                unit,
                palette
        );

        drawTree(
                graphics,
                width * 9 / 10,
                groundY + unit,
                unit * 11,
                unit,
                palette
        );

        /*
         * Деревня для экрана выбора мира.
         */
        if (palette.village()) {

            drawVillage(
                    graphics,
                    width,
                    groundY,
                    unit,
                    palette
            );
        }

        /*
         * Парящие острова для главного меню.
         */
        if (palette.floatingIsland()) {

            drawFloatingIsland(
                    graphics,
                    width / 2,
                    Math.round(height * 0.48F),
                    unit * 5,
                    palette
            );

            drawFloatingIsland(
                    graphics,
                    width * 4 / 5,
                    Math.round(height * 0.35F),
                    unit * 2,
                    palette
            );
        }

        /*
         * Цветы, трава и мелкие детали.
         */
        drawFlowers(
                graphics,
                width,
                groundY,
                unit,
                palette
        );

        /*
         * Естественные частицы: листья, лепестки или снег.
         */
        drawNatureParticles(
                graphics,
                width,
                height,
                unit,
                palette,
                time
        );

        /*
         * Лёгкое затемнение для читаемости интерфейса.
         * Не заменяет и не закрывает сами игровые элементы.
         */
        graphics.fill(
                0,
                0,
                width,
                height,
                0x30030904
        );

        graphics.fillGradient(
                0,
                Math.round(height * 0.42F),
                width,
                height,
                0x00000000,
                palette.shadow()
        );
    }

    /*
     * ==============================================
     * ПАЛИТРЫ БИОМОВ
     * ==============================================
     */

    private static Palette paletteFor(Scene scene) {

        return switch (scene) {

            case MEADOW -> new Palette(
                    0xFF79B5D9,
                    0xFFE0CDA1,
                    0xFFF0EDE1,
                    0xFFFFD879,
                    0xFF6689A0,
                    0xFF64834A,
                    0xFF486D37,
                    0xFF42652F,
                    0xFF725039,
                    0xFF8DAF54,
                    0xFF775034,
                    0xFF497A3A,
                    0xFF79A84B,
                    0xFFC1D889,
                    0x8B071009,
                    false,
                    false,
                    false,
                    false,
                    true
            );

            case DUSK_FOREST -> new Palette(
                    0xFF394E5D,
                    0xFF92765A,
                    0xFFB7B6A1,
                    0xFFE4A76A,
                    0xFF394A43,
                    0xFF263B2B,
                    0xFF192B20,
                    0xFF17271B,
                    0xFF483A2B,
                    0xFF536F3A,
                    0xFF60452E,
                    0xFF29452C,
                    0xFF486C3C,
                    0xFFB1A16C,
                    0xC009100B,
                    true,
                    false,
                    false,
                    false,
                    false
            );

            case BIRCH_GROVE -> new Palette(
                    0xFF76AFCF,
                    0xFFD8D8B7,
                    0xFFF2F0DB,
                    0xFFFFE6A3,
                    0xFF829B8A,
                    0xFF648B63,
                    0xFF456C45,
                    0xFF3B603A,
                    0xFF6D5139,
                    0xFF92AD68,
                    0xFFE1D6B2,
                    0xFF527B43,
                    0xFF8FAF60,
                    0xFFD5E5AD,
                    0x92071108,
                    false,
                    false,
                    false,
                    false,
                    false
            );

            case VILLAGE -> new Palette(
                    0xFF79B7DE,
                    0xFFE4D1A7,
                    0xFFF5F0DC,
                    0xFFFFD77A,
                    0xFF839D9A,
                    0xFF78975A,
                    0xFF547B3D,
                    0xFF496C35,
                    0xFF80583C,
                    0xFF92B45B,
                    0xFF805638,
                    0xFF4F783B,
                    0xFF80A84D,
                    0xFFD5DDA0,
                    0x98060D06,
                    false,
                    false,
                    false,
                    true,
                    false
            );

            case MOUNTAIN_MEADOW -> new Palette(
                    0xFF85BBD9,
                    0xFFE1DAB9,
                    0xFFF5F1E2,
                    0xFFFFE0A1,
                    0xFF9AA9A4,
                    0xFF708E78,
                    0xFF54754D,
                    0xFF496B3D,
                    0xFF766044,
                    0xFF8AA85B,
                    0xFF77553B,
                    0xFF477343,
                    0xFF78A45C,
                    0xFFE0E7BB,
                    0x90050B07,
                    false,
                    false,
                    false,
                    false,
                    false
            );

            case SNOWY_TAIGA -> new Palette(
                    0xFF6C91B0,
                    0xFFD1DCE0,
                    0xFFF7F8F3,
                    0xFFE9E6D0,
                    0xFF657D8A,
                    0xFF4D6766,
                    0xFF344C46,
                    0xFF293C34,
                    0xFF62584A,
                    0xFFB8C6C1,
                    0xFF5C4630,
                    0xFF294B3A,
                    0xFF668B65,
                    0xFFE6E9DB,
                    0xA2070D0B,
                    false,
                    true,
                    false,
                    false,
                    false
            );

            case STONE_HILLS -> new Palette(
                    0xFF6D94B3,
                    0xFFC4C6B9,
                    0xFFE4E6DD,
                    0xFFF0D49A,
                    0xFF758A91,
                    0xFF65746B,
                    0xFF495A4A,
                    0xFF3B4D3D,
                    0xFF625747,
                    0xFF718B52,
                    0xFF62503C,
                    0xFF536C42,
                    0xFF82965D,
                    0xFFD7D8B2,
                    0xA5060A08,
                    false,
                    false,
                    false,
                    false,
                    false
            );

            case LUSH_CAVE -> new Palette(
                    0xFF374E49,
                    0xFF72816A,
                    0xFF9EAD8B,
                    0xFFB8C984,
                    0xFF405A45,
                    0xFF304B36,
                    0xFF1E3829,
                    0xFF182B20,
                    0xFF514736,
                    0xFF4B7947,
                    0xFF5A4934,
                    0xFF31593B,
                    0xFF6D9A59,
                    0xFFA8C783,
                    0xC608100A,
                    true,
                    false,
                    false,
                    false,
                    false
            );

            case CHERRY_GROVE -> new Palette(
                    0xFF759DC9,
                    0xFFE5B7A9,
                    0xFFFFE9E5,
                    0xFFFFD79B,
                    0xFF8D9CA7,
                    0xFF94778A,
                    0xFF70536C,
                    0xFF51433F,
                    0xFF70503C,
                    0xFF91A65C,
                    0xFF71503A,
                    0xFF9A627E,
                    0xFFD58DAD,
                    0xFFFFD4E1,
                    0x990A080C,
                    false,
                    false,
                    true,
                    false,
                    false
            );
        };
    }

    /*
     * ==============================================
     * НЕБО И СОЛНЦЕ
     * ==============================================
     */

    private static void drawCelestialBody(
            GuiGraphicsExtractor graphics,
            int width,
            int height,
            int unit,
            Palette palette
    ) {

        int size =
                Math.max(12, unit * 7);

        int x =
                width - Math.max(45, width / 7);

        int y =
                Math.max(22, height / 7);

        graphics.fill(
                x,
                y,
                x + size,
                y + size,
                palette.sun()
        );

        if (!palette.night()) {

            graphics.fill(
                    x - unit,
                    y + unit * 2,
                    x + size + unit,
                    y + size - unit * 2,
                    alpha(palette.sun(), 0.24F)
            );

            graphics.fill(
                    x + unit * 2,
                    y - unit,
                    x + size - unit * 2,
                    y + size + unit,
                    alpha(palette.sun(), 0.24F)
            );

        } else {

            graphics.fill(
                    x + size / 3,
                    y - unit,
                    x + size + unit,
                    y + size / 2,
                    palette.skyTop()
            );
        }
    }

    private static void drawClouds(
            GuiGraphicsExtractor graphics,
            int width,
            int height,
            int unit,
            Palette palette,
            long time
    ) {

        int travel =
                Math.max(1, width + unit * 24);

        int firstX =
                Math.floorMod((int) (time / 85L), travel) - unit * 12;

        int secondX =
                Math.floorMod(
                        (int) (time / 105L + width / 2L),
                        travel
                ) - unit * 12;

        drawCloud(
                graphics,
                firstX,
                Math.max(18, height / 5),
                unit,
                palette.cloud()
        );

        drawCloud(
                graphics,
                secondX,
                Math.max(28, height / 3),
                unit,
                palette.cloud()
        );
    }

    private static void drawCloud(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int unit,
            int color
    ) {

        graphics.fill(
                x + unit * 2,
                y,
                x + unit * 7,
                y + unit * 2,
                color
        );

        graphics.fill(
                x,
                y + unit * 2,
                x + unit * 10,
                y + unit * 4,
                color
        );

        graphics.fill(
                x + unit * 3,
                y + unit * 4,
                x + unit * 8,
                y + unit * 5,
                color
        );
    }

    /*
     * ==============================================
     * БЛОЧНЫЕ ГОРЫ
     * ==============================================
     */

    private static void drawStepHill(
            GuiGraphicsExtractor graphics,
            int centerX,
            int baseY,
            int halfWidth,
            int peakHeight,
            int unit,
            int color
    ) {

        halfWidth =
                Math.max(unit * 3, halfWidth);

        peakHeight =
                Math.max(unit * 3, peakHeight);

        int rows = 7;

        int rowHeight =
                Math.max(1, peakHeight / rows);

        for (int row = 0; row < rows; row++) {

            int inset =
                    row * halfWidth / rows;

            int top =
                    baseY - peakHeight + row * rowHeight;

            graphics.fill(
                    centerX - halfWidth + inset,
                    top,
                    centerX + halfWidth - inset,
                    top + rowHeight + 1,
                    color
            );
        }
    }

    /*
     * ==============================================
     * ЗЕМЛЯ И РАСТИТЕЛЬНОСТЬ
     * ==============================================
     */

    private static void drawGround(
            GuiGraphicsExtractor graphics,
            int width,
            int height,
            int groundY,
            int unit,
            Palette palette
    ) {

        graphics.fill(
                0,
                groundY,
                width,
                height,
                palette.ground()
        );

        graphics.fill(
                0,
                groundY,
                width,
                groundY + unit * 3,
                palette.grass()
        );

        graphics.fill(
                0,
                groundY + unit * 3,
                width,
                groundY + unit * 5,
                palette.dirt()
        );

        /*
         * Неровная поверхность травы.
         */
        for (int i = 0; i < 15; i++) {

            int x =
                    i * width / 14;

            int variation =
                    Math.floorMod(i * 7, unit * 3 + 1);

            graphics.fill(
                    x,
                    groundY - variation,
                    x + Math.max(unit * 2, width / 24),
                    groundY + unit,
                    palette.grass()
            );
        }

        /*
         * Нижние слои земли.
         */
        for (int row = 0; row < 5; row++) {

            int y =
                    groundY + unit * 5 + row * unit * 2;

            if (y >= height) {
                break;
            }

            graphics.fill(
                    0,
                    y,
                    width,
                    Math.min(height, y + unit),
                    row % 2 == 0
                            ? palette.dirt()
                            : palette.shadow()
            );
        }

        /*
         * Небольшие выступы и камни.
         */
        for (int i = 0; i < 10; i++) {

            int x =
                    Math.floorMod(i * 113 + width / 13, Math.max(1, width));

            int y =
                    groundY + unit * 4 + Math.floorMod(i * 5, unit * 4);

            graphics.fill(
                    x,
                    y,
                    x + unit * 2,
                    y + unit,
                    palette.dirt()
            );
        }
    }

    /**
     * Квадратная крона дерева.
     */
    private static void drawTree(
            GuiGraphicsExtractor graphics,
            int centerX,
            int groundY,
            int size,
            int unit,
            Palette palette
    ) {

        int trunkWidth =
                Math.max(3, unit * 2);

        int trunkHeight =
                Math.max(unit * 7, size);

        int trunkX =
                centerX - trunkWidth / 2;

        int trunkY =
                groundY - trunkHeight;

        graphics.fill(
                trunkX,
                trunkY,
                trunkX + trunkWidth,
                groundY,
                palette.treeTrunk()
        );

        graphics.fill(
                trunkX,
                trunkY + unit * 2,
                trunkX + Math.max(1, unit / 2),
                groundY - unit,
                alpha(palette.treeTrunk(), 0.55F)
        );

        int crownWidth =
                Math.max(unit * 7, size);

        int crownHeight =
                Math.max(unit * 7, size);

        int crownY =
                trunkY - crownHeight / 2;

        /*
         * Крона строится несколькими прямоугольными слоями.
         * У черешни она шире, у ели — ступенчатая.
         */
        if (palette.snowy()) {

            for (int row = 0; row < 4; row++) {

                int rowWidth =
                        crownWidth - row * unit * 2;

                int rowY =
                        crownY + row * unit * 2;

                graphics.fill(
                        centerX - rowWidth / 2,
                        rowY,
                        centerX + rowWidth / 2,
                        rowY + unit * 3,
                        palette.foliage()
                );

                graphics.fill(
                        centerX - rowWidth / 2,
                        rowY,
                        centerX + rowWidth / 2,
                        rowY + unit,
                        palette.foliageLight()
                );

                graphics.fill(
                        centerX - rowWidth / 2 + unit,
                        rowY + unit,
                        centerX + rowWidth / 2 - unit,
                        rowY + unit * 2,
                        palette.cloud()
                );
            }

        } else {

            int layerWidth =
                    palette.cherry()
                            ? crownWidth + unit * 3
                            : crownWidth;

            graphics.fill(
                    centerX - layerWidth / 3,
                    crownY,
                    centerX + layerWidth / 3,
                    crownY + unit * 3,
                    palette.foliageLight()
            );

            graphics.fill(
                    centerX - layerWidth / 2,
                    crownY + unit * 2,
                    centerX + layerWidth / 2,
                    crownY + unit * 6,
                    palette.foliage()
            );

            graphics.fill(
                    centerX - layerWidth / 3,
                    crownY + unit * 5,
                    centerX + layerWidth / 3,
                    crownY + unit * 7,
                    palette.foliage()
            );

            graphics.fill(
                    centerX - layerWidth / 4,
                    crownY + unit * 2,
                    centerX - layerWidth / 8,
                    crownY + unit * 3,
                    palette.foliageLight()
            );

            graphics.fill(
                    centerX + layerWidth / 8,
                    crownY + unit * 4,
                    centerX + layerWidth / 3,
                    crownY + unit * 5,
                    palette.foliageLight()
            );
        }

        /*
         * Контур помогает сохранить блочную форму.
         */
        graphics.fill(
                centerX - unit,
                crownY + unit * 3,
                centerX + unit,
                crownY + unit * 4,
                alpha(palette.accent(), 0.28F)
        );
    }

    /*
     * ==============================================
     * ДЕРЕВНЯ
     * ==============================================
     */

    private static void drawVillage(
            GuiGraphicsExtractor graphics,
            int width,
            int groundY,
            int unit,
            Palette palette
    ) {

        int houseWidth =
                unit * 14;

        int houseHeight =
                unit * 9;

        drawHouse(
                graphics,
                width / 3,
                groundY,
                houseWidth,
                houseHeight,
                unit,
                palette
        );

        drawHouse(
                graphics,
                width * 2 / 3,
                groundY + unit,
                houseWidth + unit * 3,
                houseHeight + unit,
                unit,
                palette
        );

        drawHouse(
                graphics,
                width / 2,
                groundY + unit * 2,
                houseWidth - unit * 3,
                houseHeight - unit * 2,
                unit,
                palette
        );

        /*
         * Дорога между домами.
         */
        graphics.fill(
                width / 3,
                groundY + unit * 3,
                width * 2 / 3,
                groundY + unit * 5,
                0xFF9A7B53
        );

        graphics.fill(
                width * 2 / 5,
                groundY + unit * 5,
                width * 3 / 5,
                groundY + unit * 7,
                0xFF9A7B53
        );
    }

    private static void drawHouse(
            GuiGraphicsExtractor graphics,
            int centerX,
            int groundY,
            int houseWidth,
            int houseHeight,
            int unit,
            Palette palette
    ) {

        int left =
                centerX - houseWidth / 2;

        int top =
                groundY - houseHeight;

        int wall =
                0xFFB99A6A;

        int wood =
                0xFF805637;

        graphics.fill(
                left,
                top,
                left + houseWidth,
                groundY,
                wall
        );

        graphics.outline(
                left,
                top,
                houseWidth,
                houseHeight,
                palette.treeTrunk()
        );

        /*
         * Ступенчатая крыша.
         */
        for (int row = 0; row < 4; row++) {

            int inset =
                    row * unit * 2;

            graphics.fill(
                    left - unit + inset,
                    top - unit * (4 - row),
                    left + houseWidth + unit - inset,
                    top - unit * (3 - row),
                    wood
            );
        }

        /*
         * Окна.
         */
        graphics.fill(
                left + unit * 2,
                top + unit * 3,
                left + unit * 5,
                top + unit * 6,
                0xFF8DB9C1
        );

        graphics.fill(
                left + houseWidth - unit * 5,
                top + unit * 3,
                left + houseWidth - unit * 2,
                top + unit * 6,
                0xFF8DB9C1
        );

        /*
         * Дверь.
         */
        graphics.fill(
                centerX - unit * 2,
                groundY - unit * 5,
                centerX + unit * 2,
                groundY,
                0xFF5D3F2B
        );

        graphics.fill(
                centerX + unit,
                groundY - unit * 3,
                centerX + unit * 2,
                groundY - unit * 2,
                0xFFD8B86D
        );
    }

    /*
     * ==============================================
     * ПАРЯЩИЙ БЛОК
     * ==============================================
     */

    private static void drawFloatingIsland(
            GuiGraphicsExtractor graphics,
            int centerX,
            int centerY,
            int size,
            Palette palette
    ) {

        int half =
                Math.max(4, size);

        int top =
                centerY;

        /*
         * Верхняя площадка.
         */
        graphics.fill(
                centerX - half,
                top,
                centerX + half,
                top + size / 3,
                palette.grass()
        );

        graphics.fill(
                centerX - half + 2,
                top + size / 3,
                centerX + half - 2,
                top + size,
                palette.dirt()
        );

        /*
         * Сходящиеся слои земли.
         */
        graphics.fill(
                centerX - half + size / 5,
                top + size,
                centerX + half - size / 5,
                top + size + size / 2,
                palette.dirt()
        );

        graphics.fill(
                centerX - half + size / 3,
                top + size + size / 2,
                centerX + half - size / 3,
                top + size + size,
                palette.shadow()
        );

        graphics.fill(
                centerX - half,
                top - 2,
                centerX + half,
                top + 2,
                palette.foliageLight()
        );
    }

    /*
     * ==============================================
     * ЦВЕТЫ И ДЕТАЛИ
     * ==============================================
     */

    private static void drawFlowers(
            GuiGraphicsExtractor graphics,
            int width,
            int groundY,
            int unit,
            Palette palette
    ) {

        for (int i = 0; i < 16; i++) {

            int x =
                    Math.floorMod(
                            i * 73 + width / 19,
                            Math.max(1, width)
                    );

            int y =
                    groundY + Math.floorMod(i * 11, unit * 4 + 1);

            int stem =
                    palette.foliage();

            int flower =
                    palette.cherry()
                            ? 0xFFF0B7D0
                            : (i % 3 == 0 ? 0xFFE4C76B : 0xFFD8DDB0);

            graphics.fill(
                    x,
                    y,
                    x + 1,
                    y + unit * 2,
                    stem
            );

            graphics.fill(
                    x - 1,
                    y - 2,
                    x + unit,
                    y,
                    flower
            );
        }
    }

    private static void drawNatureParticles(
            GuiGraphicsExtractor graphics,
            int width,
            int height,
            int unit,
            Palette palette,
            long time
    ) {

        for (int i = 0; i < 12; i++) {

            int travelX =
                    Math.max(1, width + unit * 8);

            int x =
                    Math.floorMod(
                            (int) (i * 97L + time / 55L),
                            travelX
                    ) - unit * 3;

            int y =
                    Math.floorMod(
                            (int) (i * 61L + time / 83L),
                            Math.max(1, height)
                    );

            int color;

            if (palette.snowy()) {
                color = palette.cloud();
            } else if (palette.cherry()) {
                color = palette.foliageLight();
            } else {
                color = palette.accent();
            }

            int size =
                    i % 3 == 0 ? unit * 2 : unit;

            graphics.fill(
                    x,
                    y,
                    x + size,
                    y + size,
                    alpha(color, 0.55F)
            );

            if (palette.cherry()) {

                graphics.fill(
                        x + size,
                        y + size / 2,
                        x + size * 2,
                        y + size,
                        alpha(color, 0.38F)
                );
            }
        }
    }

    private static int alpha(
            int color,
            float multiplier
    ) {

        int original =
                (color >>> 24) & 0xFF;

        int adjusted =
                Math.round(
                        original
                                * Math.max(0.0F, Math.min(1.0F, multiplier))
                );

        return (color & 0x00FFFFFF)
                | (adjusted << 24);
    }
}