package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.resources.ResourceKey;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CinematicEndermanOrbitManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final String ENDERMAN_TAG =
            "oneblockplus_intro_enderman";

    private static final int TELEPORT_INTERVAL = 12;

    private static final double ANGLE_STEP =
            Math.PI * 2.0D / 8.0D;

    private static final Map<
            ResourceKey<Level>,
            OrbitSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicEndermanOrbitManager() {
    }

    private static final class OrbitActor {

        private final EnderMan entity;

        private final int index;

        private double angle;

        private int nextTeleportTick;

        private OrbitActor(
                EnderMan entity,
                int index,
                int startTick
        ) {

            this.entity = entity;
            this.index = index;

            this.angle =
                    Math.PI * 2.0D * index / 8.0D;

            this.nextTeleportTick =
                    startTick + 4 + index * 2;
        }
    }

    private static final class OrbitSession {

        private final ServerLevel level;

        private final Map<Integer, OrbitActor> actors =
                new HashMap<>();

        private int age;

        private OrbitSession(ServerLevel level) {
            this.level = level;
        }
    }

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

        SESSIONS.put(
                level.dimension(),
                new OrbitSession(level)
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic Enderman sky orbit started."
        );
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

    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                OrbitSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            OrbitSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                iterator.remove();

                continue;
            }

            session.age++;

            updateEndermen(session);
        }
    }

    private static void updateEndermen(
            OrbitSession session
    ) {

        ServerLevel level =
                session.level;

        AABB searchArea =
                new AABB(
                        CENTER_X - 76.0D,
                        level.getMinY(),
                        CENTER_Z - 76.0D,
                        CENTER_X + 76.0D,
                        level.getMaxY(),
                        CENTER_Z + 76.0D
                );

        List<EnderMan> endermen =
                level.getEntitiesOfClass(
                        EnderMan.class,
                        searchArea,
                        entity -> entity.getTags().contains(
                                ENDERMAN_TAG
                        )
                );

        endermen.sort(
                Comparator.comparingInt(
                        EnderMan::getId
                )
        );

        Set<Integer> activeIds =
                new HashSet<>();

        for (int i = 0; i < endermen.size(); i++) {

            EnderMan enderman =
                    endermen.get(i);

            if (enderman.isRemoved()
                    || !enderman.isAlive()) {
                continue;
            }

            activeIds.add(
                    enderman.getId()
            );

            OrbitActor actor =
                    session.actors.computeIfAbsent(
                            enderman.getId(),
                            ignored -> new OrbitActor(
                                    enderman,
                                    i,
                                    session.age
                            )
                    );

            if (session.age < actor.nextTeleportTick) {
                continue;
            }

            teleportAroundVillage(
                    session,
                    actor
            );
        }

        session.actors.entrySet().removeIf(
                entry -> !activeIds.contains(entry.getKey())
        );
    }

    /**
     * Телепортирует эндермена на следующую точку
     * воздушного кольца вокруг деревни.
     */
    private static void teleportAroundVillage(
            OrbitSession session,
            OrbitActor actor
    ) {

        ServerLevel level =
                session.level;

        Vec3 previousPosition =
                actor.entity.position();

        actor.angle += ANGLE_STEP;

        double radius =
                28.0D + (actor.index % 3) * 4.0D;

        double x =
                CENTER_X + 0.5D
                        + Math.cos(actor.angle) * radius;

        double z =
                CENTER_Z + 0.5D
                        + Math.sin(actor.angle) * radius;

        int blockX =
                (int) Math.floor(x);

        int blockZ =
                (int) Math.floor(z);

        if (!level.hasChunk(
                Math.floorDiv(blockX, 16),
                Math.floorDiv(blockZ, 16)
        )) {

            actor.nextTeleportTick =
                    session.age + 4;

            return;
        }

        int groundY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        blockX,
                        blockZ
                );

        double y =
                groundY
                        + 15.0D
                        + Math.sin(
                        actor.angle * 2.0D + actor.index
                ) * 1.8D;

        Vec3 nextPosition =
                new Vec3(
                        x,
                        y,
                        z
                );

        /*
         * Белая волна остаётся между точкой
         * исчезновения и точкой появления.
         */
        emitWhiteWave(
                level,
                previousPosition,
                nextPosition,
                session.age
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                previousPosition,
                20,
                0.45D,
                0.7D,
                0.45D,
                0.18D
        );

        actor.entity.setPos(
                nextPosition
        );

        actor.entity.setDeltaMovement(
                Vec3.ZERO
        );

        actor.entity.setYRot(
                (float) (
                        -Math.toDegrees(actor.angle) + 90.0D
                )
        );

        actor.entity.setXRot(
                (float) (
                        Math.sin(session.age * 0.12D + actor.index) * 5.0D
                )
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                nextPosition,
                28,
                0.55D,
                0.9D,
                0.55D,
                0.22D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                nextPosition,
                8,
                0.4D,
                0.5D,
                0.4D,
                0.12D
        );

        actor.nextTeleportTick =
                session.age
                        + TELEPORT_INTERVAL
                        + (actor.index % 3) * 2;
    }

    /**
     * Создаёт изогнутую белую волну по траектории телепортации.
     */
    private static void emitWhiteWave(
            ServerLevel level,
            Vec3 from,
            Vec3 to,
            int age
    ) {

        int points = 12;

        for (int i = 0; i <= points; i++) {

            double progress =
                    i / (double) points;

            Vec3 position =
                    from.lerp(
                            to,
                            progress
                    );

            double arc =
                    Math.sin(progress * Math.PI) * 2.8D;

            double ripple =
                    Math.sin(
                            progress * Math.PI * 3.0D
                                    + age * 0.18D
                    ) * 0.28D;

            position =
                    position.add(
                            0.0D,
                            arc + ripple,
                            0.0D
                    );

            sendParticles(
                    level,
                    ParticleTypes.CLOUD,
                    position,
                    2,
                    0.035D,
                    0.035D,
                    0.035D,
                    0.005D
            );

            if (i % 2 == 0) {

                sendParticles(
                        level,
                        ParticleTypes.END_ROD,
                        position,
                        1,
                        0.025D,
                        0.025D,
                        0.025D,
                        0.005D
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

        OrbitSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session != null) {

            OneBlockPlus.LOGGER.info(
                    "Cinematic Enderman sky orbit stopped."
            );
        }
    }
}