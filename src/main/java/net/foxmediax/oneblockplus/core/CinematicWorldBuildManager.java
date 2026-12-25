package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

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
     * Радиус загружаемой области.
     *
     * Он покрывает западную и южную стороны деревни,
     * восточную точку обзора и переход к последнему блоку.
     */
    private static final int CHUNK_LOAD_RADIUS = 88;

    /*
     * Контрольный блок ставится последней командой
     * build_details.mcfunction.
     *
     * До его появления макет считается незавершённым.
     */
    private static final BlockPos LAYOUT_READY_POS =
            new BlockPos(
                    70,
                    300,
                    86
            );

    /*
     * Максимальное время ожидания завершения строительства.
     */
    private static final long LAYOUT_TIMEOUT_NANOS =
            30_000_000_000L;

    /*
     * Количество чанков, загружаемых за один тик.
     */
    private static final int CHUNKS_PER_TICK = 16;

    private static final Map<ResourceKey<Level>, BuildSession> SESSIONS =
            new HashMap<>();

    private static boolean registered;

    private CinematicWorldBuildManager() {
    }

    private enum Stage {

        LOADING_CHUNKS,

        WAITING_FOR_LAYOUT,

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

        private final Consumer<Boolean> completion;

        private final List<ChunkCoordinate> chunks =
                new ArrayList<>();

        private Stage stage =
                Stage.LOADING_CHUNKS;

        private int chunkIndex;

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
                "Cinematic fixed world build manager registered."
        );
    }

    /**
     * Начинает подготовку кинематографического измерения.
     *
     * Загружает всю область маршрута и ждёт,
     * пока функции построения поставят контрольный блок.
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
             * Принудительно загружаем область камеры.
             *
             * Сами чанки будут физически загружаться
             * постепенно в серверном обработчике.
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
                        "One Block+: загружаем область фиксированной деревни..."
                )
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic fixed layout preparation started for {}. Chunks: {}.",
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
             * Сессии с ошибкой освобождают загруженные чанки.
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

                    case WAITING_FOR_LAYOUT ->
                            waitForLayout(session);

                    case COMPLETE -> {
                        /*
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
                        "Cinematic fixed layout preparation failed.",
                        exception
                );

                failSession(
                        session,
                        "Ошибка при подготовке фиксированной деревни. Подробности находятся в latest.log."
                );
            }
        }
    }

    /**
     * Постепенно загружает чанки территории кат-сцены.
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

            session.level.getChunkAt(position);
        }

        if (session.chunkIndex >= session.chunks.size()) {

            session.stage =
                    Stage.WAITING_FOR_LAYOUT;

            session.layoutDeadlineNanos =
                    System.nanoTime()
                            + LAYOUT_TIMEOUT_NANOS;

            OneBlockPlus.LOGGER.info(
                    "Cinematic chunks loaded. Waiting for fixed village construction."
            );
        }
    }

    /**
     * Проверяет, завершилось ли строительство макета.
     */
    private static void waitForLayout(
            BuildSession session
    ) {

        boolean layoutReady =
                session.level.getBlockState(
                        LAYOUT_READY_POS
                ).is(Blocks.STRUCTURE_VOID);

        if (layoutReady) {

            completeSession(session);

            return;
        }

        if (System.nanoTime()
                >= session.layoutDeadlineNanos) {

            failSession(
                    session,
                    "Фиксированная деревня не завершила строительство за отведённое время. Проверь цепочку функций build_landscape → build_village → build_gardens → build_meadow → build_life → build_details."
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
                            "One Block+: фиксированная деревня полностью построена. Камера готова."
                    )
            );
        }

        OneBlockPlus.LOGGER.info(
                "Fixed cinematic village is ready. Starting camera."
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

        /*
         * Callback хранится в final-поле.
         * stage гарантирует однократное выполнение.
         */
        completion.accept(success);
    }

    /**
     * Завершает сцену и освобождает загруженные чанки.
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
                "Cinematic fixed layout finished. Forced chunks released."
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