package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.Comparator;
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
     * Радиус территории, которая будет проявляться
     * во время вступительной сцены.
     */
    private static final int SCENE_RADIUS = 88;

    private static final int MIN_X =
            CENTER_X - SCENE_RADIUS;

    private static final int MAX_X =
            CENTER_X + SCENE_RADIUS;

    private static final int MIN_Z =
            CENTER_Z - SCENE_RADIUS;

    private static final int MAX_Z =
            CENTER_Z + SCENE_RADIUS;

    private static final int WIDTH =
            MAX_X - MIN_X + 1;

    private static final int TOTAL_COLUMNS =
            WIDTH * WIDTH;

    /*
     * Проверяется именно центральная область,
     * на которую направлена камера.
     */
    private static final int CAMERA_FRAME_RADIUS = 52;

    /*
     * Четыре слоя видимой поверхности земли.
     */
    private static final int GROUND_DEPTH = 4;

    /*
     * Максимальная высота сбора построек,
     * деревьев и растительности.
     */
    private static final int MAX_CAPTURE_HEIGHT = 30;

    /*
     * Минимальное количество досок в кадре,
     * чтобы считать деревню присутствующей.
     */
    private static final int MIN_VILLAGE_PLANKS = 35;

    /*
     * Производительность обработки.
     */
    private static final int CHUNKS_PER_TICK = 16;

    private static final int COLUMNS_PER_TICK = 700;

    private static final int CLEAR_BLOCKS_PER_TICK = 2500;

    private static final int BUILD_BLOCKS_PER_TICK = 260;

    /*
     * Интервалы визуальных эффектов.
     */
    private static final int BLOCK_PARTICLE_INTERVAL = 16;

    private static final int LIGHT_PARTICLE_INTERVAL = 75;

    private static final Map<ResourceKey<Level>, BuildSession> SESSIONS =
            new HashMap<>();

    private static boolean registered;

    private CinematicWorldBuildManager() {
    }

    private enum Stage {

        LOADING_CHUNKS,

        SCANNING,

        CLEARING,

        BUILDING_TERRAIN,

        BUILDING_VILLAGE,

        COMPLETE
    }

    private record ChunkCoordinate(
            int x,
            int z
    ) {
    }

    private record BlockPlacement(
            BlockPos position,
            BlockState state
    ) {
    }

    private static final class BuildSession {

        private final ServerLevel level;

        private final UUID playerId;

        private Consumer<Boolean> completion;

        private final List<ChunkCoordinate> chunks =
                new ArrayList<>();

        private final int[] groundHeights =
                new int[TOTAL_COLUMNS];

        private final boolean[] heightCaptured =
                new boolean[TOTAL_COLUMNS];

        private final List<BlockPlacement> terrainBlocks =
                new ArrayList<>();

        private final List<BlockPlacement> villageBlocks =
                new ArrayList<>();

        private Stage stage =
                Stage.LOADING_CHUNKS;

        private int chunkIndex;

        private int columnIndex;

        private int generationAttempts;

        private int villagePlankCount;

        private int clearIndex;

        private int terrainIndex;

        private int villageIndex;

        private int placedBlocks;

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
     * Регистрирует серверный обработчик построения.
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
     * Запускает подготовку сцены.
     *
     * Завершение подготовки вызывает callback.
     * Камеру следует создавать именно в нём.
     */
    public static boolean begin(
            ServerPlayer player,
            Consumer<Boolean> completion
    ) {

        ServerLevel level =
                (ServerLevel) player.level();

        ResourceKey<Level> dimension =
                level.dimension();

        if (SESSIONS.containsKey(dimension)) {

            OneBlockPlus.LOGGER.warn(
                    "Cinematic world build is already active."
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
                Math.floorDiv(MIN_X, 16);

        int maxChunkX =
                Math.floorDiv(MAX_X, 16);

        int minChunkZ =
                Math.floorDiv(MIN_Z, 16);

        int maxChunkZ =
                Math.floorDiv(MAX_Z, 16);

        /*
         * Принудительно загружаем все чанки
         * в пределах будущей сцены.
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

        SESSIONS.put(
                dimension,
                session
        );

        player.sendSystemMessage(
                Component.literal(
                        "One Block+: подготовка мира вступительной сцены..."
                )
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic scene preparation started for {}. Chunks: {}.",
                player.getName().getString(),
                session.chunks.size()
        );

        return true;
    }

    /**
     * Серверный цикл обработки всех активных сцен.
     */
    private static void tick(
            net.minecraft.server.MinecraftServer server
    ) {

        Iterator<Map.Entry<ResourceKey<Level>, BuildSession>> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            BuildSession session =
                    iterator.next().getValue();

            try {

                switch (session.stage) {

                    case LOADING_CHUNKS ->
                            loadChunks(session);

                    case SCANNING ->
                            scanBlocks(session);

                    case CLEARING ->
                            clearBlocks(session);

                    case BUILDING_TERRAIN ->
                            buildTerrain(session);

                    case BUILDING_VILLAGE ->
                            buildVillage(session);

                    case COMPLETE -> {
                        // Ждём завершения камеры.
                    }
                }

            } catch (RuntimeException exception) {

                OneBlockPlus.LOGGER.error(
                        "Cinematic world building failed.",
                        exception
                );

                releaseChunks(session);

                iterator.remove();

                notifyCompletion(
                        session,
                        false
                );
            }
        }
    }

    /**
     * Постепенно загружает территорию сцены.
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
             * Принудительно создаём или загружаем чанк.
             */
            session.level.getChunkAt(position);
        }

        if (session.chunkIndex >= session.chunks.size()) {

            session.stage = Stage.SCANNING;

            OneBlockPlus.LOGGER.info(
                    "Cinematic terrain chunks loaded. Starting camera-frame inspection."
            );
        }
    }

    /**
     * Сканирует видимую поверхность и постройки.
     */
    private static void scanBlocks(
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
                    session.columnIndex % WIDTH;

            int localZ =
                    session.columnIndex / WIDTH;

            int x =
                    MIN_X + localX;

            int z =
                    MIN_Z + localZ;

            int groundY;

            /*
             * Высоту естественного рельефа сохраняем
             * только при первом проходе.
             *
             * После размещения домов повторное сканирование
             * не должно считать крыши уровнем земли.
             */
            if (!session.heightCaptured[session.columnIndex]) {

                groundY =
                        session.level.getHeight(
                                Heightmap.Types.OCEAN_FLOOR_WG,
                                x,
                                z
                        ) - 1;

                groundY = Math.max(
                        session.level.getMinBuildHeight() + 1,
                        groundY
                );

                session.groundHeights[session.columnIndex] =
                        groundY;

                session.heightCaptured[session.columnIndex] =
                        true;

            } else {

                groundY =
                        session.groundHeights[session.columnIndex];
            }

            /*
             * Сохраняем нижние слои видимой земли.
             */
            int firstGroundY =
                    groundY - GROUND_DEPTH + 1;

            for (int y = firstGroundY;
                 y <= groundY;
                 y++) {

                collectBlock(
                        session,
                        x,
                        y,
                        z,
                        true
                );
            }

            /*
             * Сохраняем всё, что находится над поверхностью:
             * дома, деревья, траву, листья и декоративные блоки.
             */
            for (int y = groundY + 1;
                 y <= groundY + MAX_CAPTURE_HEIGHT;
                 y++) {

                collectBlock(
                        session,
                        x,
                        y,
                        z,
                        false
                );
            }
        }

        if (session.columnIndex >= TOTAL_COLUMNS) {
            finishScan(session);
        }
    }

    /**
     * Сохраняет блок и проверяет его принадлежность к деревне.
     */
    private static void collectBlock(
            BuildSession session,
            int x,
            int y,
            int z,
            boolean terrain
    ) {

        BlockPos position =
                new BlockPos(x, y, z);

        BlockState state =
                session.level.getBlockState(position);

        if (state.isAir()) {
            return;
        }

        /*
         * Блоки-сущности не перемещаем:
         * это позволяет не потерять содержимое контейнеров.
         */
        if (session.level.getBlockEntity(position) != null) {
            return;
        }

        /*
         * Проверка: есть ли постройки в зоне,
         * на которую направлена камера.
         */
        if (Math.abs(x - CENTER_X) <= CAMERA_FRAME_RADIUS
                && Math.abs(z - CENTER_Z) <= CAMERA_FRAME_RADIUS
                && state.is(BlockTags.PLANKS)) {

            session.villagePlankCount++;
        }

        BlockPlacement placement =
                new BlockPlacement(
                        position,
                        state
                );

        if (terrain) {

            session.terrainBlocks.add(
                    placement
            );

        } else {

            session.villageBlocks.add(
                    placement
            );
        }
    }

    /**
     * Проверяет, присутствует ли деревня в области кадра.
     *
     * Если её нет, сначала пытается разместить
     * полноценную структуру minecraft:village_plains.
     * Затем, при необходимости, использует ванильные шаблоны домов.
     */
    private static void finishScan(
            BuildSession session
    ) {

        if (isVillageInCameraFrame(session)) {

            OneBlockPlus.LOGGER.info(
                    "Camera-frame check passed: {} village plank blocks found.",
                    session.villagePlankCount
            );

            prepareAnimation(session);

            return;
        }

        if (session.generationAttempts == 0) {

            session.generationAttempts = 1;

            OneBlockPlus.LOGGER.warn(
                    "No village detected in camera frame. Generating minecraft:village_plains."
            );

            placeFullVillage(session);

            resetScan(session);

            return;
        }

        if (session.generationAttempts == 1) {

            session.generationAttempts = 2;

            OneBlockPlus.LOGGER.warn(
                    "Vanilla village structure was not detected. Placing vanilla village house templates."
            );

            placeFallbackVillage(session);

            resetScan(session);

            return;
        }

        OneBlockPlus.LOGGER.error(
                "Village could not be verified after all generation attempts. Found {} plank blocks.",
                session.villagePlankCount
        );

        prepareAnimation(session);
    }

    /**
     * Проверка наличия деревни непосредственно в зоне кадра.
     */
    private static boolean isVillageInCameraFrame(
            BuildSession session
    ) {

        return session.villagePlankCount >= MIN_VILLAGE_PLANKS;
    }

    /**
     * Очищает данные сканирования перед повторной проверкой.
     */
    private static void resetScan(
            BuildSession session
    ) {

        session.columnIndex = 0;

        session.villagePlankCount = 0;

        session.terrainBlocks.clear();

        session.villageBlocks.clear();

        /*
         * groundHeights и heightCaptured сохраняются.
         */
    }

    /**
     * Размещает стандартную равнинную деревню Minecraft.
     */
    private static void placeFullVillage(
            BuildSession session
    ) {

        int centerY =
                getGroundY(
                        session,
                        CENTER_X,
                        CENTER_Z
                ) + 1;

        runCommand(
                session,
                "place structure minecraft:village_plains "
                        + CENTER_X + " "
                        + centerY + " "
                        + CENTER_Z
        );
    }

    /**
     * Резервный способ генерации.
     *
     * Используются настоящие ванильные шаблоны
     * зданий равнинной деревни.
     */
    private static void placeFallbackVillage(
            BuildSession session
    ) {

        placeTemplate(
                session,
                "plains_small_house_1",
                -49,
                -19
        );

        placeTemplate(
                session,
                "plains_small_house_2",
                -28,
                -35
        );

        placeTemplate(
                session,
                "plains_small_house_3",
                5,
                -25
        );

        placeTemplate(
                session,
                "plains_small_house_4",
                -47,
                15
        );

        placeTemplate(
                session,
                "plains_medium_house_1",
                8,
                16
        );

        placeTemplate(
                session,
                "plains_small_farm_1",
                -18,
                30
        );

        placeTemplate(
                session,
                "plains_meeting_point_4",
                -18,
                -3
        );
    }

    /**
     * Размещает конкретный ванильный шаблон дома.
     */
    private static void placeTemplate(
            BuildSession session,
            String template,
            int x,
            int z
    ) {

        int y =
                getGroundY(
                        session,
                        x,
                        z
                ) + 1;

        runCommand(
                session,
                "place template minecraft:village/plains/houses/"
                        + template + " "
                        + x + " "
                        + y + " "
                        + z
        );
    }

    /**
     * Получает сохранённую высоту естественного рельефа.
     */
    private static int getGroundY(
            BuildSession session,
            int x,
            int z
    ) {

        int localX = x - MIN_X;

        int localZ = z - MIN_Z;

        if (localX >= 0
                && localX < WIDTH
                && localZ >= 0
                && localZ < WIDTH) {

            int index =
                    localZ * WIDTH + localX;

            if (session.heightCaptured[index]) {
                return session.groundHeights[index];
            }
        }

        return session.level.getHeight(
                Heightmap.Types.OCEAN_FLOOR_WG,
                x,
                z
        ) - 1;
    }

    /**
     * Выполняет внутреннюю команду с полными разрешениями.
     */
    private static void runCommand(
            BuildSession session,
            String command
    ) {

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
    }

    /**
     * Подготавливает анимацию.
     *
     * Земля строится от центра к краям.
     * Здания проявляются снизу вверх.
     */
    private static void prepareAnimation(
            BuildSession session
    ) {

        session.terrainBlocks.sort(
                Comparator
                        .comparingLong(
                                (BlockPlacement placement) ->
                                        distanceFromCenter(
                                                placement.position()
                                        )
                        )
                        .thenComparingInt(
                                placement ->
                                        placement.position().getY()
                        )
        );

        session.villageBlocks.sort(
                Comparator
                        .comparingInt(
                                (BlockPlacement placement) ->
                                        placement.position().getY()
                        )
                        .thenComparingLong(
                                placement ->
                                        distanceFromCenter(
                                                placement.position()
                                        )
                        )
        );

        session.clearIndex = 0;

        session.stage = Stage.CLEARING;

        OneBlockPlus.LOGGER.info(
                "Cinematic build prepared. Terrain blocks: {}, structure and vegetation blocks: {}.",
                session.terrainBlocks.size(),
                session.villageBlocks.size()
        );
    }

    private static long distanceFromCenter(
            BlockPos position
    ) {

        long dx =
                position.getX() - CENTER_X;

        long dz =
                position.getZ() - CENTER_Z;

        return dx * dx + dz * dz;
    }

    /**
     * Убирает сохранённые блоки перед их анимированным появлением.
     */
    private static void clearBlocks(
            BuildSession session
    ) {

        int total =
                session.villageBlocks.size()
                        + session.terrainBlocks.size();

        int end =
                Math.min(
                        session.clearIndex + CLEAR_BLOCKS_PER_TICK,
                        total
                );

        for (; session.clearIndex < end;
             session.clearIndex++) {

            BlockPlacement placement;

            if (session.clearIndex < session.villageBlocks.size()) {

                placement =
                        session.villageBlocks.get(
                                session.clearIndex
                        );

            } else {

                int terrainPosition =
                        session.clearIndex
                                - session.villageBlocks.size();

                placement =
                        session.terrainBlocks.get(
                                terrainPosition
                        );
            }

            BlockState current =
                    session.level.getBlockState(
                            placement.position()
                    );

            if (current.equals(placement.state())) {

                session.level.setBlock(
                        placement.position(),
                        Blocks.AIR.defaultBlockState(),
                        3
                );

                if (session.clearIndex % 80 == 0) {

                    BlockPos pos =
                            placement.position();

                    session.level.sendParticles(
                            ParticleTypes.PORTAL,
                            pos.getX() + 0.5D,
                            pos.getY() + 0.5D,
                            pos.getZ() + 0.5D,
                            2,
                            0.2D,
                            0.2D,
                            0.2D,
                            0.05D
                    );
                }
            }
        }

        if (session.clearIndex >= total) {

            session.stage = Stage.BUILDING_TERRAIN;

            /*
             * Камера запускается только после подготовки мира.
             * Теперь блоки могут появляться одновременно с её движением.
             */
            notifyCompletion(
                    session,
                    true
            );

            OneBlockPlus.LOGGER.info(
                    "Cinematic landscape cleared for animated reconstruction."
            );
        }
    }

    /**
     * Постепенно строит рельеф и поверхность мира.
     */
    private static void buildTerrain(
            BuildSession session
    ) {

        int placed = 0;

        while (placed < BUILD_BLOCKS_PER_TICK
                && session.terrainIndex < session.terrainBlocks.size()) {

            BlockPlacement placement =
                    session.terrainBlocks.get(
                            session.terrainIndex++
                    );

            placeAnimatedBlock(
                    session,
                    placement
            );

            placed++;
        }

        if (session.terrainIndex >= session.terrainBlocks.size()) {

            session.stage = Stage.BUILDING_VILLAGE;

            OneBlockPlus.LOGGER.info(
                    "Cinematic terrain reconstruction completed. Building village."
            );
        }
    }

    /**
     * Постепенно строит деревню, деревья и детали.
     */
    private static void buildVillage(
            BuildSession session
    ) {

        int placed = 0;

        while (placed < BUILD_BLOCKS_PER_TICK
                && session.villageIndex < session.villageBlocks.size()) {

            BlockPlacement placement =
                    session.villageBlocks.get(
                            session.villageIndex++
                    );

            placeAnimatedBlock(
                    session,
                    placement
            );

            placed++;
        }

        if (session.villageIndex >= session.villageBlocks.size()) {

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
                                "One Block+: ландшафт и деревня построены."
                        )
                );
            }

            OneBlockPlus.LOGGER.info(
                    "Cinematic world reconstruction completed."
            );
        }
    }

    /**
     * Размещает блок с визуальным эффектом.
     */
    private static void placeAnimatedBlock(
            BuildSession session,
            BlockPlacement placement
    ) {

        BlockPos pos =
                placement.position();

        BlockState state =
                placement.state();

        session.level.setBlock(
                pos,
                state,
                3
        );

        session.placedBlocks++;

        double x =
                pos.getX() + 0.5D;

        double y =
                pos.getY() + 0.5D;

        double z =
                pos.getZ() + 0.5D;

        /*
         * Частицы материала самого блока.
         */
        if (session.placedBlocks % BLOCK_PARTICLE_INTERVAL == 0) {

            session.level.sendParticles(
                    new BlockParticleOption(
                            ParticleTypes.BLOCK,
                            state
                    ),
                    x,
                    y,
                    z,
                    3,
                    0.18D,
                    0.18D,
                    0.18D,
                    0.03D
            );
        }

        /*
         * Световые частицы для волшебного эффекта появления.
         */
        if (session.placedBlocks % LIGHT_PARTICLE_INTERVAL == 0) {

            session.level.sendParticles(
                    ParticleTypes.END_ROD,
                    x,
                    y + 0.25D,
                    z,
                    2,
                    0.15D,
                    0.2D,
                    0.15D,
                    0.025D
            );
        }
    }

    /**
     * Вызывает callback подготовки один раз.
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