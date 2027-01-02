package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class CinematicDimensionManager {

    public static final ResourceKey<Level> DIMENSION_KEY =
            ResourceKey.create(
                    Registries.DIMENSION,
                    Identifier.fromNamespaceAndPath(
                            OneBlockPlus.MOD_ID,
                            "cinematic_world"
                    )
            );

    public static final ResourceKey<Level> FINALE_DIMENSION_KEY =
            ResourceKey.create(
                    Registries.DIMENSION,
                    Identifier.fromNamespaceAndPath(
                            OneBlockPlus.MOD_ID,
                            "oneblock_finale"
                    )
            );

    private static final Identifier PREPARE_FUNCTION =
            OneBlockPlus.id(
                    "cinematic/intro/world_prepare"
            );

    private static final Identifier CLEANUP_FUNCTION =
            OneBlockPlus.id(
                    "cinematic/intro/world_release_forceload"
            );

    private static final Identifier DISASTER_CLEANUP_FUNCTION =
            OneBlockPlus.id(
                    "cinematic/intro/disaster_cleanup"
            );

    private static final long GENERATION_DELAY_NANOS =
            3_000_000_000L;

    private static final Map<UUID, PendingPreview> PENDING =
            new HashMap<>();

    private static final Map<UUID, ReturnPoint> RETURN_POINTS =
            new HashMap<>();

    /*
     * Игроки, которые вошли в измерение именно
     * через последнее нажатие приветственного окна.
     */
    private static final Set<UUID> WELCOME_INTRO_PLAYERS =
            new HashSet<>();

    private static boolean registered;

    private CinematicDimensionManager() {
    }

    private record PendingPreview(
            long readyTimeNanos
    ) {
    }

    private record ReturnPoint(
            ServerLevel level,
            Vec3 position,
            float yaw,
            float pitch,
            GameType gameType
    ) {
    }

    public static void register() {

        if (registered) {
            return;
        }

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")

                                    .then(
                                            Commands.literal(
                                                            "cinematic_world_preview"
                                                    )
                                                    .requires(
                                                            Commands.hasPermission(
                                                                    Commands.LEVEL_GAMEMASTERS
                                                            )
                                                    )
                                                    .executes(context ->
                                                            previewWorld(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )

                                    .then(
                                            Commands.literal(
                                                            "cinematic_world_exit"
                                                    )
                                                    .requires(
                                                            Commands.hasPermission(
                                                                    Commands.LEVEL_GAMEMASTERS
                                                            )
                                                    )
                                                    .executes(context ->
                                                            exitWorld(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )
                    );
                }
        );

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicDimensionManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic dimension manager registered."
        );
    }

    /**
     * Запускает генерацию и перемещение в тестовое измерение.
     */
    public static int previewWorld(
            net.minecraft.commands.CommandSourceStack source
    ) throws com.mojang.brigadier.exceptions.CommandSyntaxException {

        ServerPlayer player =
                source.getPlayerOrException();

        MinecraftServer server =
                source.getServer();

        if (!server.isSingleplayer()) {

            source.sendFailure(
                    Component.literal(
                            "Cinematic world preview is available only in singleplayer."
                    )
            );

            return 0;
        }

        ServerLevel dimension =
                server.getLevel(DIMENSION_KEY);

        if (dimension == null) {

            source.sendFailure(
                    Component.literal(
                            "Cinematic dimension is not loaded. Restart the world after adding its dimension JSON."
                    )
            );

            OneBlockPlus.LOGGER.error(
                    "Cinematic dimension is missing: {}",
                    DIMENSION_KEY.identifier()
            );

            return 0;
        }

        UUID playerId =
                player.getUUID();

        if (player.level().dimension().equals(DIMENSION_KEY)) {

            source.sendSuccess(
                    () -> Component.literal(
                            "You are already in the cinematic world."
                    ),
                    false
            );

            return 1;
        }

        if (PENDING.containsKey(playerId)
                || RETURN_POINTS.containsKey(playerId)) {

            source.sendFailure(
                    Component.literal(
                            "Cinematic world transition is already active."
                    )
            );

            return 0;
        }

        GameType originalGameType =
                player.isCreative()
                        ? GameType.CREATIVE
                        : player.isSpectator()
                        ? GameType.SPECTATOR
                        : GameType.SURVIVAL;

        RETURN_POINTS.put(
                playerId,
                new ReturnPoint(
                        player.level(),
                        player.position(),
                        player.getYRot(),
                        player.getXRot(),
                        originalGameType
                )
        );

        var function =
                server.getFunctions()
                        .get(PREPARE_FUNCTION);

        if (function.isEmpty()) {

            RETURN_POINTS.remove(playerId);

            source.sendFailure(
                    Component.literal(
                            "Cinematic world preparation function is missing."
                    )
            );

            return 0;
        }

        try {

            var functionSource =
                    server.createCommandSourceStack()
                            .withLevel(dimension)
                            .withPosition(
                                    new Vec3(
                                            -18.0D,
                                            64.0D,
                                            0.0D
                                    )
                            )
                            .withPermission(
                                    PermissionSet.ALL_PERMISSIONS
                            );

            server.getFunctions().execute(
                    function.get(),
                    functionSource
            );

            PENDING.put(
                    playerId,
                    new PendingPreview(
                            System.nanoTime()
                                    + GENERATION_DELAY_NANOS
                    )
            );

            source.sendSuccess(
                    () -> Component.literal(
                            "One Block+: preparing the cinematic world..."
                    ),
                    false
            );

            OneBlockPlus.LOGGER.info(
                    "Cinematic world generation requested by {}.",
                    player.getName().getString()
            );

            return 1;

        } catch (RuntimeException exception) {

            PENDING.remove(playerId);
            RETURN_POINTS.remove(playerId);

            OneBlockPlus.LOGGER.error(
                    "Failed to prepare cinematic dimension.",
                    exception
            );

            source.sendFailure(
                    Component.literal(
                            "Failed to prepare cinematic world. Check latest.log."
                    )
            );

            return 0;
        }
    }

    /**
     * Запускает переход в кинематографическое измерение
     * непосредственно из приветственного окна.
     */
    public static boolean beginWelcomeIntro(
            ServerPlayer player
    ) {

        ServerLevel originalLevel =
                player.level();

        MinecraftServer server =
                originalLevel.getServer();

        if (!server.isSingleplayer()) {

            player.sendSystemMessage(
                    Component.literal(
                            "One Block+: вступительная кат-сцена доступна только в одиночном мире."
                    )
            );

            return false;
        }

        ServerLevel dimension =
                server.getLevel(DIMENSION_KEY);

        if (dimension == null) {

            OneBlockPlus.LOGGER.error(
                    "Cannot start welcome intro: cinematic dimension is unavailable."
            );

            return false;
        }

        UUID playerId =
                player.getUUID();

        if (originalLevel.dimension().equals(DIMENSION_KEY)
                || PENDING.containsKey(playerId)
                || RETURN_POINTS.containsKey(playerId)
                || WELCOME_INTRO_PLAYERS.contains(playerId)) {

            OneBlockPlus.LOGGER.warn(
                    "Welcome intro transition is already active for {}.",
                    player.getName().getString()
            );

            return false;
        }

        var function =
                server.getFunctions()
                        .get(PREPARE_FUNCTION);

        if (function.isEmpty()) {

            OneBlockPlus.LOGGER.error(
                    "Cannot start welcome intro: world preparation function is missing."
            );

            return false;
        }

        /*
         * Сохраняем исходный мир, позицию и направление взгляда.
         * При открытом приветствии игрок уже находится в spectator.
         */
        RETURN_POINTS.put(
                playerId,
                new ReturnPoint(
                        originalLevel,
                        player.position(),
                        player.getYRot(),
                        player.getXRot(),
                        GameType.SPECTATOR
                )
        );

        try {

            var functionSource =
                    server.createCommandSourceStack()
                            .withLevel(dimension)
                            .withPosition(
                                    new Vec3(
                                            -18.0D,
                                            64.0D,
                                            0.0D
                                    )
                            )
                            .withPermission(
                                    PermissionSet.ALL_PERMISSIONS
                            );

            server.getFunctions().execute(
                    function.get(),
                    functionSource
            );

            WELCOME_INTRO_PLAYERS.add(playerId);

            PENDING.put(
                    playerId,
                    new PendingPreview(
                            System.nanoTime()
                                    + GENERATION_DELAY_NANOS
                    )
            );

            OneBlockPlus.LOGGER.info(
                    "Automatic cinematic intro preparation started for {}.",
                    player.getName().getString()
            );

            return true;

        } catch (RuntimeException exception) {

            PENDING.remove(playerId);
            RETURN_POINTS.remove(playerId);
            WELCOME_INTRO_PLAYERS.remove(playerId);

            OneBlockPlus.LOGGER.error(
                    "Failed to prepare automatic cinematic intro.",
                    exception
            );

            return false;
        }
    }

    /**
     * Ожидает подготовку измерения и перемещает игрока.
     */
    private static void tick(
            MinecraftServer server
    ) {

        long now =
                System.nanoTime();

        Iterator<Map.Entry<UUID, PendingPreview>> iterator =
                PENDING.entrySet().iterator();

        while (iterator.hasNext()) {

            Map.Entry<UUID, PendingPreview> entry =
                    iterator.next();

            UUID playerId =
                    entry.getKey();

            PendingPreview pending =
                    entry.getValue();

            if (now < pending.readyTimeNanos()) {
                continue;
            }

            ServerPlayer player =
                    server.getPlayerList().getPlayer(
                            playerId
                    );

            if (player == null) {

                WELCOME_INTRO_PLAYERS.remove(playerId);
                RETURN_POINTS.remove(playerId);

                iterator.remove();

                continue;
            }

            ServerLevel dimension =
                    server.getLevel(DIMENSION_KEY);

            if (dimension == null) {

                boolean wasWelcomeIntro =
                        WELCOME_INTRO_PLAYERS.remove(playerId);

                RETURN_POINTS.remove(playerId);

                iterator.remove();

                player.sendSystemMessage(
                        Component.literal(
                                "One Block+: cinematic dimension is unavailable."
                        )
                );

                if (wasWelcomeIntro) {

                    WelcomeManager.resumeAfterCinematicFailure(
                            player
                    );
                }

                OneBlockPlus.LOGGER.error(
                        "Cinematic dimension disappeared while preparing transition for {}.",
                        player.getName().getString()
                );

                continue;
            }

            int surfaceY =
                    dimension.getHeight(
                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            -18,
                            -58
                    );

            /*
             * Перемещаем игрока рядом с будущей точкой обзора.
             */
            player.teleportTo(
                    dimension,
                    -18.5D,
                    surfaceY + 8.0D,
                    -58.5D,
                    Set.of(),
                    player.getYRot(),
                    player.getXRot(),
                    true
            );

            /*
             * В измерении кат-сцены игрок находится в Creative
             * до запуска камеры. Камера переключит его в Spectator.
             */
            player.setGameMode(
                    GameType.CREATIVE
            );

            if (!WELCOME_INTRO_PLAYERS.contains(playerId)) {

                player.sendSystemMessage(
                        Component.literal(
                                "One Block+: cinematic world generated. Use /oneblockplus_internal cinematic_world_exit to return."
                        )
                );

            } else {

                OneBlockPlus.LOGGER.info(
                        "Player {} entered the world for the automatic intro.",
                        player.getName().getString()
                );
            }

            OneBlockPlus.LOGGER.info(
                    "Player {} entered the cinematic dimension.",
                    player.getName().getString()
            );

            iterator.remove();
        }
    }

    /**
     * Завершает автоматическую вступительную кат-сцену
     * и возвращает игрока в исходный мир.
     */
    public static boolean finishWelcomeIntro(
            ServerPlayer player
    ) {

        UUID playerId =
                player.getUUID();

        if (!WELCOME_INTRO_PLAYERS.remove(playerId)) {
            return false;
        }

        PENDING.remove(playerId);

        ReturnPoint returnPoint =
                RETURN_POINTS.remove(playerId);

        returnFromCinematicWorld(
                player,
                returnPoint,
                true
        );

        OneBlockPlus.LOGGER.info(
                "Automatic cinematic intro finished for {}.",
                player.getName().getString()
        );

        return true;
    }

    /**
     * Переводит игрока из отдельного измерения кат-сцены
     * в отдельное измерение финального показа одиночного блока.
     *
     * Сохранённая точка возврата и признак приветственного
     * вступления остаются в картах до завершения финальной сцены.
     */
    public static ServerLevel beginFinaleDimension(
            ServerPlayer player
    ) {

        ServerLevel cinematicLevel =
                player.level();

        if (!cinematicLevel.dimension().equals(DIMENSION_KEY)) {

            OneBlockPlus.LOGGER.warn(
                    "Cannot start the finale scene outside cinematic_world."
            );

            return null;
        }

        MinecraftServer server =
                cinematicLevel.getServer();

        ServerLevel finaleLevel =
                server.getLevel(FINALE_DIMENSION_KEY);

        if (finaleLevel == null) {

            OneBlockPlus.LOGGER.error(
                    "Finale dimension {} is not available.",
                    FINALE_DIMENSION_KEY.identifier()
            );

            return null;
        }

        if (player.isPassenger()) {
            player.stopRiding();
        }

        player.setCamera(null);

        player.setGameMode(
                GameType.SPECTATOR
        );

        player.teleportTo(
                finaleLevel,
                CinematicFinaleDimensionManager.SCENE_X,
                CinematicFinaleDimensionManager.SCENE_Y + 1.0D,
                CinematicFinaleDimensionManager.SCENE_Z,
                Set.of(),
                90.0F,
                35.0F,
                true
        );

        player.setDeltaMovement(
                Vec3.ZERO
        );

        OneBlockPlus.LOGGER.info(
                "Player {} entered the finale cinematic dimension.",
                player.getName().getString()
        );

        return finaleLevel;
    }

    /**
     * Полностью отключает измерения, которые использовались
     * только для кат-сцены: останавливает их системы, освобождает
     * принудительно загруженные чанки, закрывает уровень и убирает
     * его из списка измерений сервера.
     *
     * Это освобождает память клиента и сервера после завершения
     * кат-сцены и повышает FPS в основном мире.
     */
    public static void disableCinematicDimensions(
            MinecraftServer server
    ) {

        if (server == null) {
            return;
        }

        disableFinaleDimension(server);
        disableCinematicWorld(server);
    }

    private static void disableFinaleDimension(
            MinecraftServer server
    ) {

        ServerLevel finaleLevel =
                server.getLevel(FINALE_DIMENSION_KEY);

        if (finaleLevel == null) {
            return;
        }

        CinematicFinaleDimensionManager.stop(finaleLevel);

        releaseForcedChunks(finaleLevel);
        closeAndRemoveLevel(server, finaleLevel);
    }

    private static void disableCinematicWorld(
            MinecraftServer server
    ) {

        ServerLevel cinematicLevel =
                server.getLevel(DIMENSION_KEY);

        if (cinematicLevel == null) {
            return;
        }

        cleanupCinematicWorld(cinematicLevel);

        releaseForcedChunks(cinematicLevel);
        closeAndRemoveLevel(server, cinematicLevel);
    }

    private static void releaseForcedChunks(
            ServerLevel level
    ) {

        long[] forcedChunks =
                level.getForceLoadedChunks().toLongArray();

        for (long packed : forcedChunks) {

            level.setChunkForced(
                    ChunkPos.getX(packed),
                    ChunkPos.getZ(packed),
                    false
            );
        }
    }

    private static void closeAndRemoveLevel(
            MinecraftServer server,
            ServerLevel level
    ) {

        ResourceKey<Level> dimensionKey =
                level.dimension();

        try {
            level.close();
        } catch (Exception exception) {

            OneBlockPlus.LOGGER.error(
                    "Could not close cinematic dimension {}.",
                    dimensionKey.identifier(),
                    exception
            );
        }

        try {

            Field levelsField =
                    MinecraftServer.class.getDeclaredField("levels");

            levelsField.setAccessible(true);

            Object value =
                    levelsField.get(server);

            if (value instanceof Map<?, ?> levels) {
                levels.remove(dimensionKey);
            }

        } catch (ReflectiveOperationException exception) {

            OneBlockPlus.LOGGER.error(
                    "Could not remove cinematic dimension {} from the server.",
                    dimensionKey.identifier(),
                    exception
            );
        }

        OneBlockPlus.LOGGER.info(
                "Cinematic dimension {} disabled and unloaded.",
                dimensionKey.identifier()
        );
    }

    /**
     * Завершает любую сессию камеры и возвращает игрока
     * в сохранённый мир.
     *
     * В отличие от finishWelcomeIntro(), этот метод работает
     * и для обычного тестового запуска через F7.
     */
    public static boolean finishCinematicSession(
            ServerPlayer player
    ) {

        UUID playerId =
                player.getUUID();

        boolean welcomeIntro =
                WELCOME_INTRO_PLAYERS.remove(playerId);

        PENDING.remove(playerId);

        ReturnPoint returnPoint =
                RETURN_POINTS.remove(playerId);

        ServerLevel currentLevel =
                player.level();

        MinecraftServer server =
                currentLevel.getServer();

        /*
         * Останавливаем временные системы измерения.
         */
        if (currentLevel.dimension().equals(DIMENSION_KEY)) {

            cleanupCinematicWorld(
                    currentLevel
            );
        }

        /*
         * Запасной вариант, если сохранённая точка возврата
         * по какой-либо причине отсутствует.
         */
        if (returnPoint == null) {

            ServerLevel destination =
                    server.overworld();

            BlockPos spawn =
                    destination.getRespawnData().pos();

            returnPoint = new ReturnPoint(
                    destination,
                    new Vec3(
                            spawn.getX() + 0.5D,
                            spawn.getY() + 1.0D,
                            spawn.getZ() + 0.5D
                    ),
                    0.0F,
                    0.0F,
                    GameType.SURVIVAL
            );
        }

        /*
         * Отключаем привязку камеры перед сменой измерения.
         */
        if (player.isPassenger()) {
            player.stopRiding();
        }

        player.setCamera(null);

        player.setGameMode(
                returnPoint.gameType()
        );

        player.teleportTo(
                returnPoint.level(),
                returnPoint.position().x,
                returnPoint.position().y,
                returnPoint.position().z,
                Set.of(),
                returnPoint.yaw(),
                returnPoint.pitch(),
                true
        );

        player.setDeltaMovement(Vec3.ZERO);

        /*
         * Только автоматическое вступление должно
         * запускать завершение приветственного сценария.
         *
         * При F7 игрок просто возвращается в исходный мир.
         */
        if (welcomeIntro) {

            WelcomeManager.completeAfterCinematic(
                    player
            );
        }

        OneBlockPlus.LOGGER.info(
                "Cinematic session finished for {}. Welcome intro: {}.",
                player.getName().getString(),
                welcomeIntro
        );

        return true;
    }

    /**
     * Отменяет автоматическую кат-сцену
     * и возвращает игрока к приветственному окну.
     */
    public static boolean abortWelcomeIntro(
            ServerPlayer player
    ) {

        UUID playerId =
                player.getUUID();

        if (!WELCOME_INTRO_PLAYERS.remove(playerId)) {
            return false;
        }

        PENDING.remove(playerId);

        ReturnPoint returnPoint =
                RETURN_POINTS.remove(playerId);

        returnFromCinematicWorld(
                player,
                returnPoint,
                false
        );

        OneBlockPlus.LOGGER.warn(
                "Automatic cinematic intro aborted for {}.",
                player.getName().getString()
        );

        return true;
    }

    /**
     * Удаляет сохранённое состояние вступления,
     * если игрок отключился во время подготовки или камеры.
     */
    public static void forgetWelcomeIntro(
            UUID playerId
    ) {

        WELCOME_INTRO_PLAYERS.remove(playerId);
        PENDING.remove(playerId);
        RETURN_POINTS.remove(playerId);
    }

    /**
     * Возвращает игрока в исходный мир.
     */
    private static void returnFromCinematicWorld(
            ServerPlayer player,
            ReturnPoint returnPoint,
            boolean completed
    ) {

        ServerLevel currentLevel =
                player.level();

        if (currentLevel.dimension().equals(DIMENSION_KEY)) {

            cleanupCinematicWorld(
                    currentLevel
            );
        }

        MinecraftServer server =
                currentLevel.getServer();

        if (returnPoint == null) {

            ServerLevel destination =
                    server.overworld();

            BlockPos spawn =
                    destination.getRespawnData().pos();

            returnPoint = new ReturnPoint(
                    destination,
                    new Vec3(
                            spawn.getX() + 0.5D,
                            spawn.getY() + 1.0D,
                            spawn.getZ() + 0.5D
                    ),
                    0.0F,
                    0.0F,
                    GameType.SPECTATOR
            );
        }

        /*
         * Отключаем привязку камеры перед сменой измерения.
         */
        player.setCamera(null);

        player.setGameMode(
                returnPoint.gameType()
        );

        player.teleportTo(
                returnPoint.level(),
                returnPoint.position().x,
                returnPoint.position().y,
                returnPoint.position().z,
                Set.of(),
                returnPoint.yaw(),
                returnPoint.pitch(),
                true
        );

        player.setDeltaMovement(Vec3.ZERO);

        if (completed) {

            WelcomeManager.completeAfterCinematic(player);

        } else {

            WelcomeManager.resumeAfterCinematicFailure(player);
        }
    }

    /**
     * Очищает временные сущности и эффекты кат-сцены.
     */
    private static void cleanupCinematicWorld(
            ServerLevel level
    ) {

        /*
         * Останавливаем последовательность бедрокового ядра,
         * включая орбиту эндерменов и падающие эффекты.
         */
        CinematicBedrockSequenceManager.stop(level);

        /*
         * Останавливаем системы апокалипсиса.
         */
        CinematicApocalypseWorldManager.stop(level);

        /*
         * Останавливаем разрушение мира.
         */
        CinematicWorldShatterManager.stop(level);

        /*
         * Останавливаем заражение бедроком.
         */
        CinematicBedrockInfectionManager.stop(level);

        /*
         * Останавливаем метеориты.
         */
        CinematicMeteorManager.stop(level);

        /*
         * Останавливаем эндерменов.
         */
        CinematicEndermanRampageManager.stop(level);

        /*
         * Завершаем подготовку кинематографического мира.
         */
        CinematicWorldBuildManager.finish(level);

        executeFunction(
                level,
                DISASTER_CLEANUP_FUNCTION
        );

        executeFunction(
                level,
                CLEANUP_FUNCTION
        );
    }

    /**
     * Выполняет функцию datapack в заданном измерении.
     */
    private static void executeFunction(
            ServerLevel level,
            Identifier functionId
    ) {

        MinecraftServer server =
                level.getServer();

        var function =
                server.getFunctions()
                        .get(functionId);

        if (function.isEmpty()) {
            return;
        }

        var source =
                server.createCommandSourceStack()
                        .withLevel(level)
                        .withPermission(
                                PermissionSet.ALL_PERMISSIONS
                        );

        server.getFunctions().execute(
                function.get(),
                source
        );
    }

    /**
     * Возвращает игрока в исходный мир.
     */
    private static int exitWorld(
            net.minecraft.commands.CommandSourceStack source
    ) throws com.mojang.brigadier.exceptions.CommandSyntaxException {

        ServerPlayer player =
                source.getPlayerOrException();

        UUID playerId =
                player.getUUID();

        PENDING.remove(playerId);

        boolean wasWelcomeIntro =
                WELCOME_INTRO_PLAYERS.remove(playerId);

        ReturnPoint returnPoint =
                RETURN_POINTS.remove(playerId);

        ServerLevel destination;
        Vec3 position;
        float yaw;
        float pitch;
        GameType gameType;

        if (returnPoint != null) {

            destination = returnPoint.level();
            position = returnPoint.position();
            yaw = returnPoint.yaw();
            pitch = returnPoint.pitch();
            gameType = returnPoint.gameType();

        } else {

            /*
             * Запасной вариант после переподключения.
             */
            destination =
                    source.getServer().overworld();

            BlockPos spawn =
                    destination.getRespawnData().pos();

            position = new Vec3(
                    spawn.getX() + 0.5D,
                    spawn.getY() + 1.0D,
                    spawn.getZ() + 0.5D
            );

            yaw = 0.0F;
            pitch = 0.0F;
            gameType = GameType.SURVIVAL;
        }

        if (player.level().dimension().equals(DIMENSION_KEY)) {

            cleanupCinematicWorld(
                    player.level()
            );
        }

        player.setCamera(null);

        player.setGameMode(gameType);

        player.teleportTo(
                destination,
                position.x,
                position.y,
                position.z,
                Set.of(),
                yaw,
                pitch,
                true
        );

        player.setDeltaMovement(Vec3.ZERO);

        if (wasWelcomeIntro) {

            WelcomeManager.resumeAfterCinematicFailure(
                    player
            );

        } else {

            player.sendSystemMessage(
                    Component.literal(
                            "One Block+: returned to the original world."
                    )
            );
        }

        return 1;
    }
}
