package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockWorldSelectionScreen;

import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldSelectionList.class)
public abstract class OneBlockWorldSelectionListMixin {

    @Inject(
            method = "getRowWidth",
            at = @At("RETURN"),
            cancellable = true
    )
    private void oneblockplus$expandWorldCards(
            CallbackInfoReturnable<Integer> cir
    ) {

        WorldSelectionList list =
                (WorldSelectionList) (Object) this;

        if (!(list.getScreen() instanceof OneBlockWorldSelectionScreen)) {
            return;
        }

        int expandedWidth =
                Math.max(
                        180,
                        list.getWidth() - 28
                );

        cir.setReturnValue(expandedWidth);
    }
}