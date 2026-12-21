
package net.foxmediax.oneblockplus.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import org.lwjgl.glfw.GLFW;

import com.sighs.apricityui.screen.ApricityScreen;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.network.WelcomeScreenPayload;
import net.foxmediax.oneblockplus.network.AdminPanelStatePayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public final class OneBlockPlusClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {

        CinematicCameraController.registerServerTick();


        /*
         * Обработка приветственного экрана.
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
         * Получение состояния административной панели.
         */
        ClientPlayNetworking.registerGlobalReceiver(
                AdminPanelStatePayload.TYPE,
                (payload, context) -> {

                    Minecraft client = context.client();

                    client.execute(() -> {

                        if (client.screen instanceof AdminPanelScreen screen) {

                            screen.updateServerState(payload);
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
         * Демонстрация ApricityUI — F8.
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
         * Демонстрация движения камеры — F7.
         */
        KeyMapping playCameraTest =
                KeyMappingHelper.registerKeyMapping(
                        new KeyMapping(
                                "key.one-block-plus.play_camera_test",
                                InputConstants.Type.KEYSYM,
                                GLFW.GLFW_KEY_F7,
                                uiCategory
                        )
                );

        /*
         * Административная панель — Shift + F6.
         */
        KeyMapping openAdminPanel =
                KeyMappingHelper.registerKeyMapping(
                        new KeyMapping(
                                "key.one-block-plus.open_admin_panel",
                                InputConstants.Type.KEYSYM,
                                GLFW.GLFW_KEY_F6,
                                uiCategory
                        )
                );

        /*
         * Обработка нажатий.
         */
        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            CinematicCameraController.tick(client);

            /*
             * F7 — тест маршрута кинематографической камеры.
             */
            while (playCameraTest.consumeClick()) {

                if (client.player == null
                        || client.level == null
                        || client.screen != null) {

                    continue;
                }

                CinematicCameraController.playDemo(
                        client
                );

                OneBlockPlus.LOGGER.info(
                        "Cinematic camera demonstration started."
                );
            }

            /*
             * Shift + F6 — открыть или закрыть админ-панель.
             */
            while (openAdminPanel.consumeClick()) {

                boolean shiftDown =
                        InputConstants.isKeyDown(
                                client.getWindow(),
                                GLFW.GLFW_KEY_LEFT_SHIFT
                        )
                                || InputConstants.isKeyDown(
                                client.getWindow(),
                                GLFW.GLFW_KEY_RIGHT_SHIFT
                        );

                if (!shiftDown) {
                    continue;
                }

                if (client.screen instanceof AdminPanelScreen) {

                    client.setScreen(null);

                    continue;
                }

                if (client.player == null
                        || client.level == null
                        || client.screen != null) {

                    continue;
                }

                client.setScreen(
                        new AdminPanelScreen()
                );

                OneBlockPlus.LOGGER.info(
                        "One Block+ admin panel opened."
                );
            }

            /*
             * F8 — демонстрационный экран ApricityUI.
             */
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
