package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SelectWorldScreen.class)
public interface SelectWorldScreenAccessor {

    @Accessor("lastScreen")
    Screen oneblockplus$getLastScreen();

    @Accessor("list")
    WorldSelectionList oneblockplus$getWorldList();

    @Accessor("searchBox")
    EditBox oneblockplus$getSearchBox();
}