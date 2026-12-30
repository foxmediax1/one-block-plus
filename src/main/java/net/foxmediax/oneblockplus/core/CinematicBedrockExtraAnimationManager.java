package net.foxmediax.oneblockplus.core;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.core.vfx.Easings;
import net.foxmediax.oneblockplus.core.vfx.ShapeSpec;
import net.foxmediax.oneblockplus.core.vfx.Vfx;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.entity.Display;
import net.minecraft.world.level.Level;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class CinematicBedrockExtraAnimationManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final String CLUSTER_TAG =
            "oneblockplus_cinematic_bedrock_cluster";

    private static final int ORBIT_INTERVAL = 3;
    private static final int SPIRAL_INTERVAL = 5;
    private static final int ENERGY_PULSE_INTERVAL = 45;
    private static final int DOME_INTERVAL = 90;

    private static final Map<
            ResourceKey<Level>,
            AnimationSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicBedrockExtraAnimationManager() {
    }

    private static final class AnimationSession {

        private final ServerLevel level;

        private int age;

        private AnimationSession(ServerLevel level) {
            this.level = level;
        }
    }

    /*
     * ==============================================
     * РЕГИСТРАЦИЯ
     * ==============================================
     */

    private static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicBedrockExtraAnimationManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Extra cinematic bedrock animations registered."
        );
    }

    /*
     * ==============================================
     * ЗАПУСК
     * ==============================================
     */

    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        register();

        stop(level);

        SESSIONS.put(
                level.dimension(),
                new AnimationSession(level)
        );

        OneBlockPlus.LOGGER.info(
                "Extra bedrock orbital animations started."
        );
    }

    /*
     * ==============================================
     * ОБНОВЛЕНИЕ
     * ==============================================
     */

    private static void tick(MinecraftServer server) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                AnimationSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            AnimationSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                iterator.remove();

                continue;
            }

            List<Display.BlockDisplay> pieces =
                    findCluster(session.level);

            if (pieces.size() < 20) {

                iterator.remove();

                continue;
            }

            session.age++;

            Vec3 center =
                    calculateCenter(pieces);

            if (session.age % ORBIT_INTERVAL == 0) {

                emitOrbitalRibbons(
                        session,
                        center
                );
            }

            if (session.age % SPIRAL_INTERVAL == 0) {

                emitSpiral(
                        session,
                        center
                );
            }

            if (session.age % ENERGY_PULSE_INTERVAL == 0) {

                emitEnergyPulse(
                        session,
                        center
                );
            }

            if (session.age % DOME_INTERVAL == 0) {

                Vfx.dome(
                        session.level,
                        center,
                        6.5F,
                        0x85DFFF,
                        36
                );
            }
        }
    }

    /*
     * ==============================================
     * ПОИСК БЛОКОВ СКОПЛЕНИЯ
     * ==============================================
     */

    private static List<Display.BlockDisplay> findCluster(
            ServerLevel level
    ) {

        AABB area =
                new AABB(
                        CENTER_X - 22.0D,
                        level.getMinY(),
                        CENTER_Z - 22.0D,
                        CENTER_X + 22.0D,
                        level.getMaxY(),
                        CENTER_Z + 22.0D
                );

        return level.getEntitiesOfClass(
                Display.BlockDisplay.class,
                area,
                display -> display.entityTags().contains(
                        CLUSTER_TAG
                )
        );
    }

    private static Vec3 calculateCenter(
            List<Display.BlockDisplay> pieces
    ) {

        double x = 0.0D;
        double y = 0.0D;
        double z = 0.0D;

        for (Display.BlockDisplay piece : pieces) {

            x += piece.getX();
            y += piece.getY();
            z += piece.getZ();
        }

        double count = pieces.size();

        return new Vec3(
                x / count,
                y / count,
                z / count
        );
    }

    /*
     * ==============================================
     * ТРИ ВРАЩАЮЩИЕСЯ ЭНЕРГЕТИЧЕСКИЕ ЛЕНТЫ
     * ==============================================
     */

    private static void emitOrbitalRibbons(
            AnimationSession session,
            Vec3 center
    ) {

        double time =
                session.age * 0.115D;

        for (int ring = 0; ring < 3; ring++) {

            double radius =
                    4.2D + ring * 0.75D;

            double phase =
                    time + ring * 2.094D;

            for (int i = 0; i < 10; i++) {

                double angle =
                        phase + Math.PI * 2.0D * i / 10.0D;

                double x;
                double y;
                double z;

                if (ring == 0) {

                    x = Math.cos(angle) * radius;
                    y = Math.sin(angle * 1.7D) * 1.5D;
                    z = Math.sin(angle) * radius;

                } else if (ring == 1) {

                    x = Math.cos(angle) * radius;
                    y = Math.sin(angle) * radius * 0.65D;
                    z = Math.cos(angle * 0.5D) * 1.8D;

                } else {

                    x = Math.sin(angle * 0.5D) * 1.8D;
                    y = Math.cos(angle) * radius * 0.65D;
                    z = Math.sin(angle) * radius;
                }

                Vec3 position =
                        center.add(x, y, z);

                sendParticles(
                        session.level,
                        ParticleTypes.ELECTRIC_SPARK,
                        position,
                        1,
                        0.025D,
                        0.025D,
                        0.025D,
                        0.04D
                );

                if (i % 3 == 0) {

                    sendParticles(
                            session.level,
                            ParticleTypes.END_ROD,
                            position,
                            1,
                            0.015D,
                            0.015D,
                            0.015D,
                            0.015D
                    );
                }
            }
        }
    }

    /*
     * ==============================================
     * СПИРАЛЬ ВОКРУГ СКОПЛЕНИЯ
     * ==============================================
     */

    private static void emitSpiral(
            AnimationSession session,
            Vec3 center
    ) {

        double time =
                session.age * 0.095D;

        for (int strand = 0; strand < 3; strand++) {

            double angle =
                    time + strand * Math.PI * 2.0D / 3.0D;

            double radius =
                    3.5D + Math.sin(time + strand) * 0.65D;

            double height =
                    Math.sin(time * 0.7D + strand * 2.0D) * 3.0D;

            Vec3 position =
                    center.add(
                            Math.cos(angle) * radius,
                            height,
                            Math.sin(angle) * radius
                    );

            sendParticles(
                    session.level,
                    ParticleTypes.PORTAL,
                    position,
                    2,
                    0.12D,
                    0.12D,
                    0.12D,
                    0.035D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.SOUL_FIRE_FLAME,
                    position,
                    1,
                    0.035D,
                    0.035D,
                    0.035D,
                    0.025D
            );
        }
    }

    /*
     * ==============================================
     * ЭНЕРГЕТИЧЕСКИЙ ИМПУЛЬС
     * ==============================================
     */

    private static void emitEnergyPulse(
            AnimationSession session,
            Vec3 center
    ) {

        Vfx.emitter()
                .shape(ShapeSpec.ring(5.5F))
                .count(48)
                .lifetime(30)
                .speed(0.085F)
                .size(
                        0.14F,
                        0.0F,
                        Easings.EASE_OUT_QUAD
                )
                .gradient(
                        Easings.LINEAR,
                        0x5BA7CE,
                        0xBCEEFF,
                        0xFFFFFF
                )
                .orbit()
                .play(
                        session.level,
                        center
                );

        sendParticles(
                session.level,
                ParticleTypes.ELECTRIC_SPARK,
                center,
                18,
                2.7D,
                2.2D,
                2.7D,
                0.12D
        );

        sendParticles(
                session.level,
                ParticleTypes.END_ROD,
                center,
                12,
                2.0D,
                2.0D,
                2.0D,
                0.055D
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

    /*
     * ==============================================
     * ОСТАНОВКА
     * ==============================================
     */

    public static void stop(ServerLevel level) {

        AnimationSession removed =
                SESSIONS.remove(level.dimension());

        if (removed != null) {

            OneBlockPlus.LOGGER.info(
                    "Extra bedrock animations stopped."
            );
        }
    }
}