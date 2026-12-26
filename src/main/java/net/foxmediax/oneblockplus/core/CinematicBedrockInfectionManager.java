package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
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

import java.util.BitSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CinematicBedrockInfectionManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    /*
     * Полная область 144 чанков.
     */
    private static final int MIN_X = -112;
    private static final int MAX_X = 79;

    private static final int MIN_Z = -96;
    private static final int MAX_Z = 95;

    private static final int WORLD_WIDTH =
            MAX_X - MIN_X + 1;

    private static final int WORLD_DEPTH =
            MAX_Z - MIN_Z + 1;

    /*
     * Высотный диапазон относительно поверхности.
     */
    private static final int SURFACE_DEPTH = 16;
    private static final int SURFACE_HEIGHT = 24;

    private static final int VERTICAL_RANGE =
            SURFACE_DEPTH + SURFACE_HEIGHT + 1;

    private static final int TOTAL_POSITIONS =
            WORLD_WIDTH * WORLD_DEPTH * VERTICAL_RANGE;

    /*
     * Параметры падения ядра.
     */
    private static final int FALL_TICKS = 58;
    private static final int FALL_START_HEIGHT = 52;

    /*
     * Скорость распространения.
     *
     * Волна занимает достаточно времени, чтобы её можно было
     * наблюдать до следующей сцены, но не должна продолжаться
     * после начала полного разрушения мира.
     */
    private static final int BLOCKS_PER_TICK = 2_000;
    private static final int MAX_ATTEMPTS_PER_TICK = 8_000;

    private static final int PARTICLE_INTERVAL = 512;

    private static final Map<
            ResourceKey<Level>,
            InfectionSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicBedrockInfectionManager() {
    }

    private static final class InfectionSession {

        private final ServerLevel level;

        private final int centerX;
        private final int centerZ;

        private final int baseY;

        private final Vec3 startPosition;
        private final Vec3 impactPosition;

        private final FallingBlockEntity core;

        /*
         * Кеш высот поверхности.
         */
        private final int[] surfaceHeights =
                new int[WORLD_WIDTH * WORLD_DEPTH];

        /*
         * Компактная очередь и отметки посещённых позиций.
         */
        private final int[] frontier =
                new int[TOTAL_POSITIONS];

        private final BitSet queued =
                new BitSet(TOTAL_POSITIONS);

        private int frontierHead;
        private int frontierTail;

        private int elapsedTicks;
        private int infectedCount;

        private boolean impactProcessed;
        private boolean spreadFinished;

        private InfectionSession(
                ServerLevel level,
                int centerX,
                int centerZ,
                int baseY,
                Vec3 startPosition,
                Vec3 impactPosition,
                FallingBlockEntity core
        ) {

            this.level = level;

            this.centerX = centerX;
            this.centerZ = centerZ;

            this.baseY = baseY;

            this.startPosition = startPosition;
            this.impactPosition = impactPosition;

            this.core = core;

            cacheSurfaceHeights();
        }

        /**
         * Сохраняет высоту поверхности всех колонок.
         */
        private void cacheSurfaceHeights() {

            for (int x = MIN_X; x <= MAX_X; x++) {

                for (int z = MIN_Z; z <= MAX_Z; z++) {

                    int columnIndex =
                            getColumnIndex(x, z);

                    surfaceHeights[columnIndex] =
                            level.getHeight(
                                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                    x,
                                    z
                            );
                }
            }
        }

        private int getColumnIndex(
                int x,
                int z
        ) {

            return (x - MIN_X) * WORLD_DEPTH
                    + (z - MIN_Z);
        }

        private int getSurfaceY(
                int x,
                int z
        ) {

            return surfaceHeights[
                    getColumnIndex(x, z)
                    ];
        }

        /**
         * Добавляет индекс в очередь один раз.
         */
        private void enqueue(
                int index
        ) {

            if (index < 0 || index >= TOTAL_POSITIONS) {
                return;
            }

            if (queued.get(index)) {
                return;
            }

            if (frontierTail >= frontier.length) {
                return;
            }

            queued.set(index);

            frontier[frontierTail++] = index;
        }

        /**
         * Добавляет соседние позиции.
         *
         * Соседние слои отсчитываются относительно
         * локальной высоты поверхности каждой колонки.
         */
        private void enqueueNeighbors(
                int index
        ) {

            int columnIndex =
                    index / VERTICAL_RANGE;

            int layer =
                    index % VERTICAL_RANGE;

            int x =
                    MIN_X + columnIndex / WORLD_DEPTH;

            int z =
                    MIN_Z + columnIndex % WORLD_DEPTH;

            for (int dx = -1; dx <= 1; dx++) {

                for (int dy = -1; dy <= 1; dy++) {

                    for (int dz = -1; dz <= 1; dz++) {

                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }

                        int nextX = x + dx;
                        int nextZ = z + dz;
                        int nextLayer = layer + dy;

                        if (nextX < MIN_X || nextX > MAX_X
                                || nextZ < MIN_Z || nextZ > MAX_Z
                                || nextLayer < 0
                                || nextLayer >= VERTICAL_RANGE) {

                            continue;
                        }

                        int nextColumnIndex =
                                getColumnIndex(
                                        nextX,
                                        nextZ
                                );

                        int nextIndex =
                                nextColumnIndex * VERTICAL_RANGE
                                        + nextLayer;

                        enqueue(nextIndex);
                    }
                }
            }
        }

        /**
         * Преобразует индекс очереди в координату Minecraft.
         */
        private BlockPos getBlockPosition(
                int index
        ) {

            int columnIndex =
                    index / VERTICAL_RANGE;

            int layer =
                    index % VERTICAL_RANGE;

            int x =
                    MIN_X + columnIndex / WORLD_DEPTH;

            int z =
                    MIN_Z + columnIndex % WORLD_DEPTH;

            int surfaceY =
                    surfaceHeights[columnIndex];

            int y =
                    surfaceY - SURFACE_DEPTH + layer;

            return new BlockPos(x, y, z);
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
                CinematicBedrockInfectionManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock infection manager registered."
        );
    }

    /**
     * Запускает падение бедрокового ядра.
     */
    public static void start(
            ServerLevel level
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            OneBlockPlus.LOGGER.warn(
                    "Bedrock infection cancelled: wrong dimension."
            );

            return;
        }

        stop(level);

        Vec3 villageCenter =
                calculateVillageCenter(level);

        int centerX =
                Math.max(
                        MIN_X,
                        Math.min(
                                MAX_X,
                                (int) Math.floor(villageCenter.x)
                        )
                );

        int centerZ =
                Math.max(
                        MIN_Z,
                        Math.min(
                                MAX_Z,
                                (int) Math.floor(villageCenter.z)
                        )
                );

        int baseY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        centerX,
                        centerZ
                );

        Vec3 startPosition =
                new Vec3(
                        centerX + 0.5D,
                        baseY + FALL_START_HEIGHT,
                        centerZ + 0.5D
                );

        Vec3 impactPosition =
                new Vec3(
                        centerX + 0.5D,
                        baseY + 0.15D,
                        centerZ + 0.5D
                );

        BlockPos spawnPosition =
                new BlockPos(
                        centerX,
                        baseY + FALL_START_HEIGHT,
                        centerZ
                );

        FallingBlockEntity core =
                FallingBlockEntity.fall(
                        level,
                        spawnPosition,
                        Blocks.BEDROCK.defaultBlockState()
                );

        core.setPos(
                startPosition.x,
                startPosition.y,
                startPosition.z
        );

        /*
         * Траекторией полностью управляет этот менеджер.
         */
        core.setNoGravity(true);
        core.noPhysics = true;
        core.disableDrop();
        core.setRequiresPrecisePosition(true);
        core.setDeltaMovement(Vec3.ZERO);

        InfectionSession session =
                new InfectionSession(
                        level,
                        centerX,
                        centerZ,
                        baseY,
                        startPosition,
                        impactPosition,
                        core
                );

        SESSIONS.put(
                level.dimension(),
                session
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                startPosition,
                45,
                0.8D,
                1.0D,
                0.8D,
                0.2D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                startPosition,
                26,
                0.45D,
                0.8D,
                0.45D,
                0.04D
        );

        sendParticles(
                level,
                ParticleTypes.LARGE_SMOKE,
                startPosition,
                16,
                0.5D,
                0.7D,
                0.5D,
                0.035D
        );

        playSound(
                level,
                startPosition,
                "minecraft:entity.ender_dragon.growl",
                1.8F,
                0.65F
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock core created at {}. Preparing full-world infection.",
                impactPosition
        );
    }

    /**
     * Получает центр деревни по последним целям метеоритов.
     */
    private static Vec3 calculateVillageCenter(
            ServerLevel level
    ) {

        List<Vec3> targets =
                CinematicMeteorManager.getLastTargets(level);

        if (targets.isEmpty()) {

            return new Vec3(
                    CENTER_X + 0.5D,
                    64.0D,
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
     * Основной серверный цикл.
     */
    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                InfectionSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            InfectionSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                discardCore(session);

                iterator.remove();

                continue;
            }

            if (session.spreadFinished) {

                iterator.remove();

                continue;
            }

            if (!session.impactProcessed) {

                updateFallingCore(session);

                continue;
            }

            spreadInfection(session);
        }
    }

    /**
     * Плавно перемещает бедроковое ядро к поверхности.
     */
    private static void updateFallingCore(
            InfectionSession session
    ) {

        session.elapsedTicks++;

        double progress =
                Math.clamp(
                        session.elapsedTicks / (double) FALL_TICKS,
                        0.0D,
                        1.0D
                );

        double eased =
                progress * progress
                        * (3.0D - 2.0D * progress);

        Vec3 currentPosition =
                new Vec3(
                        session.startPosition.x
                                + (session.impactPosition.x
                                - session.startPosition.x) * eased,

                        session.startPosition.y
                                + (session.impactPosition.y
                                - session.startPosition.y) * eased,

                        session.startPosition.z
                                + (session.impactPosition.z
                                - session.startPosition.z) * eased
                );

        if (!session.core.isRemoved()) {

            session.core.setPos(
                    currentPosition.x,
                    currentPosition.y,
                    currentPosition.z
            );
        }

        if (session.elapsedTicks % 2 == 0) {

            sendParticles(
                    session.level,
                    ParticleTypes.PORTAL,
                    currentPosition,
                    5,
                    0.22D,
                    0.35D,
                    0.22D,
                    0.045D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.END_ROD,
                    currentPosition,
                    3,
                    0.15D,
                    0.22D,
                    0.15D,
                    0.025D
            );
        }

        if (session.elapsedTicks % 10 == 0) {

            sendParticles(
                    session.level,
                    ParticleTypes.LARGE_SMOKE,
                    currentPosition,
                    5,
                    0.3D,
                    0.3D,
                    0.3D,
                    0.025D
            );
        }

        if (session.elapsedTicks >= FALL_TICKS) {

            processImpact(session);
        }
    }

    /**
     * Обрабатывает удар ядра о землю
     * и запускает заражение всей области.
     */
    private static void processImpact(
            InfectionSession session
    ) {

        if (session.impactProcessed) {
            return;
        }

        session.impactProcessed = true;

        discardCore(session);

        ServerLevel level =
                session.level;

        Vec3 impact =
                session.impactPosition;

        sendParticles(
                level,
                ColorParticleOption.create(
                        ParticleTypes.FLASH,
                        0xFFFFFF
                ),
                impact,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                impact,
                180,
                4.0D,
                2.0D,
                4.0D,
                0.35D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                impact,
                100,
                3.0D,
                1.8D,
                3.0D,
                0.2D
        );

        sendParticles(
                level,
                ParticleTypes.LARGE_SMOKE,
                impact,
                60,
                3.0D,
                1.0D,
                3.0D,
                0.08D
        );

        playSound(
                level,
                impact,
                "minecraft:entity.generic.explode",
                4.0F,
                0.45F
        );

        playSound(
                level,
                impact,
                "minecraft:entity.warden.roar",
                3.0F,
                0.55F
        );

        /*
         * Стартовая волна запускается на каждой колонке.
         * Благодаря этому не остаются незаражённые края
         * из-за разрывов поверхности или отдельных склонов.
         */
        int startingPoints = 0;

        for (int x = MIN_X; x <= MAX_X; x++) {

            for (int z = MIN_Z; z <= MAX_Z; z++) {

                int columnIndex =
                        session.getColumnIndex(x, z);

                int layer =
                        SURFACE_DEPTH - 1;

                int index =
                        columnIndex * VERTICAL_RANGE
                                + layer;

                session.enqueue(index);

                startingPoints++;
            }
        }

        if (session.frontierTail == 0) {

            session.spreadFinished = true;

            OneBlockPlus.LOGGER.warn(
                    "Bedrock infection has no starting positions."
            );

            return;
        }

        OneBlockPlus.LOGGER.info(
                "Bedrock impact completed. Full-world infection points: {}. Total addressable positions: {}.",
                startingPoints,
                TOTAL_POSITIONS
        );
    }

    /**
     * Постепенно распространяет бедрок по поверхности,
     * склонам и окружающим блокам.
     */
    private static void spreadInfection(
            InfectionSession session
    ) {

        int infectedThisTick = 0;
        int attempts = 0;

        while (infectedThisTick < BLOCKS_PER_TICK
                && attempts < MAX_ATTEMPTS_PER_TICK
                && session.frontierHead < session.frontierTail) {

            attempts++;

            int index =
                    session.frontier[
                            session.frontierHead++
                            ];

            BlockPos position =
                    session.getBlockPosition(index);

            if (!infectBlock(
                    session,
                    position
            )) {
                continue;
            }

            infectedThisTick++;

            session.enqueueNeighbors(index);
        }

        if (session.frontierHead >= session.frontierTail) {

            session.spreadFinished = true;

            OneBlockPlus.LOGGER.info(
                    "Full-world bedrock infection completed. Infected blocks: {}.",
                    session.infectedCount
            );
        }
    }

    /**
     * Заменяет блок бедроком.
     */
    private static boolean infectBlock(
            InfectionSession session,
            BlockPos position
    ) {

        ServerLevel level =
                session.level;

        BlockState oldState =
                level.getBlockState(position);

        if (!isInfectable(
                level,
                position,
                oldState
        )) {

            return false;
        }

        boolean replaced =
                level.setBlock(
                        position,
                        Blocks.BEDROCK.defaultBlockState(),
                        3
                );

        if (!replaced) {
            return false;
        }

        session.infectedCount++;

        if (session.infectedCount % PARTICLE_INTERVAL == 0) {

            Vec3 center =
                    Vec3.atCenterOf(position);

            sendParticles(
                    level,
                    ParticleTypes.PORTAL,
                    center,
                    10,
                    0.6D,
                    0.35D,
                    0.6D,
                    0.07D
            );

            sendParticles(
                    level,
                    ParticleTypes.ELECTRIC_SPARK,
                    center,
                    6,
                    0.45D,
                    0.3D,
                    0.45D,
                    0.06D
            );
        }

        return true;
    }

    /**
     * Проверяет, можно ли заменить блок.
     *
     * Вода заражается.
     * Уже существующий бедрок и скалк пропускаются.
     * Контейнеры и блоки с BlockEntity сохраняются.
     */
    private static boolean isInfectable(
            ServerLevel level,
            BlockPos position,
            BlockState state
    ) {

        if (state.isAir()) {
            return false;
        }

        if (state.is(Blocks.BEDROCK)
                || state.is(Blocks.SCULK)
                || state.is(Blocks.BARRIER)
                || state.is(Blocks.STRUCTURE_VOID)) {

            return false;
        }

        if (level.getBlockEntity(position) != null) {
            return false;
        }

        return true;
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

    /**
     * Удаляет визуальное ядро, если оно ещё существует.
     */
    private static void discardCore(
            InfectionSession session
    ) {

        if (!session.core.isRemoved()) {
            session.core.discard();
        }
    }

    /**
     * Останавливает заражение и освобождает очередь.
     *
     * Исходные блоки не восстанавливаются: эта волна
     * является частью полного уничтожения кинематографического
     * мира, который очищается следующим этапом сцены.
     */
    public static void stop(
            ServerLevel level
    ) {

        InfectionSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session == null) {
            return;
        }

        discardCore(session);

        session.frontierHead = 0;
        session.frontierTail = 0;
        session.queued.clear();

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock infection stopped. Infected blocks: {}.",
                session.infectedCount
        );
    }
}