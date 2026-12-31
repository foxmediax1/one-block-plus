package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.gui.components.AbstractSliderButton;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractSliderButton.class)
public interface OneBlockSliderValueAccessor {

    @Accessor("value")
    double oneblockplus$getSliderValue();
}