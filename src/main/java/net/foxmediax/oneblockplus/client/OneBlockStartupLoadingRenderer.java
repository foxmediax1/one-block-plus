package net.foxmediax.oneblockplus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public final class OneBlockStartupLoadingRenderer {

    private static boolean initialOverlayClaimed;

    private static float displayedProgress;

    private static long lastFrameTime;

    private static long completedAt = -1L;

    private static final long FADE_OUT_DURATION = 750L;

    private OneBlockStartupLoadingRenderer() {
    }

    /**
     * Разрешает использовать оформление только для самого
     * первого LoadingOverlay в текущем запуске клиента.
     *
     * Последующие перезагрузки ресурсов, например F3 + T,
     * остаются со стандартным экраном Minecraft.
     */
    public static boolean claimInitialOverlay() {

        if (initialOverlayClaimed) {
            return false;
        }

        initialOverlayClaimed = true;

        displayedProgress = 0.0F;
        lastFrameTime = 0L;
        completedAt = -1L;

        return true;
    }

    /**
     * Отрисовка заставки.
     *
     * actualProgress — фактический прогресс ReloadInstance.
     * reloadDone — завершилась ли загрузка ресурсов.
     */
    public static void render(
            GuiGraphicsExtractor graphics,
            Minecraft minecraft,
            float actualProgress,
            boolean reloadDone
    ) {

        if (minecraft == null || minecraft.getWindow() == null) {
            return;
        }

        long now =
                System.nanoTime() / 1_000_000L;

        updateProgress(
                actualProgress,
                reloadDone,
                now
        );

        float opacity =
                getOpacity(reloadDone, now);

        if (opacity <= 0.0F) {
            return;
        }

        int width =
                minecraft.getWindow().getGuiScaledWidth();

        int height =
                minecraft.getWindow().getGuiScaledHeight();

        if (width <= 0 || height <= 0) {
            return;
        }

        float scale =
                clamp(
                        Math.min(
                                width / 854.0F,
                                height / 480.0F
                        ),
                        0.55F,
                        1.0F
                );

        boolean compact =
                width < 590 || height < 380;

        int panelWidth =
                Math.min(
                        Math.round(620.0F * Math.max(0.72F, scale)),
                        width - 24
                );

        int panelHeight =
                Math.min(
                        292,
                        height - 24
                );

        panelWidth = Math.max(1, panelWidth);
        panelHeight = Math.max(1, panelHeight);

        int panelX =
                (width - panelWidth) / 2;

        int panelY =
                (height - panelHeight) / 2;

        drawBackground(
                graphics,
                width,
                height,
                opacity,
                now
        );

        drawPanel(
                graphics,
                panelX,
                panelY,
                panelWidth,
                panelHeight,
                opacity,
                now
        );

        drawBrand(
                graphics,
                minecraft,
                panelX,
                panelY,
                panelWidth,
                scale,
                opacity,
                compact
        );

        if (compact) {

            drawCompactContent(
                    graphics,
                    minecraft,
                    panelX,
                    panelY,
                    panelWidth,
                    panelHeight,
                    scale,
                    opacity,
                    now
            );

        } else {

            drawWideContent(
                    graphics,
                    minecraft,
                    panelX,
                    panelY,
                    panelWidth,
                    panelHeight,
                    scale,
                    opacity,
                    now
            );
        }

        drawProgress(
                graphics,
                minecraft,
                panelX,
                panelY,
                panelWidth,
                panelHeight,
                opacity,
                now
        );

        drawParticles(
                graphics,
                width,
                height,
                opacity,
                now
        );
    }

    /*
     * ==============================================
     * ПРОГРЕСС И ЗАВЕРШЕНИЕ
     * ==============================================
     */

    private static void updateProgress(
            float actualProgress,
            boolean reloadDone,
            long now
    ) {

        if (lastFrameTime == 0L) {
            lastFrameTime = now;
        }

        float delta =
                clamp(
                        (now - lastFrameTime) / 1000.0F,
                        0.001F,
                        0.1F
                );

        lastFrameTime = now;

        float target =
                reloadDone
                        ? 1.0F
                        : clamp(actualProgress, 0.0F, 1.0F);

        /*
         * Сглаживаем реальные значения загрузчика.
         * Прогресс не откатывается назад.
         */
        if (target >= displayedProgress) {

            float smoothing =
                    1.0F - (float) Math.exp(-delta * 7.0F);

            displayedProgress +=
                    (target - displayedProgress) * smoothing;
        }

        if (reloadDone) {

            displayedProgress = 1.0F;

            if (completedAt < 0L) {
                completedAt = now;
            }
        }
    }

    private static float getOpacity(
            boolean reloadDone,
            long now
    ) {

        if (!reloadDone || completedAt < 0L) {
            return 1.0F;
        }

        float elapsed =
                (now - completedAt) / (float) FADE_OUT_DURATION;

        float progress =
                clamp(elapsed, 0.0F, 1.0F);

        float eased =
                progress * progress * (3.0F - 2.0F * progress);

        return 1.0F - eased;
    }

    /*
     * ==============================================
     * ФОН
     * ==============================================
     */

    private static void drawBackground(
            GuiGraphicsExtractor graphics,
            int width,
            int height,
            float opacity,
            long now
    ) {

        graphics.fillGradient(
                0,
                0,
                width,
                height,
                alpha(0xFF102016, opacity),
                alpha(0xFF040705, opacity)
        );

        /*
         * Мягкое центральное свечение.
         */
        int centerX = width / 2;
        int centerY = height / 2;

        int glowWidth =
                Math.min(width, height);

        int glowLeft =
                centerX - glowWidth / 2;

        int glowTop =
                centerY - glowWidth / 2;

        graphics.fill(
                glowLeft,
                glowTop,
                centerX + glowWidth / 2,
                centerY + glowWidth / 2,
                alpha(0x143F682C, opacity)
        );

        /*
         * Еле заметная пиксельная сетка.
         */
        int gridStep = 36;

        int offset =
                (int) (now / 90L % gridStep);

        for (int x = -gridStep; x < width + gridStep; x += gridStep) {

            int px = x + offset;

            graphics.fill(
                    px,
                    0,
                    px + 1,
                    height,
                    alpha(0x0C9BBE72, opacity)
            );
        }

        for (int y = -gridStep; y < height + gridStep; y += gridStep) {

            int py = y + offset;

            graphics.fill(
                    0,
                    py,
                    width,
                    py + 1,
                    alpha(0x0C9BBE72, opacity)
            );
        }
    }

    /*
     * ==============================================
     * ЦЕНТРАЛЬНАЯ ПАНЕЛЬ
     * ==============================================
     */

    private static void drawPanel(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            float opacity,
            long now
    ) {

        float pulse =
                (float) (
                        0.5
                                + 0.5 * Math.sin(now / 680.0)
                );

        int border =
                blend(
                        0xFF526F3D,
                        0xFFA8CE7C,
                        pulse * 0.35F
                );

        graphics.fill(
                x,
                y,
                x + width,
                y + height,
                alpha(0xF00A140C, opacity)
        );

        graphics.outline(
                x,
                y,
                width,
                height,
                alpha(border, opacity)
        );

        /*
         * Внутренняя рамка.
         */
        graphics.outline(
                x + 3,
                y + 3,
                width - 6,
                height - 6,
                alpha(0x405F7C44, opacity)
        );

        /*
         * Световые углы.
         */
        drawCorners(
                graphics,
                x,
                y,
                width,
                height,
                opacity,
                pulse
        );

        /*
         * Левая декоративная полоса.
         */
        graphics.fill(
                x + 1,
                y + 1,
                x + 4,
                y + height - 1,
                alpha(0xFF8DAE5D, opacity)
        );
    }

    private static void drawCorners(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            float opacity,
            float pulse
    ) {

        int color =
                alpha(
                        blend(
                                0xFF91B569,
                                0xFFD8EBA8,
                                pulse
                        ),
                        opacity
                );

        int length = 22;
        int thickness = 3;

        graphics.fill(
                x,
                y,
                x + length,
                y + thickness,
                color
        );

        graphics.fill(
                x,
                y,
                x + thickness,
                y + length,
                color
        );

        graphics.fill(
                x + width - length,
                y,
                x + width,
                y + thickness,
                color
        );

        graphics.fill(
                x + width - thickness,
                y,
                x + width,
                y + length,
                color
        );

        graphics.fill(
                x,
                y + height - thickness,
                x + length,
                y + height,
                color
        );

        graphics.fill(
                x,
                y + height - length,
                x + thickness,
                y + height,
                color
        );

        graphics.fill(
                x + width - length,
                y + height - thickness,
                x + width,
                y + height,
                color
        );

        graphics.fill(
                x + width - thickness,
                y + height - length,
                x + width,
                y + height,
                color
        );
    }

    /*
     * ==============================================
     * ЛОГОТИП
     * ==============================================
     */

    private static void drawBrand(
            GuiGraphicsExtractor graphics,
            Minecraft minecraft,
            int panelX,
            int panelY,
            int panelWidth,
            float scale,
            float opacity,
            boolean compact
    ) {

        int unit =
                Math.max(3, Math.round(5.0F * scale));

        int logoX =
                panelX + Math.max(18, Math.round(30.0F * scale));

        int logoY =
                panelY + Math.max(15, Math.round(24.0F * scale));

        drawPixelLogo(
                graphics,
                logoX,
                logoY,
                unit,
                opacity
        );

        Component title =
                Component.literal("ONE BLOCK+");

        int textX =
                logoX + unit * 2 + 11;

        graphics.text(
                minecraft.font,
                title,
                textX,
                logoY + 1,
                alpha(0xFFEAF2DC, opacity),
                true
        );

        graphics.text(
                minecraft.font,
                Component.literal("FABRIC EDITION"),
                textX,
                logoY + 13,
                alpha(0xFF91AD70, opacity),
                false
        );

        /*
         * Тонкая линия отделяет заголовок от содержимого.
         */
        int lineY =
                panelY + Math.max(52, Math.round(64.0F * scale));

        graphics.fill(
                panelX + 24,
                lineY,
                panelX + panelWidth - 24,
                lineY + 1,
                alpha(0x805B7544, opacity)
        );
    }

    private static void drawPixelLogo(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int unit,
            float opacity
    ) {

        graphics.fill(
                x,
                y,
                x + unit,
                y + unit,
                alpha(0xFFB8D88B, opacity)
        );

        graphics.fill(
                x + unit + 2,
                y,
                x + unit * 2 + 2,
                y + unit,
                alpha(0xFF789F52, opacity)
        );

        graphics.fill(
                x,
                y + unit + 2,
                x + unit,
                y + unit * 2 + 2,
                alpha(0xFF789F52, opacity)
        );

        graphics.fill(
                x + unit + 2,
                y + unit + 2,
                x + unit * 2 + 2,
                y + unit * 2 + 2,
                alpha(0xFFD7EBA8, opacity)
        );
    }

    /*
     * ==============================================
     * ШИРОКАЯ КОМПОЗИЦИЯ
     * ==============================================
     */

    private static void drawWideContent(
            GuiGraphicsExtractor graphics,
            Minecraft minecraft,
            int panelX,
            int panelY,
            int panelWidth,
            int panelHeight,
            float scale,
            float opacity,
            long now
    ) {

        int blockSize =
                Math.round(76.0F * scale);

        int blockX =
                panelX + Math.round(67.0F * scale);

        int blockY =
                panelY + Math.round(116.0F * scale)
                        + (int) Math.round(Math.sin(now / 520.0) * 4.0);

        drawVoxelBlock(
                graphics,
                blockX,
                blockY,
                blockSize,
                opacity
        );

        int copyX =
                panelX + Math.round(205.0F * scale);

        int titleY =
                panelY + Math.round(118.0F * scale);

        graphics.text(
                minecraft.font,
                Component.literal("ЗАГРУЗКА ИГРЫ"),
                copyX,
                titleY,
                alpha(0xFF90B46B, opacity),
                true
        );

        graphics.text(
                minecraft.font,
                Component.literal("Подготавливаем мир Minecraft"),
                copyX,
                titleY + 25,
                alpha(0xFFE8EEDC, opacity),
                true
        );

        graphics.text(
                minecraft.font,
                Component.literal("и компоненты One Block+"),
                copyX,
                titleY + 40,
                alpha(0xFFB1C69A, opacity),
                false
        );

        String status =
                getStatus(displayedProgress);

        graphics.text(
                minecraft.font,
                Component.literal(status),
                copyX,
                titleY + 68,
                alpha(0xFF839B6B, opacity),
                false
        );

        /*
         * Пиксели вокруг блока.
         */
        drawBlockParticles(
                graphics,
                blockX,
                blockY,
                blockSize,
                opacity,
                now
        );
    }

    /*
     * ==============================================
     * КОМПАКТНАЯ КОМПОЗИЦИЯ
     * ==============================================
     */

    private static void drawCompactContent(
            GuiGraphicsExtractor graphics,
            Minecraft minecraft,
            int panelX,
            int panelY,
            int panelWidth,
            int panelHeight,
            float scale,
            float opacity,
            long now
    ) {

        int blockSize =
                Math.max(36, Math.round(54.0F * scale));

        int blockX =
                panelX + (panelWidth - blockSize) / 2;

        int blockY =
                panelY + Math.max(66, Math.round(76.0F * scale))
                        + (int) Math.round(Math.sin(now / 520.0) * 3.0);

        drawVoxelBlock(
                graphics,
                blockX,
                blockY,
                blockSize,
                opacity
        );

        Component title =
                Component.literal("ЗАГРУЗКА ИГРЫ");

        Component subtitle =
                Component.literal(getStatus(displayedProgress));

        drawCenteredText(
                graphics,
                minecraft,
                title,
                panelX + panelWidth / 2,
                blockY + blockSize + 14,
                alpha(0xFFE8EEDC, opacity),
                true
        );

        drawCenteredText(
                graphics,
                minecraft,
                subtitle,
                panelX + panelWidth / 2,
                blockY + blockSize + 30,
                alpha(0xFF8FA875, opacity),
                false
        );

        drawBlockParticles(
                graphics,
                blockX,
                blockY,
                blockSize,
                opacity,
                now
        );
    }

    /*
     * ==============================================
     * ПИКСЕЛЬНЫЙ БЛОК
     * ==============================================
     */

    private static void drawVoxelBlock(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int size,
            float opacity
    ) {

        int grassHeight =
                Math.max(7, size / 4);

        /*
         * Тень.
         */
        graphics.fill(
                x - 5,
                y + size + 5,
                x + size + 7,
                y + size + 10,
                alpha(0x70000000, opacity)
        );

        /*
         * Земля.
         */
        graphics.fill(
                x,
                y,
                x + size,
                y + size,
                alpha(0xFF62452F, opacity)
        );

        graphics.fill(
                x + 3,
                y + grassHeight,
                x + size - 3,
                y + size - 3,
                alpha(0xFF805A3A, opacity)
        );

        /*
         * Верхний слой травы.
         */
        graphics.fill(
                x - 2,
                y - 3,
                x + size + 2,
                y + grassHeight,
                alpha(0xFF729849, opacity)
        );

        graphics.fill(
                x,
                y - 5,
                x + size - 2,
                y + 2,
                alpha(0xFF9FC66A, opacity)
        );

        graphics.fill(
                x + size / 5,
                y - 3,
                x + size / 5 + Math.max(4, size / 8),
                y - 1,
                alpha(0xFFD0E4A2, opacity)
        );

        graphics.fill(
                x + size / 2,
                y - 4,
                x + size / 2 + Math.max(5, size / 7),
                y - 2,
                alpha(0xFFB9D98A, opacity)
        );

        /*
         * Пиксели земли.
         */
        int stripeY =
                y + grassHeight + size / 3;

        graphics.fill(
                x + 4,
                stripeY,
                x + size - 4,
                stripeY + 2,
                alpha(0xFF67482F, opacity)
        );

        graphics.fill(
                x + 4,
                stripeY + size / 3,
                x + size - 4,
                stripeY + size / 3 + 2,
                alpha(0xFF67482F, opacity)
        );

        graphics.outline(
                x - 1,
                y - 4,
                size + 2,
                size + 5,
                alpha(0xFF26351E, opacity)
        );

        graphics.outline(
                x,
                y - 3,
                size,
                size + 3,
                alpha(0xFF9AB875, opacity)
        );
    }

    /*
     * ==============================================
     * ЧАСТИЦЫ
     * ==============================================
     */

    private static void drawBlockParticles(
            GuiGraphicsExtractor graphics,
            int blockX,
            int blockY,
            int blockSize,
            float opacity,
            long now
    ) {

        for (int i = 0; i < 9; i++) {

            double phase =
                    now / (410.0 + i * 18.0) + i * 1.7;

            int px =
                    blockX + blockSize / 2
                            + Math.round(
                            (float) Math.cos(phase) * (blockSize / 2.0F + 13.0F)
                    );

            int py =
                    blockY + blockSize / 2
                            + Math.round(
                            (float) Math.sin(phase) * (blockSize / 2.0F + 16.0F)
                    );

            int size =
                    i % 3 == 0 ? 3 : 2;

            float glow =
                    (float) (
                            0.4
                                    + 0.6 * Math.sin(phase * 1.6) * Math.sin(phase * 1.6)
                    );

            int color =
                    blend(
                            0xFF6D914B,
                            0xFFD3E8A6,
                            glow
                    );

            graphics.fill(
                    px,
                    py,
                    px + size,
                    py + size,
                    alpha(color, opacity)
            );
        }
    }

    private static void drawParticles(
            GuiGraphicsExtractor graphics,
            int width,
            int height,
            float opacity,
            long now
    ) {

        int usableWidth =
                Math.max(1, width - 24);

        int usableHeight =
                Math.max(1, height - 24);

        for (int i = 0; i < 18; i++) {

            int x =
                    12 + Math.floorMod(
                            (int) (i * 97L + now / 45L),
                            usableWidth
                    );

            int y =
                    12 + Math.floorMod(
                            (int) (i * 61L + now / 73L),
                            usableHeight
                    );

            float pulse =
                    (float) (
                            0.5
                                    + 0.5 * Math.sin(now / 390.0 + i)
                    );

            int color =
                    alpha(
                            blend(
                                    0xFF557B3E,
                                    0xFFB9DA8C,
                                    pulse
                            ),
                            opacity * (0.25F + pulse * 0.5F)
                    );

            graphics.fill(
                    x,
                    y,
                    x + 2,
                    y + 2,
                    color
            );
        }
    }

    /*
     * ==============================================
     * ПРОГРЕСС-БАР
     * ==============================================
     */

    private static void drawProgress(
            GuiGraphicsExtractor graphics,
            Minecraft minecraft,
            int panelX,
            int panelY,
            int panelWidth,
            int panelHeight,
            float opacity,
            long now
    ) {

        int horizontalPadding =
                Math.min(30, Math.max(12, panelWidth / 12));

        int barX =
                panelX + horizontalPadding;

        int barWidth =
                Math.max(
                        1,
                        panelWidth - horizontalPadding * 2
                );

        int captionY =
                panelY + panelHeight - 67;

        int barY =
                panelY + panelHeight - 48;

        String caption =
                "ЗАГРУЗКА РЕСУРСОВ";

        String percent =
                Math.round(displayedProgress * 100.0F) + "%";

        graphics.text(
                minecraft.font,
                Component.literal(caption),
                barX,
                captionY,
                alpha(0xFF9EB77D, opacity),
                true
        );

        int percentWidth =
                minecraft.font.width(percent);

        graphics.text(
                minecraft.font,
                Component.literal(percent),
                barX + barWidth - percentWidth,
                captionY,
                alpha(0xFFE2EED1, opacity),
                true
        );

        /*
         * Фоновая дорожка.
         */
        graphics.fill(
                barX,
                barY,
                barX + barWidth,
                barY + 7,
                alpha(0xFF1E2D1B, opacity)
        );

        graphics.outline(
                barX,
                barY,
                barWidth,
                7,
                alpha(0xFF526D3D, opacity)
        );

        int filledWidth =
                Math.round(
                        (barWidth - 2) * displayedProgress
                );

        if (filledWidth > 0) {

            graphics.fillGradient(
                    barX + 1,
                    barY + 1,
                    barX + 1 + filledWidth,
                    barY + 6,
                    alpha(0xFF759F4C, opacity),
                    alpha(0xFFB5D987, opacity)
            );

            /*
             * Светлая граница заполненной части.
             */
            graphics.fill(
                    barX + 1,
                    barY + 1,
                    barX + 1 + filledWidth,
                    barY + 2,
                    alpha(0xFFD9EDB3, opacity)
            );
        }

        /*
         * Движущаяся световая частица.
         *
         * Она анимируется даже тогда, когда реальный прогресс
         * временно не меняется.
         */
        if (displayedProgress < 0.995F) {

            int shimmerTravel =
                    Math.max(1, barWidth - 12);

            int shimmerX =
                    barX + Math.floorMod(
                            (int) (now / 7L),
                            shimmerTravel
                    );

            graphics.fill(
                    shimmerX,
                    barY + 2,
                    Math.min(shimmerX + 8, barX + barWidth - 1),
                    barY + 5,
                    alpha(0xBBD8F0AC, opacity)
            );
        }

        graphics.text(
                minecraft.font,
                Component.literal("ONE BLOCK+"),
                barX,
                panelY + panelHeight - 23,
                alpha(0xFF627C4C, opacity),
                false
        );

        String edition =
                "FABRIC";

        graphics.text(
                minecraft.font,
                Component.literal(edition),
                barX + barWidth - minecraft.font.width(edition),
                panelY + panelHeight - 23,
                alpha(0xFF627C4C, opacity),
                false
        );
    }

    /*
     * ==============================================
     * СТАТУС ЗАГРУЗКИ
     * ==============================================
     */

    private static String getStatus(float progress) {

        if (progress < 0.18F) {
            return "ПОДГОТОВКА РЕСУРСОВ";
        }

        if (progress < 0.48F) {
            return "ЗАГРУЗКА ТЕКСТУР И МОДЕЛЕЙ";
        }

        if (progress < 0.78F) {
            return "ПОДГОТОВКА ИГРОВОГО ИНТЕРФЕЙСА";
        }

        if (progress < 0.99F) {
            return "ЗАВЕРШЕНИЕ ИНИЦИАЛИЗАЦИИ";
        }

        return "ПОЧТИ ГОТОВО";
    }

    /*
     * ==============================================
     * ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ
     * ==============================================
     */

    private static void drawCenteredText(
            GuiGraphicsExtractor graphics,
            Minecraft minecraft,
            Component text,
            int centerX,
            int y,
            int color,
            boolean shadow
    ) {

        int x =
                centerX - minecraft.font.width(text) / 2;

        graphics.text(
                minecraft.font,
                text,
                x,
                y,
                color,
                shadow
        );
    }

    private static int alpha(
            int color,
            float opacity
    ) {

        int originalAlpha =
                (color >>> 24) & 0xFF;

        int newAlpha =
                Math.round(
                        originalAlpha
                                * clamp(opacity, 0.0F, 1.0F)
                );

        return (color & 0x00FFFFFF)
                | (newAlpha << 24);
    }

    private static int blend(
            int from,
            int to,
            float amount
    ) {

        float t =
                clamp(amount, 0.0F, 1.0F);

        int a1 = (from >>> 24) & 0xFF;
        int r1 = (from >>> 16) & 0xFF;
        int g1 = (from >>> 8) & 0xFF;
        int b1 = from & 0xFF;

        int a2 = (to >>> 24) & 0xFF;
        int r2 = (to >>> 16) & 0xFF;
        int g2 = (to >>> 8) & 0xFF;
        int b2 = to & 0xFF;

        int a = Math.round(a1 + (a2 - a1) * t);
        int r = Math.round(r1 + (r2 - r1) * t);
        int g = Math.round(g1 + (g2 - g1) * t);
        int b = Math.round(b1 + (b2 - b1) * t);

        return (a << 24)
                | (r << 16)
                | (g << 8)
                | b;
    }

    private static float clamp(
            float value,
            float min,
            float max
    ) {

        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return min;
        }

        return Math.max(
                min,
                Math.min(max, value)
        );
    }
}