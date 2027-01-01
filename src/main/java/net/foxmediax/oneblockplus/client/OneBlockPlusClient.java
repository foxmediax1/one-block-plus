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

import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import net.foxmediax.oneblockplus.network.WelcomeScreenPayload;
import net.foxmediax.oneblockplus.network.AdminPanelStatePayload;

public final class OneBlockPlusClient implements ClientModInitializer {

    private static boolean previousHudHidden;

    private static boolean hudStateCaptured;

    private static boolean welcomeIntroPending;

    @Override
    public void onInitializeClient() {

        CinematicCameraController.registerServerTick();

        CinematicNarrationHud.register();

        /*
         * ПРИВЕТСТВЕННЫЙ ЭКРАН И ЗАГРУЗКА
         */
        ClientPlayNetworking.registerGlobalReceiver(
                WelcomeScreenPayload.TYPE,
                (payload, context) -> {

                    Minecraft client =
                            context.client();

                    client.execute(() -> {

                        if (payload.step() >= 10) {

                            /*
                             * Отключаем все звуки до окончания
                             * подготовки мира и запуска камеры.
                             */
                            CinematicLoadingAudioController.mute(client);

                            welcomeIntroPending = true;

                            if (!(client.screen
                                    instanceof CinematicLoadingScreen)) {

                                client.setScreen(
                                        new CinematicLoadingScreen()
                                );
                            }

                            return;
                        }

                        welcomeIntroPending = false;

                        /*
                         * Сервер вернул приветствие после ошибки.
                         * Звук необходимо восстановить.
                         */
                        if (!CinematicCameraController.isActive()) {

                            CinematicLoadingAudioController.restore(
                                    client
                            );
                        }

                        if (client.screen instanceof WelcomeScreen screen) {

                            screen.updateProgress(
                                    payload.step(),
                                    payload.language()
                            );

                        } else {

                            WelcomeScreen welcomeScreen =
                                    new WelcomeScreen(
                                            payload.step(),
                                            payload.language()
                                    );

                            boolean deferred =
                                    DeferredDimensionScreenManager.deferIfLoading(
                                            client,
                                            welcomeScreen
                                    );

                            if (!deferred) {
                                client.setScreen(welcomeScreen);
                            }
                        }
                    });
                }
        );

        /*
         * СОСТОЯНИЕ АДМИНИСТРАТИВНОЙ ПАНЕЛИ
         */
        ClientPlayNetworking.registerGlobalReceiver(
                AdminPanelStatePayload.TYPE,
                (payload, context) -> {

                    Minecraft client =
                            context.client();

                    client.execute(() -> {

                        if (client.screen
                                instanceof AdminPanelScreen screen) {

                            screen.updateServerState(payload);
                        }
                    });
                }
        );

        /*
         * КАТЕГОРИЯ КЛАВИШ ONE BLOCK+
         */
        KeyMapping.Category uiCategory =
                KeyMapping.Category.register(
                        Identifier.fromNamespaceAndPath(
                                OneBlockPlus.MOD_ID,
                                "ui"
                        )
                );

        /*
         * F8 — демонстрация ApricityUI.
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
         * F7 — кинематографический облёт деревни.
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
         * Shift + F6 — административная панель.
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
         * КЛИЕНТСКИЙ ЦИКЛ
         */
        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            CinematicCameraController.tick(client);

            boolean cinematicActive =
                    CinematicCameraController.isActive();

            /*
             * Восстанавливаем звук сразу после фактического
             * старта камеры, а не по таймеру загрузки.
             */
            if (cinematicActive) {

                CinematicLoadingAudioController.restore(
                        client
                );

            } else if (CinematicLoadingAudioController.isMuted()) {

                boolean loadingScreenVisible =
                        client.screen instanceof CinematicLoadingScreen;

                boolean disconnected =
                        client.player == null
                                && client.level == null;

                /*
                 * Если загрузка была отменена или игрок
                 * отключился, не оставляем игру без звука.
                 */
                if ((!loadingScreenVisible && !welcomeIntroPending)
                        || disconnected) {

                    CinematicLoadingAudioController.restore(
                            client
                    );
                }
            }

            /*
             * Автоматический запуск кат-сцены.
             */
            if (welcomeIntroPending
                    && client.player != null
                    && client.level != null
                    && client.level.dimension().equals(
                    CinematicDimensionManager.DIMENSION_KEY
            )) {

                welcomeIntroPending = false;

                OneBlockPlus.LOGGER.info(
                        "Starting cinematic intro from welcome screen."
                );

                CinematicCameraController.playDemo(
                        client
                );
            }

            /*
             * Закрываем загрузку кат-сцены
             * только после запуска камеры.
             */
            if (client.screen instanceof CinematicLoadingScreen
                    && cinematicActive) {

                CinematicLoadingAudioController.restore(
                        client
                );

                client.setScreen(null);

                OneBlockPlus.LOGGER.info(
                        "Cinematic loading screen closed. Camera is active."
                );
            }

            /*
             * Реплики рассказчика.
             */
            CinematicNarrationHud.tick(
                    cinematicActive
            );

            /*
             * Скрытие и восстановление HUD.
             */
            if (cinematicActive) {

                if (!hudStateCaptured) {

                    previousHudHidden =
                            client.options.hideGui;

                    hudStateCaptured = true;
                }

                client.options.hideGui = true;

            } else if (hudStateCaptured) {

                client.options.hideGui =
                        previousHudHidden;

                hudStateCaptured = false;
            }

            /*
             * F7 — предпросмотр камеры.
             */
            while (playCameraTest.consumeClick()) {

                if (client.player == null
                        || client.level == null
                        || client.screen != null
                        || CinematicCameraController.isActive()) {

                    continue;
                }

                CinematicCameraController.playDemo(
                        client
                );

                OneBlockPlus.LOGGER.info(
                        "Cinematic village camera preview started."
                );
            }

            /*
             * Shift + F6 — административная панель.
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