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

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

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

    @Unique
    private static volatile Field ONEBLOCKPLUS$LEVEL_FIELD;

    @Unique
    private static volatile Method ONEBLOCKPLUS$PREPARE_SURFACE_METHOD;

    /*
     * ==============================================
     * ПЕРЕХВАТ ПОДГОТОВКИ ПОВЕРХНОСТИ
     * ==============================================
     *
     * Не разрешаем строить деревню, пока предварительная
     * очистка загруженных чанков от воды не завершится.
     */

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
         * Не допускаем повторной регистрации одной сессии.
         */
        if (!ONEBLOCKPLUS$WAITING_SESSIONS.add(session)) {
            return;
        }

        try {

            ServerLevel level =
                    oneblockplus$getSessionLevel(session);

            CinematicDryWorldPreparationManager.prepareBeforeSettlement(
                    level,
                    () -> {

                        ONEBLOCKPLUS$WAITING_SESSIONS.remove(session);

                        oneblockplus$continueSurfacePreparation(
                                session
                        );
                    }
            );

        } catch (RuntimeException exception) {

            ONEBLOCKPLUS$WAITING_SESSIONS.remove(session);

            OneBlockPlus.LOGGER.error(
                    "Could not start cinematic dry-world preparation. Continuing with original surface preparation.",
                    exception
            );

            oneblockplus$continueSurfacePreparation(
                    session
            );
        }
    }

    /*
     * ==============================================
     * ПОЛУЧЕНИЕ УРОВНЯ ИЗ BUILD SESSION
     * ==============================================
     */

    @Unique
    private static ServerLevel oneblockplus$getSessionLevel(
            Object session
    ) {

        try {

            Field field =
                    ONEBLOCKPLUS$LEVEL_FIELD;

            if (field == null) {

                synchronized (CinematicWorldWaterPreparationMixin.class) {

                    field =
                            ONEBLOCKPLUS$LEVEL_FIELD;

                    if (field == null) {

                        field =
                                session.getClass()
                                        .getDeclaredField("level");

                        field.setAccessible(true);

                        ONEBLOCKPLUS$LEVEL_FIELD =
                                field;
                    }
                }
            }

            Object value =
                    field.get(session);

            if (!(value instanceof ServerLevel level)) {

                throw new IllegalStateException(
                        "Cinematic BuildSession.level is not a ServerLevel."
                );
            }

            return level;

        } catch (ReflectiveOperationException exception) {

            throw new IllegalStateException(
                    "Could not read the level from CinematicWorldBuildManager.BuildSession.",
                    exception
            );
        }
    }

    /*
     * ==============================================
     * ПРОДОЛЖЕНИЕ ПОДГОТОВКИ ПОВЕРХНОСТИ
     * ==============================================
     */

    @Unique
    private static void oneblockplus$continueSurfacePreparation(
            Object session
    ) {

        try {

            Method method =
                    ONEBLOCKPLUS$PREPARE_SURFACE_METHOD;

            if (method == null) {

                synchronized (CinematicWorldWaterPreparationMixin.class) {

                    method =
                            ONEBLOCKPLUS$PREPARE_SURFACE_METHOD;

                    if (method == null) {

                        method =
                                CinematicWorldBuildManager.class
                                        .getDeclaredMethod(
                                                "prepareSurface",
                                                session.getClass()
                                        );

                        method.setAccessible(true);

                        ONEBLOCKPLUS$PREPARE_SURFACE_METHOD =
                                method;
                    }
                }
            }

            /*
             * Метод приватный и статический.
             * Передаём ему исходную BuildSession.
             */
            method.invoke(
                    null,
                    session
            );

        } catch (InvocationTargetException exception) {

            Throwable cause =
                    exception.getCause();

            OneBlockPlus.LOGGER.error(
                    "Cinematic surface preparation failed.",
                    cause
            );

            throw new IllegalStateException(
                    "Cinematic surface preparation failed.",
                    cause
            );

        } catch (ReflectiveOperationException exception) {

            OneBlockPlus.LOGGER.error(
                    "Could not invoke CinematicWorldBuildManager.prepareSurface.",
                    exception
            );

            throw new IllegalStateException(
                    "Could not continue cinematic surface preparation.",
                    exception
            );
        }
    }
}