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
import net.minecraft.server.permissions.PermissionSet;

import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.EnderMan;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class CinematicEndermanOrbitManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int ORBITER_COUNT = 10;

    private static final int ORBIT_DURATION_TICKS = 110;
    private static final int CONVERGENCE_DURATION_TICKS = 48;

    private static final int TOTAL_DURATION_TICKS =
            ORBIT_DURATION_TICKS
                    + CONVERGENCE_DURATION_TICKS;

    private static final int TRAIL_INTERVAL_TICKS = 4;
    private static final int PARTICLE_INTERVAL_TICKS = 7;

    private static final int RING_INTERVAL_TICKS = 20;

    private static final double ORBIT_RADIUS = 29.0D;

    private static final double CONVERGENCE_START_RADIUS =
            ORBIT_RADIUS * 0.78D;

    private static final double FINAL_RADIUS = 0.35D;

    private static final double START_ANGULAR_SPEED = 0.045D;
    private static final double ORBIT_ANGULAR_SPEED = 0.28D;
    private static final double FINAL_ANGULAR_SPEED = 0.62D;

    private static final double ORBIT_RADIUS_WOBBLE = 0.28D;
    private static final double ORBIT_HEIGHT_WOBBLE = 0.8D;

    private static final String ORBIT_TAG =
            "oneblockplus_intro_orbiting_enderman";

    private static final Map<
            ResourceKey<Level>,
            OrbitSession
            > SESSIONS = new HashMap<>();

    /*
     * Измерения, в которых эндермены завершили схождение.
     *
     * Последовательность бедрока забирает этот сигнал
     * и только после него создаёт скопление.
     */
    private static final Set<
            ResourceKey<Level>
            > CONVERGENCE_COMPLETE = new HashSet<>();

    /*
     * Совместимость с возможным повторным вызовом
     * менеджера из других частей кат-сцены.
     */
    private static final Set<
            ResourceKey<Level>
            > SKIP_NEXT_START = new HashSet<>();

    private static boolean registered;

    private CinematicEndermanOrbitManager() {
    }

    private static final class OrbitSession {

        private final ServerLevel level;

        private final List<EnderMan> endermen =
                new ArrayList<>();

        private final double baseY;
        private final double convergenceY;

        private int age;

        private double orbitAngle;

        private OrbitSession(
                ServerLevel level,
                double baseY,
                double convergenceY
        ) {

            this.level = level;

            this.baseY = baseY;
            this.convergenceY = convergenceY;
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
     * Начинает фазу орбитального движения эндерменов.
     */
    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        ResourceKey<Level> dimension =
                level.dimension();

        if (SKIP_NEXT_START.remove(dimension)) {

            OneBlockPlus.LOGGER.debug(
                    "Enderman orbit restart skipped."
            );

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

        double baseY =
                surfaceY + 19.0D;

        /*
         * Конечная точка эндерменов совпадает
         * примерно с высотой появления бедрокового ядра.
         */
        double convergenceY =
                surfaceY + 54.0D;

        OrbitSession session =
                new OrbitSession(
                        level,
                        baseY,
                        convergenceY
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

            double phase =
                    Math.PI * 2.0D * i / ORBITER_COUNT;

            Vec3 initialPosition =
                    new Vec3(
                            CENTER_X + 0.5D
                                    + Math.cos(phase) * ORBIT_RADIUS,
                            baseY
                                    + Math.sin(phase * 1.7D)
                                    * ORBIT_HEIGHT_WOBBLE,
                            CENTER_Z + 0.5D
                                    + Math.sin(phase) * ORBIT_RADIUS
                    );

            enderman.setPos(
                    initialPosition.x,
                    initialPosition.y,
                    initialPosition.z
            );

            enderman.setDeltaMovement(Vec3.ZERO);

            if (level.addFreshEntity(enderman)) {

                session.endermen.add(enderman);

            } else {

                enderman.discard();
            }
        }

        /*
         * Если создать эндерменов не получилось,
         * не блокируем дальнейшее появление бедрока.
         */
        if (session.endermen.isEmpty()) {

            CONVERGENCE_COMPLETE.add(dimension);

            OneBlockPlus.LOGGER.warn(
                    "No cinematic Endermen could be spawned. Bedrock sequence can continue."
            );

            return;
        }

        SESSIONS.put(
                dimension,
                session
        );

        Vec3 center =
                new Vec3(
                        CENTER_X + 0.5D,
                        baseY,
                        CENTER_Z + 0.5D
                );

        Vfx.dome(
                level,
                center,
                27.0F,
                0xD5F5FF,
                36
        );

        Vfx.emitter()
                .shape(ShapeSpec.ring((float) ORBIT_RADIUS))
                .count(90)
                .lifetime(42)
                .speed(0.05F)
                .size(0.12F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(
                        Easings.LINEAR,
                        0xFFFFFF,
                        0xBCEEFF,
                        0x84CFFF
                )
                .orbit()
                .play(
                        level,
                        center
                );

        /*
         * Начальный звук вращения.
         */
        playSound(
                level,
                center,
                "minecraft:entity.breeze.wind_burst",
                7.0F,
                0.55F
        );

        playSound(
                level,
                center,
                "minecraft:entity.warden.sonic_charge",
                5.0F,
                0.65F
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic Enderman convergence started. Endermen: {}, orbit duration: {} ticks, convergence duration: {} ticks.",
                session.endermen.size(),
                ORBIT_DURATION_TICKS,
                CONVERGENCE_DURATION_TICKS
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

            if (session.age <= ORBIT_DURATION_TICKS) {

                updateOrbit(session);

            } else {

                updateConvergence(session);
            }

            if (session.age >= TOTAL_DURATION_TICKS) {

                finishConvergence(session);

                iterator.remove();

                CONVERGENCE_COMPLETE.add(
                        session.level.dimension()
                );
            }
        }
    }

    /**
     * Первая фаза:
     *
     * Эндермены движутся по почти круговым траекториям.
     * Скорость постепенно увеличивается,
     * радиус понемногу сокращается.
     */
    private static void updateOrbit(
            OrbitSession session
    ) {

        double progress =
                session.age
                        / (double) ORBIT_DURATION_TICKS;

        double eased =
                smoothStep(progress);

        double angularSpeed =
                lerp(
                        START_ANGULAR_SPEED,
                        ORBIT_ANGULAR_SPEED,
                        eased
                );

        session.orbitAngle += angularSpeed;

        double radius =
                lerp(
                        ORBIT_RADIUS,
                        CONVERGENCE_START_RADIUS,
                        eased
                );

        double height =
                lerp(
                        session.baseY,
                        session.convergenceY,
                        eased
                );

        updateEndermenPositions(
                session,
                radius,
                height,
                ORBIT_RADIUS_WOBBLE,
                ORBIT_HEIGHT_WOBBLE
        );

        emitOrbitRing(
                session,
                radius
        );
    }

    /**
     * Вторая фаза:
     *
     * Скорость вращения резко увеличивается,
     * а радиус спирали сокращается почти до нуля.
     */
    private static void updateConvergence(
            OrbitSession session
    ) {

        int convergenceAge =
                session.age - ORBIT_DURATION_TICKS;

        double progress =
                convergenceAge
                        / (double) CONVERGENCE_DURATION_TICKS;

        double eased =
                smoothStep(progress);

        /*
         * Звук усиливается в начале финального схождения.
         */
        if (convergenceAge == 1) {

            Vec3 soundPosition =
                    new Vec3(
                            CENTER_X + 0.5D,
                            session.convergenceY,
                            CENTER_Z + 0.5D
                    );

            playSound(
                    session.level,
                    soundPosition,
                    "minecraft:entity.warden.sonic_charge",
                    8.0F,
                    0.75F
            );
        }

        /*
         * Дополнительный мощный звук в середине схождения.
         */
        if (convergenceAge == CONVERGENCE_DURATION_TICKS / 2) {

            Vec3 soundPosition =
                    new Vec3(
                            CENTER_X + 0.5D,
                            session.convergenceY,
                            CENTER_Z + 0.5D
                    );

            playSound(
                    session.level,
                    soundPosition,
                    "minecraft:entity.breeze.wind_burst",
                    8.0F,
                    1.0F
            );
        }

        double angularSpeed =
                lerp(
                        ORBIT_ANGULAR_SPEED,
                        FINAL_ANGULAR_SPEED,
                        eased
                );

        session.orbitAngle += angularSpeed;

        double radius =
                lerp(
                        CONVERGENCE_START_RADIUS,
                        FINAL_RADIUS,
                        eased
                );

        double height =
                session.convergenceY;

        updateEndermenPositions(
                session,
                radius,
                height,
                0.0D,
                0.7D * (1.0D - eased)
        );

        /*
         * Усиливаем центральный поток
         * ближе к завершению схождения.
         */
        if (convergenceAge % 8 == 0) {

            Vfx.emitter()
                    .shape(ShapeSpec.ring(
                            (float) Math.max(0.8D, radius)
                    ))
                    .count(32)
                    .lifetime(20)
                    .speed(0.12F)
                    .size(0.14F, 0.0F, Easings.EASE_OUT_QUAD)
                    .gradient(
                            Easings.LINEAR,
                            0xFFFFFF,
                            0xA7EBFF,
                            0x4CA9FF
                    )
                    .orbit()
                    .play(
                            session.level,
                            new Vec3(
                                    CENTER_X + 0.5D,
                                    session.convergenceY,
                                    CENTER_Z + 0.5D
                            )
                    );
        }
    }

    /**
     * Общий расчёт координат для всех эндерменов.
     */
    private static void updateEndermenPositions(
            OrbitSession session,
            double radius,
            double height,
            double radiusWobble,
            double heightWobble
    ) {

        Vec3 center =
                new Vec3(
                        CENTER_X + 0.5D,
                        height,
                        CENTER_Z + 0.5D
                );

        for (int i = 0; i < session.endermen.size(); i++) {

            EnderMan enderman =
                    session.endermen.get(i);

            if (enderman.isRemoved()) {
                continue;
            }

            double phase =
                    Math.PI * 2.0D * i / session.endermen.size();

            double angle =
                    session.orbitAngle + phase;

            double currentRadius =
                    radius
                            + Math.sin(
                            session.age * 0.055D + phase
                    ) * radiusWobble;

            double x =
                    center.x
                            + Math.cos(angle) * currentRadius;

            double z =
                    center.z
                            + Math.sin(angle) * currentRadius;

            double y =
                    height
                            + Math.sin(
                            session.age * 0.13D + phase
                    ) * heightWobble;

            Vec3 previous =
                    enderman.position();

            Vec3 next =
                    new Vec3(
                            x,
                            y,
                            z
                    );

            enderman.setPos(
                    next.x,
                    next.y,
                    next.z
            );

            enderman.setDeltaMovement(Vec3.ZERO);

            /*
             * Непрерывный световой след.
             */
            if (session.age % TRAIL_INTERVAL_TICKS == 0) {

                Vfx.beam()
                        .color(0xE9FAFF)
                        .width(0.14F)
                        .arc(0.10F)
                        .segments(7)
                        .play(
                                session.level,
                                previous,
                                next
                        );
            }

            if (session.age % PARTICLE_INTERVAL_TICKS == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.END_ROD,
                        next,
                        2,
                        0.15D,
                        0.20D,
                        0.15D,
                        0.025D
                );

                sendParticles(
                        session.level,
                        ParticleTypes.PORTAL,
                        previous,
                        2,
                        0.16D,
                        0.20D,
                        0.16D,
                        0.025D
                );
            }
        }
    }

    /**
     * Кольцо вокруг всей группы.
     */
    private static void emitOrbitRing(
            OrbitSession session,
            double radius
    ) {

        if (session.age % RING_INTERVAL_TICKS != 0) {
            return;
        }

        Vfx.emitter()
                .shape(ShapeSpec.ring((float) radius))
                .count(48)
                .lifetime(24)
                .speed(0.04F)
                .size(0.09F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(
                        Easings.LINEAR,
                        0xFFFFFF,
                        0xC5F1FF
                )
                .orbit()
                .play(
                        session.level,
                        new Vec3(
                                CENTER_X + 0.5D,
                                session.baseY
                                        + (
                                        session.convergenceY
                                                - session.baseY
                                ) * smoothStep(
                                        session.age
                                                / (double) ORBIT_DURATION_TICKS
                                ),
                                CENTER_Z + 0.5D
                        )
                );
    }

    /**
     * Финальная вспышка:
     *
     * Все эндермены сходятся в одну точку,
     * после чего появляется энергетическая вспышка
     * и разрешается создание бедрокового ядра.
     */
    private static void finishConvergence(
            OrbitSession session
    ) {

        Vec3 center =
                new Vec3(
                        CENTER_X + 0.5D,
                        session.convergenceY,
                        CENTER_Z + 0.5D
                );

        removeEndermen(session);

        Vfx.dome(
                session.level,
                center,
                11.0F,
                0xB8EDFF,
                44
        );

        Vfx.emitter()
                .shape(ShapeSpec.sphere(4.5F))
                .count(180)
                .lifetime(42)
                .speed(0.17F)
                .size(0.24F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(
                        Easings.LINEAR,
                        0xFFFFFF,
                        0xB7F2FF,
                        0x478EFF
                )
                .trail(6)
                .play(
                        session.level,
                        center
                );

        Vfx.emitter()
                .shape(ShapeSpec.ring(8.0F))
                .count(110)
                .lifetime(34)
                .speed(0.12F)
                .size(0.18F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(
                        Easings.LINEAR,
                        0xFFFFFF,
                        0x8DE4FF,
                        0x347DFF
                )
                .orbit()
                .play(
                        session.level,
                        center
                );

        sendParticles(
                session.level,
                ParticleTypes.END_ROD,
                center,
                65,
                3.0D,
                3.0D,
                3.0D,
                0.16D
        );

        sendParticles(
                session.level,
                ParticleTypes.PORTAL,
                center,
                90,
                3.5D,
                3.0D,
                3.5D,
                0.20D
        );

        sendParticles(
                session.level,
                ParticleTypes.ELECTRIC_SPARK,
                center,
                90,
                3.0D,
                3.0D,
                3.0D,
                0.20D
        );

        /*
         * Большая синяя вспышка при схождении.
         */
        CinematicAAAParticlesManager.playBlueExplosion(
                session.level,
                center,
                2.2F
        );

        CinematicAAAParticlesManager.playBigExplosion(
                session.level,
                center,
                0.55F
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic Enderman convergence completed."
        );
    }

    private static void sendParticles(
            ServerLevel level,
            ParticleOptions particle,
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

    private static void playSound(
            ServerLevel level,
            Vec3 position,
            String sound,
            float volume,
            float pitch
    ) {

        String command =
                String.format(
                        Locale.ROOT,
                        "playsound %s master @a %.2f %.2f %.2f %.2f %.2f",
                        sound,
                        position.x,
                        position.y,
                        position.z,
                        volume,
                        pitch
                );

        var source =
                level.getServer()
                        .createCommandSourceStack()
                        .withLevel(level)
                        .withPosition(position)
                        .withPermission(
                                PermissionSet.ALL_PERMISSIONS
                        );

        level.getServer()
                .getCommands()
                .performPrefixedCommand(
                        source,
                        command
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

    private static double smoothStep(double value) {

        double t =
                Math.clamp(
                        value,
                        0.0D,
                        1.0D
                );

        return t * t * (3.0D - 2.0D * t);
    }

    private static double lerp(
            double start,
            double end,
            double progress
    ) {

        return start + (end - start) * progress;
    }

    /**
     * Сообщает последовательности бедрока,
     * что эндермены завершили схождение.
     */
    public static boolean consumeConvergenceComplete(
            ServerLevel level
    ) {

        return CONVERGENCE_COMPLETE.remove(
                level.dimension()
        );
    }

    /**
     * Пропускает повторный запуск,
     * если его запрашивает другой менеджер.
     */
    public static void skipNextStart(
            ServerLevel level
    ) {

        SKIP_NEXT_START.add(
                level.dimension()
        );
    }

    public static void stop(ServerLevel level) {

        ResourceKey<Level> dimension =
                level.dimension();

        OrbitSession session =
                SESSIONS.remove(dimension);

        CONVERGENCE_COMPLETE.remove(dimension);
        SKIP_NEXT_START.remove(dimension);

        if (session == null) {
            return;
        }

        removeEndermen(session);

        OneBlockPlus.LOGGER.info(
                "Cinematic Enderman orbit stopped."
        );
    }
}