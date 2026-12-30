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

        private double rotation;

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

        /*
         * Первая вспышка появления.
         */
        sendParticles(
                level,
                ParticleTypes.FLASH,
                position,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                position,
                65,
                1.0D,
                1.0D,
                1.0D,
                0.055D
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                position,
                90,
                1.2D,
                1.2D,
                1.2D,
                0.12D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                position,
                55,
                1.0D,
                1.0D,
                1.0D,
                0.16D
        );

        sendParticles(
                level,
                ParticleTypes.SOUL_FIRE_FLAME,
                position,
                30,
                0.8D,
                0.8D,
                0.8D,
                0.06D
        );

        sendParticles(
                level,
                ParticleTypes.CLOUD,
                position,
                20,
                0.8D,
                0.8D,
                0.8D,
                0.035D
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

            updateBlockMovement(session);

            updateOrbitingParticles(session);

            updateEnergyRings(session);
        }
    }

    /**
     * Плавное вращение и парение.
     */
    private static void updateBlockMovement(
            AnimationSession session
    ) {

        int age =
                session.age;

        /*
         * Сразу после появления блок вращается быстрее,
         * затем замедляется и переходит в спокойное движение.
         */
        double rotationSpeed =
                age < 180
                        ? 1.15D
                        : 0.34D;

        session.rotation +=
                rotationSpeed;

        double verticalBob =
                Math.sin(age * 0.075D) * 0.22D
                        + Math.sin(age * 0.027D) * 0.08D;

        double horizontalBob =
                0.055D;

        double x =
                BLOCK_X
                        + Math.sin(age * 0.035D)
                        * horizontalBob;

        double y =
                BLOCK_Y + verticalBob;

        double z =
                BLOCK_Z
                        + Math.cos(age * 0.035D)
                        * horizontalBob;

        session.display.setPos(
                x,
                y,
                z
        );

        session.display.setYRot(
                (float) (
                        session.rotation
                                + Math.sin(age * 0.045D) * 7.0D
                )
        );

        session.display.setXRot(
                (float) (
                        Math.sin(age * 0.052D) * 9.0D
                )
        );

        session.display.needsSync = true;
    }

    /**
     * Частицы движутся вокруг блока по трём осям.
     */
    private static void updateOrbitingParticles(
            AnimationSession session
    ) {

        int age =
                session.age;

        if (age % 2 != 0) {
            return;
        }

        Vec3 center =
                getBlockCenter(session);

        double phase =
                age * 0.09D;

        double pulse =
                0.5D
                        + Math.sin(age * 0.045D) * 0.5D;

        double radius =
                1.05D + pulse * 0.32D;

        for (int i = 0; i < 4; i++) {

            double angle =
                    phase + Math.PI * 2.0D * i / 4.0D;

            Vec3 position =
                    new Vec3(
                            center.x
                                    + Math.cos(angle) * radius,
                            center.y
                                    + Math.sin(
                                    age * 0.065D + i * 1.4D
                            ) * 0.72D,
                            center.z
                                    + Math.sin(angle) * radius
                    );

            sendParticles(
                    session.level,
                    ParticleTypes.END_ROD,
                    position,
                    1,
                    0.025D,
                    0.025D,
                    0.025D,
                    0.008D
            );

            if (i % 2 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.ELECTRIC_SPARK,
                        position,
                        2,
                        0.045D,
                        0.045D,
                        0.045D,
                        0.025D
                );
            }
        }
    }

    /**
     * Периодические кольца энергии вокруг блока.
     */
    private static void updateEnergyRings(
            AnimationSession session
    ) {

        int age =
                session.age;

        Vec3 center =
                getBlockCenter(session);

        if (age % 8 == 0) {

            double radius =
                    1.15D
                            + Math.sin(age * 0.04D) * 0.2D;

            double rotation =
                    age * 0.035D;

            for (int i = 0; i < 12; i++) {

                double angle =
                        rotation
                                + Math.PI * 2.0D * i / 12.0D;

                Vec3 position =
                        new Vec3(
                                center.x + Math.cos(angle) * radius,
                                center.y
                                        + Math.sin(angle * 2.0D) * 0.12D,
                                center.z + Math.sin(angle) * radius
                        );

                sendParticles(
                        session.level,
                        ParticleTypes.PORTAL,
                        position,
                        1,
                        0.025D,
                        0.025D,
                        0.025D,
                        0.012D
                );

                if (i % 3 == 0) {

                    sendParticles(
                            session.level,
                            ParticleTypes.CLOUD,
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

        if (age % 20 == 0) {

            sendParticles(
                    session.level,
                    ParticleTypes.END_ROD,
                    center,
                    10,
                    0.9D,
                    0.8D,
                    0.9D,
                    0.055D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.ELECTRIC_SPARK,
                    center,
                    12,
                    0.75D,
                    0.75D,
                    0.75D,
                    0.1D
            );
        }

        if (age % 60 == 0) {

            sendParticles(
                    session.level,
                    ParticleTypes.FLASH,
                    center,
                    1,
                    0.0D,
                    0.0D,
                    0.0D,
                    0.0D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.PORTAL,
                    center,
                    30,
                    1.4D,
                    1.2D,
                    1.4D,
                    0.14D
            );
        }
    }

    private static Vec3 getBlockCenter(
            AnimationSession session
    ) {

        return new Vec3(
                session.display.getX() + 0.5D,
                session.display.getY() + 0.5D,
                session.display.getZ() + 0.5D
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