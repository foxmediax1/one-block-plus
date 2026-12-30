package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.CinematicSkyColorController;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Изменяет цвет неба во время апокалиптической части
 * вступительной кат-сцены One Block+.
 */
@Mixin(SkyRenderer.class)
public abstract class CinematicSkyColorMixin {

    /**
     * Вмешиваемся после стандартного формирования
     * состояния рендеринга неба Minecraft.
     */
    @Inject(
            method = "extractRenderState",
            at = @At("TAIL")
    )
    private void oneblockplus$applyApocalypticSkyColor(
            ClientLevel level,
            float partialTicks,
            Camera camera,
            SkyRenderState state,
            CallbackInfo ci
    ) {

        if (level == null || state == null) {
            return;
        }

        CinematicSkyColorController.applyToSky(state);
    }
}