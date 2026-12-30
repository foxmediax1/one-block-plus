package net.foxmediax.oneblockplus.core;

import mod.chloeprime.aaaparticles.api.common.AAALevel;
import mod.chloeprime.aaaparticles.api.common.ParticleEmitterInfo;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.entity.Display;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class CinematicAAAParticlesManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final String MAIN_CLUSTER_TAG =
            "oneblockplus_cinematic_bedrock_cluster";

    private static final int MIN_CLUSTER_PIECES = 20;

    private static final int SCAN_INTERVAL_TICKS = 3;

    private static final int LIGHTNING_INTERVAL_MIN = 32;
    private static final int LIGHTNING_INTERVAL_MAX = 50;

    private static final int BLUE_PULSE_INTERVAL = 100;

    private static final int MISSING_CLUSTER_TIMEOUT = 30;

    /*
     * Ограничение количества эмиттеров за один игровой тик.
     * Это защищает клиент от слишком большого числа эффектов.
     */
    private static final int MAX_EMITTERS_PER_TICK = 36;

    /*
     * ==============================================
     * AAA PARTICLES: EFFECT IDS
     * ==============================================
     */

    private static final Identifier LIGHTNING_EFFECT =
            Identifier.fromNamespaceAndPath(
                    "aaa_particles_world",
                    "lightning/main"
            );

    private static final Identifier BIG_EXPLOSION_EFFECT =
            Identifier.fromNamespaceAndPath(
                    "aaa_particles_world",
                    "explosion/main"
            );

    private static final Identifier BLUE_EXPLOSION_EFFECT =
            Identifier.fromNamespaceAndPath(
                    "aaa_particles_world",
                    "explosion_mini/blue"
            );

    private static final Identifier MISSILE_EFFECT =
            Identifier.fromNamespaceAndPath(
                    "aaa_particles_world",
                    "missile_boost/main"
            );

    /*
     * ==============================================
     * СОСТОЯНИЕ МЕНЕДЖЕРОВ
     * ==============================================
     */

    private static final Map<
            ResourceKey<Level>,
            EffectSession
            > SESSIONS = new HashMap<>();

    private static final Map<
            ResourceKey<Level>,
            EmissionBudget
            > EMISSION_BUDGETS = new HashMap<>();

    private static boolean registered;
    private static boolean warningLogged;

    private CinematicAAAParticlesManager() {
    }

    private static final class EffectSession {

        private final ServerLevel level;

        private int age;

        private int nextLightningAge;
        private int nextBluePulseAge;

        private int missingClusterTicks;

        private boolean clusterDetected;
        private boolean impactPlayed;

        private Vec3 clusterCenter = Vec3.ZERO;

        private EffectSession(ServerLevel level) {
            this.level = level;
        }
    }

    private static final class EmissionBudget {

        private long gameTime = Long.MIN_VALUE;

        private int emitted;
    }

    /*
     * ==============================================
     * ДОСТУПНОСТЬ БИБЛИОТЕКИ
     * ==============================================
     */

    public static boolean isAvailable() {

        FabricLoader loader =
                FabricLoader.getInstance();

        return loader.isModLoaded("aaa_particles")
                && loader.isModLoaded("aaa_particles_world");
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
                CinematicAAAParticlesManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic AAA Particles manager registered."
        );
    }

    /*
     * ==============================================
     * ЗАПУСК НАБЛЮДЕНИЯ ЗА БЕДРОКОВЫМ ЯДРОМ
     * ==============================================
     */

    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        if (!isAvailable()) {

            OneBlockPlus.LOGGER.warn(
                    "AAA Particles or AAA Particles: World is unavailable."
            );

            return;
        }

        register();

        stop(level);

        SESSIONS.put(
                level.dimension(),
                new EffectSession(level)
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic AAA effects started. Waiting for the bedrock cluster."
        );
    }

    /*
     * ==============================================
     * ОБНОВЛЕНИЕ БЕДРОКОВОГО ЯДРА
     * ==============================================
     */

    private static void tick(MinecraftServer server) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                EffectSession
                >> iterator = SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            EffectSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                iterator.remove();

                continue;
            }

            session.age++;

            if (session.age % SCAN_INTERVAL_TICKS != 0) {
                continue;
            }

            List<Display.BlockDisplay> pieces =
                    findMainCluster(session.level);

            if (!session.clusterDetected) {

                if (pieces.size() < MIN_CLUSTER_PIECES) {
                    continue;
                }

                session.clusterDetected = true;

                session.clusterCenter =
                        calculateCenter(pieces);

                onClusterAppeared(session);

                continue;
            }

            if (pieces.isEmpty()) {

                session.missingClusterTicks++;

                if (session.missingClusterTicks
                        >= MISSING_CLUSTER_TIMEOUT) {

                    iterator.remove();

                    OneBlockPlus.LOGGER.info(
                            "Cinematic AAA effects stopped: bedrock cluster disappeared."
                    );
                }

                continue;
            }

            session.missingClusterTicks = 0;

            session.clusterCenter =
                    calculateCenter(pieces);

            updateLightning(session);

            updateEnergyPulses(session);

            updateImpact(session);
        }
    }

    private static List<Display.BlockDisplay> findMainCluster(
            ServerLevel level
    ) {

        AABB searchArea =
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
                searchArea,
                display -> display.entityTags().contains(
                        MAIN_CLUSTER_TAG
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
     * ПОЯВЛЕНИЕ БЕДРОКОВОГО ЯДРА
     * ==============================================
     */

    private static void onClusterAppeared(
            EffectSession session
    ) {

        ServerLevel level =
                session.level;

        Vec3 center =
                session.clusterCenter;

        playBlueExplosion(
                level,
                center,
                2.0F
        );

        playBigExplosion(
                level,
                center,
                0.45F
        );

        spawnLightning(
                level,
                center.add(-1.6D, 0.7D, 0.0D),
                0.95F
        );

        spawnLightning(
                level,
                center.add(1.3D, -0.5D, 1.4D),
                0.85F
        );

        spawnLightning(
                level,
                center.add(0.2D, 1.8D, -1.5D),
                0.90F
        );

        session.nextLightningAge =
                session.age + 16;

        session.nextBluePulseAge =
                session.age + 75;

        OneBlockPlus.LOGGER.info(
                "AAA bedrock effects triggered. Initial lightning strikes: 3."
        );
    }

    /*
     * ==============================================
     * МОЛНИИ ВОКРУГ БЕДРОКОВОГО ЯДРА
     * ==============================================
     */

    private static void updateLightning(
            EffectSession session
    ) {

        if (session.age < session.nextLightningAge) {
            return;
        }

        ServerLevel level =
                session.level;

        Vec3 center =
                session.clusterCenter;

        var random =
                level.getRandom();

        Vec3 strikePosition =
                center.add(
                        (random.nextDouble() - 0.5D) * 3.2D,
                        (random.nextDouble() - 0.5D) * 2.8D,
                        (random.nextDouble() - 0.5D) * 3.2D
                );

        spawnLightning(
                level,
                strikePosition,
                0.85F + random.nextFloat() * 0.30F
        );

        session.nextLightningAge =
                session.age
                        + LIGHTNING_INTERVAL_MIN
                        + random.nextInt(
                        LIGHTNING_INTERVAL_MAX
                                - LIGHTNING_INTERVAL_MIN + 1
                );
    }

    /*
     * ==============================================
     * ЭНЕРГЕТИЧЕСКИЕ ИМПУЛЬСЫ
     * ==============================================
     */

    private static void updateEnergyPulses(
            EffectSession session
    ) {

        if (session.age < session.nextBluePulseAge) {
            return;
        }

        playBlueExplosion(
                session.level,
                session.clusterCenter,
                1.35F
        );

        session.nextBluePulseAge =
                session.age + BLUE_PULSE_INTERVAL;
    }

    /*
     * ==============================================
     * ПРИБЛИЖЕНИЕ К ЗЕМЛЕ
     * ==============================================
     */

    private static void updateImpact(
            EffectSession session
    ) {

        if (session.impactPlayed) {
            return;
        }

        ServerLevel level =
                session.level;

        int surfaceY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        CENTER_X,
                        CENTER_Z
                );

        if (session.clusterCenter.y > surfaceY + 6.0D) {
            return;
        }

        session.impactPlayed = true;

        Vec3 center =
                session.clusterCenter;

        playBigExplosion(
                level,
                center,
                0.95F
        );

        playBlueExplosion(
                level,
                center,
                1.8F
        );

        spawnLightning(
                level,
                center.add(-2.0D, 1.0D, 0.0D),
                1.1F
        );

        spawnLightning(
                level,
                center.add(2.0D, 0.5D, 1.0D),
                1.0F
        );

        spawnLightning(
                level,
                center.add(0.0D, 1.8D, -2.0D),
                1.0F
        );

        OneBlockPlus.LOGGER.info(
                "AAA bedrock impact effects triggered."
        );
    }

    /*
     * ==============================================
     * ПУБЛИЧНЫЕ AAA-ЭФФЕКТЫ
     * ==============================================
     */

    public static void spawnLightning(
            ServerLevel level,
            Vec3 position,
            float scale
    ) {

        playEffect(
                level,
                LIGHTNING_EFFECT,
                position,
                scale
        );
    }

    public static void playBlueExplosion(
            ServerLevel level,
            Vec3 position,
            float scale
    ) {

        playEffect(
                level,
                BLUE_EXPLOSION_EFFECT,
                position,
                scale
        );
    }

    public static void playBigExplosion(
            ServerLevel level,
            Vec3 position,
            float scale
    ) {

        playEffect(
                level,
                BIG_EXPLOSION_EFFECT,
                position,
                scale
        );
    }

    public static void playMissileTrail(
            ServerLevel level,
            Vec3 position,
            float scale
    ) {

        playEffect(
                level,
                MISSILE_EFFECT,
                position,
                scale
        );
    }

    /**
     * Направленный разряд между двумя точками.
     */
    public static void playDirectionalLightning(
            ServerLevel level,
            Vec3 from,
            Vec3 to,
            float scale
    ) {

        Vec3 direction =
                to.subtract(from);

        if (direction.lengthSqr() < 0.0001D) {
            spawnLightning(level, from, scale);
            return;
        }

        if (!isAvailable() || !consumeEmissionBudget(level)) {
            return;
        }

        try {

            ParticleEmitterInfo info =
                    ParticleEmitterInfo.create(
                                    level,
                                    LIGHTNING_EFFECT
                            )
                            .position(from)
                            .rotationFromForward(
                                    direction.normalize()
                            )
                            .scale(clampScale(scale));

            AAALevel.addParticle(
                    level,
                    512.0D,
                    info
            );

        } catch (RuntimeException exception) {

            logEffectError(exception);
        }
    }

    /*
     * ==============================================
     * ЭНЕРГЕТИЧЕСКОЕ КОЛЬЦО
     * ==============================================
     */

    public static void playEnergyRing(
            ServerLevel level,
            Vec3 center,
            float radius,
            int pointCount,
            float scale,
            int color
    ) {

        int points =
                Math.max(4, Math.min(14, pointCount));

        boolean warm =
                isWarmColor(color);

        for (int i = 0; i < points; i++) {

            double angle =
                    Math.PI * 2.0D * i / points;

            Vec3 position =
                    center.add(
                            Math.cos(angle) * radius,
                            0.0D,
                            Math.sin(angle) * radius
                    );

            playColoredExplosion(
                    level,
                    position,
                    scale,
                    warm
            );
        }
    }

    /*
     * ==============================================
     * ЭНЕРГЕТИЧЕСКАЯ СФЕРА
     * ==============================================
     */

    public static void playEnergySphere(
            ServerLevel level,
            Vec3 center,
            float radius,
            int pointCount,
            float scale,
            int color
    ) {

        int points =
                Math.max(4, Math.min(12, pointCount));

        boolean warm =
                isWarmColor(color);

        final double goldenAngle =
                Math.PI * (3.0D - Math.sqrt(5.0D));

        for (int i = 0; i < points; i++) {

            double y =
                    1.0D - 2.0D * (i + 0.5D) / points;

            double horizontalRadius =
                    Math.sqrt(
                            Math.max(
                                    0.0D,
                                    1.0D - y * y
                            )
                    );

            double angle =
                    goldenAngle * i;

            Vec3 offset =
                    new Vec3(
                            Math.cos(angle) * horizontalRadius,
                            y,
                            Math.sin(angle) * horizontalRadius
                    ).scale(radius);

            playColoredExplosion(
                    level,
                    center.add(offset),
                    scale,
                    warm
            );
        }
    }

    /*
     * ==============================================
     * ЭНЕРГЕТИЧЕСКИЙ КУПОЛ
     * ==============================================
     */

    public static void playEnergyDome(
            ServerLevel level,
            Vec3 center,
            float radius,
            int color,
            float scale
    ) {

        boolean warm =
                isWarmColor(color);

        int rings = 2;
        int pointsPerRing = 7;

        for (int ring = 0; ring < rings; ring++) {

            double verticalFactor =
                    ring == 0 ? 0.28D : 0.72D;

            double y =
                    radius * verticalFactor;

            double horizontalRadius =
                    Math.sqrt(
                            Math.max(
                                    0.0D,
                                    radius * radius - y * y
                            )
                    );

            for (int i = 0; i < pointsPerRing; i++) {

                double angle =
                        Math.PI * 2.0D * i / pointsPerRing
                                + ring * 0.35D;

                Vec3 position =
                        center.add(
                                Math.cos(angle) * horizontalRadius,
                                y,
                                Math.sin(angle) * horizontalRadius
                        );

                playColoredExplosion(
                        level,
                        position,
                        scale,
                        warm
                );
            }
        }

        playColoredExplosion(
                level,
                center.add(0.0D, radius, 0.0D),
                scale * 0.85F,
                warm
        );
    }

    /*
     * ==============================================
     * ЗАМЕНА ВАНИЛЬНЫХ ЧАСТИЦ
     * ==============================================
     */

    /**
     * Вызывается Mixin-перехватчиком ServerLevel.sendParticles().
     *
     * Все ванильные частицы в кинематографическом измерении
     * заменяются готовыми AAA-эффектами.
     *
     * Возвращает true, если ванильную отправку нужно отменить.
     */
    public static boolean replaceVanillaParticle(
            ServerLevel level,
            ParticleOptions particle,
            Vec3 position,
            int count,
            double spreadX,
            double spreadY,
            double spreadZ,
            double speed
    ) {

        if (!isAvailable()) {
            return false;
        }

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return false;
        }

        ParticleType<?> type =
                particle.getType();

        Identifier effectId;

        if (type == ParticleTypes.FLAME
                || type == ParticleTypes.LAVA) {

            effectId = MISSILE_EFFECT;

        } else if (type == ParticleTypes.ELECTRIC_SPARK) {

            effectId = LIGHTNING_EFFECT;

        } else if (type == ParticleTypes.FLASH
                || type == ParticleTypes.EXPLOSION_EMITTER
                || type == ParticleTypes.CLOUD
                || type == ParticleTypes.LARGE_SMOKE) {

            effectId = BIG_EXPLOSION_EFFECT;

        } else {

            /*
             * PORTAL, ASH, END_ROD, SOUL_FIRE_FLAME,
             * BLOCK и остальные частицы кат-сцены.
             */
            effectId = BLUE_EXPLOSION_EFFECT;
        }

        double maxSpread =
                Math.max(
                        spreadX,
                        Math.max(spreadY, spreadZ)
                );

        float scale =
                0.62F
                        + (float) Math.min(
                        1.0D,
                        Math.log1p(Math.max(1, count)) * 0.20D
                )
                        + (float) Math.min(
                        0.35D,
                        maxSpread * 0.08D
                )
                        + (float) Math.min(
                        0.20D,
                        Math.abs(speed) * 0.35D
                );

        scale = clampScale(scale);

        int effectCount;

        if (count >= 90) {
            effectCount = 4;
        } else if (count >= 40) {
            effectCount = 3;
        } else if (count >= 12) {
            effectCount = 2;
        } else {
            effectCount = 1;
        }

        var random =
                level.getRandom();

        for (int i = 0; i < effectCount; i++) {

            double offsetX =
                    (random.nextDouble() - 0.5D)
                            * spreadX * 0.55D;

            double offsetY =
                    (random.nextDouble() - 0.5D)
                            * spreadY * 0.55D;

            double offsetZ =
                    (random.nextDouble() - 0.5D)
                            * spreadZ * 0.55D;

            Vec3 effectPosition =
                    position.add(
                            offsetX,
                            offsetY,
                            offsetZ
                    );

            playEffect(
                    level,
                    effectId,
                    effectPosition,
                    scale
            );
        }

        return true;
    }

    /*
     * ==============================================
     * ВСПОМОГАТЕЛЬНЫЕ ЦВЕТОВЫЕ ЭФФЕКТЫ
     * ==============================================
     */

    private static void playColoredExplosion(
            ServerLevel level,
            Vec3 position,
            float scale,
            boolean warm
    ) {

        playEffect(
                level,
                warm
                        ? BIG_EXPLOSION_EFFECT
                        : BLUE_EXPLOSION_EFFECT,
                position,
                scale
        );
    }

    private static boolean isWarmColor(int color) {

        int red =
                (color >> 16) & 0xFF;

        int green =
                (color >> 8) & 0xFF;

        int blue =
                color & 0xFF;

        return red > blue * 1.25F
                && red > green * 0.85F;
    }

    /*
     * ==============================================
     * ОБЩАЯ ОТПРАВКА AAA-ЭФФЕКТА
     * ==============================================
     */

    private static void playEffect(
            ServerLevel level,
            Identifier effectId,
            Vec3 position,
            float scale
    ) {

        if (!isAvailable()) {
            return;
        }

        if (!consumeEmissionBudget(level)) {
            return;
        }

        try {

            ParticleEmitterInfo info =
                    ParticleEmitterInfo.create(
                                    level,
                                    effectId
                            )
                            .position(position)
                            .scale(clampScale(scale));

            AAALevel.addParticle(
                    level,
                    512.0D,
                    info
            );

        } catch (RuntimeException exception) {

            logEffectError(exception);
        }
    }

    /*
     * ==============================================
     * ОГРАНИЧИТЕЛЬ НАГРУЗКИ
     * ==============================================
     */

    private static boolean consumeEmissionBudget(
            ServerLevel level
    ) {

        ResourceKey<Level> dimension =
                level.dimension();

        EmissionBudget budget =
                EMISSION_BUDGETS.computeIfAbsent(
                        dimension,
                        ignored -> new EmissionBudget()
                );

        long currentGameTime =
                level.getGameTime();

        if (budget.gameTime != currentGameTime) {

            budget.gameTime = currentGameTime;
            budget.emitted = 0;
        }

        if (budget.emitted >= MAX_EMITTERS_PER_TICK) {
            return false;
        }

        budget.emitted++;

        return true;
    }

    private static float clampScale(float scale) {

        if (!Float.isFinite(scale)) {
            return 1.0F;
        }

        return Math.max(
                0.25F,
                Math.min(4.0F, scale)
        );
    }

    private static void logEffectError(
            RuntimeException exception
    ) {

        if (warningLogged) {
            return;
        }

        warningLogged = true;

        OneBlockPlus.LOGGER.error(
                "AAA Particles failed to create a cinematic effect.",
                exception
        );
    }

    /*
     * ==============================================
     * ОСТАНОВКА
     * ==============================================
     */

    public static void stop(ServerLevel level) {

        EffectSession removed =
                SESSIONS.remove(level.dimension());

        EMISSION_BUDGETS.remove(level.dimension());

        if (removed != null) {

            OneBlockPlus.LOGGER.info(
                    "Cinematic AAA Particles manager stopped."
            );
        }
    }
}