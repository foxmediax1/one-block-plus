package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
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
import net.minecraft.core.particles.ColorParticleOption;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.Locale;

public final class CinematicBedrockInfectionManager {

    /*
     * Запасной центр деревни.
     */
    private static final int CENTER_X = -18;

    private static final int CENTER_Z = 0;

    /*
     * Параметры падения ядра.
     */
    private static final int FALL_TICKS = 58;

    private static final int FALL_START_HEIGHT = 52;

    /*
     * Параметры распространения заражения.
     */
    private static final int MAX_INFECTED_BLOCKS = 900;

    private static final int BLOCKS_PER_TICK = 4;

    private static final int MAX_ATTEMPTS_PER_TICK = 96;

    private static final int INFECTION_RADIUS = 58;

    private static final int MIN_INFECTION_HEIGHT = -2;

    private static final int MAX_INFECTION_HEIGHT = 28;

    /*
     * Сохраняет исходные блоки заражённого участка,
     * чтобы восстановить деревню перед следующим запуском.
     *
     * Карта привязана к конкретному измерению.
     */
    private static final Map<
            ResourceKey<Level>,
            Map<BlockPos, BlockState>
            > RESTORE_ON_NEXT_START = new HashMap<>();

    /*
     * Активные сценарии заражения.
     */
    private static final Map<
            ResourceKey<Level>,
            InfectionSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicBedrockInfectionManager() {
    }

    /*
     * Состояние одного сценария заражения.
     */
    private static final class InfectionSession {

        private final ServerLevel level;

        private final int centerX;

        private final int centerZ;

        private final int baseY;

        private final Vec3 startPosition;

        private final Vec3 impactPosition;

        private final FallingBlockEntity core;

        /*
         * Очередь блоков, которые предстоит заразить.
         */
        private final Queue<BlockPos> frontier =
                new ArrayDeque<>();

        /*
         * Уже добавленные в очередь позиции.
         */
        private final Set<BlockPos> queuedPositions =
                new HashSet<>();

        /*
         * Исходные состояния блоков.
         */
        private final Map<BlockPos, BlockState> originalStates =
                new LinkedHashMap<>();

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
     * Запускает падение заражённого ядра.
     *
     * Система работает только в отдельном измерении кат-сцены.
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

        ResourceKey<Level> dimension =
                level.dimension();

        if (SESSIONS.containsKey(dimension)) {

            OneBlockPlus.LOGGER.warn(
                    "Bedrock infection is already active."
            );

            return;
        }

        /*
         * Восстанавливаем участок, заражённый
         * при предыдущем запуске кат-сцены.
         */
        restorePreviousInfection(level);

        /*
         * Получаем центр деревни по целям метеоритов.
         */
        Vec3 center =
                calculateVillageCenter(level);

        int centerX =
                (int) Math.floor(center.x);

        int centerZ =
                (int) Math.floor(center.z);

        /*
         * Определяем настоящую высоту поверхности.
         */
        int baseY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        centerX,
                        centerZ
                );

        /*
         * Координаты падения ядра.
         */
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

        /*
         * Создаём визуальное ядро из бедрока.
         */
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
         * Перемещением управляет этот менеджер.
         * Физика FallingBlockEntity не должна
         * самостоятельно изменять траекторию.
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
                dimension,
                session
        );

        /*
         * Первые частицы вокруг появившегося ядра.
         */
        sendParticles(
                level,
                ParticleTypes.PORTAL,
                startPosition,
                35,
                0.8D,
                1.0D,
                0.8D,
                0.2D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                startPosition,
                20,
                0.45D,
                0.8D,
                0.45D,
                0.04D
        );

        sendParticles(
                level,
                ParticleTypes.LARGE_SMOKE,
                startPosition,
                12,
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
                "Cinematic bedrock infection started at {}.",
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
     * Серверный цикл.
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

            if (session.spreadFinished) {
                continue;
            }

            /*
             * Сначала выполняется падение ядра.
             */
            if (!session.impactProcessed) {

                updateFallingCore(session);

                continue;
            }

            /*
             * После удара начинается распространение.
             */
            spreadInfection(session);
        }
    }

    /**
     * Плавное падение бедрокового ядра.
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

        /*
         * Плавное ускорение в начале и замедление к удару.
         */
        double eased =
                progress * progress * (3.0D - 2.0D * progress);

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

        /*
         * Перемещаем сущность вручную.
         */
        if (!session.core.isRemoved()) {

            session.core.setPos(
                    currentPosition.x,
                    currentPosition.y,
                    currentPosition.z
            );
        }

        /*
         * Частицы оставляют небольшой след.
         */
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

        /*
         * Ядро достигло поверхности.
         */
        if (session.elapsedTicks >= FALL_TICKS) {

            processImpact(session);
        }
    }

    /**
     * Обрабатывает удар ядра о землю.
     */
    private static void processImpact(
            InfectionSession session
    ) {

        if (session.impactProcessed) {
            return;
        }

        session.impactProcessed = true;

        ServerLevel level =
                session.level;

        /*
         * Удаляем визуальную сущность.
         */
        if (!session.core.isRemoved()) {
            session.core.discard();
        }

        Vec3 impact =
                session.impactPosition;

        /*
         * Сильная вспышка при контакте.
         */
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
                110,
                2.0D,
                1.0D,
                2.0D,
                0.35D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                impact,
                70,
                1.7D,
                1.2D,
                1.7D,
                0.12D
        );

        sendParticles(
                level,
                ParticleTypes.LARGE_SMOKE,
                impact,
                45,
                1.8D,
                0.8D,
                1.8D,
                0.08D
        );

        playSound(
                level,
                impact,
                "minecraft:entity.ender_dragon.growl",
                3.0F,
                0.55F
        );

        playSound(
                level,
                impact,
                "minecraft:block.beacon.activate",
                2.0F,
                0.6F
        );

        /*
         * Первые очаги заражения.
         *
         * Используем сетку 3x3 вокруг точки падения.
         * Высота берётся отдельно для каждой позиции,
         * поэтому учитывается реальный рельеф.
         */
        for (int offsetX = -1; offsetX <= 1; offsetX++) {

            for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {

                int x =
                        session.centerX + offsetX;

                int z =
                        session.centerZ + offsetZ;

                int surfaceY =
                        level.getHeight(
                                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                x,
                                z
                        );

                BlockPos seedPosition =
                        new BlockPos(
                                x,
                                surfaceY - 1,
                                z
                        );

                BlockPos immutable =
                        seedPosition.immutable();

                if (session.queuedPositions.add(immutable)) {

                    infectBlock(
                            session,
                            immutable
                    );
                }
            }
        }

        if (session.frontier.isEmpty()) {

            session.spreadFinished = true;

            OneBlockPlus.LOGGER.warn(
                    "Bedrock infection could not find any valid starting blocks."
            );

            return;
        }

        OneBlockPlus.LOGGER.info(
                "Bedrock infection impact processed. Initial blocks: {}.",
                session.infectedCount
        );
    }

    /**
     * Постепенно распространяет заражение.
     */
    private static void spreadInfection(
            InfectionSession session
    ) {

        int infectedThisTick = 0;

        int attempts = 0;

        while (infectedThisTick < BLOCKS_PER_TICK
                && attempts < MAX_ATTEMPTS_PER_TICK
                && !session.frontier.isEmpty()
                && session.infectedCount < MAX_INFECTED_BLOCKS) {

            attempts++;

            BlockPos position =
                    session.frontier.poll();

            if (position == null) {
                break;
            }

            if (infectBlock(session, position)) {

                infectedThisTick++;
            }
        }

        /*
         * Ограничиваем общий размер заражения.
         */
        if (session.infectedCount >= MAX_INFECTED_BLOCKS) {

            session.spreadFinished = true;

            OneBlockPlus.LOGGER.info(
                    "Bedrock infection reached its block limit: {}.",
                    session.infectedCount
            );

            return;
        }

        /*
         * Очередь закончилась — распространение завершено.
         */
        if (session.frontier.isEmpty()) {

            session.spreadFinished = true;

            OneBlockPlus.LOGGER.info(
                    "Bedrock infection completed. Infected blocks: {}.",
                    session.infectedCount
            );
        }
    }

    /**
     * Заражает один блок.
     *
     * Возвращает true, если блок был заменён.
     */
    private static boolean infectBlock(
            InfectionSession session,
            BlockPos position
    ) {

        if (session.infectedCount >= MAX_INFECTED_BLOCKS) {
            return false;
        }

        if (!isInsideInfectionArea(session, position)) {
            return false;
        }

        ServerLevel level =
                session.level;

        BlockState oldState =
                level.getBlockState(position);

        if (!isInfectable(level, position, oldState)) {
            return false;
        }

        BlockPos immutable =
                position.immutable();

        /*
         * Сохраняем исходный блок.
         */
        session.originalStates.put(
                immutable,
                oldState
        );

        /*
         * Заменяем его бедроком.
         */
        boolean replaced =
                level.setBlock(
                        immutable,
                        Blocks.BEDROCK.defaultBlockState(),
                        3
                );

        if (!replaced) {

            session.originalStates.remove(immutable);

            return false;
        }

        session.infectedCount++;

        Vec3 blockCenter =
                Vec3.atCenterOf(immutable);

        /*
         * Портальные частицы при каждом заражении.
         */
        sendParticles(
                level,
                ParticleTypes.PORTAL,
                blockCenter,
                4,
                0.28D,
                0.28D,
                0.28D,
                0.035D
        );

        /*
         * Частицы светящейся пыли через промежутки,
         * чтобы не создавать чрезмерную нагрузку.
         */
        if (session.infectedCount % 5 == 0) {

            sendParticles(
                    level,
                    ParticleTypes.END_ROD,
                    blockCenter,
                    3,
                    0.22D,
                    0.22D,
                    0.22D,
                    0.025D
            );
        }

        /*
         * Дополнительный звук при крупных участках.
         */
        if (session.infectedCount % 40 == 0) {

            playSound(
                    level,
                    blockCenter,
                    "minecraft:block.beacon.ambient",
                    0.8F,
                    0.65F
            );
        }

        /*
         * Добавляем соседние позиции в очередь.
         */
        enqueueNeighbors(
                session,
                immutable
        );

        return true;
    }

    /**
     * Проверяет, можно ли заменить указанный блок.
     */
    private static boolean isInfectable(
            ServerLevel level,
            BlockPos position,
            BlockState state
    ) {

        if (state.isAir()) {
            return false;
        }

        /*
         * Не заменяем жидкости.
         */
        if (!state.getFluidState().isEmpty()) {
            return false;
        }

        /*
         * Не затрагиваем уже заражённый бедрок
         * и технические блоки.
         */
        if (state.is(Blocks.BEDROCK)
                || state.is(Blocks.BARRIER)
                || state.is(Blocks.STRUCTURE_VOID)) {

            return false;
        }

        /*
         * Не заменяем блоковые сущности:
         * сундуки, печи, таблички и прочие блоки с данными.
         */
        if (level.getBlockEntity(position) != null) {
            return false;
        }

        return true;
    }

    /**
     * Ограничивает заражение заданным радиусом и высотой.
     */
    private static boolean isInsideInfectionArea(
            InfectionSession session,
            BlockPos position
    ) {

        double dx =
                position.getX() - session.centerX;

        double dz =
                position.getZ() - session.centerZ;

        double distanceSquared =
                dx * dx + dz * dz;

        if (distanceSquared
                > INFECTION_RADIUS * INFECTION_RADIUS) {

            return false;
        }

        int minY =
                session.baseY + MIN_INFECTION_HEIGHT;

        int maxY =
                session.baseY + MAX_INFECTION_HEIGHT;

        return position.getY() >= minY
                && position.getY() <= maxY;
    }

    /**
     * Добавляет соседние блоки в очередь заражения.
     *
     * Проверяются четыре горизонтальных направления
     * на трёх уровнях высоты, а также вертикаль.
     * Благодаря этому заражение может подниматься
     * по стенам и распространяться по постройкам.
     */
    private static void enqueueNeighbors(
            InfectionSession session,
            BlockPos position
    ) {

        for (int dy = -1; dy <= 1; dy++) {

            enqueue(
                    session,
                    position.offset(1, dy, 0)
            );

            enqueue(
                    session,
                    position.offset(-1, dy, 0)
            );

            enqueue(
                    session,
                    position.offset(0, dy, 1)
            );

            enqueue(
                    session,
                    position.offset(0, dy, -1)
            );
        }

        enqueue(
                session,
                position.offset(0, 1, 0)
        );

        enqueue(
                session,
                position.offset(0, -1, 0)
        );
    }

    /**
     * Добавляет одну позицию в очередь, если она ещё не была добавлена.
     */
    private static void enqueue(
            InfectionSession session,
            BlockPos position
    ) {

        BlockPos immutable =
                position.immutable();

        if (!isInsideInfectionArea(session, immutable)) {
            return;
        }

        if (session.queuedPositions.add(immutable)) {

            session.frontier.add(immutable);
        }
    }

    /**
     * Восстанавливает блоки, заражённые предыдущей сценой.
     */
    private static void restorePreviousInfection(
            ServerLevel level
    ) {

        Map<BlockPos, BlockState> previous =
                RESTORE_ON_NEXT_START.remove(
                        level.dimension()
                );

        if (previous == null || previous.isEmpty()) {
            return;
        }

        int restored = 0;

        for (Map.Entry<BlockPos, BlockState> entry
                : previous.entrySet()) {

            BlockPos position =
                    entry.getKey();

            BlockState originalState =
                    entry.getValue();

            level.setBlock(
                    position,
                    originalState,
                    3
            );

            restored++;
        }

        OneBlockPlus.LOGGER.info(
                "Restored {} blocks after previous bedrock infection.",
                restored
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
     * Останавливает заражение.
     *
     * Уже заражённые блоки остаются в мире,
     * а их исходные состояния сохраняются
     * для восстановления при следующем запуске.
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

        /*
         * Удаляем ядро, если оно ещё падает.
         */
        if (!session.core.isRemoved()) {

            session.core.discard();
        }

        /*
         * Сохраняем исходные состояния блоков.
         */
        if (!session.originalStates.isEmpty()) {

            RESTORE_ON_NEXT_START.put(
                    level.dimension(),
                    new LinkedHashMap<>(
                            session.originalStates
                    )
            );
        }

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock infection stopped. Infected blocks: {}.",
                session.infectedCount
        );
    }
}