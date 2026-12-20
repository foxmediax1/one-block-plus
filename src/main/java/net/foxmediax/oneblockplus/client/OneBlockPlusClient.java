package net.foxmediax.oneblockplus.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import org.lwjgl.glfw.GLFW;

import com.sighs.apricityui.screen.ApricityScreen;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.network.WelcomeScreenPayload;

public final class OneBlockPlusClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {

        /*
         * Существующая обработка приветственного экрана.
         */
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

        /*
         * Категория клавиш One Block+.
         */
        KeyMapping.Category uiCategory =
                KeyMapping.Category.register(
                        Identifier.fromNamespaceAndPath(
                                OneBlockPlus.MOD_ID,
                                "ui"
                        )
                );

        /*
         * Тестовый экран ApricityUI открывается клавишей F8.
         */
        KeyMapping openApricityDemo =
                KeyMappingHelper.registerKeyMapping(
                        new KeyMapping(
                                "key.one-block-plus.open_apricity_demo",
                                InputConstants.Type.KEYSYM,
                                GLFW.GLFW_KEY_F8,
                                uiCategory
                        )
                );

        /*
         * Обрабатываем нажатие клавиши.
         */
        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            while (openApricityDemo.consumeClick()) {

                if (client.player == null
                        || client.level == null
                        || client.screen != null) {

                    continue;
                }

                client.setScreen(
                        new ApricityScreen(
                                "screens/one_block_plus_demo.html"
                        )
                                .setPauseGame(true)
                                .setShowDefaultBackground(false)
                );

                OneBlockPlus.LOGGER.info(
                        "ApricityUI demonstration screen opened."
                );
            }
        });

        OneBlockPlus.LOGGER.info(
                "One Block+ client initialized."
        );
    }
}