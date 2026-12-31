package net.foxmediax.oneblockplus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class OneBlockMenuButton extends AbstractButton {

    private final Runnable action;
    private final ItemStack icon;
    private final boolean featured;

    public OneBlockMenuButton(
            int x,
            int y,
            int width,
            int height,
            Component label,
            ItemStack icon,
            boolean featured,
            Runnable action
    ) {

        super(x, y, width, height, label);

        this.icon = icon == null
                ? ItemStack.EMPTY
                : icon.copy();

        this.featured = featured;
        this.action = action;
    }

    @Override
    protected void extractContents(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        int x = getX();
        int y = getY();
        int right = x + getWidth();
        int bottom = y + getHeight();

        boolean highlighted = isHoveredOrFocused();

        int background;
        int border;
        int accent;
        int textColor;

        if (!isActive()) {

            background = 0xB20B110A;
            border = 0xFF3C4934;
            accent = 0xFF45543A;
            textColor = 0xFF77836D;

        } else if (highlighted) {

            background = 0xF02E4827;
            border = 0xFFB6D18A;
            accent = 0xFFD0E7A8;
            textColor = 0xFFFFFFFF;

        } else if (featured) {

            background = 0xE42A4024;
            border = 0xFF88A95F;
            accent = 0xFFAED07B;
            textColor = 0xFFF0F5E7;

        } else {

            background = 0xD5132114;
            border = 0xFF526B3C;
            accent = 0xFF789956;
            textColor = 0xFFDDE7D0;
        }

        graphics.fill(
                x,
                y,
                right,
                bottom,
                background
        );

        graphics.fill(
                x,
                y,
                x + 4,
                bottom,
                accent
        );

        graphics.fill(
                x + 4,
                y,
                right,
                y + 1,
                border
        );

        graphics.fill(
                x + 4,
                bottom - 1,
                right,
                bottom,
                border
        );

        graphics.fill(
                x,
                y,
                x + 1,
                bottom,
                border
        );

        graphics.fill(
                right - 1,
                y,
                right,
                bottom,
                border
        );

        if (!icon.isEmpty()) {

            graphics.fakeItem(
                    icon,
                    x + 12,
                    y + (getHeight() - 16) / 2
            );
        }

        graphics.text(
                Minecraft.getInstance().font,
                getMessage(),
                x + 36,
                y + (getHeight() - 8) / 2,
                textColor,
                true
        );

        graphics.text(
                Minecraft.getInstance().font,
                Component.literal(">"),
                right - 16,
                y + (getHeight() - 8) / 2,
                highlighted
                        ? 0xFFD8EFAE
                        : 0xFF91AC72,
                true
        );

        if (highlighted && isActive()) {

            graphics.fill(
                    x + 5,
                    bottom - 2,
                    right - 5,
                    bottom - 1,
                    0xFFD4ECA5
            );
        }
    }

    @Override
    public void onPress(InputWithModifiers input) {

        if (isActive()) {
            action.run();
        }
    }

    @Override
    protected void updateWidgetNarration(
            NarrationElementOutput output
    ) {

        defaultButtonNarrationText(output);
    }
}