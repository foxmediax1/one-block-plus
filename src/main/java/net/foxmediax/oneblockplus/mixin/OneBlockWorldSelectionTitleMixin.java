package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Screen.class)
public interface OneBlockWorldSelectionTitleMixin {

    @Mutable
    @Accessor("title")
    void oneblockplus$setTitle(Component title);
}