package net.foxmediax.oneblockplus.client;

import net.fabricmc.api.ClientModInitializer;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.network.WelcomeScreenPayload;

public final class OneBlockPlusClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {

        ClientPlayNetworking.registerGlobalReceiver(
                WelcomeScreenPayload.TYPE,
                (payload, context) -> {

                    Minecraft client = context.client();

                    client.execute(() -> {

                        if (client.screen instanceof WelcomeScreen screen) {

                            screen.updateProgress(
                                    payload.step(),
                                    payload.language()
                            );

                        } else if (payload.step() < 10) {

                            client.setScreen(
                                    new WelcomeScreen(
                                            payload.step(),
                                            payload.language()
                                    )
                            );
                        }
                    });
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ client initialized."
        );
    }
}