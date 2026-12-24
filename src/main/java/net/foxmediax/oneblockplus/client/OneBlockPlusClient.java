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
import net.foxmediax.oneblockplus.client.OneBlockParticlesClient;

public final class OneBlockPlusClient implements ClientModInitializer {

    /*
     * Состояние HUD до начала катсцены.
     */
    private static boolean previousHudHidden;

    private static boolean hudStateCaptured;

    /*
     * Ожидание автоматического запуска вступительной сцены.
     */
    private static boolean welcomeIntroPending;

    @Override
    public void onInitializeClient() {

        OneBlockParticlesClient.register();

        CinematicCameraController.registerServerTick();

        /*
         * Регистрируем субтитры рассказчика.
         */
        CinematicNarrationHud.register();

        /*
         * Обработка приветственного экрана.
         */
        ClientPlayNetworking.registerGlobalReceiver(
                WelcomeScreenPayload.TYPE,
                (payload, context) -> {

                    Minecraft client = context.client();

                    client.execute(() -> {

                        /*
                         * Шаг 10 означает, что сервер начал
                         * переход к вступительной кат-сцене.
                         *
                         * Шаг меньше 10 может прийти после ошибки
                         * и возвращает интерфейс к предыдущему шагу.
                         */
                        welcomeIntroPending =
                                payload.step() >= 10;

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
         * Обработка клиентских обновлений.
         */
        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            CinematicCameraController.tick(client);

            /*
             * Автоматически запускаем кат-сцену,
             * когда игрок окажется в cinematic_world
             * и приветственное окно уже закроется.
             */
            if (welcomeIntroPending
                    && client.screen == null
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
             * Синхронизируем реплики с камерой.
             */
            CinematicNarrationHud.tick(
                    CinematicCameraController.isActive()
            );

            /*
             * Скрываем игровой HUD во время катсцены.
             */
            if (CinematicCameraController.isActive()) {

                if (!hudStateCaptured) {

                    previousHudHidden =
                            client.options.hideGui;

                    hudStateCaptured = true;
                }

                client.options.hideGui = true;

            } else if (hudStateCaptured) {

                /*
                 * Возвращаем пользовательскую настройку HUD.
                 */
                client.options.hideGui =
                        previousHudHidden;

                hudStateCaptured = false;
            }

            /*
             * F7 — кинематографический облёт деревни.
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