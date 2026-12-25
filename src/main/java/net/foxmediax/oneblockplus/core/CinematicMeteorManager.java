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
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CinematicMeteorManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int TARGET_SEARCH_RADIUS = 64;
    private static final int TARGET_BUCKET_SIZE = 12;
    private static final int MIN_BUCKET_PLANKS = 4;

    private static final double MIN_TARGET_DISTANCE = 15.0D;

    private static final int MAX_METEORS = 8;

    /*
     * Все метеориты теперь некоторое время видны одновременно.
     */
    private static final int FLIGHT_TICKS = 58;

    private static final int[] LAUNCH_DELAYS = {
            0,
            7,
            14,
            21,
            28,
            35,
            42,
            49
    };

    private static final double[][] APPROACH_OFFSETS = {
            {-34.0D, -26.0D},
            {32.0D, -30.0D},
            {-24.0D, 34.0D},
            {28.0D, 32.0D},
            {-36.0D, 4.0D},
            {36.0D, -4.0D},
            {-4.0D, -36.0D},
            {4.0D, 36.0D}
    };

    private static final double START_HEIGHT = 42.0D;

    private static final float EXPLOSION_POWER = 4.5F;

    /*
     * FallingBlockEntity использует затухание скорости
     * при движении в воздухе.
     */
    private static final double AIR_DRAG = 0.98D;

    /*
     * Только три блока в ядре вместо пяти.
     */
    private static final List<PieceSpec> METEOR_PIECES =
            List.of(
                    new PieceSpec(
                            Blocks.MAGMA_BLOCK.defaultBlockState(),
                            0.0D,
                            0.0D,
                            0.0D
                    ),
                    new PieceSpec(
                            Blocks.BLACKSTONE.defaultBlockState(),
                            0.65D,
                            -0.15D,
                            0.25D
                    ),
                    new PieceSpec(
                            Blocks.NETHERRACK.defaultBlockState(),
                            -0.65D,
                            0.15D,
                            -0.25D
                    )
            );

    /*
     * След из нескольких последовательных участков,
     * а не десятков частиц в каждой точке.
     */
    private static final int TRAIL_SAMPLES = 3;

    private static final double TRAIL_SPACING = 1.6D;

    private static final Map<ResourceKey<Level>, MeteorSession> SESSIONS =
            new HashMap<>();

    /*
     * Сохраняем найденные здания после окончания дождя.
     * Менеджер эндерменов использует те же самые цели.
     */
    private static final Map<ResourceKey<Level>, List<Vec3>> LAST_TARGETS =
            new HashMap<>();

    private static boolean registered;

    private CinematicMeteorManager() {
    }

    private record MeteorTarget(
            Vec3 position,
            int plankSamples
    ) {
    }

    private record PieceSpec(
            BlockState state,
            double offsetX,
            double offsetY,
            double offsetZ
    ) {
    }

    private record MeteorPiece(
            FallingBlockEntity entity
    ) {
    }

    private static final class TargetAccumulator {

        private int count;

        private double sumX;

        private double sumZ;

        private int highestY = Integer.MIN_VALUE;

        private void add(
                int x,
                int y,
                int z
        ) {

            count++;

            sumX += x + 0.5D;

            sumZ += z + 0.5D;

            highestY = Math.max(
                    highestY,
                    y
            );
        }

        private MeteorTarget toTarget() {

            return new MeteorTarget(
                    new Vec3(
                            sumX / count,
                            highestY + 0.35D,
                            sumZ / count
                    ),
                    count
            );
        }
    }

    private static final class MeteorFlight {

        private final MeteorTarget target;

        private final Vec3 start;

        private final int launchDelay;

        private final int duration;

        private final List<MeteorPiece> pieces =
                new ArrayList<>();

        private Vec3 previousPosition;

        private int age;

        private boolean launched;

        private boolean completed;

        private MeteorFlight(
                MeteorTarget target,
                Vec3 start,
                int launchDelay,
                int duration
        ) {

            this.target = target;

            this.start = start;

            this.launchDelay = launchDelay;

            this.duration = duration;

            this.previousPosition = start;
        }
    }

    private static final class MeteorSession {

        private final ServerLevel level;

        private final List<MeteorFlight> flights;

        private int elapsedTicks;

        private MeteorSession(
                ServerLevel level,
                List<MeteorFlight> flights
        ) {

            this.level = level;

            this.flights = flights;
        }

        private boolean isComplete() {

            for (MeteorFlight flight : flights) {

                if (!flight.completed) {
                    return false;
                }
            }

            return true;
        }
    }

    public static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicMeteorManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic meteor manager registered."
        );
    }

    /**
     * Возвращает последние найденные позиции зданий.
     */
    public static List<Vec3> getLastTargets(
            ServerLevel level
    ) {

        return LAST_TARGETS.getOrDefault(
                level.dimension(),
                List.of()
        );
    }

    /**
     * Запускает метеоритный дождь.
     */
    public static void start(
            ServerLevel level
    ) {

        ResourceKey<Level> dimension =
                level.dimension();

        if (SESSIONS.containsKey(dimension)) {

            OneBlockPlus.LOGGER.warn(
                    "Meteor shower is already active."
            );

            return;
        }

        List<MeteorTarget> targets =
                findVillageTargets(level);

        if (targets.isEmpty()) {

            OneBlockPlus.LOGGER.error(
                    "Meteor shower cancelled: no wooden village buildings found."
            );

            return;
        }

        List<MeteorTarget> selectedTargets =
                targets.subList(
                        0,
                        Math.min(
                                MAX_METEORS,
                                targets.size()
                        )
                );

        LAST_TARGETS.put(
                dimension,
                selectedTargets.stream()
                        .map(MeteorTarget::position)
                        .toList()
        );

        List<MeteorFlight> flights =
                new ArrayList<>();

        for (int i = 0; i < selectedTargets.size(); i++) {

            MeteorTarget target =
                    selectedTargets.get(i);

            double[] offset =
                    APPROACH_OFFSETS[i];

            /*
             * Ограничиваем начальные координаты областью
             * принудительно загруженных чанков кат-сцены.
             */
            double startX =
                    Math.max(
                            CENTER_X - 72.0D,
                            Math.min(
                                    CENTER_X + 72.0D,
                                    target.position().x + offset[0]
                            )
                    );

            double startZ =
                    Math.max(
                            CENTER_Z - 72.0D,
                            Math.min(
                                    CENTER_Z + 72.0D,
                                    target.position().z + offset[1]
                            )
                    );

            Vec3 start =
                    new Vec3(
                            startX,
                            target.position().y + START_HEIGHT,
                            startZ
                    );

            flights.add(
                    new MeteorFlight(
                            target,
                            start,
                            LAUNCH_DELAYS[i],
                            FLIGHT_TICKS
                    )
            );

            OneBlockPlus.LOGGER.info(
                    "Meteor {} target: {}, plank samples: {}.",
                    i + 1,
                    target.position(),
                    target.plankSamples()
            );
        }

        SESSIONS.put(
                dimension,
                new MeteorSession(
                        level,
                        flights
                )
        );

        OneBlockPlus.LOGGER.info(
                "Meteor shower started. Concurrent meteors: {}.",
                flights.size()
        );
    }

    /**
     * Поиск настоящих деревянных зданий.
     */
    private static List<MeteorTarget> findVillageTargets(
            ServerLevel level
    ) {

        Map<Long, TargetAccumulator> buckets =
                new HashMap<>();

        int minX =
                CENTER_X - TARGET_SEARCH_RADIUS;

        int maxX =
                CENTER_X + TARGET_SEARCH_RADIUS;

        int minZ =
                CENTER_Z - TARGET_SEARCH_RADIUS;

        int maxZ =
                CENTER_Z + TARGET_SEARCH_RADIUS;

        for (int x = minX; x <= maxX; x++) {

            for (int z = minZ; z <= maxZ; z++) {

                int topY =
                        level.getHeight(
                                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                x,
                                z
                        );

                int fromY =
                        Math.max(
                                level.getMinY(),
                                topY - 28
                        );

                for (int y = fromY; y <= topY; y++) {

                    BlockPos position =
                            new BlockPos(x, y, z);

                    if (!level.getBlockState(position)
                            .is(BlockTags.PLANKS)) {

                        continue;
                    }

                    int bucketX =
                            Math.floorDiv(
                                    x - minX,
                                    TARGET_BUCKET_SIZE
                            );

                    int bucketZ =
                            Math.floorDiv(
                                    z - minZ,
                                    TARGET_BUCKET_SIZE
                            );

                    long key =
                            (((long) bucketX) << 32)
                                    ^ (bucketZ & 0xffffffffL);

                    buckets.computeIfAbsent(
                                    key,
                                    ignored -> new TargetAccumulator()
                            )
                            .add(x, y, z);
                }
            }
        }

        List<MeteorTarget> candidates =
                new ArrayList<>();

        for (TargetAccumulator accumulator : buckets.values()) {

            if (accumulator.count < MIN_BUCKET_PLANKS) {
                continue;
            }

            candidates.add(
                    accumulator.toTarget()
            );
        }

        candidates.sort(
                Comparator.comparingInt(
                        MeteorTarget::plankSamples
                ).reversed()
        );

        List<MeteorTarget> selected =
                new ArrayList<>();

        double minimumDistanceSqr =
                MIN_TARGET_DISTANCE * MIN_TARGET_DISTANCE;

        for (MeteorTarget candidate : candidates) {

            boolean tooClose = false;

            for (MeteorTarget previous : selected) {

                if (candidate.position().distanceToSqr(
                        previous.position()
                ) < minimumDistanceSqr) {

                    tooClose = true;

                    break;
                }
            }

            if (tooClose) {
                continue;
            }

            selected.add(candidate);

            if (selected.size() >= MAX_METEORS) {
                break;
            }
        }

        return selected;
    }

    /**
     * Основной цикл движения.
     *
     * Перемещение теперь выполняет физика сущности.
     * Java не вызывает setPos() каждый тик.
     */
    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<ResourceKey<Level>, MeteorSession>> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            MeteorSession session =
                    iterator.next().getValue();

            session.elapsedTicks++;

            for (MeteorFlight flight : session.flights) {

                if (flight.completed) {
                    continue;
                }

                if (!flight.launched) {

                    if (session.elapsedTicks < flight.launchDelay) {
                        continue;
                    }

                    launchMeteor(
                            session,
                            flight
                    );

                    continue;
                }

                updateFlight(
                        session.level,
                        flight
                );
            }

            if (session.isComplete()) {

                OneBlockPlus.LOGGER.info(
                        "All cinematic meteors have impacted."
                );

                iterator.remove();
            }
        }
    }

    /**
     * Создаёт компактное ядро метеорита и задаёт ему скорость.
     */
    private static void launchMeteor(
            MeteorSession session,
            MeteorFlight flight
    ) {

        ServerLevel level =
                session.level;

        flight.launched = true;

        for (PieceSpec spec : METEOR_PIECES) {

            Vec3 pieceStart =
                    flight.start.add(
                            spec.offsetX(),
                            spec.offsetY(),
                            spec.offsetZ()
                    );

            Vec3 pieceEnd =
                    flight.target.position().add(
                            spec.offsetX(),
                            spec.offsetY(),
                            spec.offsetZ()
                    );

            BlockPos spawnPosition =
                    new BlockPos(
                            (int) Math.floor(pieceStart.x),
                            (int) Math.floor(pieceStart.y),
                            (int) Math.floor(pieceStart.z)
                    );

            FallingBlockEntity entity =
                    FallingBlockEntity.fall(
                            level,
                            spawnPosition,
                            spec.state()
                    );

            entity.setPos(
                    pieceStart.x,
                    pieceStart.y,
                    pieceStart.z
            );

            entity.setNoGravity(true);

            /*
             * Метеорит не должен задевать деревья и крыши
             * до своей конечной точки.
             */
            entity.noPhysics = true;

            entity.disableDrop();

            entity.setRequiresPrecisePosition(true);

            entity.setDeltaMovement(
                    calculateInitialVelocity(
                            pieceStart,
                            pieceEnd,
                            flight.duration
                    )
            );

            if (!entity.isRemoved()) {

                flight.pieces.add(
                        new MeteorPiece(entity)
                );
            }
        }

        sendVisibleParticles(
                level,
                ColorParticleOption.create(
                        ParticleTypes.FLASH,
                        0xFFFFAA
                ),
                flight.start,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendVisibleParticles(
                level,
                ParticleTypes.LAVA,
                flight.start,
                8,
                0.55D,
                0.55D,
                0.55D,
                0.08D
        );

        sendVisibleParticles(
                level,
                ParticleTypes.FLAME,
                flight.start,
                12,
                0.6D,
                0.6D,
                0.6D,
                0.08D
        );

        playSound(
                level,
                flight.start,
                "minecraft:entity.blaze.shoot",
                2.0F,
                0.45F
        );
    }

    /**
     * Рассчитывает начальную скорость с учётом воздушного сопротивления.
     */
    private static Vec3 calculateInitialVelocity(
            Vec3 start,
            Vec3 end,
            int duration
    ) {

        double dragFactor =
                (1.0D - Math.pow(AIR_DRAG, duration))
                        / (1.0D - AIR_DRAG);

        Vec3 displacement =
                end.subtract(start);

        return displacement.scale(
                1.0D / dragFactor
        );
    }

    /**
     * Читает фактическое положение летящего ядра,
     * создаёт след и проверяет момент столкновения.
     */
    private static void updateFlight(
            ServerLevel level,
            MeteorFlight flight
    ) {

        if (flight.pieces.isEmpty()) {

            impact(
                    level,
                    flight
            );

            flight.completed = true;

            return;
        }

        FallingBlockEntity core =
                flight.pieces.getFirst().entity();

        if (core.isRemoved()) {

            impact(
                    level,
                    flight
            );

            flight.completed = true;

            return;
        }

        flight.age++;

        Vec3 currentPosition =
                core.position();

        emitFireTrail(
                level,
                currentPosition,
                flight.previousPosition,
                flight.age
        );

        flight.previousPosition =
                currentPosition;

        if (flight.age >= flight.duration) {

            impact(
                    level,
                    flight
            );

            flight.completed = true;
        }
    }

    /**
     * Создаёт длинный видимый огненно-дымный след.
     *
     * Частицы принудительно отправляются игроку,
     * даже если он далеко от траектории.
     */
    private static void emitFireTrail(
            ServerLevel level,
            Vec3 current,
            Vec3 previous,
            int age
    ) {

        Vec3 direction =
                current.subtract(previous);

        if (direction.lengthSqr() < 0.000001D) {

            direction = new Vec3(
                    0.0D,
                    -1.0D,
                    0.0D
            );

        } else {

            direction = direction.normalize();
        }

        for (int i = 0; i < TRAIL_SAMPLES; i++) {

            Vec3 trailPosition =
                    current.subtract(
                            direction.scale(
                                    i * TRAIL_SPACING
                            )
                    );

            sendVisibleParticles(
                    level,
                    ParticleTypes.FLAME,
                    trailPosition,
                    3,
                    0.12D,
                    0.12D,
                    0.12D,
                    0.025D
            );

            if (i != 1) {
                continue;
            }

            sendVisibleParticles(
                    level,
                    ParticleTypes.LARGE_SMOKE,
                    trailPosition,
                    2,
                    0.16D,
                    0.16D,
                    0.16D,
                    0.015D
            );
        }

        /*
         * Лавовые капли создаются реже,
         * чтобы не перегружать сервер и клиента.
         */
        if (age % 5 == 0) {

            sendVisibleParticles(
                    level,
                    ParticleTypes.LAVA,
                    current,
                    2,
                    0.14D,
                    0.14D,
                    0.14D,
                    0.025D
            );
        }

        /*
         * Яркая вспышка ядра.
         */
        if (age % 12 == 0) {

            sendVisibleParticles(
                    level,
                    ColorParticleOption.create(
                            ParticleTypes.FLASH,
                            0xFFFFAA
                    ),
                    current,
                    1,
                    0.0D,
                    0.0D,
                    0.0D,
                    0.0D
            );
        }
    }

    /**
     * Выполняет настоящий взрыв в точке попадания.
     */
    private static void impact(
            ServerLevel level,
            MeteorFlight flight
    ) {

        Vec3 position =
                flight.target.position();

        /*
         * Удаляем все визуальные блоки ядра.
         */
        for (MeteorPiece piece : flight.pieces) {

            FallingBlockEntity entity =
                    piece.entity();

            if (!entity.isRemoved()) {
                entity.discard();
            }
        }

        /*
         * Настоящий взрыв с разрушением блоков.
         */
        level.explode(
                null,
                position.x,
                position.y,
                position.z,
                EXPLOSION_POWER,
                true,
                Level.ExplosionInteraction.BLOCK
        );

        sendVisibleParticles(
                level,
                ParticleTypes.EXPLOSION_EMITTER,
                position,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendVisibleParticles(
                level,
                ColorParticleOption.create(
                        ParticleTypes.FLASH,
                        0xFFFFAA
                ),
                position,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendVisibleParticles(
                level,
                ParticleTypes.FLAME,
                position,
                55,
                1.8D,
                1.2D,
                1.8D,
                0.12D
        );

        sendVisibleParticles(
                level,
                ParticleTypes.LAVA,
                position,
                25,
                1.5D,
                1.0D,
                1.5D,
                0.1D
        );

        sendVisibleParticles(
                level,
                ParticleTypes.LARGE_SMOKE,
                position,
                35,
                1.6D,
                1.1D,
                1.6D,
                0.045D
        );

        playSound(
                level,
                position,
                "minecraft:entity.generic.explode",
                2.0F,
                0.65F
        );

        playSound(
                level,
                position,
                "minecraft:entity.lightning_bolt.thunder",
                1.5F,
                0.8F
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic meteor impacted village building at {}.",
                position
        );
    }

    /**
     * Отправляет видимые частицы без обычного ограничения дальности
     * и без клиентского лимитера частиц.
     */
    private static <T extends ParticleOptions> void sendVisibleParticles(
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
     * Останавливает активные метеориты.
     *
     * Позиции зданий сохраняются до конца катсцены,
     * чтобы их мог использовать менеджер эндерменов.
     */
    public static void stop(
            ServerLevel level
    ) {

        MeteorSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session == null) {
            return;
        }

        for (MeteorFlight flight : session.flights) {

            for (MeteorPiece piece : flight.pieces) {

                FallingBlockEntity entity =
                        piece.entity();

                if (!entity.isRemoved()) {
                    entity.discard();
                }
            }
        }

        OneBlockPlus.LOGGER.info(
                "Cinematic meteor shower stopped."
        );
    }
}