package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.core.CinematicDryWorldPreparationManager;
import net.foxmediax.oneblockplus.core.CinematicWorldBuildManager;

import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

@Mixin(CinematicWorldBuildManager.class)
public abstract class CinematicWorldWaterPreparationMixin {

    @Unique
    private static final Set<Object> ONEBLOCKPLUS$WAITING_SESSIONS =
            Collections.newSetFromMap(
                    new IdentityHashMap<>()
            );

    @Redirect(
            method = "loadChunks",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/foxmediax/oneblockplus/core/CinematicWorldBuildManager;prepareSurface(Lnet/foxmediax/oneblockplus/core/CinematicWorldBuildManager$BuildSession;)V"
            )
    )
    private static void oneblockplus$cleanWaterBeforeSurfacePreparation(
            @Coerce Object session
    ) {

        /*
         * loadChunks вызывается каждый серверный тик.
         * Не создаём несколько одинаковых сессий очистки.
         */
        if (!ONEBLOCKPLUS$WAITING_SESSIONS.add(session)) {
            return;
        }

        ServerLevel level =
                ((CinematicWorldBuildSessionAccessor) session)
                        .oneblockplus$getLevel();

        try {

            CinematicDryWorldPreparationManager.prepareBeforeSettlement(
                    level,
                    () -> {

                        ONEBLOCKPLUS$WAITING_SESSIONS.remove(session);

                        oneblockplus$invokePrepareSurface(session);
                    }
            );

        } catch (RuntimeException exception) {

            ONEBLOCKPLUS$WAITING_SESSIONS.remove(session);

            OneBlockPlus.LOGGER.error(
                    "Could not prepare the cinematic world without water. Continuing with the original surface preparation.",
                    exception
            );

            oneblockplus$invokePrepareSurface(session);
        }
    }

    @Invoker("prepareSurface")
    private static void oneblockplus$invokePrepareSurface(
            @Coerce Object session
    ) {
        throw new AssertionError(
                "Mixin invoker was not transformed."
        );
    }
}