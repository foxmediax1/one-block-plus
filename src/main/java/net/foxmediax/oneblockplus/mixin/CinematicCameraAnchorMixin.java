package net.foxmediax.oneblockplus.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.client.CinematicCameraController;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;
import java.util.UUID;

@Mixin(CinematicCameraController.class)
public abstract class CinematicCameraAnchorMixin {

    @Inject(
            method = "startCameraSession(Lnet/minecraft/server/MinecraftServer;Ljava/util/UUID;Lnet/minecraft/world/level/GameType;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)V",
            at = @At("HEAD")
    )
    private static void oneblockplus$anchorPlayerNearVillage(
            MinecraftServer server,
            UUID playerId,
            GameType originalGameType,
            Vec3 initialPosition,
            Vec3 initialLookAt,
            CallbackInfo ci
    ) {

        ServerPlayer player =
                server.getPlayerList().getPlayer(playerId);

        if (player == null) {
            return;
        }

        if (!player.level().dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        ServerLevel level =
                (ServerLevel) player.level();

        /*
         * Закрепляем игрока около центральной площади.
         *
         * От этой точки вся деревня находится
         * в пределах симуляционной области.
         */
        int surfaceY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        -18,
                        0
                );

        player.teleportTo(
                level,
                -17.5D,
                surfaceY + 1.0D,
                0.5D,
                Set.of(),
                player.getYRot(),
                player.getXRot(),
                true
        );

        player.setDeltaMovement(
                Vec3.ZERO
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic player simulation anchor fixed at the village center."
        );
    }
}