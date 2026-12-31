package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;

import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class CinematicCameraChunkFollowManager {

    private static boolean registered;

    private CinematicCameraChunkFollowManager() {
    }

    /**
     * Регистрирует синхронизацию позиции игрока с камерой.
     *
     * Обработчик регистрируется после обработчика камеры,
     * чтобы получать её уже обновлённую позицию.
     */
    public static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicCameraChunkFollowManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic camera chunk-follow manager registered."
        );
    }

    /**
     * Серверный цикл.
     *
     * Поддерживает игрока непосредственно под камерой,
     * чтобы область симуляции чанков следовала за ней.
     */
    private static void tick(
            MinecraftServer server
    ) {

        for (ServerPlayer player :
                server.getPlayerList().getPlayers()) {

            /*
             * Работаем только в измерении кат-сцены.
             */
            if (!player.level().dimension().equals(
                    CinematicDimensionManager.DIMENSION_KEY
            )) {
                continue;
            }

            /*
             * Получаем сущность, на которую сейчас смотрит
             * клиентская камера игрока.
             */
            Entity camera = player.getCamera();

            if (camera == null
                    || camera == player
                    || camera.isRemoved()) {
                continue;
            }

            /*
             * Используем только нашу кинематографическую
             * камеру, созданную как BlockDisplay.
             */
            if (!(camera instanceof Display.BlockDisplay)) {
                continue;
            }

            /*
             * Не перемещаем игрока за камерой,
             * если сущности уже находятся в разных измерениях.
             */
            if (camera.level() != player.level()) {
                continue;
            }

            Vec3 cameraPosition =
                    camera.position();

            /*
             * Координата игрока должна находиться ниже
             * камеры на высоту его глаз.
             *
             * Это сохраняет правильное положение тела
             * относительно точки обзора.
             */
            double playerX =
                    cameraPosition.x;

            double playerY =
                    cameraPosition.y
                            - player.getEyeHeight();

            double playerZ =
                    cameraPosition.z;

            /*
             * Проверяем, нужно ли обновлять позицию.
             */
            double dx =
                    player.getX() - playerX;

            double dy =
                    player.getY() - playerY;

            double dz =
                    player.getZ() - playerZ;

            double distanceSquared =
                    dx * dx
                            + dy * dy
                            + dz * dz;

            if (distanceSquared < 0.000001D) {
                continue;
            }

            /*
             * Перемещаем невидимого игрока непосредственно
             * вслед за камерой.
             *
             * absSnapTo используется также при завершении
             * существующей сессии камеры.
             */
            player.absSnapTo(
                    playerX,
                    playerY,
                    playerZ,
                    camera.getYRot(),
                    camera.getXRot()
            );

            /*
             * Игрок не должен сохранять инерцию
             * собственного движения.
             */
            player.setDeltaMovement(
                    Vec3.ZERO
            );
        }
    }
}