
package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.entity.Display;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import mod.chloeprime.aaaparticles.api.common.AAALevel;
import mod.chloeprime.aaaparticles.api.common.ParticleEmitterInfo;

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

    private static final ResourceLocation LIGHTNING_EFFECT =
            ResourceLocation.fromNamespaceAndPath(
                    "aaa_particles_world",
                    "lightning/main"
            );

    private static final ResourceLocation BIG_EXPLOSION_EFFECT =
            ResourceLocation.fromNamespaceAndPath(
                    "aaa_particles_world",
                    "explosion/main"
            );

    private static final ResourceLocation BLUE_EXPLOSION_EFFECT =
            ResourceLocation.fromNamespaceAndPath(
                    "aaa_particles_world",
                    "explosion_mini/blue"
            );

    private static final Map<
            ResourceKey<Level>,
            EffectSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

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

    /**
     * Запускает наблюдение за основным бедроковым скоплением.
     *
     * Вызывается до создания BlockDisplay.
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
                new EffectSession(level)
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic AAA effects started. Waiting for the bedrock cluster."
        );
    }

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

            /*
             * Центр обновляется постоянно,
             * поскольку бедроковая сфера падает.
             */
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

    /**
     * Первое появление бедрокового ядра.
     *
     * Молнии направляются непосредственно в скопление.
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

    /**
     * Повторные удары молний по движущейся сфере.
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

    /**
     * Энергетические импульсы вокруг ядра.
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

    /**
     * Усиленный эффект при приближении сферы к земле.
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

    /**
     * Отправляет Effekseer-эффект клиентам поблизости.
     *
     * AAA Particles: World содержит сами ресурсы эффектов,
     * а AAA Particles обеспечивает их воспроизведение.
     */
    private static void playEffect(
            ServerLevel level,
            ResourceLocation effectId,
            Vec3 position,
            float scale
    ) {

        if (!FabricLoader.getInstance().isModLoaded(
                "aaa_particles"
        )) {
            return;
        }

        ParticleEmitterInfo info =
                ParticleEmitterInfo.create(
                                level,
                                effectId
                        )
                        .position(position)
                        .scale(scale);

        AAALevel.addParticle(
                level,
                512.0D,
                info
        );
    }

    public static void stop(ServerLevel level) {

        EffectSession removed =
                SESSIONS.remove(level.dimension());

        if (removed != null) {

            OneBlockPlus.LOGGER.info(
                    "Cinematic AAA Particles manager stopped."
            );
        }
    }
}
