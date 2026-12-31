package net.foxmediax.oneblockplus.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.client.CinematicCameraController;
import net.foxmediax.oneblockplus.core.CinematicApocalypseWorldManager;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(CinematicCameraController.class)
public abstract class CinematicCameraDestructionWaitMixin {

    @Shadow
    private static volatile List<CinematicCameraController.Keyframe> clientKeyframes;

    @Shadow
    private static volatile long clientStartTimeNanos;

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    @Inject(
            method = "onServerTick(Lnet/minecraft/server/MinecraftServer;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void oneblockplus$waitForWorldDestruction(
            MinecraftServer server,
            CallbackInfo ci
    ) {

        ServerLevel level =
                server.getLevel(
                        CinematicDimensionManager.DIMENSION_KEY
                );

        if (level == null
                || !CinematicApocalypseWorldManager
                .mustWaitForWorldClear(level)) {

            return;
        }

        List<CinematicCameraController.Keyframe> path =
                clientKeyframes;

        long startTime =
                clientStartTimeNanos;

        if (path == null
                || path.size() < 2
                || startTime <= 0L) {

            return;
        }

        long totalDurationTicks = 0L;

        for (int i = 1; i < path.size(); i++) {

            totalDurationTicks += Math.max(
                    0,
                    path.get(i).durationTicks()
            );
        }

        double elapsedTicks =
                (System.nanoTime() - startTime)
                        / NANOS_PER_TICK;

        /*
         * Пока маршрут не закончился, контроллер работает обычно.
         */
        if (elapsedTicks < totalDurationTicks) {
            return;
        }

        /*
         * Фиксируем камеру на последнем ключевом кадре.
         */
        CinematicCameraController.Keyframe lastFrame =
                path.getLast();

        Vec3 direction =
                lastFrame.lookAt().subtract(
                        lastFrame.position()
                );

        if (direction.lengthSqr() > 0.000001D) {

            double horizontalLength =
                    Math.sqrt(
                            direction.x * direction.x
                                    + direction.z * direction.z
                    );

            float yaw =
                    (float) Math.toDegrees(
                            Math.atan2(
                                    -direction.x,
                                    direction.z
                            )
                    );

            float pitch =
                    (float) -Math.toDegrees(
                            Math.atan2(
                                    direction.y,
                                    horizontalLength
                            )
                    );

            pitch = Math.clamp(
                    pitch,
                    -89.9F,
                    89.9F
            );

            for (ServerPlayer player : level.players()) {

                if (!(player.getCamera()
                        instanceof Display.BlockDisplay camera)) {

                    continue;
                }

                camera.setPos(
                        lastFrame.position()
                );

                camera.setYRot(yaw);

                camera.setXRot(pitch);

                camera.yRotO = yaw;

                camera.xRotO = pitch;

                camera.needsSync = true;

                player.setDeltaMovement(Vec3.ZERO);
            }
        }

        /*
         * Не вызываем finishSession().
         * Серверный тик камеры продолжится после очистки мира.
         */
        ci.cancel();
    }
}