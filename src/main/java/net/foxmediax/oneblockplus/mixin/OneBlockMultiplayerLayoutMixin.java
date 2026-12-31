package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockMultiplayerLayout;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(JoinMultiplayerScreen.class)
public abstract class OneBlockMultiplayerLayoutMixin {

    @Shadow
    protected ServerSelectionList serverSelectionList;

    /*
     * Убираем стандартный заголовок до создания
     * элементов верхней панели.
     */
    @Inject(
            method = "init()V",
            at = @At("HEAD")
    )
    private void oneblockplus$hideVanillaTitle(
            CallbackInfo ci
    ) {

        ((OneBlockWorldSelectionTitleMixin) (Object) this)
                .oneblockplus$setTitle(Component.empty());
    }

    /*
     * Компоновка после первоначальной инициализации.
     */
    @Inject(
            method = "init()V",
            at = @At("TAIL")
    )
    private void oneblockplus$layoutAfterInit(
            CallbackInfo ci
    ) {
        oneblockplus$rebuildLayout();
    }

    /*
     * Компоновка при изменении размера окна.
     */
    @Inject(
            method = "repositionElements()V",
            at = @At("TAIL")
    )
    private void oneblockplus$layoutAfterResize(
            CallbackInfo ci
    ) {
        oneblockplus$rebuildLayout();
    }

    private void oneblockplus$rebuildLayout() {

        Screen screen =
                (Screen) (Object) this;

        Minecraft minecraft =
                Minecraft.getInstance();

        int width =
                minecraft.getWindow().getGuiScaledWidth();

        int height =
                minecraft.getWindow().getGuiScaledHeight();

        OneBlockMultiplayerLayout.layout(
                screen,
                width,
                height,
                serverSelectionList
        );
    }
}