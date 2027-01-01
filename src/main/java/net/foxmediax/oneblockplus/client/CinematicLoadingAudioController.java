package net.foxmediax.oneblockplus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

public final class CinematicLoadingAudioController {

    private static double previousMasterVolume = 1.0D;

    private static boolean originalVolumeCaptured;

    private static boolean muted;

    private CinematicLoadingAudioController() {
    }

    /**
     * Отключает все игровые звуки и музыку.
     *
     * Исходная громкость MASTER сохраняется только один раз,
     * поэтому повторный вызов mute() не перезапишет её нулём.
     */
    public static void mute(Minecraft client) {

        if (client == null) {
            return;
        }

        var masterOption =
                client.options.getSoundSourceOptionInstance(
                        SoundSource.MASTER
                );

        if (!originalVolumeCaptured) {

            previousMasterVolume =
                    masterOption.get();

            originalVolumeCaptured = true;
        }

        masterOption.set(0.0D);

        muted = true;
    }

    /**
     * Возвращает исходную громкость после запуска камеры
     * или отмены загрузки.
     */
    public static void restore(Minecraft client) {

        if (!originalVolumeCaptured) {

            muted = false;

            return;
        }

        if (client == null) {
            return;
        }

        client.options
                .getSoundSourceOptionInstance(
                        SoundSource.MASTER
                )
                .set(previousMasterVolume);

        originalVolumeCaptured = false;

        muted = false;
    }

    public static boolean isMuted() {
        return muted;
    }
}