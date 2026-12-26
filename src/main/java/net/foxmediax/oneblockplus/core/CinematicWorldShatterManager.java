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
import net.minecraft.world.level.block.Blocks;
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

    private static final int CENTER_X = -18;

    private static final int CENTER_Z = 0;

    /*
     * Радиус территории, которая исчезнет.
     *
     * Координаты одиночного блока (64, 180, 0)
     * остаются за пределами этой области.
     */
    private static final int SHATTER_RADIUS = 58;

    /*
     * Высотные границы удаляемой территории.
     */
    private static final int CLEAR_DEPTH = 12;

    private static final int CLEAR_HEIGHT = 54;

    /*
     * Максимальное количество разлетающихся блоков.
     */
    private static final int MAX_SCATTER_BLOCKS = 220;

    /*
     * Количество создаваемых блоков за один тик.
     */
    private static final int SPAWN_PER_TICK = 10;

    /*
     * Количество участков, очищаемых за один тик.
     */
    private static final int CHUNKS_PER_TICK = 8;

    /*
     * Продолжительность полёта обломков.
     */
    private static final int SHARD_FLIGHT_TICKS = 72;

    /*
     * Общая продолжительность разрушения.
     */
    private static final int SHATTER_DURATION_TICKS = 120;

    private static final String SHARD_TAG =
            "oneblockplus_world_shard";

    private static final Map<ResourceKey<Level>, ShatterSession> SESSIONS =
            new HashMap<>();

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

        private final int minX;

        private final int maxX;

        private final int minY;

        private final int maxY;

        private final int minZ;

        private final int maxZ;

        private final List<BlockSample> samples;

        private final List<ChunkSlice> chunks;

        private final List<ScatterPiece> pieces =
                new ArrayList<>();

        private final Random random =
                new Random();

        private Stage stage =
                Stage.SPAWNING_SHARDS;

        private int elapsedTicks;

        private int sampleIndex;

        private int chunkIndex;

        private ShatterSession(
                ServerLevel level,
                int centerX,
                int centerZ,
                int minX,
                int maxX,
                int minY,
                int maxY,
                int minZ,
                int maxZ,
                List<BlockSample> samples,
                List<ChunkSlice> chunks
        ) {

            this.level = level;

            this.centerX = centerX;
            this.centerZ = centerZ;

            this.minX = minX;
            this.maxX = maxX;

            this.minY = minY;
            this.maxY = maxY;

            this.minZ = minZ;
            this.maxZ = maxZ;

            this.samples = samples;
            this.chunks = chunks;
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
     * Начинает подъём и разрушение мира.
     */
    public static void start(
            ServerLevel level
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            OneBlockPlus.LOGGER.warn(
                    "World shatter cancelled: wrong dimension."
            );

            return;
        }

        ResourceKey<Level> dimension =
                level.dimension();

        if (SESSIONS.containsKey(dimension)) {

            OneBlockPlus.LOGGER.warn(
                    "World shatter is already active."
            );

            return;
        }

        /*
         * Используем реальные цели метеоритов,
         * чтобы центр разрушения совпадал с деревней.
         */
        Vec3 center =
                calculateCenter(level);

        int centerX =
                (int) Math.floor(center.x);

        int centerZ =
                (int) Math.floor(center.z);

        /*
         * Определяем высоту поверхности.
         */
        int baseY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        centerX,
                        centerZ
                );

        int minX =
                centerX - SHATTER_RADIUS;

        int maxX =
                centerX + SHATTER_RADIUS;

        int minZ =
                centerZ - SHATTER_RADIUS;

        int maxZ =
                centerZ + SHATTER_RADIUS;

        int minY =
                Math.max(
                        level.getMinY() + 1,
                        baseY - CLEAR_DEPTH
                );

        int maxY =
                baseY + CLEAR_HEIGHT;

        /*
         * Выбираем блоки, которые будут разлетаться.
         */
        List<BlockSample> samples =
                collectScatterBlocks(
                        level,
                        centerX,
                        centerZ,
                        minX,
                        maxX,
                        minY,
                        maxY,
                        minZ,
                        maxZ
                );

        /*
         * Разбиваем территорию на участки размером
         * не более одного чанка по горизонтали.
         *
         * Поэтому каждая команда fill остаётся
         * значительно меньше стандартного лимита объёма.
         */
        List<ChunkSlice> chunks =
                createChunkSlices(
                        minX,
                        maxX,
                        minZ,
                        maxZ
                );

        ShatterSession session =
                new ShatterSession(
                        level,
                        centerX,
                        centerZ,
                        minX,
                        maxX,
                        minY,
                        maxY,
                        minZ,
                        maxZ,
                        samples,
                        chunks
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
                80,
                2.0D,
                2.0D,
                2.0D,
                0.25D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                effectPosition,
                55,
                1.5D,
                2.0D,
                1.5D,
                0.1D
        );

        sendParticles(
                level,
                ParticleTypes.LARGE_SMOKE,
                effectPosition,
                30,
                1.5D,
                1.0D,
                1.5D,
                0.06D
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
                "Cinematic world shatter started. Blocks: {}, chunks: {}.",
                samples.size(),
                chunks.size()
        );
    }

    /**
     * Определяет центр деревни.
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
     * Выбирает блоки для визуального разлёта.
     *
     * Используется резервуарная выборка:
     * блоки выбираются из всей территории,
     * а не только из первых обработанных участков.
     */
    private static List<BlockSample> collectScatterBlocks(
            ServerLevel level,
            int centerX,
            int centerZ,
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

        int radiusSquared =
                SHATTER_RADIUS * SHATTER_RADIUS;

        for (int x = minX; x <= maxX; x += 2) {

            for (int z = minZ; z <= maxZ; z += 2) {

                int dx =
                        x - centerX;

                int dz =
                        z - centerZ;

                if (dx * dx + dz * dz > radiusSquared) {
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
                                surfaceY - 14
                        );

                int scanMaxY =
                        Math.min(
                                maxY,
                                surfaceY + 10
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

                    if (state.is(Blocks.BARRIER)
                            || state.is(Blocks.STRUCTURE_VOID)) {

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
     * Создаёт список участков для команд очистки.
     */
    private static List<ChunkSlice> createChunkSlices(
            int minX,
            int maxX,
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

                int chunkMinX =
                        chunkX * 16;

                int chunkMaxX =
                        chunkMinX + 15;

                int chunkMinZ =
                        chunkZ * 16;

                int chunkMaxZ =
                        chunkMinZ + 15;

                result.add(
                        new ChunkSlice(
                                Math.max(minX, chunkMinX),
                                Math.min(maxX, chunkMaxX),
                                Math.max(minZ, chunkMinZ),
                                Math.min(maxZ, chunkMaxZ)
                        )
                );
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

            session.elapsedTicks++;

            /*
             * Обновляем уже летящие блоки.
             */
            updateScatterPieces(session);

            /*
             * Создаём новые летящие блоки.
             */
            if (session.stage == Stage.SPAWNING_SHARDS) {

                spawnShardBatch(session);
            }

            /*
             * Очищаем территорию после создания обломков.
             */
            if (session.stage == Stage.CLEARING_WORLD) {

                clearChunkBatch(session);
            }

            /*
             * Вспышка происходит после полного исчезновения мира.
             */
            if (session.stage == Stage.COMPLETE
                    && session.elapsedTicks >= SHATTER_DURATION_TICKS) {

                finishSession(session);

                iterator.remove();
            }
        }
    }

    /**
     * Создаёт ограниченное количество обломков за тик.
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
     * Создаёт один летящий блок.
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

        /*
         * Направление движения рассчитываем
         * от центра деревни к внешней стороне.
         */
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
                7,
                0.25D,
                0.25D,
                0.25D,
                0.08D
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                origin,
                3,
                0.2D,
                0.2D,
                0.2D,
                0.05D
        );
    }

    /**
     * Перемещает разлетающиеся блоки по плавным дугам.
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

            /*
             * Сначала блоки резко поднимаются,
             * затем разлетаются наружу.
             */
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

            /*
             * Частицы появляются периодически,
             * чтобы большое количество блоков
             * не создавало избыточную нагрузку.
             */
            if (piece.age % 9 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.PORTAL,
                        position,
                        2,
                        0.18D,
                        0.18D,
                        0.18D,
                        0.035D
                );
            }

            if (piece.age % 18 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.END_ROD,
                        position,
                        1,
                        0.1D,
                        0.1D,
                        0.1D,
                        0.015D
                );
            }

            /*
             * Удаляем блок после завершения полёта.
             */
            if (piece.age >= SHARD_FLIGHT_TICKS) {

                piece.entity.discard();

                iterator.remove();
            }
        }
    }

    /**
     * Постепенно очищает область мира.
     */
    private static void clearChunkBatch(
            ShatterSession session
    ) {

        int cleared = 0;

        while (session.chunkIndex < session.chunks.size()
                && cleared < CHUNKS_PER_TICK) {

            ChunkSlice slice =
                    session.chunks.get(
                            session.chunkIndex++
                    );

            clearSlice(
                    session,
                    slice
            );

            cleared++;
        }

        if (session.chunkIndex >= session.chunks.size()) {

            session.stage =
                    Stage.COMPLETE;

            OneBlockPlus.LOGGER.info(
                    "Cinematic world terrain cleared."
            );
        }
    }

    /**
     * Удаляет один участок территории.
     *
     * Максимальный размер участка меньше лимита
     * стандартной команды fill.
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
                        session.minY,
                        slice.minZ(),
                        slice.maxX(),
                        session.maxY,
                        slice.maxZ()
                );

        executeCommand(
                session.level,
                command
        );
    }

    /**
     * Финальная вспышка и удаление оставшихся сущностей.
     */
    private static void finishSession(
            ShatterSession session
    ) {

        ServerLevel level =
                session.level;

        Vec3 center =
                new Vec3(
                        session.centerX + 0.5D,
                        session.minY + 16.0D,
                        session.centerZ + 0.5D
                );

        /*
         * Удаляем последние летящие блоки.
         */
        for (ScatterPiece piece : session.pieces) {

            if (!piece.entity.isRemoved()) {
                piece.entity.discard();
            }
        }

        session.pieces.clear();

        /*
         * Убираем временных мобов и сущности в разрушенной области.
         *
         * Камера BlockDisplay и игрок исключены из удаления.
         */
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

        /*
         * Мощная белая вспышка.
         */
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
                240,
                8.0D,
                5.0D,
                8.0D,
                0.45D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                center,
                140,
                7.0D,
                5.0D,
                7.0D,
                0.16D
        );

        sendParticles(
                level,
                ParticleTypes.LARGE_SMOKE,
                center,
                100,
                8.0D,
                4.0D,
                8.0D,
                0.1D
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
                "Cinematic world completely disappeared."
        );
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
     * Отправляет частицы игрокам.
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
     * Проигрывает звук в измерении кат-сцены.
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

    /**
     * Аварийно останавливает разрушение мира.
     */
    public static void stop(
            ServerLevel level
    ) {

        ShatterSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session == null) {
            return;
        }

        for (ScatterPiece piece : session.pieces) {

            if (!piece.entity.isRemoved()) {
                piece.entity.discard();
            }
        }

        session.pieces.clear();

        OneBlockPlus.LOGGER.info(
                "Cinematic world shatter stopped."
        );
    }
}