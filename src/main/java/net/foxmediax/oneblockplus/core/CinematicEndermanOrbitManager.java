package net.foxmediax.oneblockplus.core;

import dev.chocoboy.cascade.Vfx;
import dev.chocoboy.cascade.engine.emitter.ShapeSpec;
import dev.chocoboy.cascade.engine.tween.Easings;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.EnderMan;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class CinematicEndermanOrbitManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int ORBITER_COUNT = 8;

    private static final int UPDATE_INTERVAL_TICKS = 1;
    private static final int TRAIL_INTERVAL_TICKS = 2;
    private static final int WAVE_INTERVAL_TICKS = 12;

    private static final double ORBIT_RADIUS = 29.0D;

    private static final double ORBIT_ANGULAR_SPEED = 0.014D;
    private static final double ORBIT_RADIUS_WOBBLE = 0.35D;
    private static final double ORBIT_HEIGHT_WOBBLE = 0.85D;

    private static final String ORBIT_TAG =
            "oneblockplus_intro_orbiting_enderman";

    private static final Map<
            ResourceKey<Level>,
            OrbitSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicEndermanOrbitManager() {
    }

    private static final class OrbitSession {

        private final ServerLevel level;

        private final List<EnderMan> endermen =
                new ArrayList<>();

        private final double baseY;

        private int age;

        private OrbitSession(
                ServerLevel level,
                double baseY
        ) {

            this.level = level;
            this.baseY = baseY;
        }
    }

    private static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicEndermanOrbitManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic Enderman orbit manager registered."
        );
    }

    /**
     * Переключает эндерменов с разрушения домов
     * на непрерывную круговую орбиту.
     */
    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        register();

        stop(level);

        CinematicEndermanRampageManager.stop(level);

        int surfaceY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        CENTER_X,
                        CENTER_Z
                );

        OrbitSession session =
                new OrbitSession(
                        level,
                        surfaceY + 19.0D
                );

        for (int i = 0; i < ORBITER_COUNT; i++) {

            EnderMan enderman =
                    EntityType.ENDERMAN.create(
                            level,
                            EntitySpawnReason.EVENT
                    );

            if (enderman == null) {
                continue;
            }

            enderman.setNoAi(true);
            enderman.setNoGravity(true);
            enderman.setGlowingTag(true);

            enderman.addTag(ORBIT_TAG);

            Vec3 initialPosition =
                    getOrbitPosition(
                            session,
                            i,
                            0
                    );

            enderman.setPos(
                    initialPosition.x,
                    initialPosition.y,
                    initialPosition.z
            );

            if (level.addFreshEntity(enderman)) {

                session.endermen.add(enderman);

            } else {

                enderman.discard();
            }
        }

        if (session.endermen.isEmpty()) {
            return;
        }

        SESSIONS.put(
                level.dimension(),
                session
        );

        Vec3 center =
                new Vec3(
                        CENTER_X + 0.5D,
                        session.baseY,
                        CENTER_Z + 0.5D
                );

        /*
         * Большая энергетическая волна
         * при появлении орбитальных эндерменов.
         */
        Vfx.dome(
                level,
                center,
                26.0F,
                0xF1FBFF,
                36
        );

        Vfx.emitter()
                .shape(ShapeSpec.ring(26.0F))
                .count(80)
                .lifetime(36)
                .speed(0.035F)
                .size(0.12F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(
                        Easings.LINEAR,
                        0xFFFFFF,
                        0xC8F6FF
                )
                .orbit()
                .play(
                        level,
                        center
                );

        OneBlockPlus.LOGGER.info(
                "Cinematic Enderman orbit started. Endermen: {}.",
                session.endermen.size()
        );
    }

    private static void tick(MinecraftServer server) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                OrbitSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            OrbitSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                removeEndermen(session);

                iterator.remove();

                continue;
            }

            session.age++;

            if (session.age % UPDATE_INTERVAL_TICKS != 0) {
                continue;
            }

            for (int i = 0; i < session.endermen.size(); i++) {

                EnderMan enderman =
                        session.endermen.get(i);

                if (enderman.isRemoved()) {
                    continue;
                }

                Vec3 previous =
                        enderman.position();

                Vec3 next =
                        getOrbitPosition(
                                session,
                                i,
                                session.age
                        );

                /*
                 * Перемещение каждый тик,
                 * без больших телепортационных скачков.
                 */
                enderman.setPos(
                        next.x,
                        next.y,
                        next.z
                );

                enderman.setDeltaMovement(Vec3.ZERO);

                /*
                 * Белый энергетический след.
                 * Выводим его через тик, чтобы не перегружать VFX.
                 */
                if (session.age % TRAIL_INTERVAL_TICKS == 0) {

                    Vfx.beam()
                            .color(0xFFFFFF)
                            .width(0.12F)
                            .arc(0.12F)
                            .segments(6)
                            .play(
                                    session.level,
                                    previous,
                                    next
                            );
                }

                /*
                 * Небольшая волна при прохождении
                 * очередной точки орбиты.
                 */
                if (session.age % WAVE_INTERVAL_TICKS == 0) {

                    Vfx.emitter()
                            .shape(ShapeSpec.ring(0.85F))
                            .count(14)
                            .lifetime(16)
                            .speed(0.035F)
                            .size(0.10F, 0.0F, Easings.EASE_OUT_QUAD)
                            .gradient(
                                    Easings.LINEAR,
                                    0xFFFFFF,
                                    0xD7F8FF
                            )
                            .orbit()
                            .play(
                                    session.level,
                                    next
                            );

                    sendParticles(
                            session.level,
                            ParticleTypes.END_ROD,
                            next,
                            3,
                            0.20D,
                            0.30D,
                            0.20D,
                            0.035D
                    );
                }

                if (session.age % 4 == 0) {

                    sendParticles(
                            session.level,
                            ParticleTypes.PORTAL,
                            previous,
                            2,
                            0.20D,
                            0.30D,
                            0.20D,
                            0.025D
                    );
                }
            }

            /*
             * Большая непрерывная окружность
             * вокруг всей деревни.
             */
            if (session.age % 64 == 0) {

                Vec3 center =
                        new Vec3(
                                CENTER_X + 0.5D,
                                session.baseY,
                                CENTER_Z + 0.5D
                        );

                Vfx.emitter()
                        .shape(ShapeSpec.ring((float) ORBIT_RADIUS))
                        .count(64)
                        .lifetime(32)
                        .speed(0.035F)
                        .size(0.10F, 0.0F, Easings.EASE_OUT_QUAD)
                        .gradient(
                                Easings.LINEAR,
                                0xFFFFFF,
                                0xBFEFFF
                        )
                        .orbit()
                        .play(
                                session.level,
                                center
                        );
            }
        }
    }

    /**
     * Вычисляет положение эндермена на круговой орбите.
     */
    private static Vec3 getOrbitPosition(
            OrbitSession session,
            int index,
            int age
    ) {

        double phase =
                Math.PI * 2.0D
                        * index
                        / Math.max(1, ORBITER_COUNT);

        double angle =
                phase + age * ORBIT_ANGULAR_SPEED;

        /*
         * Радиус почти постоянный.
         * Небольшое колебание сохраняет живую анимацию,
         * но не превращает окружность в многоугольник.
         */
        double radius =
                ORBIT_RADIUS
                        + Math.sin(age * 0.007D + phase)
                        * ORBIT_RADIUS_WOBBLE;

        double x =
                CENTER_X + 0.5D
                        + Math.cos(angle) * radius;

        double z =
                CENTER_Z + 0.5D
                        + Math.sin(angle) * radius;

        double y =
                session.baseY
                        + Math.sin(age * 0.018D + phase)
                        * ORBIT_HEIGHT_WOBBLE;

        return new Vec3(x, y, z);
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

    private static void removeEndermen(
            OrbitSession session
    ) {

        for (EnderMan enderman : session.endermen) {

            if (!enderman.isRemoved()) {
                enderman.discard();
            }
        }

        session.endermen.clear();
    }

    public static void stop(ServerLevel level) {

        OrbitSession session =
                SESSIONS.remove(level.dimension());

        if (session == null) {
            return;
        }

        removeEndermen(session);

        OneBlockPlus.LOGGER.info(
                "Cinematic Enderman orbit stopped."
        );
    }
}