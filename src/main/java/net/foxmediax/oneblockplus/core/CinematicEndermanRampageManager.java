package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class CinematicEndermanRampageManager {

    private static final int MAX_ENDERMEN = 3;

    private static final int BUILDING_RADIUS = 7;

    private static final int BUILDING_SCAN_DEPTH = 24;

    private static final int MIN_BUILDING_BLOCKS = 16;

    private static final int MAX_BUILDING_BLOCKS = 320;

    /*
     * Каждый эндермен выбивает два блока
     * за один цикл работы.
     */
    private static final int BLOCKS_PER_ACTION = 2;

    private static final int BREAK_INTERVAL_TICKS = 3;

    /*
     * Перемещение между сторонами здания.
     */
    private static final int TELEPORT_INTERVAL_TICKS = 42;

    /*
     * Точки вокруг здания.
     */
    private static final int[][] WAYPOINTS = {
            {-9, -3},
            {9, -3},
            {9, 9},
            {-9, 9},
            {0, -10},
            {10, 0},
            {0, 10},
            {-10, 0}
    };

    private static final String ENDERMAN_TAG =
            "oneblockplus_intro_enderman";

    private static final Map<ResourceKey<Level>, RampageSession> SESSIONS =
            new HashMap<>();

    private static boolean registered;

    private CinematicEndermanRampageManager() {
    }

    private static final class BuildingWork {

        private final Vec3 center;

        private final List<BlockPos> blocks;

        private BuildingWork(
                Vec3 center,
                List<BlockPos> blocks
        ) {

            this.center = center;

            this.blocks = blocks;
        }
    }

    private static final class EndermanActor {

        private final EnderMan entity;

        private final BuildingWork building;

        private int blockIndex;

        private int waypointIndex;

        private int nextBreakTick;

        private int nextTeleportTick;

        private int destroyedBlocks;

        private EndermanActor(
                EnderMan entity,
                BuildingWork building,
                int startTick
        ) {

            this.entity = entity;

            this.building = building;

            this.nextBreakTick =
                    startTick + 4;

            this.nextTeleportTick =
                    startTick + 24;
        }
    }

    private static final class RampageSession {

        private final ServerLevel level;

        private final List<EndermanActor> actors =
                new ArrayList<>();

        private int elapsedTicks;

        private RampageSession(
                ServerLevel level
        ) {

            this.level = level;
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
                CinematicEndermanRampageManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic Enderman rampage manager registered."
        );
    }

    /**
     * Запускает погром деревни.
     *
     * Цели берутся из поиска зданий метеоритным менеджером.
     */
    public static void start(
            ServerLevel level
    ) {

        ResourceKey<Level> dimension =
                level.dimension();

        if (SESSIONS.containsKey(dimension)) {

            OneBlockPlus.LOGGER.warn(
                    "Enderman rampage is already active."
            );

            return;
        }

        List<Vec3> targets =
                CinematicMeteorManager.getLastTargets(level);

        if (targets.isEmpty()) {

            OneBlockPlus.LOGGER.error(
                    "Enderman rampage cancelled: meteor manager did not provide building targets."
            );

            return;
        }

        RampageSession session =
                new RampageSession(level);

        Set<BlockPos> usedPositions =
                new HashSet<>();

        int actorIndex = 0;

        for (Vec3 target : targets) {

            if (actorIndex >= MAX_ENDERMEN) {
                break;
            }

            List<BlockPos> destructibleBlocks =
                    findBuildingBlocks(
                            level,
                            target,
                            usedPositions
                    );

            if (destructibleBlocks.size() < MIN_BUILDING_BLOCKS) {

                OneBlockPlus.LOGGER.warn(
                        "Enderman target ignored: not enough wooden blocks near {}.",
                        target
                );

                continue;
            }

            BuildingWork building =
                    new BuildingWork(
                            target,
                            destructibleBlocks
                    );

            EndermanActor actor =
                    spawnEnderman(
                            level,
                            building,
                            actorIndex * 12
                    );

            if (actor == null) {
                continue;
            }

            session.actors.add(actor);

            actorIndex++;
        }

        if (session.actors.isEmpty()) {

            OneBlockPlus.LOGGER.error(
                    "Enderman rampage could not spawn any actors."
            );

            return;
        }

        SESSIONS.put(
                dimension,
                session
        );

        OneBlockPlus.LOGGER.info(
                "Enderman rampage started. Actors: {}.",
                session.actors.size()
        );
    }

    /**
     * Находит блоки конкретного дома.
     *
     * В расчёт берутся доски, брёвна, деревянные двери,
     * заборы, лестницы, плиты и остальные блоки,
     * входящие в стандартную группу mineable/axe.
     */
    private static List<BlockPos> findBuildingBlocks(
            ServerLevel level,
            Vec3 target,
            Set<BlockPos> usedPositions
    ) {

        int centerX =
                (int) Math.floor(target.x);

        int centerZ =
                (int) Math.floor(target.z);

        int topY =
                (int) Math.floor(target.y);

        int minY =
                Math.max(
                        level.getMinY(),
                        topY - BUILDING_SCAN_DEPTH
                );

        List<BlockPos> blocks =
                new ArrayList<>();

        for (int x = centerX - BUILDING_RADIUS;
             x <= centerX + BUILDING_RADIUS;
             x++) {

            for (int z = centerZ - BUILDING_RADIUS;
                 z <= centerZ + BUILDING_RADIUS;
                 z++) {

                for (int y = minY;
                     y <= topY + 1;
                     y++) {

                    BlockPos pos =
                            new BlockPos(x, y, z);

                    if (usedPositions.contains(pos)) {
                        continue;
                    }

                    BlockState state =
                            level.getBlockState(pos);

                    if (state.isAir()) {
                        continue;
                    }

                    boolean wooden =
                            state.is(BlockTags.MINEABLE_WITH_AXE)
                                    || state.is(BlockTags.PLANKS);

                    if (!wooden) {
                        continue;
                    }

                    /*
                     * Не ломаем контейнеры с данными
                     * и другие сложные блоковые сущности.
                     */
                    if (level.getBlockEntity(pos) != null) {
                        continue;
                    }

                    blocks.add(pos.immutable());
                }
            }
        }

        /*
         * Сначала крыша, затем верхние части стен,
         * затем нижние блоки здания.
         */
        blocks.sort(
                Comparator
                        .comparingInt(
                                (BlockPos pos) -> pos.getY()
                        )
                        .reversed()
                        .thenComparingInt(
                                pos ->
                                        Math.abs(pos.getX() - centerX)
                                                + Math.abs(pos.getZ() - centerZ)
                        )
        );

        if (blocks.size() > MAX_BUILDING_BLOCKS) {

            blocks =
                    new ArrayList<>(
                            blocks.subList(
                                    0,
                                    MAX_BUILDING_BLOCKS
                            )
                    );
        }

        usedPositions.addAll(blocks);

        return blocks;
    }

    /**
     * Создаёт эндермена возле здания.
     */
    private static EndermanActor spawnEnderman(
            ServerLevel level,
            BuildingWork building,
            int startTick
    ) {

        int[] waypoint =
                WAYPOINTS[0];

        double x =
                building.center.x + waypoint[0];

        double z =
                building.center.z + waypoint[1];

        int y =
                getGroundY(
                        level,
                        (int) Math.floor(x),
                        (int) Math.floor(z)
                );

        EnderMan enderman =
                EntityType.ENDERMAN.create(
                        level,
                        EntitySpawnReason.EVENT
                );

        if (enderman == null) {

            OneBlockPlus.LOGGER.error(
                    "Could not create cinematic Enderman."
            );

            return null;
        }

        enderman.setPos(
                x + 0.5D,
                y,
                z + 0.5D
        );

        /*
         * Управлением телепортациями и разрушением
         * занимается этот менеджер.
         */
        enderman.setNoAi(true);

        enderman.setGlowingTag(true);

        enderman.addTag(ENDERMAN_TAG);

        if (!level.addFreshEntity(enderman)) {

            enderman.discard();

            OneBlockPlus.LOGGER.error(
                    "Could not add cinematic Enderman to the world."
            );

            return null;
        }

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                enderman.position(),
                35,
                0.55D,
                1.0D,
                0.55D,
                0.25D
        );

        sendParticles(
                level,
                ParticleTypes.LARGE_SMOKE,
                enderman.position(),
                12,
                0.5D,
                0.8D,
                0.5D,
                0.04D
        );

        playSound(
                level,
                enderman.position(),
                "minecraft:entity.enderman.teleport",
                1.5F,
                0.65F
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic Enderman spawned near building at {}.",
                building.center
        );

        return new EndermanActor(
                enderman,
                building,
                startTick
        );
    }

    /**
     * Получает безопасную высоту поверхности.
     */
    private static int getGroundY(
            ServerLevel level,
            int x,
            int z
    ) {

        return level.getHeight(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                x,
                z
        );
    }

    /**
     * Серверный цикл погрома.
     */
    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<ResourceKey<Level>, RampageSession>> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            RampageSession session =
                    iterator.next().getValue();

            session.elapsedTicks++;

            for (EndermanActor actor : session.actors) {

                if (actor.entity.isRemoved()
                        || !actor.entity.isAlive()) {

                    continue;
                }

                /*
                 * Эндермены телепортируются
                 * между разными сторонами дома.
                 */
                if (session.elapsedTicks
                        >= actor.nextTeleportTick) {

                    teleportAroundBuilding(
                            session.level,
                            actor
                    );

                    actor.nextTeleportTick +=
                            TELEPORT_INTERVAL_TICKS;
                }

                /*
                 * Эндермены постепенно выбивают
                 * настоящие блоки из здания.
                 */
                if (session.elapsedTicks
                        >= actor.nextBreakTick) {

                    breakBuildingBlocks(
                            session.level,
                            actor
                    );

                    actor.nextBreakTick +=
                            BREAK_INTERVAL_TICKS;
                }
            }
        }
    }

    /**
     * Телепортирует эндермена к следующей стороне здания.
     */
    private static void teleportAroundBuilding(
            ServerLevel level,
            EndermanActor actor
    ) {

        Vec3 previousPosition =
                actor.entity.position();

        actor.waypointIndex =
                (actor.waypointIndex + 1)
                        % WAYPOINTS.length;

        int[] waypoint =
                WAYPOINTS[actor.waypointIndex];

        double x =
                actor.building.center.x + waypoint[0];

        double z =
                actor.building.center.z + waypoint[1];

        int y =
                getGroundY(
                        level,
                        (int) Math.floor(x),
                        (int) Math.floor(z)
                );

        Vec3 nextPosition =
                new Vec3(
                        x + 0.5D,
                        y,
                        z + 0.5D
                );

        /*
         * Портальная вспышка в точке исчезновения.
         */
        sendParticles(
                level,
                ParticleTypes.PORTAL,
                previousPosition,
                28,
                0.45D,
                0.8D,
                0.45D,
                0.2D
        );

        /*
         * Перенос сущности на другую сторону дома.
         */
        actor.entity.setPos(nextPosition);

        actor.entity.setDeltaMovement(Vec3.ZERO);

        /*
         * Портальная вспышка в точке появления.
         */
        sendParticles(
                level,
                ParticleTypes.PORTAL,
                nextPosition,
                38,
                0.55D,
                1.0D,
                0.55D,
                0.24D
        );

        sendParticles(
                level,
                ParticleTypes.LARGE_SMOKE,
                nextPosition,
                12,
                0.4D,
                0.8D,
                0.4D,
                0.04D
        );

        playSound(
                level,
                nextPosition,
                "minecraft:entity.enderman.teleport",
                1.5F,
                0.65F
        );

        OneBlockPlus.LOGGER.debug(
                "Enderman teleported around village building."
        );
    }

    /**
     * Постепенно разрушает крышу и стены.
     */
    private static void breakBuildingBlocks(
            ServerLevel level,
            EndermanActor actor
    ) {

        int destroyedThisAction = 0;

        while (destroyedThisAction < BLOCKS_PER_ACTION
                && actor.blockIndex < actor.building.blocks.size()) {

            BlockPos pos =
                    actor.building.blocks.get(
                            actor.blockIndex++
                    );

            BlockState state =
                    level.getBlockState(pos);

            /*
             * Метеориты могли уже разрушить часть здания.
             */
            if (state.isAir()) {
                continue;
            }

            if (level.getBlockEntity(pos) != null) {
                continue;
            }

            if (!state.is(BlockTags.MINEABLE_WITH_AXE)
                    && !state.is(BlockTags.PLANKS)) {

                continue;
            }

            /*
             * Частицы именно того блока,
             * который эндермен выбивает из здания.
             */
            Vec3 position =
                    Vec3.atCenterOf(pos);

            sendParticles(
                    level,
                    new BlockParticleOption(
                            ParticleTypes.BLOCK,
                            state
                    ),
                    position,
                    9,
                    0.25D,
                    0.25D,
                    0.25D,
                    0.08D
            );

            sendParticles(
                    level,
                    ParticleTypes.PORTAL,
                    position,
                    2,
                    0.15D,
                    0.2D,
                    0.15D,
                    0.08D
            );

            /*
             * Реально удаляем блок из мира.
             * Предметы не выбрасываются, чтобы не
             * создавать лишние сущности и пролаги.
             */
            boolean removed =
                    level.setBlock(
                            pos,
                            Blocks.AIR.defaultBlockState(),
                            3
                    );

            if (!removed) {
                continue;
            }

            destroyedThisAction++;

            actor.destroyedBlocks++;

            /*
             * Звук разрушения через равные промежутки,
             * а не для каждого блока.
             */
            if (actor.destroyedBlocks % 8 == 0) {

                playSound(
                        level,
                        position,
                        "minecraft:block.wood.break",
                        1.0F,
                        0.75F + (actor.entity.getRandom().nextFloat() * 0.35F)
                );
            }

            /*
             * Дополнительный дымовой эффект при
             * массовом разрушении.
             */
            if (actor.destroyedBlocks % 24 == 0) {

                sendParticles(
                        level,
                        ParticleTypes.LARGE_SMOKE,
                        actor.entity.position(),
                        18,
                        0.8D,
                        0.8D,
                        0.8D,
                        0.055D
                );

                playSound(
                        level,
                        actor.entity.position(),
                        "minecraft:entity.enderman.scream",
                        1.3F,
                        0.8F
                );
            }
        }

        /*
         * Здание закончилось: эндермен продолжает
         * телепортироваться, но больше не ищет блоки.
         */
        if (actor.blockIndex >= actor.building.blocks.size()
                && actor.destroyedBlocks > 0) {

            OneBlockPlus.LOGGER.debug(
                    "Enderman finished assigned building. Destroyed blocks: {}.",
                    actor.destroyedBlocks
            );
        }
    }

    /**
     * Отправляет частицы на большое расстояние
     * и обходит клиентский лимитер.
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
     * Проигрывает звук в измерении катсцены.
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
     * Останавливает погром и удаляет временных эндерменов.
     */
    public static void stop(
            ServerLevel level
    ) {

        RampageSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session == null) {
            return;
        }

        for (EndermanActor actor : session.actors) {

            if (!actor.entity.isRemoved()) {
                actor.entity.discard();
            }
        }

        OneBlockPlus.LOGGER.info(
                "Enderman rampage stopped."
        );
    }
}