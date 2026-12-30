package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.core.CinematicBedrockImpactSeedManager;
import net.foxmediax.oneblockplus.core.CinematicBedrockSkyfallManager;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

@Mixin(CinematicBedrockSkyfallManager.class)
public abstract class CinematicBedrockImpactSeedMixin {

    @Inject(
            method = "impact",
            at = @At("HEAD")
    )
    private static void oneblockplus$createBedrockSeed(
            @Coerce Object session,
            @Coerce Object cluster,
            CallbackInfo ci
    ) {

        try {

            Field levelField =
                    session.getClass().getDeclaredField("level");

            levelField.setAccessible(true);

            ServerLevel level =
                    (ServerLevel) levelField.get(session);

            Field targetField =
                    cluster.getClass().getDeclaredField("target");

            targetField.setAccessible(true);

            Vec3 target =
                    (Vec3) targetField.get(cluster);

            CinematicBedrockImpactSeedManager.createAt(
                    level,
                    target
            );

        } catch (ReflectiveOperationException exception) {

            OneBlockPlus.LOGGER.error(
                    "Could not obtain bedrock skyfall impact position.",
                    exception
            );
        }
    }
}