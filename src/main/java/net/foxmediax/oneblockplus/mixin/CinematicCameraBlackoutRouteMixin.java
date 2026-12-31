package net.foxmediax.oneblockplus.mixin;

import net.minecraft.server.level.ServerLevel;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.client.CinematicCameraController;
import net.foxmediax.oneblockplus.client.CinematicVillageRoutePlanner;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(CinematicVillageRoutePlanner.class)
public abstract class CinematicCameraBlackoutRouteMixin {

    @Unique
    private static final int oneblockplus$BLACKOUT_START_TICK = 1920;

    @Unique
    private static final int oneblockplus$DISASTER_START_TICK = 2300;

    @Unique
    private static final int oneblockplus$BLACKOUT_MOVE_DURATION =
            oneblockplus$DISASTER_START_TICK
                    - oneblockplus$BLACKOUT_START_TICK;

    @Unique
    private static final int oneblockplus$EXPECTED_DURATION = 7380;

    @Inject(
            method = "adapt(Lnet/minecraft/server/level/ServerLevel;Ljava/util/List;)Ljava/util/List;",
            at = @At("RETURN"),
            cancellable = true
    )
    private static void oneblockplus$retargetCameraDuringBlackout(
            ServerLevel level,
            List<CinematicCameraController.Keyframe> originalPath,
            CallbackInfoReturnable<List<CinematicCameraController.Keyframe>> cir
    ) {

        List<CinematicCameraController.Keyframe> source =
                cir.getReturnValue();

        if (source == null || source.size() < 3) {
            return;
        }

        List<CinematicCameraController.Keyframe> prefix =
                new ArrayList<>();

        List<CinematicCameraController.Keyframe> suffix =
                new ArrayList<>();

        int elapsedTicks = 0;
        int prefixEndTick = -1;
        int suffixStartTick = -1;

        /*
         * Разделяем маршрут на три части:
         *
         * 1. До затемнения.
         * 2. Переход камеры, пока экран чёрный.
         * 3. Маршрут после появления нападения.
         */
        for (CinematicCameraController.Keyframe frame : source) {

            int segmentStart =
                    elapsedTicks;

            int segmentEnd =
                    segmentStart + frame.durationTicks();

            if (segmentEnd <= oneblockplus$BLACKOUT_START_TICK) {

                prefix.add(frame);

                prefixEndTick =
                        segmentEnd;

            } else if (segmentStart >= oneblockplus$DISASTER_START_TICK) {

                if (suffixStartTick < 0) {
                    suffixStartTick = segmentStart;
                }

                suffix.add(frame);
            }

            elapsedTicks = segmentEnd;
        }

        /*
         * Проверяем ожидаемые границы.
         *
         * Если другой маршрут изменит длительность сцен,
         * безопаснее оставить первоначальный маршрут.
         */
        if (prefixEndTick != oneblockplus$BLACKOUT_START_TICK
                || suffixStartTick != oneblockplus$DISASTER_START_TICK
                || suffix.isEmpty()) {

            OneBlockPlus.LOGGER.warn(
                    "Camera blackout retarget skipped: route boundaries do not match."
            );

            return;
        }

        /*
         * Находим первую положительную точку маршрута
         * после окончания затемнения.
         *
         * Это настоящая позиция и настоящая точка взгляда
         * кадра нападения из текущего маршрута.
         */
        CinematicCameraController.Keyframe attackTarget = null;

        for (CinematicCameraController.Keyframe frame : suffix) {

            if (frame.durationTicks() > 0) {

                attackTarget = frame;

                break;
            }
        }

        if (attackTarget == null) {

            OneBlockPlus.LOGGER.warn(
                    "Camera blackout retarget skipped: attack keyframe is missing."
            );

            return;
        }

        List<CinematicCameraController.Keyframe> adjusted =
                new ArrayList<>();

        adjusted.addAll(prefix);

        /*
         * Перемещаем камеру к кадру нападения
         * за все 380 тиков затемнения.
         */
        adjusted.add(
                new CinematicCameraController.Keyframe(
                        attackTarget.position(),
                        attackTarget.lookAt(),
                        oneblockplus$BLACKOUT_MOVE_DURATION
                )
        );

        /*
         * Продолжаем исходный маршрут,
         * сохраняя все последующие кадры.
         */
        adjusted.addAll(suffix);

        int newDuration =
                adjusted.stream()
                        .mapToInt(
                                CinematicCameraController.Keyframe::durationTicks
                        )
                        .sum();

        if (newDuration != oneblockplus$EXPECTED_DURATION) {

            OneBlockPlus.LOGGER.error(
                    "Camera route retarget rejected: expected {} ticks, got {}.",
                    oneblockplus$EXPECTED_DURATION,
                    newDuration
            );

            return;
        }

        cir.setReturnValue(
                List.copyOf(adjusted)
        );

        OneBlockPlus.LOGGER.info(
                "Camera attack shot moved into blackout. Transition: {} ticks. Total route: {} ticks.",
                oneblockplus$BLACKOUT_MOVE_DURATION,
                newDuration
        );
    }
}