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

    /*
     * Состояние HUD до начала кат-сцены.
     */
    private static boolean previousHudHidden;

    private static boolean hudStateCaptured;

    /*
     * Ожидание автоматического запуска вступительной сцены.
     */
    private static boolean welcomeIntroPending;

    @Override
    public void onInitializeClient() {

        CinematicCameraController.registerServerTick();

        /*
         * Регистрируем субтитры рассказчика.
         */
        CinematicNarrationHud.register();

        /*
         * --------------------------------------------------
         * ПРИВЕТСТВЕННЫЙ ЭКРАН И ПЕРЕХОД К ЗАГРУЗКЕ
         * --------------------------------------------------
         */

        ClientPlayNetworking.registerGlobalReceiver(
                WelcomeScreenPayload.TYPE,
                (payload, context) -> {

                    Minecraft client =
                            context.client();

                    client.execute(() -> {

                        /*
                         * Сервер подтвердил прохождение всех
                         * десяти шагов и начал подготовку сцены.
                         */
                        if (payload.step() >= 10) {

                            welcomeIntroPending = true;

                            /*
                             * Не оставляем WelcomeScreen ждать
                             * автоматического закрытия.
                             *
                             * Сразу переключаем его на отдельный
                             * экран загрузки кат-сцены.
                             */
                            if (!(client.screen
                                    instanceof CinematicLoadingScreen)) {

                                client.setScreen(
                                        new CinematicLoadingScreen()
                                );
                            }

                            return;
                        }

                        /*
                         * Сервер вернул прогресс меньше 10/10.
                         *
                         * Это происходит, если подготовка сцены
                         * завершилась ошибкой или была отменена.
                         */
                        welcomeIntroPending = false;

                        if (client.screen instanceof WelcomeScreen screen) {

                            screen.updateProgress(
                                    payload.step(),
                                    payload.language()
                            );

                        } else {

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
         * --------------------------------------------------
         * СОСТОЯНИЕ АДМИНИСТРАТИВНОЙ ПАНЕЛИ
         * --------------------------------------------------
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
         * --------------------------------------------------
         * КАТЕГОРИЯ КЛАВИШ ONE BLOCK+
         * --------------------------------------------------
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
         * Кинематографический облёт деревни — F7.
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
         * --------------------------------------------------
         * КЛИЕНТСКИЙ ЦИКЛ
         * --------------------------------------------------
         */

        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            /*
             * --------------------------------------------------
             * ЗАГРУЗКА ТЕРРИТОРИИ ИЗМЕРЕНИЙ
             * --------------------------------------------------
             *
             * Определяем вход в новый мир или переход
             * между измерениями.
             *
             * Кинематографическое измерение и приветственный
             * экран обрабатываются отдельными системами.
             */

            DimensionLoadingScreen.handleClientTick(
                    client
            );

            /*
             * Обновление клиентской камеры.
             */
            CinematicCameraController.tick(client);

            /*
             * --------------------------------------------------
             * АВТОМАТИЧЕСКИЙ ЗАПУСК КАТ-СЦЕНЫ
             * --------------------------------------------------
             *
             * Экран загрузки остаётся открытым.
             *
             * Поэтому здесь намеренно отсутствует проверка
             * client.screen == null.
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
             * --------------------------------------------------
             * ЗАКРЫТИЕ ЭКРАНА ЗАГРУЗКИ КАТ-СЦЕНЫ
             * --------------------------------------------------
             *
             * Закрываем загрузку только после фактического
             * запуска кинематографической камеры.
             */

            if (client.screen instanceof CinematicLoadingScreen
                    && CinematicCameraController.isActive()) {

                client.setScreen(null);

                OneBlockPlus.LOGGER.info(
                        "Cinematic loading screen closed. Camera is active."
                );
            }

            /*
             * --------------------------------------------------
             * СИНХРОНИЗАЦИЯ РЕПЛИК РАССКАЗЧИКА
             * --------------------------------------------------
             */

            CinematicNarrationHud.tick(
                    CinematicCameraController.isActive()
            );

            /*
             * --------------------------------------------------
             * СКРЫТИЕ И ВОССТАНОВЛЕНИЕ HUD
             * --------------------------------------------------
             */

            if (CinematicCameraController.isActive()) {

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
             * --------------------------------------------------
             * F7 — ПРЕДПРОСМОТР КАМЕРЫ
             * --------------------------------------------------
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
             * --------------------------------------------------
             * SHIFT + F6 — АДМИНИСТРАТИВНАЯ ПАНЕЛЬ
             * --------------------------------------------------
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
             * --------------------------------------------------
             * F8 — ДЕМОНСТРАЦИОННЫЙ ЭКРАН APRICITYUI
             * --------------------------------------------------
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