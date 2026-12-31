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

            Entity camera = player.getCamera();

            if (camera == null
                    || camera == player
                    || camera.isRemoved()
                    || !(camera instanceof Display.BlockDisplay)) {
                continue;
            }

            if (camera.level() != player.level()) {
                continue;
            }

            ServerLevel level =
                    (ServerLevel) player.level();

            Vec3 cameraPosition =
                    camera.position();

            double targetX =
                    cameraPosition.x;

            double targetY =
                    cameraPosition.y - player.getEyeHeight();

            double targetZ =
                    cameraPosition.z;

            int cameraChunkX =
                    Math.floorDiv(
                            (int) Math.floor(targetX),
                            16
                    );

            int cameraChunkZ =
                    Math.floorDiv(
                            (int) Math.floor(targetZ),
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

            boolean chunkChanged =
                    cameraChunkX != playerChunkX
                            || cameraChunkZ != playerChunkZ;

            if (chunkChanged) {

                /*
                 * Перемещаем игрока вслед за камерой,
                 * чтобы сервер загружал нужные чанки.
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

            } else {

                /*
                 * В пределах того же чанка
                 * достаточно обычного перемещения.
                 */
                player.absSnapTo(
                        targetX,
                        targetY,
                        targetZ,
                        camera.getYRot(),
                        camera.getXRot()
                );
            }

            player.setDeltaMovement(
                    Vec3.ZERO
            );

            /*
             * ВАЖНО:
             * Телепорт игрока может сбросить его камеру.
             * Восстанавливаем привязку немедленно,
             * не позволяя контроллеру завершить кат-сцену.
             */
            if (!camera.isRemoved()
                    && camera.level() == player.level()
                    && player.getCamera() != camera) {

                player.setCamera(camera);
            }
        }
    }
}