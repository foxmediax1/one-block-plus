
package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.CinematicCameraController;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;

import com.mojang.blaze3d.vertex.PoseStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class CinematicPlayerRenderMixin {

    /**
     * Скрывает модель локального игрока во время катсцены.
     *
     * Остальные игроки, жители, животные и сущности
     * продолжают отображаться как обычно.
     */
    @Inject(
            method = "submit",
            at = @At("HEAD"),
            cancellable = true
    )
    private void oneblockplus$hideLocalPlayer(
            EntityRenderState renderState,
            CameraRenderState cameraState,
            double x,
            double y,
            double z,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CallbackInfo ci
    ) {

        if (!CinematicCameraController.isActive()) {
            return;
        }

        Minecraft client = Minecraft.getInstance();

        if (client.player == null) {
            return;
        }

        if (renderState instanceof AvatarRenderState avatarState
                && avatarState.id == client.player.getId()) {

            ci.cancel();
        }
    }
}
