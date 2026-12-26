package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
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

    private static final int CHUNK_LOAD_RADIUS = 88;
    private static final int CHUNKS_PER_TICK = 16;

    /*
     * Границы ровной площадки.
     *
     * Они покрывают все дома, ферму, пасеку,
     * парк и основную часть дорог.
     */
    private static final int PAD_MIN_X = -64;
    private static final int PAD_MAX_X = 47;

    private static final int PAD_MIN_Z = -48;
    private static final int PAD_MAX_Z = 47;

    /*
     * Сколько столбцов площадки обрабатывается за тик.
     */
    private static final int COLUMNS_PER_TICK = 96;

    /*
     * Максимальная высота очистки над площадкой.
     * Если естественная поверхность выше, очистка
     * расширяется до поверхности + 16 блоков.
     */
    private static final int MIN_CLEAR_ABOVE = 48;

    /*
     * Смещение контрольного блока относительно
     * точки, из которой запускаются функции строительства.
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

    private static final Map<ResourceKey<Level>, BuildSession> SESSIONS =
            new HashMap<>();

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
            int z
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
                            "One Block+: катсцена должна запускаться в cinematic_world."
                    )
            );

            return false;
        }

        ServerLevel level =
                (ServerLevel) player.level();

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
     * Серверный цикл.
     */
    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<ResourceKey<Level>, BuildSession>> iterator =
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
                        // Чанки остаются загруженными до окончания кат-сцены.
                    }

                    case FAILED -> {
                        // Освобождение чанков произойдёт на следующем тике.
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
     * Вычисляет уровень площадки и формирует список столбцов.
     */
    private static void prepareSurface(
            BuildSession session
    ) {

        session.baseY =
                calculateBaseY(
                        session.level
                );

        session.layoutReadyPos =
                new BlockPos(
                        CENTER_X + MARKER_X_OFFSET,
                        session.baseY + MARKER_Y_OFFSET,
                        CENTER_Z + MARKER_Z_OFFSET
                );

        /*
         * Удаляем контрольный маркер старой сборки,
         * если он остался в сохранённом измерении.
         */
        session.level.setBlock(
                session.layoutReadyPos,
                Blocks.AIR.defaultBlockState(),
                3
        );

        session.columns.clear();

        for (int x = PAD_MIN_X; x <= PAD_MAX_X; x++) {

            for (int z = PAD_MIN_Z; z <= PAD_MAX_Z; z++) {

                session.columns.add(
                        new ColumnCoordinate(x, z)
                );
            }
        }

        session.columnIndex = 0;

        session.stage =
                Stage.FLATTENING_SURFACE;

        OneBlockPlus.LOGGER.info(
                "Cinematic settlement surface selected at Y={}. Columns: {}.",
                session.baseY,
                session.columns.size()
        );

        ServerPlayer player =
                session.level.getServer()
                        .getPlayerList()
                        .getPlayer(session.playerId);

        if (player != null) {

            player.sendSystemMessage(
                    Component.literal(
                            "One Block+: выравниваем площадку на естественной высоте Y="
                                    + session.baseY
                    )
            );
        }
    }

    /**
     * Выбирает медианную высоту поверхности.
     *
     * Благодаря медиане одиночные деревья и небольшие
     * выступы рельефа не смещают всю площадку.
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
     * Постепенно выравнивает площадку.
     *
     * Естественный рельеф за пределами площадки
     * не затрагивается.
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
                    session.baseY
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
            int baseY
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
         * Если естественная земля ниже площадки,
         * заполняем недостающую высоту камнем и землёй.
         */
        if (naturalTopY < baseY - 1) {

            int stoneStart =
                    naturalTopY + 1;

            int stoneEnd =
                    baseY - 4;

            for (int y = stoneStart;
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
                            naturalTopY + 1,
                            baseY - 3
                    );

            for (int y = dirtStart;
                 y < baseY;
                 y++) {

                setBlockIfDifferent(
                        level,
                        new BlockPos(x, y, z),
                        Blocks.DIRT.defaultBlockState()
                );
            }
        }

        /*
         * Удаляем деревья, воду, камни и другие
         * блоки над уровнем будущей площадки.
         */
        int clearTop =
                Math.max(
                        baseY + MIN_CLEAR_ABOVE,
                        naturalSurfaceY + 16
                );

        clearTop =
                Math.min(
                        clearTop,
                        level.getMaxY() - 1
                );

        for (int y = baseY + 1;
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
         * Верхний слой всегда травяной.
         */
        setBlockIfDifferent(
                level,
                new BlockPos(x, baseY, z),
                Blocks.GRASS_BLOCK.defaultBlockState()
        );
    }

    private static void setBlockIfDifferent(
            ServerLevel level,
            BlockPos position,
            net.minecraft.world.level.block.state.BlockState state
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
         * Все команды с относительными координатами
         * теперь строят деревню относительно этой точки.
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
                "Cinematic settlement construction started at {}, {}, {}.",
                CENTER_X,
                session.baseY,
                CENTER_Z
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
                            "One Block+: деревня построена на поверхности. Камера готова."
                    )
            );
        }

        OneBlockPlus.LOGGER.info(
                "Cinematic village is ready at surface Y={}. Starting camera.",
                session.baseY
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