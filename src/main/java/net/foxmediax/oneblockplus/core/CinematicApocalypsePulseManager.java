package net.foxmediax.oneblockplus.core;

import net.foxmediax.oneblockplus.core.vfx.Vfx;
import net.foxmediax.oneblockplus.core.vfx.ShapeSpec;
import net.foxmediax.oneblockplus.core.vfx.Easings;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class CinematicApocalypsePulseManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int PULSE_INTERVAL_TICKS = 60;

    private static final int DOME_INTERVAL_TICKS = 180;

    private static final Map<
            ResourceKey<Level>,
            PulseSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicApocalypsePulseManager() {
    }

    private static final class PulseSession {

        private final ServerLevel level;

        private int age;

        private PulseSession(ServerLevel level) {
            this.level = level;
        }
    }

    private static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicApocalypsePulseManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic apocalypse pulse manager registered."
        );
    }

    /**
     * Запускает энергетические импульсы апокалипсиса.
     */
    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        register();

        stop(level);

        PulseSession session =
                new PulseSession(level);

        SESSIONS.put(
                level.dimension(),
                session
        );

        /*
         * Первый импульс запускается сразу,
         * а не после ожидания интервала.
         */
        emitPulse(session, true);

        OneBlockPlus.LOGGER.info(
                "Cinematic apocalypse pulses started."
        );
    }

    private static void tick(MinecraftServer server) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                PulseSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            PulseSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                iterator.remove();

                continue;
            }

            session.age++;

            if (session.age % PULSE_INTERVAL_TICKS == 0) {

                emitPulse(
                        session,
                        false
                );
            }
        }
    }

    /**
     * Создаёт энергетическую волну и небесные разряды.
     */
    private static void emitPulse(
            PulseSession session,
            boolean initial
    ) {

        ServerLevel level =
                session.level;

        int surfaceY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        CENTER_X,
                        CENTER_Z
                );

        Vec3 groundCenter =
                new Vec3(
                        CENTER_X + 0.5D,
                        surfaceY + 0.5D,
                        CENTER_Z + 0.5D
                );

        Vec3 skyCenter =
                groundCenter.add(
                        0.0D,
                        27.0D,
                        0.0D
                );

        /*
         * Большое вращающееся кольцо над деревней.
         */
        Vfx.emitter()
                .shape(ShapeSpec.ring(27.0F))
                .count(initial ? 96 : 56)
                .lifetime(initial ? 48 : 36)
                .speed(0.055F)
                .size(0.14F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(
                        Easings.LINEAR,
                        0x477DAD,
                        0x9FE6FF,
                        0xFFFFFF
                )
                .orbit()
                .play(
                        level,
                        skyCenter
                );

        /*
         * Пересекающиеся небесные разряды.
         */
        Vec3 firstStart =
                skyCenter.add(
                        -34.0D,
                        8.0D,
                        -24.0D
                );

        Vec3 firstEnd =
                skyCenter.add(
                        28.0D,
                        -4.0D,
                        30.0D
                );

        Vfx.beam()
                .color(0xDFF8FF)
                .width(0.16F)
                .arc(0.75F)
                .segments(18)
                .play(
                        level,
                        firstStart,
                        firstEnd
                );

        Vec3 secondStart =
                skyCenter.add(
                        32.0D,
                        5.0D,
                        -28.0D
                );

        Vec3 secondEnd =
                skyCenter.add(
                        -30.0D,
                        -3.0D,
                        25.0D
                );

        Vfx.beam()
                .color(0x83CFFF)
                .width(0.11F)
                .arc(0.55F)
                .segments(16)
                .play(
                        level,
                        secondStart,
                        secondEnd
                );

        /*
         * Большая купольная вспышка реже,
         * чтобы не создавать лишнюю нагрузку.
         */
        if (initial || session.age % DOME_INTERVAL_TICKS == 0) {

            Vfx.dome(
                    level,
                    groundCenter,
                    initial ? 29.0F : 21.0F,
                    0x598DB6,
                    initial ? 44 : 30
            );
        }

        sendParticles(
                level,
                ParticleTypes.ASH,
                skyCenter,
                initial ? 50 : 26,
                5.0D,
                3.0D,
                5.0D,
                0.025D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                skyCenter,
                initial ? 38 : 20,
                4.0D,
                2.5D,
                4.0D,
                0.12D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                groundCenter,
                initial ? 22 : 12,
                3.0D,
                1.5D,
                3.0D,
                0.08D
        );
    }

    private static <T extends ParticleOptions> void sendParticles(
            ServerLevel level,
            T particle,
            Vec3 position,
            int count,
            double spreadX,
            double spreadY,
            double spreadZ,
            double speed
    ) {

        level.sendParticles(
                particle,
                true,
                true,
                position.x,
                position.y,
                position.z,
                count,
                spreadX,
                spreadY,
                spreadZ,
                speed
        );
    }

    public static void stop(ServerLevel level) {

        PulseSession session =
                SESSIONS.remove(level.dimension());

        if (session == null) {
            return;
        }

        OneBlockPlus.LOGGER.info(
                "Cinematic apocalypse pulses stopped."
        );
    }
}