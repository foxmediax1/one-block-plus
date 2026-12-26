package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public final class CinematicWorldBuildManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    /*
     * Радиус загрузки чанков.
     *
     * Эти границы дают 12 x 12 = 144 чанка.
     */
    private static final int CHUNK_LOAD_RADIUS = 88;
    private static final int CHUNKS_PER_TICK = 16;

    /*
     * Границы основной площадки деревни.
     */
    private static final int PAD_MIN_X = -64;
    private static final int PAD_MAX_X = 47;

    private static final int PAD_MIN_Z = -48;
    private static final int PAD_MAX_Z = 47;

    private static final int COLUMNS_PER_TICK = 128;

    private static final int MIN_CLEAR_ABOVE = 48;

    /*
     * Координаты маркера готовности относительно центра.
     */
    private static final int MARKER_X_OFFSET = 88;
    private static final int MARKER_Y_OFFSET = 125;
    private static final int MARKER_Z_OFFSET = 86;

    private static final long LAYOUT_TIMEOUT_NANOS =
            120_000_000_000L;

    private static final ResourceKey<Level> CINEMATIC_DIMENSION =
            CinematicDimensionManager.DIMENSION_KEY;

    private static final net.minecraft.resources.Identifier BUILD_FUNCTION =
            OneBlockPlus.id(
                    "cinematic/intro/build_landscape"
            );

    private static final Map<
            ResourceKey<Level>,
            BuildSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicWorldBuildManager() {
    }

    private enum Stage {

        LOADING_CHUNKS,

        FLATTENING_SURFACE,

        WAITING_FOR_LAYOUT,

        COMPLETE,

        FAILED
    }

    private record ChunkCoordinate(
            int x,
            int z
    ) {
    }

    private record ColumnCoordinate(
            int x,
            int z,
            int targetY,
            boolean waterColumn
    ) {
    }

    private static final class BuildSession {

        private final ServerLevel level;

        private final UUID playerId;

        private final Consumer<Boolean> completion;

        private final List<ChunkCoordinate> chunks =
                new ArrayList<>();

        private final List<ColumnCoordinate> columns =
                new ArrayList<>();

        private Stage stage =
                Stage.LOADING_CHUNKS;

        private int chunkIndex;

        private int columnIndex;

        private int baseY;

        private boolean islandMode;

        private BlockPos layoutReadyPos;

        private long layoutDeadlineNanos;

        private BuildSession(
                ServerLevel level,
                UUID playerId,
                Consumer<Boolean> completion
        ) {

            this.level = level;
            this.playerId = playerId;
            this.completion = completion;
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
                CinematicWorldBuildManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic dynamic surface build manager registered."
        );
    }

    /**
     * Начинает подготовку отдельного измерения.
     */
    public static boolean begin(
            ServerPlayer player,
            Consumer<Boolean> completion
    ) {

        if (!player.level().dimension().equals(CINEMATIC_DIMENSION)) {

            player.sendSystemMessage(
                    Component.literal(
                            "One Block+: кат-сцена должна запускаться в cinematic_world."
                    )
            );

            return false;
        }

        ServerLevel level =
                player.level();

        if (SESSIONS.containsKey(level.dimension())) {

            OneBlockPlus.LOGGER.warn(
                    "Cinematic world preparation is already active."
            );

            return false;
        }

        BuildSession session =
                new BuildSession(
                        level,
                        player.getUUID(),
                        completion
                );

        int minChunkX =
                Math.floorDiv(
                        CENTER_X - CHUNK_LOAD_RADIUS,
                        16
                );

        int maxChunkX =
                Math.floorDiv(
                        CENTER_X + CHUNK_LOAD_RADIUS,
                        16
                );

        int minChunkZ =
                Math.floorDiv(
                        CENTER_Z - CHUNK_LOAD_RADIUS,
                        16
                );

        int maxChunkZ =
                Math.floorDiv(
                        CENTER_Z + CHUNK_LOAD_RADIUS,
                        16
                );

        try {

            for (int chunkX = minChunkX;
                 chunkX <= maxChunkX;
                 chunkX++) {

                for (int chunkZ = minChunkZ;
                     chunkZ <= maxChunkZ;
                     chunkZ++) {

                    level.setChunkForced(
                            chunkX,
                            chunkZ,
                            true
                    );

                    session.chunks.add(
                            new ChunkCoordinate(
                                    chunkX,
                                    chunkZ
                            )
                    );
                }
            }

        } catch (RuntimeException exception) {

            releaseChunks(session);

            OneBlockPlus.LOGGER.error(
                    "Could not force-load cinematic chunks.",
                    exception
            );

            return false;
        }

        SESSIONS.put(
                level.dimension(),
                session
        );

        player.sendSystemMessage(
                Component.literal(
                        "One Block+: загружаем естественный ландшафт и подготавливаем площадку..."
                )
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic terrain preparation started for {}. Chunks: {}.",
                player.getName().getString(),
                session.chunks.size()
        );

        return true;
    }

    /**
     * Главный серверный цикл.
     */
    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                BuildSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            BuildSession session =
                    iterator.next().getValue();

            if (session.stage == Stage.FAILED) {

                releaseChunks(session);

                iterator.remove();

                continue;
            }

            try {

                switch (session.stage) {

                    case LOADING_CHUNKS ->
                            loadChunks(session);

                    case FLATTENING_SURFACE ->
                            flattenSurface(session);

                    case WAITING_FOR_LAYOUT ->
                            waitForLayout(session);

                    case COMPLETE -> {
                        /*
                         * Чанки остаются загруженными
                         * до окончания кат-сцены.
                         */
                    }

                    case FAILED -> {
                        /*
                         * Освобождение чанков произойдёт
                         * при следующей итерации.
                         */
                    }
                }

            } catch (RuntimeException exception) {

                OneBlockPlus.LOGGER.error(
                        "Cinematic terrain preparation failed.",
                        exception
                );

                failSession(
                        session,
                        "Ошибка при подготовке поверхности или строительстве деревни. Подробности находятся в latest.log."
                );
            }
        }
    }

    /**
     * Загружает чанки области кат-сцены.
     */
    private static void loadChunks(
            BuildSession session
    ) {

        int end =
                Math.min(
                        session.chunkIndex + CHUNKS_PER_TICK,
                        session.chunks.size()
                );

        for (; session.chunkIndex < end;
             session.chunkIndex++) {

            ChunkCoordinate chunk =
                    session.chunks.get(
                            session.chunkIndex
                    );

            BlockPos position =
                    new BlockPos(
                            chunk.x() * 16 + 8,
                            session.level.getMinY() + 1,
                            chunk.z() * 16 + 8
                    );

            session.level.getChunkAt(position);
        }

        if (session.chunkIndex >= session.chunks.size()) {

            prepareSurface(session);

            OneBlockPlus.LOGGER.info(
                    "Cinematic terrain chunks loaded. Calculating settlement surface."
            );
        }
    }

    /**
     * Рассчитывает уровень площадки и формирует список колонок.
     */
    private static void prepareSurface(
            BuildSession session
    ) {

        ServerLevel level =
                session.level;

        int naturalBaseY =
                calculateBaseY(level);

        /*
         * Определяем, находится ли площадка среди воды.
         */
        session.islandMode =
                isWaterAroundSettlement(level);

        /*
         * При воде поднимаем основную площадку выше уровня моря.
         */
        session.baseY =
                session.islandMode
                        ? Math.max(
                        naturalBaseY,
                        level.getSeaLevel() + 7
                )
                        : naturalBaseY;

        session.layoutReadyPos =
                new BlockPos(
                        CENTER_X + MARKER_X_OFFSET,
                        session.baseY + MARKER_Y_OFFSET,
                        CENTER_Z + MARKER_Z_OFFSET
                );

        /*
         * Удаляем контрольный маркер старой сборки.
         */
        level.setBlock(
                session.layoutReadyPos,
                Blocks.AIR.defaultBlockState(),
                3
        );

        session.columns.clear();

        /*
         * Основная площадка деревни.
         */
        for (int x = PAD_MIN_X; x <= PAD_MAX_X; x++) {

            for (int z = PAD_MIN_Z; z <= PAD_MAX_Z; z++) {

                session.columns.add(
                        new ColumnCoordinate(
                                x,
                                z,
                                session.baseY,
                                false
                        )
                );
            }
        }

        /*
         * При обнаружении моря создаём береговую часть.
         */
        if (session.islandMode) {

            appendIslandShorelineColumns(
                    session
            );
        }

        session.columnIndex = 0;

        session.stage =
                Stage.FLATTENING_SURFACE;

        OneBlockPlus.LOGGER.info(
                "Cinematic settlement surface selected at Y={}. Columns: {}. Island mode: {}.",
                session.baseY,
                session.columns.size(),
                session.islandMode
        );

        ServerPlayer player =
                level.getServer()
                        .getPlayerList()
                        .getPlayer(session.playerId);

        if (player != null) {

            player.sendSystemMessage(
                    Component.literal(
                            session.islandMode
                                    ? "One Block+: обнаружена вода. Формируем остров и подготавливаем деревню..."
                                    : "One Block+: выравниваем площадку на естественной высоте Y="
                                    + session.baseY
                    )
            );
        }
    }

    /**
     * Проверяет водную поверхность вокруг поселения.
     *
     * Если центр находится в воде или большинство контрольных
     * точек окружения являются водой, включается Island Mode.
     */
    private static boolean isWaterAroundSettlement(
            ServerLevel level
    ) {

        int[][] offsets = {
                {0, 0},

                {-72, 0},
                {72, 0},

                {0, -72},
                {0, 72},

                {-72, -72},
                {72, -72},

                {-72, 72},
                {72, 72}
        };

        int waterSamples = 0;

        for (int[] offset : offsets) {

            int x =
                    CENTER_X + offset[0];

            int z =
                    CENTER_Z + offset[1];

            int surfaceY =
                    level.getHeight(
                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            x,
                            z
                    );

            BlockPos surfacePosition =
                    new BlockPos(
                            x,
                            Math.max(
                                    level.getMinY(),
                                    surfaceY - 1
                            ),
                            z
                    );

            if (level.getFluidState(surfacePosition)
                    .is(FluidTags.WATER)) {

                waterSamples++;
            }
        }

        int centerSurfaceY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        CENTER_X,
                        CENTER_Z
                );

        boolean centerIsWater =
                level.getFluidState(
                        new BlockPos(
                                CENTER_X,
                                Math.max(
                                        level.getMinY(),
                                        centerSurfaceY - 1
                                ),
                                CENTER_Z
                        )
                ).is(FluidTags.WATER);

        return centerIsWater || waterSamples >= 5;
    }

    /**
     * Добавляет водные колонки будущего берега.
     *
     * Центральная площадка остаётся выше уровня моря.
     * По направлению к границе острова высота постепенно
     * опускается ниже уровня моря.
     *
     * Естественная суша не перестраивается.
     */
    private static void appendIslandShorelineColumns(
            BuildSession session
    ) {

        ServerLevel level =
                session.level;

        int seaLevel =
                level.getSeaLevel();

        int minimumIslandY =
                Math.max(
                        level.getMinY() + 4,
                        seaLevel - 12
                );

        int radiusX = 94;
        int radiusZ = 90;

        for (int x = CENTER_X - radiusX;
             x <= CENTER_X + radiusX;
             x++) {

            for (int z = CENTER_Z - radiusZ;
                 z <= CENTER_Z + radiusZ;
                 z++) {

                /*
                 * Основная площадка уже добавлена.
                 */
                if (x >= PAD_MIN_X
                        && x <= PAD_MAX_X
                        && z >= PAD_MIN_Z
                        && z <= PAD_MAX_Z) {

                    continue;
                }

                double dx =
                        (x - CENTER_X) / (double) radiusX;

                double dz =
                        (z - CENTER_Z) / (double) radiusZ;

                double radial =
                        Math.sqrt(dx * dx + dz * dz);

                if (radial > 1.0D) {
                    continue;
                }

                int surfaceY =
                        level.getHeight(
                                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                x,
                                z
                        );

                BlockPos surfacePosition =
                        new BlockPos(
                                x,
                                Math.max(
                                        level.getMinY(),
                                        surfaceY - 1
                                ),
                                z
                        );

                /*
                 * Берег формируется только в существующей воде.
                 */
                if (!level.getFluidState(surfacePosition)
                        .is(FluidTags.WATER)) {

                    continue;
                }

                /*
                 * Понижение начинается ближе к внешней границе.
                 * Это сохраняет больше места для домов и дорог.
                 */
                double slopeProgress =
                        Math.clamp(
                                (radial - 0.72D) / 0.28D,
                                0.0D,
                                1.0D
                        );

                int targetY =
                        (int) Math.round(
                                session.baseY
                                        + (minimumIslandY - session.baseY)
                                        * slopeProgress
                        );

                targetY =
                        Math.max(
                                minimumIslandY,
                                Math.min(
                                        session.baseY,
                                        targetY
                                )
                        );

                session.columns.add(
                        new ColumnCoordinate(
                                x,
                                z,
                                targetY,
                                true
                        )
                );
            }
        }
    }

    /**
     * Выбирает медианную высоту поверхности.
     *
     * Медиана защищает от одиночных деревьев,
     * небольших возвышенностей и низин.
     */
    private static int calculateBaseY(
            ServerLevel level
    ) {

        int[] offsets = {
                -40,
                -24,
                -8,
                8,
                24,
                40
        };

        int[] heights =
                new int[offsets.length * offsets.length];

        int index = 0;

        for (int offsetX : offsets) {

            for (int offsetZ : offsets) {

                int x =
                        CENTER_X + offsetX;

                int z =
                        CENTER_Z + offsetZ;

                heights[index++] =
                        level.getHeight(
                                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                x,
                                z
                        ) - 1;
            }
        }

        Arrays.sort(heights);

        int median =
                heights[heights.length / 2];

        int minimum =
                level.getMinY() + 8;

        int maximum =
                Math.min(
                        112,
                        level.getMaxY() - MIN_CLEAR_ABOVE - 8
                );

        return Math.max(
                minimum,
                Math.min(maximum, median)
        );
    }

    /**
     * Постепенно выравнивает площадку и берег.
     */
    private static void flattenSurface(
            BuildSession session
    ) {

        int end =
                Math.min(
                        session.columnIndex + COLUMNS_PER_TICK,
                        session.columns.size()
                );

        for (; session.columnIndex < end;
             session.columnIndex++) {

            ColumnCoordinate column =
                    session.columns.get(
                            session.columnIndex
                    );

            flattenColumn(
                    session.level,
                    column.x(),
                    column.z(),
                    column.targetY(),
                    column.waterColumn()
            );
        }

        if (session.columnIndex >= session.columns.size()) {

            startLandscapeConstruction(session);
        }
    }

    /**
     * Выравнивает одну вертикальную колонку.
     */
    private static void flattenColumn(
            ServerLevel level,
            int x,
            int z,
            int targetY,
            boolean waterColumn
    ) {

        int naturalSurfaceY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        x,
                        z
                );

        int naturalTopY =
                naturalSurfaceY - 1;

        /*
         * Если верхний естественный блок является жидкостью,
         * его тоже нужно заменить основанием острова.
         */
        boolean naturalTopIsFluid =
                !level.getFluidState(
                        new BlockPos(
                                x,
                                Math.max(
                                        level.getMinY(),
                                        naturalTopY
                                ),
                                z
                        )
                ).isEmpty();

        /*
         * Если поверхность ниже уровня площадки,
         * строим каменное основание и земляной верх.
         */
        if (naturalTopY < targetY - 1) {

            int fillStart =
                    naturalTopIsFluid
                            ? naturalTopY
                            : naturalTopY + 1;

            fillStart =
                    Math.max(
                            fillStart,
                            level.getMinY() + 1
                    );

            int stoneEnd =
                    targetY - 4;

            for (int y = fillStart;
                 y <= stoneEnd;
                 y++) {

                setBlockIfDifferent(
                        level,
                        new BlockPos(x, y, z),
                        Blocks.STONE.defaultBlockState()
                );
            }

            int dirtStart =
                    Math.max(
                            fillStart,
                            targetY - 3
                    );

            for (int y = dirtStart;
                 y < targetY;
                 y++) {

                setBlockIfDifferent(
                        level,
                        new BlockPos(x, y, z),
                        Blocks.DIRT.defaultBlockState()
                );
            }
        }

        /*
         * Убираем воду, деревья, камни и другие блоки
         * выше целевой поверхности.
         */
        int clearTop =
                Math.max(
                        targetY + MIN_CLEAR_ABOVE,
                        naturalSurfaceY + 16
                );

        clearTop =
                Math.min(
                        clearTop,
                        level.getMaxY() - 1
                );

        for (int y = targetY + 1;
             y <= clearTop;
             y++) {

            BlockPos position =
                    new BlockPos(x, y, z);

            if (!level.getBlockState(position).isAir()) {

                level.setBlock(
                        position,
                        Blocks.AIR.defaultBlockState(),
                        3
                );
            }
        }

        /*
         * Подводная часть берега:
         * песчаное или гравийное дно и восстановление воды.
         */
        if (waterColumn
                && targetY < level.getSeaLevel()) {

            BlockState bottomState =
                    targetY < level.getSeaLevel() - 5
                            ? Blocks.GRAVEL.defaultBlockState()
                            : Blocks.SAND.defaultBlockState();

            setBlockIfDifferent(
                    level,
                    new BlockPos(x, targetY, z),
                    bottomState
            );

            for (int y = targetY + 1;
                 y <= level.getSeaLevel();
                 y++) {

                setBlockIfDifferent(
                        level,
                        new BlockPos(x, y, z),
                        Blocks.WATER.defaultBlockState()
                );
            }

            return;
        }

        /*
         * Верх острова или обычная площадка.
         */
        setBlockIfDifferent(
                level,
                new BlockPos(x, targetY, z),
                Blocks.GRASS_BLOCK.defaultBlockState()
        );
    }

    private static void setBlockIfDifferent(
            ServerLevel level,
            BlockPos position,
            BlockState state
    ) {

        if (!level.getBlockState(position).equals(state)) {

            level.setBlock(
                    position,
                    state,
                    3
            );
        }
    }

    /**
     * Запускает функции строительства из точки
     * с координатами центра и реальной высотой поверхности.
     */
    private static void startLandscapeConstruction(
            BuildSession session
    ) {

        MinecraftServer server =
                session.level.getServer();

        var function =
                server.getFunctions()
                        .get(BUILD_FUNCTION);

        if (function.isEmpty()) {

            failSession(
                    session,
                    "Функция build_landscape не найдена."
            );

            return;
        }

        var source =
                server.createCommandSourceStack()
                        .withLevel(session.level)
                        .withPosition(
                                new Vec3(
                                        CENTER_X,
                                        session.baseY,
                                        CENTER_Z
                                )
                        )
                        .withPermission(
                                PermissionSet.ALL_PERMISSIONS
                        );

        /*
         * Все функции строительства получают
         * один и тот же контекст относительных координат.
         */
        server.getFunctions().execute(
                function.get(),
                source
        );

        session.stage =
                Stage.WAITING_FOR_LAYOUT;

        session.layoutDeadlineNanos =
                System.nanoTime()
                        + LAYOUT_TIMEOUT_NANOS;

        OneBlockPlus.LOGGER.info(
                "Cinematic settlement construction started at {}, {}, {}. Island mode: {}.",
                CENTER_X,
                session.baseY,
                CENTER_Z,
                session.islandMode
        );
    }

    /**
     * Проверяет контрольный блок завершения строительства.
     */
    private static void waitForLayout(
            BuildSession session
    ) {

        boolean layoutReady =
                session.level.getBlockState(
                        session.layoutReadyPos
                ).is(Blocks.STRUCTURE_VOID);

        if (layoutReady) {

            completeSession(session);

            return;
        }

        if (System.nanoTime()
                >= session.layoutDeadlineNanos) {

            failSession(
                    session,
                    "Деревня не завершила строительство. Проверь функции build_village, build_gardens, build_meadow, build_life и build_details."
            );
        }
    }

    /**
     * Строительство полностью завершено.
     */
    private static void completeSession(
            BuildSession session
    ) {

        if (session.stage == Stage.COMPLETE) {
            return;
        }

        session.stage =
                Stage.COMPLETE;

        ServerPlayer player =
                session.level.getServer()
                        .getPlayerList()
                        .getPlayer(
                                session.playerId
                        );

        if (player != null) {

            player.sendSystemMessage(
                    Component.literal(
                            session.islandMode
                                    ? "One Block+: остров и деревня готовы. Камера готова."
                                    : "One Block+: деревня построена на поверхности. Камера готова."
                    )
            );
        }

        OneBlockPlus.LOGGER.info(
                "Cinematic settlement is ready at surface Y={}. Island mode: {}. Starting camera.",
                session.baseY,
                session.islandMode
        );

        notifyCompletion(
                session,
                true
        );
    }

    /**
     * Завершает подготовку с ошибкой.
     */
    private static void failSession(
            BuildSession session,
            String message
    ) {

        if (session.stage == Stage.FAILED
                || session.stage == Stage.COMPLETE) {

            return;
        }

        session.stage =
                Stage.FAILED;

        ServerPlayer player =
                session.level.getServer()
                        .getPlayerList()
                        .getPlayer(
                                session.playerId
                        );

        if (player != null) {

            player.sendSystemMessage(
                    Component.literal(
                            "One Block+: " + message
                    )
            );
        }

        OneBlockPlus.LOGGER.error(
                "Cinematic scene preparation failed: {}",
                message
        );

        notifyCompletion(
                session,
                false
        );
    }

    private static void notifyCompletion(
            BuildSession session,
            boolean success
    ) {

        if (session.completion != null) {
            session.completion.accept(success);
        }
    }

    /**
     * Вызывается после окончания кат-сцены.
     */
    public static void finish(
            ServerLevel level
    ) {

        BuildSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session == null) {
            return;
        }

        releaseChunks(session);

        OneBlockPlus.LOGGER.info(
                "Cinematic terrain chunks released."
        );
    }

    /**
     * Освобождает все ранее принудительно загруженные чанки.
     */
    private static void releaseChunks(
            BuildSession session
    ) {

        for (ChunkCoordinate chunk : session.chunks) {

            session.level.setChunkForced(
                    chunk.x(),
                    chunk.z(),
                    false
            );
        }
    }
}