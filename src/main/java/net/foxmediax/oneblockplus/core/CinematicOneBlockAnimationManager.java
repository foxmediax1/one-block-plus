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
     * Создаёт визуальный одиночный блок в пустоте.
     */
    public static void start(
            ServerLevel level
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        register();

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

        AnimationSession session =
                new AnimationSession(
                        level,
                        display
                );

        SESSIONS.put(
                level.dimension(),
                session
        );

        Vec3 position =
                new Vec3(
                        BLOCK_X + 0.5D,
                        BLOCK_Y + 0.5D,
                        BLOCK_Z + 0.5D
                );

        Vfx.emitter()
                .shape(ShapeSpec.sphere(0.75F))
                .count(120)
                .lifetime(48)
                .speed(0.10F)
                .size(0.20F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(
                        Easings.LINEAR,
                        0x69CFFF,
                        0xE8FFFF,
                        0xFFFFFF
                )
                .trail(4)
                .play(
                        level,
                        position
                );

        Vfx.emitter()
                .shape(ShapeSpec.ring(1.35F))
                .count(72)
                .lifetime(64)
                .speed(0.035F)
                .size(0.12F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(
                        Easings.LINEAR,
                        0x73DFFF,
                        0xFFFFFF
                )
                .orbit()
                .play(
                        level,
                        position
                );

        Vfx.dome(
                level,
                position,
                1.9F,
                0x79DFFF,
                60
        );

        Vfx.light(
                level,
                position,
                0x83E8FF,
                3.0F,
                70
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
             * Плавное парение без резкой дрожи.
             */
            double phase =
                    session.age * 0.025D;

            double x =
                    BLOCK_X
                            + Math.sin(phase) * 0.025D;

            double y =
                    BLOCK_Y
                            + Math.sin(session.age * 0.035D) * 0.07D;

            double z =
                    BLOCK_Z
                            + Math.cos(phase) * 0.025D;

            session.display.setPos(
                    x,
                    y,
                    z
            );

            /*
             * Медленное непрерывное вращение блока.
             */
            session.display.setYRot(
                    (float) (session.age * 0.55D)
            );

            session.display.setXRot(
                    (float) (
                            Math.sin(session.age * 0.018D) * 3.5D
                    )
            );

            session.display.needsSync = true;

            Vec3 position =
                    new Vec3(
                            x + 0.5D,
                            y + 0.5D,
                            z + 0.5D
                    );

            /*
             * Энергетическое кольцо под блоком.
             */
            if (session.age % 32 == 0) {

                Vfx.emitter()
                        .shape(ShapeSpec.ring(1.25F))
                        .count(36)
                        .lifetime(34)
                        .speed(0.04F)
                        .size(0.10F, 0.0F, Easings.EASE_OUT_QUAD)
                        .gradient(
                                Easings.LINEAR,
                                0x73DFFF,
                                0xFFFFFF
                        )
                        .orbit()
                        .play(
                                session.level,
                                position
                        );
            }

            /*
             * Периодическое расширение энергетической оболочки.
             */
            if (session.age % 72 == 0) {

                Vfx.dome(
                        session.level,
                        position,
                        1.8F,
                        0x8BEAFF,
                        32
                );

                Vfx.light(
                        session.level,
                        position,
                        0x8BEAFF,
                        2.5F,
                        40
                );
            }

            /*
             * Световой вертикальный импульс.
             */
            if (session.age % 120 == 0) {

                Vec3 beamStart =
                        position.add(
                                0.0D,
                                2.8D,
                                0.0D
                        );

                Vfx.beam()
                        .color(0xD9FAFF)
                        .width(0.08F)
                        .arc(0.18F)
                        .segments(10)
                        .play(
                                session.level,
                                beamStart,
                                position
                        );
            }

            if (session.age % 5 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.ELECTRIC_SPARK,
                        position,
                        4,
                        0.55D,
                        0.55D,
                        0.55D,
                        0.06D
                );
            }

            if (session.age % 15 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.PORTAL,
                        position,
                        5,
                        0.65D,
                        0.65D,
                        0.65D,
                        0.05D
                );
            }

            if (session.age % 25 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.END_ROD,
                        position,
                        4,
                        0.45D,
                        0.6D,
                        0.45D,
                        0.035D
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