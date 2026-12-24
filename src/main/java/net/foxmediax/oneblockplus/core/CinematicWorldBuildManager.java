package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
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
     * Радиус принудительной загрузки территории.
     */
    private static final int CHUNK_LOAD_RADIUS = 88;

    /*
     * Область, в которой проверяется наличие деревни
     * вдоль маршрута камеры.
     */
    private static final int CAMERA_FRAME_RADIUS = 64;

    private static final int SCAN_WIDTH =
            CAMERA_FRAME_RADIUS * 2 + 1;

    private static final int TOTAL_COLUMNS =
            SCAN_WIDTH * SCAN_WIDTH;

    /*
     * Проверяем постройки над поверхностью земли.
     */
    private static final int MAX_BUILDING_HEIGHT = 42;

    private static final int GROUND_SCAN_DEPTH = 3;

    /*
     * Минимальное количество деревянных блоков,
     * необходимое для подтверждения наличия деревни.
     */
    private static final int MIN_VILLAGE_PLANKS = 35;

    /*
     * Количество чанков, загружаемых за один тик.
     */
    private static final int CHUNKS_PER_TICK = 16;

    /*
     * Количество колонок, проверяемых за один тик.
     */
    private static final int COLUMNS_PER_TICK = 1200;

    /*
     * Даём серверу закончить размещение структуры
     * до повторной проверки.
     */
    private static final long VILLAGE_GENERATION_DELAY_NANOS =
            1_500_000_000L;

    private static final Map<ResourceKey<Level>, BuildSession> SESSIONS =
            new HashMap<>();

    private static boolean registered;

    private CinematicWorldBuildManager() {
    }

    private enum Stage {

        LOADING_CHUNKS,

        SCANNING,

        WAITING_FOR_VILLAGE,

        COMPLETE,

        FAILED
    }

    private record ChunkCoordinate(
            int x,
            int z
    ) {
    }

    private static final class BuildSession {

        private final ServerLevel level;

        private final UUID playerId;

        private Consumer<Boolean> completion;

        private final List<ChunkCoordinate> chunks =
                new ArrayList<>();

        private Stage stage =
                Stage.LOADING_CHUNKS;

        private int chunkIndex;

        private int columnIndex;

        private int villagePlankCount;

        private int generationAttempts;

        private long retryAtNanos;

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
                "Cinematic world build manager registered."
        );
    }

    /**
     * Начинает подготовку мира.
     *
     * Никакие блоки не удаляются и не устанавливаются
     * анимированно. Обычная генерация Minecraft сохраняется.
     *
     * Камера запускается только после подтверждения наличия деревни.
     */
    public static boolean begin(
            ServerPlayer player,
            Consumer<Boolean> completion
    ) {

        ServerLevel level =
                (ServerLevel) player.level();

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            player.sendSystemMessage(
                    Component.literal(
                            "One Block+: катсцена должна запускаться в cinematic_world."
                    )
            );

            return false;
        }

        ResourceKey<Level> dimension =
                level.dimension();

        if (SESSIONS.containsKey(dimension)) {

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

            /*
             * Загружаем территорию маршрута камеры.
             * Существующие блоки не изменяются.
             */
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
                dimension,
                session
        );

        player.sendSystemMessage(
                Component.literal(
                        "One Block+: проверяем территорию и наличие деревни..."
                )
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic world preparation started for {}. Chunks: {}.",
                player.getName().getString(),
                session.chunks.size()
        );

        return true;
    }

    /**
     * Серверный цикл подготовки.
     */
    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<ResourceKey<Level>, BuildSession>> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            BuildSession session =
                    iterator.next().getValue();

            /*
             * Завершённые и неудачные сессии.
             */
            if (session.stage == Stage.FAILED) {

                releaseChunks(session);

                iterator.remove();

                continue;
            }

            try {

                switch (session.stage) {

                    case LOADING_CHUNKS ->
                            loadChunks(session);

                    case SCANNING ->
                            scanVillage(session);

                    case WAITING_FOR_VILLAGE -> {

                        if (System.nanoTime()
                                >= session.retryAtNanos) {

                            session.columnIndex = 0;

                            session.villagePlankCount = 0;

                            session.stage = Stage.SCANNING;
                        }
                    }

                    case COMPLETE -> {
                        /*
                         * Ничего не перестраиваем.
                         * Чанки остаются загруженными
                         * до завершения движения камеры.
                         */
                    }

                    case FAILED -> {
                        // Обрабатывается в начале следующего тика.
                    }
                }

            } catch (RuntimeException exception) {

                OneBlockPlus.LOGGER.error(
                        "Cinematic village inspection failed.",
                        exception
                );

                failSession(
                        session,
                        "Ошибка при проверке или генерации деревни. Подробности находятся в latest.log."
                );
            }
        }
    }

    /**
     * Загружает чанки территории катсцены.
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
                            64,
                            chunk.z() * 16 + 8
                    );

            /*
             * Чанк полностью загружается штатными средствами.
             * Генерация рельефа выполняется Minecraft.
             */
            session.level.getChunkAt(position);
        }

        if (session.chunkIndex >= session.chunks.size()) {

            session.stage = Stage.SCANNING;

            session.columnIndex = 0;

            session.villagePlankCount = 0;

            OneBlockPlus.LOGGER.info(
                    "Cinematic chunks loaded. Inspecting camera area."
            );
        }
    }

    /**
     * Проверяет, присутствует ли деревня в области маршрута камеры.
     */
    private static void scanVillage(
            BuildSession session
    ) {

        int end =
                Math.min(
                        session.columnIndex + COLUMNS_PER_TICK,
                        TOTAL_COLUMNS
                );

        for (; session.columnIndex < end;
             session.columnIndex++) {

            int localX =
                    session.columnIndex % SCAN_WIDTH;

            int localZ =
                    session.columnIndex / SCAN_WIDTH;

            int x =
                    CENTER_X - CAMERA_FRAME_RADIUS + localX;

            int z =
                    CENTER_Z - CAMERA_FRAME_RADIUS + localZ;

            /*
             * Используем высоту естественного рельефа.
             * Она не должна зависеть от крыш домов.
             */
            int groundY =
                    session.level.getHeight(
                            Heightmap.Types.OCEAN_FLOOR_WG,
                            x,
                            z
                    ) - 1;

            int minY =
                    Math.max(
                            session.level.getMinY(),
                            groundY - GROUND_SCAN_DEPTH
                    );

            int maxY =
                    groundY + MAX_BUILDING_HEIGHT;

            /*
             * Ищем деревянные блоки стандартных построек.
             */
            for (int y = minY; y <= maxY; y++) {

                BlockPos position =
                        new BlockPos(
                                x,
                                y,
                                z
                        );

                if (session.level.getBlockState(position)
                        .is(BlockTags.PLANKS)) {

                    session.villagePlankCount++;

                    /*
                     * Достаточное количество блоков
                     * подтверждает наличие деревянной постройки.
                     */
                    if (session.villagePlankCount
                            >= MIN_VILLAGE_PLANKS) {

                        completeSession(session);

                        return;
                    }
                }
            }
        }

        /*
         * Закончили сканирование всей области,
         * но деревню не обнаружили.
         */
        if (session.columnIndex >= TOTAL_COLUMNS) {

            handleMissingVillage(session);
        }
    }

    /**
     * Если деревня отсутствует, создаёт настоящую
     * равнинную деревню Minecraft.
     */
    private static void handleMissingVillage(
            BuildSession session
    ) {

        if (session.generationAttempts == 0) {

            session.generationAttempts++;

            OneBlockPlus.LOGGER.warn(
                    "No village detected in camera frame. Generating vanilla plains village."
            );

            /*
             * Это одна команда генерации всей структуры.
             *
             * Minecraft сам создаёт дома, дороги,
             * фонари, фермы и остальные элементы.
             *
             * Никакого последующего удаления или
             * поблочного восстановления не выполняется.
             */
            placeVanillaVillage(session);

            session.retryAtNanos =
                    System.nanoTime()
                            + VILLAGE_GENERATION_DELAY_NANOS;

            session.stage =
                    Stage.WAITING_FOR_VILLAGE;

            return;
        }

        /*
         * Повторное сканирование уже выполнено.
         * Если деревня отсутствует, пустую катсцену
         * запускать нельзя.
         */
        failSession(
                session,
                "Деревня не найдена после генерации. Катсцена остановлена, чтобы камера не показывала пустую местность."
        );
    }

    /**
     * Размещает стандартную деревню Minecraft целиком.
     */
    private static void placeVanillaVillage(
            BuildSession session
    ) {

        String command =
                "place structure minecraft:village_plains "
                        + CENTER_X
                        + " 64 "
                        + CENTER_Z;

        var server =
                session.level.getServer();

        var source =
                server.createCommandSourceStack()
                        .withLevel(session.level)
                        .withPosition(
                                new Vec3(
                                        CENTER_X,
                                        64.0D,
                                        CENTER_Z
                                )
                        )
                        .withPermission(
                                PermissionSet.ALL_PERMISSIONS
                        );

        server.getCommands().performPrefixedCommand(
                source,
                command
        );

        OneBlockPlus.LOGGER.info(
                "Vanilla village placement command executed at {}, 64, {}.",
                CENTER_X,
                CENTER_Z
        );
    }

    /**
     * Успешная проверка деревни.
     *
     * Существующие блоки остаются в исходном состоянии.
     */
    private static void completeSession(
            BuildSession session
    ) {

        if (session.stage == Stage.COMPLETE) {
            return;
        }

        session.stage = Stage.COMPLETE;

        ServerPlayer player =
                session.level.getServer()
                        .getPlayerList()
                        .getPlayer(
                                session.playerId
                        );

        if (player != null) {

            player.sendSystemMessage(
                    Component.literal(
                            "One Block+: деревня обнаружена. Вступительная сцена готова."
                    )
            );
        }

        OneBlockPlus.LOGGER.info(
                "Village verified in camera area. Found {} plank blocks. Starting cinematic camera.",
                session.villagePlankCount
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

        session.stage = Stage.FAILED;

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

    /**
     * Вызывает callback только один раз.
     */
    private static void notifyCompletion(
            BuildSession session,
            boolean success
    ) {

        Consumer<Boolean> completion =
                session.completion;

        if (completion == null) {
            return;
        }

        session.completion = null;

        completion.accept(success);
    }

    /**
     * Завершает сцену и освобождает загруженные чанки.
     *
     * Вызывается после окончания движения камеры.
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
                "Cinematic scene finished. Forced chunks released."
        );
    }

    /**
     * Освобождает все чанки, загруженные менеджером.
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