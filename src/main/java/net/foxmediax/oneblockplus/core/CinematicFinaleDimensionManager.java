package net.foxmediax.oneblockplus.core;

import com.mojang.math.Transformation;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.core.vfx.Easings;
import net.foxmediax.oneblockplus.core.vfx.ShapeSpec;
import net.foxmediax.oneblockplus.core.vfx.Vfx;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Финальная сцена в отдельном измерении oneblock_finale:
 * появление одиночного блока с травой, симметричная орбита мобов
 * над ним, их схождение воедино и молния в камеру.
 */
public final class CinematicFinaleDimensionManager {

    /*
     * Центр одиночного блока.
     */
    public static final double SCENE_X = 0.5D;
    public static final double SCENE_Y = 200.5D;
    public static final double SCENE_Z = 0.5D;

    private static final int BLOCK_APPEAR_START_TICK = 20;
    private static final int BLOCK_APPEAR_DURATION_TICKS = 40;

    private static final int ORBIT_START_TICK = 60;
    private static final int ORBIT_END_TICK = 240;
    private static final int MERGE_DURATION_TICKS = 60;

    /*
     * Молния выстреливает в камеру в момент схождения мобов.
     */
    public static final int LIGHTNING_TICK =
            ORBIT_END_TICK + MERGE_DURATION_TICKS;

    /*
     * Белый экран удерживается 5 секунд,
     * после чего игрок возвращается в основной мир.
     */
    public static final int WHITE_HOLD_TICKS = 100;

    public static final int TOTAL_DURATION_TICKS =
            LIGHTNING_TICK + WHITE_HOLD_TICKS;

    private static final double ORBIT_RADIUS = 4.6D;
    private static final double ORBIT_HEIGHT = 5.2D;
    private static final double ORBIT_SPEED = 0.055D;

    private static final int MOB_COUNT = 8;

    private static final EntityType<?>[] MOB_TYPES = {
            EntityType.ZOMBIE,
            EntityType.SKELETON,
            EntityType.CREEPER,
            EntityType.ENDERMAN
    };

    /*
     * У каждого типа моба свои частицы и свой цвет линии-следа.
     */
    private static final SimpleParticleType[] MOB_PARTICLES = {
            ParticleTypes.HAPPY_VILLAGER,
            ParticleTypes.END_ROD,
            ParticleTypes.ELECTRIC_SPARK,
            ParticleTypes.PORTAL
    };

    private static final int[] MOB_COLORS = {
            0x7CFF6B,
            0xF2F2E0,
            0x8CFF3A,
            0xB45CFF
    };

    private static final String DISPLAY_TAG =
            "oneblockplus_finale_block";

    private static final String MOB_TAG =
            "oneblockplus_finale_mob";

    private static final Map<
            ResourceKey<Level>,
            FinaleSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    /*
     * Момент запуска финального белого экрана (наносекунды).
     * Читается клиентским HUD.
     */
    private static volatile long finalWhiteStartNanos;

    private CinematicFinaleDimensionManager() {
    }

    private static final class FinaleSession {

        private final ServerLevel level;

        private final Display.BlockDisplay blockDisplay;

        private final List<Mob> mobs = new ArrayList<>();

        /*
         * Предыдущая позиция каждого моба — для рисования
         * линии-следа во время вращения.
         */
        private final List<Vec3> previousPositions = new ArrayList<>();

        private int age;

        private boolean appeared;
        private boolean mobsSpawned;
        private boolean merged;
        private boolean lightningTriggered;

        private FinaleSession(
                ServerLevel level,
                Display.BlockDisplay blockDisplay
        ) {

            this.level = level;
            this.blockDisplay = blockDisplay;
        }
    }

    public static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicFinaleDimensionManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic finale dimension manager registered."
        );
    }

    /*
     * ==============================================
     * БЕЛЫЙ ЭКРАН
     * ==============================================
     */

    public static void triggerFinalWhiteScreen() {
        finalWhiteStartNanos = System.nanoTime();
    }

    public static long getFinalWhiteStartNanos() {
        return finalWhiteStartNanos;
    }

    public static void clearFinalWhiteScreen() {
        finalWhiteStartNanos = 0L;
    }

    /*
     * ==============================================
     * ЗАПУСК И ОСТАНОВКА
     * ==============================================
     */

    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.FINALE_DIMENSION_KEY
        )) {

            OneBlockPlus.LOGGER.warn(
                    "Finale scene cancelled: wrong dimension."
            );

            return;
        }

        register();
        stop(level);

        forceSceneChunks(level, true);

        Display.BlockDisplay display =
                new Display.BlockDisplay(
                        EntityType.BLOCK_DISPLAY,
                        level
                );

        display.setBlockState(
                Blocks.GRASS_BLOCK.defaultBlockState()
        );

        display.setPos(
                SCENE_X - 0.5D,
                SCENE_Y - 0.5D,
                SCENE_Z - 0.5D
        );

        display.setNoGravity(true);
        display.addTag(DISPLAY_TAG);

        /*
         * Блок появляется из-под земли уменьшенным и приподнятым.
         */
        display.setTransformation(
                createTransformation(0.05F, -3.0F)
        );

        display.setTransformationInterpolationDuration(0);
        display.setTransformationInterpolationDelay(0);

        if (!level.addFreshEntity(display)) {

            display.discard();

            OneBlockPlus.LOGGER.error(
                    "Could not create finale One Block display."
            );

            forceSceneChunks(level, false);

            return;
        }

        SESSIONS.put(
                level.dimension(),
                new FinaleSession(level, display)
        );

        OneBlockPlus.LOGGER.info(
                "Finale dimension scene started."
        );
    }

    public static void stop(ServerLevel level) {

        FinaleSession session =
                SESSIONS.remove(level.dimension());

        if (session == null) {
            return;
        }

        if (!session.blockDisplay.isRemoved()) {
            session.blockDisplay.discard();
        }

        for (Mob mob : session.mobs) {

            if (!mob.isRemoved()) {
                mob.discard();
            }
        }

        session.mobs.clear();
        session.previousPositions.clear();

        forceSceneChunks(level, false);
    }

    public static boolean isRunning(ServerLevel level) {
        return SESSIONS.containsKey(level.dimension());
    }

    private static void forceSceneChunks(
            ServerLevel level,
            boolean forced
    ) {

        level.setChunkForced(0, 0, forced);
        level.setChunkForced(-1, 0, forced);
        level.setChunkForced(0, -1, forced);
        level.setChunkForced(-1, -1, forced);
    }

    /*
     * ==============================================
     * СЕРВЕРНЫЙ ЦИКЛ
     * ==============================================
     */

    private static void tick(MinecraftServer server) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                FinaleSession
                >> iterator = SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            FinaleSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                if (!session.blockDisplay.isRemoved()) {
                    session.blockDisplay.discard();
                }

                for (Mob mob : session.mobs) {

                    if (!mob.isRemoved()) {
                        mob.discard();
                    }
                }

                session.mobs.clear();
                session.previousPositions.clear();

                iterator.remove();

                continue;
            }

            tickSession(session);
        }
    }

    private static void tickSession(FinaleSession session) {

        ServerLevel level = session.level;
        session.age++;

        /*
         * Появление блока.
         */
        if (!session.appeared
                && session.age >= BLOCK_APPEAR_START_TICK) {

            session.appeared = true;

            Display.BlockDisplay display = session.blockDisplay;

            display.setTransformationInterpolationDuration(
                    BLOCK_APPEAR_DURATION_TICKS
            );
            display.setTransformationInterpolationDelay(0);
            display.setTransformation(
                    createTransformation(1.0F, 0.0F)
            );
            display.needsSync = true;

            Vec3 center =
                    new Vec3(SCENE_X, SCENE_Y, SCENE_Z);

            Vfx.dome(level, center, 2.4F, 0x7A2BFF, 60);
            Vfx.light(level, center, 0xE8D8FF, 4.0F, 30);

            Vfx.emitter()
                    .shape(ShapeSpec.sphere(1.1F))
                    .count(140)
                    .lifetime(44)
                    .speed(0.12F)
                    .size(0.22F, 0.0F, Easings.EASE_OUT_QUAD)
                    .gradient(Easings.LINEAR, 0xB388FF, 0xF2E8FF, 0xFFFFFF)
                    .trail(4)
                    .play(level, center);

            Vfx.emitter()
                    .shape(ShapeSpec.ring(1.6F))
                    .count(80)
                    .lifetime(60)
                    .speed(0.04F)
                    .size(0.14F, 0.0F, Easings.EASE_OUT_QUAD)
                    .gradient(Easings.LINEAR, 0x9B5CFF, 0xFFFFFF)
                    .orbit()
                    .play(level, center);

            level.sendParticles(
                    ParticleTypes.END_ROD,
                    SCENE_X,
                    SCENE_Y + 0.4D,
                    SCENE_Z,
                    48,
                    0.7D,
                    0.7D,
                    0.7D,
                    0.06D
            );

            playSound(
                    level,
                    "minecraft:block.beacon.activate",
                    SCENE_X,
                    SCENE_Y,
                    SCENE_Z,
                    3.0F,
                    1.4F
            );

            OneBlockPlus.LOGGER.info(
                    "Finale One Block appeared."
            );
        }

        /*
         * Симметричная орбита мобов.
         */
        if (!session.mobsSpawned
                && session.age >= ORBIT_START_TICK) {

            session.mobsSpawned = true;

            spawnMobs(session);

            playSound(
                    level,
                    "minecraft:entity.ender_dragon.growl",
                    SCENE_X,
                    SCENE_Y + ORBIT_HEIGHT,
                    SCENE_Z,
                    3.0F,
                    0.8F
            );

            OneBlockPlus.LOGGER.info(
                    "Finale mobs spawned: {}.",
                    session.mobs.size()
            );
        }

        if (session.mobsSpawned
                && !session.merged
                && !session.mobs.isEmpty()) {

            updateMobs(session);
        }

        /*
         * Звуки схождения мобов воедино.
         */
        if (session.mobsSpawned
                && !session.merged
                && session.age >= ORBIT_END_TICK
                && session.age < LIGHTNING_TICK) {

            playMergeSounds(level, session);
        }

        /*
         * Схождение мобов воедино и молния в камеру.
         */
        if (!session.lightningTriggered
                && session.age >= LIGHTNING_TICK) {

            session.lightningTriggered = true;
            session.merged = true;

            discardMobs(session);

            Vec3 mergePoint =
                    new Vec3(
                            SCENE_X,
                            SCENE_Y + 2.2D,
                            SCENE_Z
                    );

            triggerLightning(session, mergePoint);
        }
    }

    /*
     * ==============================================
     * МОБЫ
     * ==============================================
     */

    private static void spawnMobs(FinaleSession session) {

        ServerLevel level = session.level;

        for (int index = 0; index < MOB_COUNT; index++) {

            EntityType<?> type =
                    MOB_TYPES[index % MOB_TYPES.length];

            Entity created =
                    type.create(
                            level,
                            EntitySpawnReason.COMMAND
                    );

            if (!(created instanceof Mob mob)) {

                if (created != null) {
                    created.discard();
                }

                continue;
            }

            double angle =
                    Math.PI * 2.0D * index / MOB_COUNT;

            mob.setPos(
                    SCENE_X + Math.cos(angle) * ORBIT_RADIUS,
                    SCENE_Y + ORBIT_HEIGHT,
                    SCENE_Z + Math.sin(angle) * ORBIT_RADIUS
            );

            mob.setNoAi(true);
            mob.setNoGravity(true);
            mob.setInvulnerable(true);
            mob.setSilent(true);
            mob.setPersistenceRequired();
            mob.setDeltaMovement(Vec3.ZERO);
            mob.addTag(MOB_TAG);

            /*
             * Светящийся облик: контур и эффект свечения
             * без частиц вокруг головы.
             */
            mob.setGlowingTag(true);
            mob.addEffect(
                    new MobEffectInstance(
                            MobEffects.GLOWING,
                            MobEffectInstance.INFINITE_DURATION,
                            0,
                            false,
                            false
                    )
            );

            if (!level.addFreshEntity(mob)) {

                mob.discard();

                continue;
            }

            session.mobs.add(mob);

            session.previousPositions.add(
                    mob.position()
            );
        }
    }

    private static void updateMobs(FinaleSession session) {

        double radius;
        double heightOffset;

        if (session.age < ORBIT_END_TICK) {

            radius = ORBIT_RADIUS;
            heightOffset = ORBIT_HEIGHT;

        } else {

            double progress =
                    Math.clamp(
                            (session.age - ORBIT_END_TICK)
                                    / (double) MERGE_DURATION_TICKS,
                            0.0D,
                            1.0D
                    );

            double eased =
                    progress * progress * (3.0D - 2.0D * progress);

            radius =
                    ORBIT_RADIUS * (1.0D - eased) + 0.12D * eased;
            heightOffset =
                    ORBIT_HEIGHT - 3.0D * eased;
        }

        double orbitAngle =
                Math.max(
                        0,
                        session.age - ORBIT_START_TICK
                ) * ORBIT_SPEED;

        boolean merging = session.age >= ORBIT_END_TICK;

        Vec3 mergePoint =
                new Vec3(
                        SCENE_X,
                        SCENE_Y + 2.2D,
                        SCENE_Z
                );

        ServerLevel level = session.level;

        int index = 0;

        for (Mob mob : session.mobs) {

            double angle =
                    Math.PI * 2.0D * index / MOB_COUNT
                            + orbitAngle;

            double x =
                    SCENE_X + Math.cos(angle) * radius;

            double z =
                    SCENE_Z + Math.sin(angle) * radius;

            double y =
                    SCENE_Y + heightOffset;

            Vec3 current =
                    new Vec3(x, y, z);

            Vec3 previous =
                    index < session.previousPositions.size()
                            ? session.previousPositions.get(index)
                            : current;

            mob.setPos(x, y, z);
            mob.setDeltaMovement(Vec3.ZERO);

            double dx = SCENE_X - x;
            double dz = SCENE_Z - z;
            double dy =
                    (SCENE_Y + 0.5D) - (y + 1.0D);

            float yaw =
                    (float) Math.toDegrees(
                            Math.atan2(-dx, dz)
                    );

            float pitch =
                    (float) -Math.toDegrees(
                            Math.atan2(
                                    dy,
                                    Math.sqrt(dx * dx + dz * dz)
                            )
                    );

            pitch = Math.clamp(pitch, -89.9F, 89.9F);

            mob.setYRot(yaw);
            mob.setXRot(pitch);
            mob.yRotO = yaw;
            mob.xRotO = pitch;

            /*
             * Частицы и линия-след для каждого моба.
             */
            emitMobEffects(
                    level,
                    session,
                    index,
                    previous,
                    current,
                    mergePoint,
                    merging
            );

            if (index < session.previousPositions.size()) {
                session.previousPositions.set(index, current);
            } else {
                session.previousPositions.add(current);
            }

            index++;
        }
    }

    /**
     * У каждого моба свой тип частиц и своя линия-след
     * во время вращения; при схождении линия тянется
     * от моба к точке слияния.
     */
    private static void emitMobEffects(
            ServerLevel level,
            FinaleSession session,
            int index,
            Vec3 previous,
            Vec3 current,
            Vec3 mergePoint,
            boolean merging
    ) {

        int style = index % MOB_PARTICLES.length;

        SimpleParticleType particle =
                MOB_PARTICLES[style];

        int color =
                MOB_COLORS[style];

        Vec3 center =
                current.add(0.0D, 0.9D, 0.0D);

        /*
         * Частицы вокруг моба.
         */
        if ((session.age & 1) == 0) {

            level.sendParticles(
                    particle,
                    center.x,
                    center.y,
                    center.z,
                    8,
                    0.28D,
                    0.42D,
                    0.28D,
                    0.03D
            );
        }

        /*
         * Линия-след между прошлой и текущей позицией.
         */
        if (!merging) {

            Vfx.beam()
                    .color(color)
                    .width(0.05F)
                    .arc(0.06F)
                    .segments(4)
                    .play(
                            level,
                            previous.add(0.0D, 0.9D, 0.0D),
                            center
                    );

            return;
        }

        /*
         * Во время схождения — линия от моба к точке слияния.
         */
        if ((session.age & 1) == 0) {

            Vfx.beam()
                    .color(color)
                    .width(0.06F)
                    .arc(0.12F)
                    .segments(6)
                    .play(level, center, mergePoint);
        }
    }

    private static void discardMobs(FinaleSession session) {

        for (Mob mob : session.mobs) {

            if (!mob.isRemoved()) {
                mob.discard();
            }
        }

        session.mobs.clear();
        session.previousPositions.clear();
    }

    /**
     * Звуковое сопровождение схождения мобов:
     * нарастающий гул и разряды, сходящиеся к центру.
     */
    private static void playMergeSounds(
            ServerLevel level,
            FinaleSession session
    ) {

        int mergeTick =
                session.age - ORBIT_END_TICK;

        double progress =
                Math.clamp(
                        mergeTick
                                / (double) MERGE_DURATION_TICKS,
                        0.0D,
                        1.0D
                );

        if (mergeTick == 0) {

            playSound(
                    level,
                    "minecraft:entity.ender_dragon.growl",
                    SCENE_X,
                    SCENE_Y + ORBIT_HEIGHT,
                    SCENE_Z,
                    4.0F,
                    0.6F
            );

            playSound(
                    level,
                    "minecraft:entity.enderman.teleport",
                    SCENE_X,
                    SCENE_Y + ORBIT_HEIGHT,
                    SCENE_Z,
                    4.0F,
                    0.5F
            );

            return;
        }

        if (mergeTick % 10 == 0) {

            float pitch =
                    (float) (0.6D + progress * 0.9D);

            playSound(
                    level,
                    "minecraft:block.respawn_anchor.charge",
                    SCENE_X,
                    SCENE_Y + 2.0D,
                    SCENE_Z,
                    4.0F,
                    pitch
            );

            playSound(
                    level,
                    "minecraft:block.beacon.ambient",
                    SCENE_X,
                    SCENE_Y + 2.0D,
                    SCENE_Z,
                    3.0F,
                    pitch
            );
        }
    }

    /*
     * ==============================================
     * МОЛНИЯ В КАМЕРУ
     * ==============================================
     */

    private static void triggerLightning(
            FinaleSession session,
            Vec3 mergePoint
    ) {

        ServerLevel level = session.level;

        /*
         * Вспышка в точке схождения мобов.
         */
        Vfx.dome(level, mergePoint, 3.2F, 0xF2E8FF, 40);
        Vfx.light(level, mergePoint, 0xFFFFFF, 6.0F, 20);

        Vfx.emitter()
                .shape(ShapeSpec.sphere(0.9F))
                .count(160)
                .lifetime(36)
                .speed(0.22F)
                .size(0.28F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(Easings.LINEAR, 0xFFFFFF, 0xE8D8FF, 0x7A2BFF)
                .trail(5)
                .play(level, mergePoint);

        CinematicAAAParticlesManager.playBigExplosion(
                level,
                mergePoint,
                1.4F
        );

        CinematicAAAParticlesManager.spawnLightning(
                level,
                mergePoint,
                1.8F
        );

        /*
         * Настоящая молния (только визуальная).
         */
        LightningBolt bolt =
                EntityType.LIGHTNING_BOLT.create(
                        level,
                        EntitySpawnReason.COMMAND
                );

        if (bolt != null) {

            bolt.setPos(SCENE_X, SCENE_Y, SCENE_Z);
            bolt.setVisualOnly(true);

            if (!level.addFreshEntity(bolt)) {
                bolt.discard();
            }
        }

        /*
         * Молния бьёт прямо в камеру.
         */
        Vec3 cameraPosition =
                resolveCameraPosition(level, mergePoint);

        Vfx.beam()
                .color(0xF2E8FF)
                .width(0.9F)
                .arc(0.5F)
                .segments(16)
                .play(level, mergePoint, cameraPosition);

        Vfx.light(level, cameraPosition, 0xFFFFFF, 5.0F, 20);

        playSound(
                level,
                "minecraft:entity.lightning_bolt.thunder",
                SCENE_X,
                SCENE_Y,
                SCENE_Z,
                5.0F,
                1.0F
        );

        playSound(
                level,
                "minecraft:entity.lightning_bolt.impact",
                SCENE_X,
                SCENE_Y,
                SCENE_Z,
                5.0F,
                1.0F
        );

        /*
         * Резкий переход в белый экран.
         */
        triggerFinalWhiteScreen();

        OneBlockPlus.LOGGER.info(
                "Finale lightning struck the camera. White screen started."
        );
    }

    private static Vec3 resolveCameraPosition(
            ServerLevel level,
            Vec3 fallback
    ) {

        for (ServerPlayer player : level.players()) {

            Entity camera = player.getCamera();

            if (camera != null && camera != player) {
                return camera.position();
            }
        }

        return fallback.add(0.0D, 0.5D, 0.0D);
    }

    /*
     * ==============================================
     * ВСПОМОГАТЕЛЬНОЕ
     * ==============================================
     */

    private static Transformation createTransformation(
            float scale,
            float translationY
    ) {

        return new Transformation(
                new Vector3f(0.0F, translationY, 0.0F),
                new Quaternionf(),
                new Vector3f(scale, scale, scale),
                new Quaternionf()
        );
    }

    private static void playSound(
            ServerLevel level,
            String soundId,
            double x,
            double y,
            double z,
            float volume,
            float pitch
    ) {

        var source =
                level.getServer()
                        .createCommandSourceStack()
                        .withLevel(level)
                        .withPermission(
                                net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS
                        );

        level.getServer()
                .getCommands()
                .performPrefixedCommand(
                        source,
                        String.format(
                                java.util.Locale.ROOT,
                                "playsound %s master @a %.2f %.2f %.2f %.2f %.2f",
                                soundId,
                                x,
                                y,
                                z,
                                volume,
                                pitch
                        )
                );
    }
}
