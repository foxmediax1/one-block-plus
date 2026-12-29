package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.resources.ResourceKey;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class CinematicOneBlockAnimationManager {

    private static final double BLOCK_X = 64.0D;
    private static final double BLOCK_Y = -48.0D;
    private static final double BLOCK_Z = 0.0D;

    private static final int MAX_LIFETIME_TICKS = 1100;

    private static final String DISPLAY_TAG =
            "oneblockplus_cinematic_oneblock";

    private static final Map<
            ResourceKey<Level>,
            AnimationSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicOneBlockAnimationManager() {
    }

    private static final class AnimationSession {

        private final ServerLevel level;

        private final Display.BlockDisplay display;

        private int age;

        private AnimationSession(
                ServerLevel level,
                Display.BlockDisplay display
        ) {

            this.level = level;
            this.display = display;
        }
    }

    public static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicOneBlockAnimationManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic One Block animation manager registered."
        );
    }

    /**
     * Создаёт визуальный одиночный блок.
     */
    public static void start(
            ServerLevel level
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        stop(level);

        Display.BlockDisplay display =
                new Display.BlockDisplay(
                        EntityType.BLOCK_DISPLAY,
                        level
                );

        display.setBlockState(
                Blocks.GRASS_BLOCK.defaultBlockState()
        );

        display.setPos(
                BLOCK_X,
                BLOCK_Y,
                BLOCK_Z
        );

        display.setNoGravity(true);

        display.addTag(DISPLAY_TAG);

        if (!level.addFreshEntity(display)) {

            display.discard();

            OneBlockPlus.LOGGER.error(
                    "Could not create cinematic One Block display."
            );

            return;
        }

        SESSIONS.put(
                level.dimension(),
                new AnimationSession(
                        level,
                        display
                )
        );

        Vec3 position =
                new Vec3(
                        BLOCK_X + 0.5D,
                        BLOCK_Y + 0.5D,
                        BLOCK_Z + 0.5D
                );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                position,
                50,
                0.9D,
                0.9D,
                0.9D,
                0.04D
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                position,
                70,
                1.0D,
                1.0D,
                1.0D,
                0.1D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                position,
                45,
                0.8D,
                0.8D,
                0.8D,
                0.12D
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic One Block animation started in the void."
        );
    }

    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                AnimationSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            AnimationSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()
                    || session.age >= MAX_LIFETIME_TICKS
                    || session.display.isRemoved()) {

                if (!session.display.isRemoved()) {
                    session.display.discard();
                }

                iterator.remove();

                continue;
            }

            session.age++;

            /*
             * Сильная дрожь в момент появления,
             * затем очень лёгкое движение.
             */
            double amplitude =
                    session.age < 200 ? 0.13D : 0.035D;

            double x =
                    BLOCK_X
                            + Math.sin(session.age * 0.72D)
                            * amplitude;

            double y =
                    BLOCK_Y
                            + Math.sin(session.age * 0.19D)
                            * 0.16D;

            double z =
                    BLOCK_Z
                            + Math.cos(session.age * 0.61D)
                            * amplitude;

            session.display.setPos(
                    x,
                    y,
                    z
            );

            session.display.setYRot(
                    (float) (
                            Math.sin(session.age * 0.11D) * 5.0D
                    )
            );

            session.display.setXRot(
                    (float) (
                            Math.cos(session.age * 0.13D) * 3.0D
                    )
            );

            session.display.needsSync = true;

            Vec3 position =
                    new Vec3(
                            x + 0.5D,
                            y + 0.5D,
                            z + 0.5D
                    );

            if (session.age % 4 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.ELECTRIC_SPARK,
                        position,
                        5,
                        0.55D,
                        0.55D,
                        0.55D,
                        0.08D
                );
            }

            if (session.age % 12 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.PORTAL,
                        position,
                        7,
                        0.8D,
                        0.8D,
                        0.8D,
                        0.08D
                );
            }

            if (session.age % 24 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.END_ROD,
                        position,
                        5,
                        0.45D,
                        0.6D,
                        0.45D,
                        0.04D
                );
            }
        }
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

    public static void stop(
            ServerLevel level
    ) {

        AnimationSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session == null) {
            return;
        }

        if (!session.display.isRemoved()) {
            session.display.discard();
        }

        OneBlockPlus.LOGGER.info(
                "Cinematic One Block animation stopped."
        );
    }
}