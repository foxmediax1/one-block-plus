package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.resources.ResourceKey;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;

import net.minecraft.world.entity.item.FallingBlockEntity;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public final class CinematicWorldShatterManager {

    private static final int MIN_X = -112;
    private static final int MAX_X = 79;

    private static final int MIN_Z = -96;
    private static final int MAX_Z = 95;

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    /*
     * Один участок:
     * 16 x 16 x 16 = 4096 блоков.
     */
    private static final int SLICE_HEIGHT = 16;

    /*
     * Одна команда очистки за тик.
     */
    private static final int SLICES_PER_TICK = 1;

    /*
     * Уменьшенное количество визуальных обломков.
     */
    private static final int MAX_SCATTER_BLOCKS = 48;
    private static final int SPAWN_PER_TICK = 2;

    private static final int SHARD_FLIGHT_TICKS = 48;

    private static final String SHARD_TAG =
            "oneblockplus_world_shard";

    private static final Map<
            ResourceKey<Level>,
            ShatterSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicWorldShatterManager() {
    }

    private enum Stage {

        SPAWNING_SHARDS,

        CLEARING_WORLD,

        COMPLETE
    }

    private record BlockSample(
            BlockPos position,
            BlockState state
    ) {
    }

    private record ChunkSlice(
            int minX,
            int maxX,
            int minY,
            int maxY,
            int minZ,
            int maxZ
    ) {
    }

    private static final class ScatterPiece {

        private final FallingBlockEntity entity;

        private final Vec3 origin;

        private final Vec3 direction;

        private final double distance;

        private final double lift;

        private final double verticalOffset;

        private int age;

        private ScatterPiece(
                FallingBlockEntity entity,
                Vec3 origin,
                Vec3 direction,
                double distance,
                double lift,
                double verticalOffset
        ) {

            this.entity = entity;
            this.origin = origin;
            this.direction = direction;
            this.distance = distance;
            this.lift = lift;
            this.verticalOffset = verticalOffset;
        }
    }

    private static final class ShatterSession {

        private final ServerLevel level;

        private final int centerX;
        private final int centerZ;

        private final int baseY;

        private final int minX;
        private final int maxX;

        private final int minY;
        private final int maxY;

        private final int minZ;
        private final int maxZ;

        private final List<BlockSample> samples;

        private final List<ChunkSlice> slices;

        private final List<ScatterPiece> pieces =
                new ArrayList<>();

        private final Random random =
                new Random();

        private Stage stage =
                Stage.SPAWNING_SHARDS;

        private int elapsedTicks;

        private int sampleIndex;

        private int sliceIndex;

        private ShatterSession(
                ServerLevel level,
                int centerX,
                int centerZ,
                int baseY,
                int minX,
                int maxX,
                int minY,
                int maxY,
                int minZ,
                int maxZ,
                List<BlockSample> samples,
                List<ChunkSlice> slices
        ) {

            this.level = level;

            this.centerX = centerX;
            this.centerZ = centerZ;

            this.baseY = baseY;

            this.minX = minX;
            this.maxX = maxX;

            this.minY = minY;
            this.maxY = maxY;

            this.minZ = minZ;
            this.maxZ = maxZ;

            this.samples = samples;
            this.slices = slices;
        }
    }

    /**
     * Регистрирует серверный обработчик.
     */
    public static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicWorldShatterManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic world shatter manager registered."
        );
    }

    /**
     * Начинает уничтожение центральной области.
     */
    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            OneBlockPlus.LOGGER.warn(
                    "World shatter cancelled: wrong dimension."
            );

            return;
        }

        register();

        ResourceKey<Level> dimension =
                level.dimension();

        if (SESSIONS.containsKey(dimension)) {

            OneBlockPlus.LOGGER.warn(
                    "World shatter is already active."
            );

            return;
        }

        /*
         * Центр эффекта совпадает с центром метеоритных ударов.
         */
        Vec3 center =
                calculateCenter(level);

        int centerX =
                Math.max(
                        MIN_X,
                        Math.min(
                                MAX_X,
                                (int) Math.floor(center.x)
                        )
                );

        int centerZ =
                Math.max(
                        MIN_Z,
                        Math.min(
                                MAX_Z,
                                (int) Math.floor(center.z)
                        )
                );

        int centerChunkX =
                Math.floorDiv(centerX, 16);

        int centerChunkZ =
                Math.floorDiv(centerZ, 16);

        int baseY;

        if (level.hasChunk(
                centerChunkX,
                centerChunkZ
        )) {

            baseY =
                    level.getHeight(
                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            centerX,
                            centerZ
                    );

        } else {

            baseY =
                    level.getSeaLevel();
        }

        int minY =
                level.getMinY() + 1;

        int maxY =
                level.getMaxY() - 1;

        /*
         * Обломки выбираются из загруженных чанков.
         */
        List<BlockSample> samples =
                collectScatterBlocks(
                        level,
                        MIN_X,
                        MAX_X,
                        minY,
                        maxY,
                        MIN_Z,
                        MAX_Z
                );

        /*
         * Создаём список очистки только до фактической
         * высоты поверхности каждого загруженного чанка.
         */
        List<ChunkSlice> slices =
                createChunkSlices(
                        level,
                        MIN_X,
                        MAX_X,
                        minY,
                        maxY,
                        MIN_Z,
                        MAX_Z
                );

        ShatterSession session =
                new ShatterSession(
                        level,
                        centerX,
                        centerZ,
                        baseY,
                        MIN_X,
                        MAX_X,
                        minY,
                        maxY,
                        MIN_Z,
                        MAX_Z,
                        samples,
                        slices
                );

        SESSIONS.put(
                dimension,
                session
        );

        Vec3 effectPosition =
                new Vec3(
                        centerX + 0.5D,
                        baseY + 2.0D,
                        centerZ + 0.5D
                );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                effectPosition,
                30,
                3.0D,
                2.0D,
                3.0D,
                0.20D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                effectPosition,
                20,
                2.0D,
                2.0D,
                2.0D,
                0.08D
        );

        sendParticles(
                level,
                ParticleTypes.LARGE_SMOKE,
                effectPosition,
                15,
                2.0D,
                1.5D,
                2.0D,
                0.05D
        );

        playSound(
                level,
                effectPosition,
                "minecraft:entity.wither.spawn",
                2.0F,
                0.65F
        );

        playSound(
                level,
                effectPosition,
                "minecraft:entity.ender_dragon.growl",
                2.5F,
                0.7F
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic central shatter started. Scatter blocks: {}, vertical slices: {}.",
                samples.size(),
                slices.size()
        );
    }

    /**
     * Определяет центр разрушения по последним целям метеоритов.
     */
    private static Vec3 calculateCenter(
            ServerLevel level
    ) {

        List<Vec3> targets =
                CinematicMeteorManager.getLastTargets(level);

        if (targets.isEmpty()) {

            return new Vec3(
                    CENTER_X + 0.5D,
                    0.0D,
                    CENTER_Z + 0.5D
            );
        }

        double sumX = 0.0D;
        double sumZ = 0.0D;

        for (Vec3 target : targets) {

            sumX += target.x;
            sumZ += target.z;
        }

        return new Vec3(
                sumX / targets.size(),
                0.0D,
                sumZ / targets.size()
        );
    }

    /**
     * Выбирает ограниченное количество блоков
     * для визуального разлёта.
     *
     * Шаг выборки увеличен до 8 блоков,
     * чтобы уменьшить количество проверок блоков.
     */
    private static List<BlockSample> collectScatterBlocks(
            ServerLevel level,
            int minX,
            int maxX,
            int minY,
            int maxY,
            int minZ,
            int maxZ
    ) {

        List<BlockSample> samples =
                new ArrayList<>();

        Random random =
                new Random();

        long eligibleCount = 0L;

        for (int x = minX; x <= maxX; x += 8) {

            for (int z = minZ; z <= maxZ; z += 8) {

                int chunkX =
                        Math.floorDiv(x, 16);

                int chunkZ =
                        Math.floorDiv(z, 16);

                if (!level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }

                int surfaceY =
                        level.getHeight(
                                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                x,
                                z
                        );

                int scanMinY =
                        Math.max(
                                minY,
                                surfaceY - 8
                        );

                int scanMaxY =
                        Math.min(
                                maxY,
                                surfaceY + 8
                        );

                for (int y = scanMinY;
                     y <= scanMaxY;
                     y++) {

                    BlockPos position =
                            new BlockPos(x, y, z);

                    BlockState state =
                            level.getBlockState(position);

                    if (state.isAir()) {
                        continue;
                    }

                    if (!state.getFluidState().isEmpty()) {
                        continue;
                    }

                    if (level.getBlockEntity(position) != null) {
                        continue;
                    }

                    eligibleCount++;

                    BlockSample sample =
                            new BlockSample(
                                    position.immutable(),
                                    state
                            );

                    if (samples.size() < MAX_SCATTER_BLOCKS) {

                        samples.add(sample);

                    } else {

                        long index =
                                random.nextLong(eligibleCount);

                        if (index < MAX_SCATTER_BLOCKS) {

                            samples.set(
                                    (int) index,
                                    sample
                            );
                        }
                    }
                }
            }
        }

        return samples;
    }

    /**
     * Разбивает центральную область на вертикальные участки.
     *
     * Для каждого чанка сохраняются исходные высоты.
     * Очистка идёт только до поверхности, а не до потолка мира.
     */
    private static List<ChunkSlice> createChunkSlices(
            ServerLevel level,
            int minX,
            int maxX,
            int minY,
            int maxY,
            int minZ,
            int maxZ
    ) {

        List<ChunkSlice> result =
                new ArrayList<>();

        int minChunkX =
                Math.floorDiv(minX, 16);

        int maxChunkX =
                Math.floorDiv(maxX, 16);

        int minChunkZ =
                Math.floorDiv(minZ, 16);

        int maxChunkZ =
                Math.floorDiv(maxZ, 16);

        for (int chunkX = minChunkX;
             chunkX <= maxChunkX;
             chunkX++) {

            for (int chunkZ = minChunkZ;
                 chunkZ <= maxChunkZ;
                 chunkZ++) {

                if (!level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }

                /*
                 * Кеш сохраняет исходную высоту до очистки.
                 */
                CinematicWorldSurfaceCache.captureChunk(
                        level,
                        chunkX,
                        chunkZ
                );

                int chunkMinX =
                        chunkX * 16;

                int chunkMaxX =
                        chunkMinX + 15;

                int chunkMinZ =
                        chunkZ * 16;

                int chunkMaxZ =
                        chunkMinZ + 15;

                int sliceMinX =
                        Math.max(minX, chunkMinX);

                int sliceMaxX =
                        Math.min(maxX, chunkMaxX);

                int sliceMinZ =
                        Math.max(minZ, chunkMinZ);

                int sliceMaxZ =
                        Math.min(maxZ, chunkMaxZ);

                int highestSurfaceY =
                        level.getMinY() + 1;

                for (int x = sliceMinX;
                     x <= sliceMaxX;
                     x++) {

                    for (int z = sliceMinZ;
                         z <= sliceMaxZ;
                         z++) {

                        highestSurfaceY = Math.max(
                                highestSurfaceY,
                                CinematicWorldSurfaceCache.getHighestBlockY(
                                        level,
                                        x,
                                        z
                                )
                        );
                    }
                }

                /*
                 * WORLD_SURFACE возвращает позицию над верхним блоком.
                 * Поэтому очищаем до highestSurfaceY - 1.
                 */
                int chunkClearMaxY =
                        Math.min(
                                maxY,
                                highestSurfaceY - 1
                        );

                if (chunkClearMaxY < minY) {
                    continue;
                }

                for (int sliceMinY = minY;
                     sliceMinY <= chunkClearMaxY;
                     sliceMinY += SLICE_HEIGHT) {

                    int sliceMaxY =
                            Math.min(
                                    chunkClearMaxY,
                                    sliceMinY + SLICE_HEIGHT - 1
                            );

                    result.add(
                            new ChunkSlice(
                                    sliceMinX,
                                    sliceMaxX,
                                    sliceMinY,
                                    sliceMaxY,
                                    sliceMinZ,
                                    sliceMaxZ
                            )
                    );
                }
            }
        }

        return result;
    }

    /**
     * Основной серверный цикл.
     */
    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                ShatterSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            ShatterSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                discardPieces(session);

                iterator.remove();

                continue;
            }

            session.elapsedTicks++;

            updateScatterPieces(session);

            if (session.stage == Stage.SPAWNING_SHARDS) {
                spawnShardBatch(session);
            }

            if (session.stage == Stage.CLEARING_WORLD) {
                clearChunkBatch(session);
            }

            if (session.stage == Stage.COMPLETE) {

                finishSession(session);

                iterator.remove();
            }
        }
    }

    /**
     * Создаёт небольшую порцию обломков за тик.
     */
    private static void spawnShardBatch(
            ShatterSession session
    ) {

        int spawned = 0;

        while (session.sampleIndex < session.samples.size()
                && spawned < SPAWN_PER_TICK) {

            BlockSample sample =
                    session.samples.get(
                            session.sampleIndex++
                    );

            spawnShard(
                    session,
                    sample
            );

            spawned++;
        }

        if (session.sampleIndex >= session.samples.size()) {

            session.stage =
                    Stage.CLEARING_WORLD;

            OneBlockPlus.LOGGER.info(
                    "Cinematic world shards spawned: {}.",
                    session.pieces.size()
            );
        }
    }

    /**
     * Создаёт один визуальный летающий блок.
     */
    private static void spawnShard(
            ShatterSession session,
            BlockSample sample
    ) {

        ServerLevel level =
                session.level;

        BlockPos sourcePosition =
                sample.position();

        BlockState state =
                sample.state();

        FallingBlockEntity entity =
                FallingBlockEntity.fall(
                        level,
                        sourcePosition,
                        state
                );

        Vec3 origin =
                Vec3.atCenterOf(sourcePosition);

        entity.setPos(
                origin.x,
                origin.y,
                origin.z
        );

        entity.setNoGravity(true);
        entity.noPhysics = true;
        entity.disableDrop();
        entity.setRequiresPrecisePosition(true);
        entity.setDeltaMovement(Vec3.ZERO);

        entity.addTag(SHARD_TAG);

        if (entity.isRemoved()) {
            return;
        }

        double dx =
                origin.x - session.centerX;

        double dz =
                origin.z - session.centerZ;

        double angle;

        if (dx * dx + dz * dz < 0.01D) {

            angle =
                    session.random.nextDouble()
                            * Math.PI * 2.0D;

        } else {

            angle =
                    Math.atan2(dz, dx)
                            + (session.random.nextDouble() - 0.5D) * 1.2D;
        }

        Vec3 direction =
                new Vec3(
                        Math.cos(angle),
                        0.0D,
                        Math.sin(angle)
                );

        double distance =
                18.0D + session.random.nextDouble() * 28.0D;

        double lift =
                18.0D + session.random.nextDouble() * 26.0D;

        double verticalOffset =
                (session.random.nextDouble() - 0.5D) * 22.0D;

        session.pieces.add(
                new ScatterPiece(
                        entity,
                        origin,
                        direction,
                        distance,
                        lift,
                        verticalOffset
                )
        );

        sendParticles(
                level,
                new BlockParticleOption(
                        ParticleTypes.BLOCK,
                        state
                ),
                origin,
                2,
                0.20D,
                0.20D,
                0.20D,
                0.05D
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                origin,
                1,
                0.15D,
                0.15D,
                0.15D,
                0.03D
        );
    }

    /**
     * Перемещает обломки по плавным дугам.
     */
    private static void updateScatterPieces(
            ShatterSession session
    ) {

        Iterator<ScatterPiece> iterator =
                session.pieces.iterator();

        while (iterator.hasNext()) {

            ScatterPiece piece =
                    iterator.next();

            if (piece.entity.isRemoved()) {

                iterator.remove();

                continue;
            }

            piece.age++;

            double progress =
                    Math.clamp(
                            piece.age / (double) SHARD_FLIGHT_TICKS,
                            0.0D,
                            1.0D
                    );

            double lift =
                    Math.sin(progress * Math.PI)
                            * piece.lift
                            + piece.verticalOffset * progress;

            Vec3 position =
                    piece.origin
                            .add(
                                    piece.direction.scale(
                                            piece.distance * progress
                                    )
                            )
                            .add(
                                    0.0D,
                                    lift,
                                    0.0D
                            );

            piece.entity.setPos(
                    position.x,
                    position.y,
                    position.z
            );

            if (piece.age % 16 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.PORTAL,
                        position,
                        1,
                        0.15D,
                        0.15D,
                        0.15D,
                        0.025D
                );
            }

            if (piece.age % 32 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.END_ROD,
                        position,
                        1,
                        0.08D,
                        0.08D,
                        0.08D,
                        0.01D
                );
            }

            if (piece.age >= SHARD_FLIGHT_TICKS) {

                piece.entity.discard();

                iterator.remove();
            }
        }
    }

    /**
     * Постепенно очищает центральную область.
     */
    private static void clearChunkBatch(
            ShatterSession session
    ) {

        int cleared = 0;

        while (session.sliceIndex < session.slices.size()
                && cleared < SLICES_PER_TICK) {

            ChunkSlice slice =
                    session.slices.get(
                            session.sliceIndex++
                    );

            clearSlice(
                    session,
                    slice
            );

            cleared++;
        }

        if (session.sliceIndex >= session.slices.size()) {

            session.stage =
                    Stage.COMPLETE;

            OneBlockPlus.LOGGER.info(
                    "Cinematic central world terrain cleared. Slices: {}.",
                    session.slices.size()
            );
        }
    }

    /**
     * Удаляет один вертикальный участок.
     */
    private static void clearSlice(
            ShatterSession session,
            ChunkSlice slice
    ) {

        String command =
                String.format(
                        Locale.ROOT,
                        "fill %d %d %d %d %d %d minecraft:air replace",
                        slice.minX(),
                        slice.minY(),
                        slice.minZ(),
                        slice.maxX(),
                        slice.maxY(),
                        slice.maxZ()
                );

        executeCommand(
                session.level,
                command
        );
    }

    /**
     * Удаляет временные обломки и завершает разрушение.
     *
     * BlockDisplay сохраняется для камеры и финального блока.
     */
    private static void finishSession(
            ShatterSession session
    ) {

        ServerLevel level =
                session.level;

        discardPieces(session);

        Vec3 center =
                new Vec3(
                        session.centerX + 0.5D,
                        session.baseY + 2.0D,
                        session.centerZ + 0.5D
                );

        String killCommand =
                String.format(
                        Locale.ROOT,
                        "kill @e[x=%d,y=%d,z=%d,dx=%d,dy=%d,dz=%d,type=!minecraft:player,type=!minecraft:block_display]",
                        session.minX,
                        session.minY,
                        session.minZ,
                        session.maxX - session.minX,
                        session.maxY - session.minY,
                        session.maxZ - session.minZ
                );

        executeCommand(
                level,
                killCommand
        );

        sendParticles(
                level,
                ColorParticleOption.create(
                        ParticleTypes.FLASH,
                        0xFFFFFF
                ),
                center,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendParticles(
                level,
                ParticleTypes.EXPLOSION_EMITTER,
                center,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                center,
                45,
                8.0D,
                5.0D,
                8.0D,
                0.30D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                center,
                25,
                7.0D,
                5.0D,
                7.0D,
                0.10D
        );

        sendParticles(
                level,
                ParticleTypes.LARGE_SMOKE,
                center,
                20,
                8.0D,
                4.0D,
                8.0D,
                0.07D
        );

        playSound(
                level,
                center,
                "minecraft:entity.generic.explode",
                4.0F,
                0.55F
        );

        playSound(
                level,
                center,
                "minecraft:entity.ender_dragon.death",
                3.0F,
                0.7F
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic central world destruction completed. Camera and final BlockDisplay preserved."
        );
    }

    /**
     * Удаляет оставшиеся летающие блоки.
     */
    private static void discardPieces(
            ShatterSession session
    ) {

        for (ScatterPiece piece : session.pieces) {

            if (!piece.entity.isRemoved()) {
                piece.entity.discard();
            }
        }

        session.pieces.clear();
    }

    /**
     * Выполняет команду в конкретном измерении.
     */
    private static void executeCommand(
            ServerLevel level,
            String command
    ) {

        var source =
                level.getServer()
                        .createCommandSourceStack()
                        .withLevel(level)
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

    /**
     * Отправляет частицы игрокам измерения.
     */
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

    /**
     * Проигрывает звук в кинематографическом измерении.
     */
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

        executeCommand(
                level,
                command
        );
    }

    public static boolean isRunning(ServerLevel level) {
        return SESSIONS.containsKey(level.dimension());
    }

    /**
     * Аварийно останавливает разрушение мира.
     */
    public static void stop(ServerLevel level) {

        ShatterSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session == null) {
            return;
        }

        discardPieces(session);

        OneBlockPlus.LOGGER.info(
                "Cinematic world shatter stopped."
        );
    }
}