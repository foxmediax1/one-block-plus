package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.Set;

public final class CinematicCameraChunkFollowManager {

    /*
     * Игроку достаточно находиться в том же или соседнем чанке
     * относительно камеры.
     *
     * Перемещение выполняется только при превышении этой дистанции.
     */
    private static final int FOLLOW_DISTANCE_CHUNKS = 1;

    private static boolean registered;

    private CinematicCameraChunkFollowManager() {
    }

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

    private static void tick(MinecraftServer server) {

        for (ServerPlayer player :
                server.getPlayerList().getPlayers()) {

            if (!player.level().dimension().equals(
                    CinematicDimensionManager.DIMENSION_KEY
            )) {
                continue;
            }

            Entity camera =
                    player.getCamera();

            if (camera == null
                    || camera == player
                    || camera.isRemoved()
                    || !(camera instanceof Display.BlockDisplay)) {
                continue;
            }

            if (camera.level() != player.level()) {
                continue;
            }

            /*
             * Игрок привязан к камере как пассажир:
             * его позицию каждый тик обновляет rideTick,
             * поэтому телепортации не нужны.
             */
            if (player.getVehicle() == camera) {
                continue;
            }

            ServerLevel level =
                    (ServerLevel) player.level();

            Vec3 cameraPosition =
                    camera.position();

            int cameraChunkX =
                    Math.floorDiv(
                            (int) Math.floor(cameraPosition.x),
                            16
                    );

            int cameraChunkZ =
                    Math.floorDiv(
                            (int) Math.floor(cameraPosition.z),
                            16
                    );

            int playerChunkX =
                    Math.floorDiv(
                            player.blockPosition().getX(),
                            16
                    );

            int playerChunkZ =
                    Math.floorDiv(
                            player.blockPosition().getZ(),
                            16
                    );

            int distanceX =
                    Math.abs(cameraChunkX - playerChunkX);

            int distanceZ =
                    Math.abs(cameraChunkZ - playerChunkZ);

            int chunkDistance =
                    Math.max(distanceX, distanceZ);

            /*
             * Пока камера находится в соседнем чанке,
             * не перемещаем игрока вообще.
             *
             * Это исключает постоянные серверные обновления
             * позиции игрока во время движения камеры.
             */
            if (chunkDistance <= FOLLOW_DISTANCE_CHUNKS) {
                continue;
            }

            double targetX =
                    cameraPosition.x;

            double targetY =
                    cameraPosition.y - player.getEyeHeight();

            double targetZ =
                    cameraPosition.z;

            /*
             * Телепортируем игрока только при необходимости
             * обновить область отслеживания чанков.
             */
            player.teleportTo(
                    level,
                    targetX,
                    targetY,
                    targetZ,
                    Set.of(),
                    camera.getYRot(),
                    camera.getXRot(),
                    true
            );

            player.setDeltaMovement(
                    Vec3.ZERO
            );

            /*
             * Телепортация может сбросить активную камеру.
             * Восстанавливаем её, если это произошло.
             */
            if (!camera.isRemoved()
                    && camera.level() == player.level()
                    && player.getCamera() != camera) {

                player.setCamera(camera);
            }
        }
    }
}