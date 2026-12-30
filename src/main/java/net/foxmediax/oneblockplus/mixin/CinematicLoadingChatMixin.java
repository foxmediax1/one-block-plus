package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.CinematicLoadingScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class CinematicLoadingChatMixin {

    @Inject(
            method = "handleSystemChat(Lnet/minecraft/network/protocol/game/ClientboundSystemChatPacket;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void oneblockplus$hideLoadingProgressMessages(
            ClientboundSystemChatPacket packet,
            CallbackInfo ci
    ) {

        Minecraft client =
                Minecraft.getInstance();

        if (!(client.screen instanceof CinematicLoadingScreen)) {
            return;
        }

        String message =
                packet.content()
                        .getString()
                        .stripLeading();

        /*
         * Убираем только сообщения One Block+.
         * Системные сообщения Minecraft остаются.
         */
        if (message.startsWith("One Block+:")) {
            ci.cancel();
        }
    }
}