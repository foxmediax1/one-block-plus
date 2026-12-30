package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;

import net.foxmediax.oneblockplus.client.CinematicSkyColorController;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public abstract class CinematicSkyColorMixin {

    private static final float APOCALYPSE_RED =
            0.55F;

    private static final float APOCALYPSE_GREEN =
            0.025F;

    private static final float APOCALYPSE_BLUE =
            0.075F;

    @Inject(
            method = "extractRenderState",
            at = @At("TAIL")
    )
    private void oneblockplus$applyApocalypseSky(
            ClientLevel level,
            float partialTicks,
            Camera camera,
            SkyRenderState state,
            CallbackInfo ci
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        float intensity =
                CinematicSkyColorController.getTintStrength();

        if (intensity <= 0.001F) {
            return;
        }

        Vector3fc original =
                state.skyColor;

        float red =
                lerp(
                        original.x(),
                        APOCALYPSE_RED,
                        intensity
                );

        float green =
                lerp(
                        original.y(),
                        APOCALYPSE_GREEN,
                        intensity
                );

        float blue =
                lerp(
                        original.z(),
                        APOCALYPSE_BLUE,
                        intensity
                );

        state.skyColor =
                new Vector3f(
                        red,
                        green,
                        blue
                );
    }

    private static float lerp(
            float start,
            float end,
            float progress
    ) {

        return start
                + (end - start) * progress;
    }
}