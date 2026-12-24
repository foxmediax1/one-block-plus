package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ColorParticleOption;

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

    /*
     * Радиус поиска домов вокруг центра деревни.
     */
    private static final int TARGET_SEARCH_RADIUS = 64;

    /*
     * Размер ячейки, в которой группируются деревянные блоки.
     */
    private static final int TARGET_BUCKET_SIZE = 12;

    /*
     * Минимальное количество найденных образцов досок
     * для признания ячейки частью здания.
     */
    private static final int MIN_BUCKET_PLANKS = 4;

    /*
     * Минимальное расстояние между целями,
     * чтобы метеориты не били в одну крышу.
     */
    private static final double MIN_TARGET_DISTANCE = 15.0D;

    /*
     * Ограничиваем поиск тремя реальными домами.
     */
    private static final int MAX_METEORS = 3;

    /*
     * Продолжительность одного полёта.
     */
    private static final int FLIGHT_TICKS = 62;

    /*
     * Интервалы между запусками.
     */
    private static final int[] LAUNCH_DELAYS = {
            0,
            42,
            84
    };

    /*
     * Направления подлёта для каждого метеорита.
     */
    private static final double[][] APPROACH_OFFSETS = {
            {-34.0D, -26.0D},
            {32.0D, -30.0D},
            {-24.0D, 34.0D}
    };

    /*
     * Высота начала полёта над целью.
     */
    private static final double START_HEIGHT = 42.0D;

    /*
     * Сила взрыва.
     */
    private static final float EXPLOSION_POWER = 4.5F;

    /*
     * Количество точек огненного следа.
     */
    private static final int TRAIL_SAMPLES = 6;

    private static final double TRAIL_SPACING = 1.15D;

    private static final Map<ResourceKey<Level>, MeteorSession> SESSIONS =
            new HashMap<>();

    private static final List<PieceSpec> METEOR_PIECES =
            List.of(
                    new PieceSpec(
                            Blocks.MAGMA_BLOCK.defaultBlockState(),
                            0.0D, 0.0D, 0.0D
                    ),
                    new PieceSpec(
                            Blocks.BLACKSTONE.defaultBlockState(),
                            0.8D, 0.0D, 0.2D
                    ),
                    new PieceSpec(
                            Blocks.NETHERRACK.defaultBlockState(),
                            -0.7D, 0.2D, 0.0D
                    ),
                    new PieceSpec(
                            Blocks.BASALT.defaultBlockState(),
                            0.0D, -0.5D, 0.8D
                    ),
                    new PieceSpec(
                            Blocks.MAGMA_BLOCK.defaultBlockState(),
                            0.0D, 0.7D, -0.7D
                    )
            );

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
            FallingBlockEntity entity,
            double offsetX,
            double offsetY,
            double offsetZ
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

    /**
     * Регистрирует серверный обработчик полётов.
     */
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
     * Запускает метеоритный дождь.
     *
     * Вызывать только в серверном потоке.
     */
    public static void start(
            ServerLevel level
    ) {

        ResourceKey<Level> dimension =
                level.dimension();

        if (SESSIONS.containsKey(dimension)) {

            OneBlockPlus.LOGGER.warn(
                    "Meteor shower is already active in {}.",
                    dimension.identifier()
            );

            return;
        }

        /*
         * Находим настоящие деревянные постройки.
         */
        List<MeteorTarget> targets =
                findVillageTargets(level);

        if (targets.isEmpty()) {

            OneBlockPlus.LOGGER.error(
                    "Meteor shower cancelled: no wooden village buildings found."
            );

            return;
        }

        List<MeteorFlight> flights =
                new ArrayList<>();

        int meteorCount =
                Math.min(
                        MAX_METEORS,
                        targets.size()
                );

        for (int i = 0; i < meteorCount; i++) {

            MeteorTarget target =
                    targets.get(i);

            double[] offset =
                    APPROACH_OFFSETS[i];

            Vec3 start =
                    target.position().add(
                            offset[0],
                            START_HEIGHT,
                            offset[1]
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
                    "Meteor target {}: position={}, plank samples={}.",
                    i + 1,
                    target.position(),
                    target.plankSamples()
            );
        }

        MeteorSession session =
                new MeteorSession(
                        level,
                        flights
                );

        SESSIONS.put(
                dimension,
                session
        );

        OneBlockPlus.LOGGER.info(
                "Meteor shower started. Active meteors: {}.",
                flights.size()
        );
    }

    /**
     * Находит реальные деревянные здания в пределах деревни.
     *
     * Используется группировка досок по пространственным ячейкам.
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

        /*
         * Проверяем каждый столбец территории.
         *
         * Высота ограничивается верхней поверхностью,
         * а глубина позволяет найти стены и крыши домов.
         */
        for (int x = minX; x <= maxX; x++) {

            for (int z = minZ; z <= maxZ; z++) {

                int topY =
                        level.getHeight(
                                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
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
                            new BlockPos(
                                    x,
                                    y,
                                    z
                            );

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

                    TargetAccumulator bucket =
                            buckets.computeIfAbsent(
                                    key,
                                    ignored -> new TargetAccumulator()
                            );

                    bucket.add(
                            x,
                            y,
                            z
                    );
                }
            }
        }

        /*
         * Оставляем только ячейки, в которых
         * обнаружено достаточное количество досок.
         */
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

        /*
         * Выбираем несколько отдельных домов.
         */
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
     * Обновляет все активные метеориты.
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

                /*
                 * Пока не наступило время запуска,
                 * метеорит остаётся за пределами кадра.
                 */
                if (!flight.launched) {

                    if (session.elapsedTicks < flight.launchDelay) {
                        continue;
                    }

                    launchMeteor(
                            session,
                            flight
                    );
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
     * Создаёт видимое ядро метеорита.
     */
    private static void launchMeteor(
            MeteorSession session,
            MeteorFlight flight
    ) {

        ServerLevel level =
                session.level;

        flight.launched = true;

        for (PieceSpec spec : METEOR_PIECES) {

            double x =
                    flight.start.x + spec.offsetX();

            double y =
                    flight.start.y + spec.offsetY();

            double z =
                    flight.start.z + spec.offsetZ();

            BlockPos spawnPosition =
                    new BlockPos(
                            (int) Math.floor(x),
                            (int) Math.floor(y),
                            (int) Math.floor(z)
                    );

            /*
             * Создаём настоящую визуальную сущность
             * падающего блока, но отключаем гравитацию
             * и управляем её положением самостоятельно.
             */
            FallingBlockEntity entity =
                    FallingBlockEntity.fall(
                            level,
                            spawnPosition,
                            spec.state()
                    );

            entity.setNoGravity(true);

            entity.disableDrop();

            entity.setDeltaMovement(
                    Vec3.ZERO
            );

            entity.setPos(
                    x,
                    y,
                    z
            );

            if (!entity.isRemoved()) {

                flight.pieces.add(
                        new MeteorPiece(
                                entity,
                                spec.offsetX(),
                                spec.offsetY(),
                                spec.offsetZ()
                        )
                );
            }
        }

        /*
         * Начальная вспышка.
         */
        level.sendParticles(
                ColorParticleOption.create(
                        ParticleTypes.FLASH,
                        0xFFFFAA
                ),
                flight.start.x,
                flight.start.y,
                flight.start.z,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        level.sendParticles(
                ParticleTypes.LAVA,
                flight.start.x,
                flight.start.y,
                flight.start.z,
                12,
                0.7D,
                0.7D,
                0.7D,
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
     * Двигает метеорит по плавной траектории
     * и непрерывно создаёт огненный след.
     */
    private static void updateFlight(
            ServerLevel level,
            MeteorFlight flight
    ) {

        flight.age++;

        double progress =
                flight.age / (double) flight.duration;

        if (progress >= 1.0D) {

            impact(
                    level,
                    flight
            );

            flight.completed = true;

            return;
        }

        /*
         * Плавная траектория:
         * метеорит идёт по диагонали вниз,
         * сохраняя небольшую дугу.
         */
        double arc =
                Math.sin(
                        progress * Math.PI
                ) * 2.5D;

        Vec3 currentPosition =
                new Vec3(
                        lerp(
                                flight.start.x,
                                flight.target.position().x,
                                progress
                        ),
                        lerp(
                                flight.start.y,
                                flight.target.position().y,
                                progress
                        ) + arc,
                        lerp(
                                flight.start.z,
                                flight.target.position().z,
                                progress
                        )
                );

        /*
         * Перемещаем все блоки ядра вместе.
         */
        for (MeteorPiece piece : flight.pieces) {

            FallingBlockEntity entity =
                    piece.entity();

            if (entity.isRemoved()) {
                continue;
            }

            entity.setPos(
                    currentPosition.x + piece.offsetX(),
                    currentPosition.y + piece.offsetY(),
                    currentPosition.z + piece.offsetZ()
            );

            entity.setDeltaMovement(
                    Vec3.ZERO
            );
        }

        /*
         * Оставляем длинный след за текущей позицией.
         */
        emitFireTrail(
                level,
                currentPosition,
                flight.previousPosition,
                flight.age
        );

        flight.previousPosition =
                currentPosition;
    }

    /**
     * Создаёт многослойный огненный след.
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

        /*
         * Несколько пространственных точек позади ядра.
         * Благодаря этому след выглядит длинной полосой,
         * а не одной вспышкой.
         */
        for (int i = 0; i < TRAIL_SAMPLES; i++) {

            Vec3 trailPosition =
                    current.subtract(
                            direction.scale(
                                    i * TRAIL_SPACING
                            )
                    );

            /*
             * Яркое пламя.
             */
            level.sendParticles(
                    ParticleTypes.FLAME,
                    trailPosition.x,
                    trailPosition.y,
                    trailPosition.z,
                    2,
                    0.16D,
                    0.16D,
                    0.16D,
                    0.025D
            );

            /*
             * Тёмный дым.
             */
            level.sendParticles(
                    ParticleTypes.LARGE_SMOKE,
                    trailPosition.x,
                    trailPosition.y,
                    trailPosition.z,
                    1,
                    0.12D,
                    0.12D,
                    0.12D,
                    0.012D
            );

            /*
             * Раскалённые капли.
             */
            if (age % 3 == 0 && i < 3) {

                level.sendParticles(
                        ParticleTypes.LAVA,
                        trailPosition.x,
                        trailPosition.y,
                        trailPosition.z,
                        1,
                        0.18D,
                        0.18D,
                        0.18D,
                        0.02D
                );
            }
        }

        /*
         * Периодические световые вспышки в ядре.
         */
        if (age % 7 == 0) {

            level.sendParticles(
                    ColorParticleOption.create(
                            ParticleTypes.FLASH,
                            0xFFFFAA
                    ),
                    current.x,
                    current.y,
                    current.z,
                    1,
                    0.0D,
                    0.0D,
                    0.0D,
                    0.0D
            );
        }
    }

    /**
     * Обрабатывает фактическое столкновение с домом.
     */
    private static void impact(
            ServerLevel level,
            MeteorFlight flight
    ) {

        Vec3 position =
                flight.target.position();

        /*
         * Убираем визуальные части ядра.
         */
        for (MeteorPiece piece : flight.pieces) {

            FallingBlockEntity entity =
                    piece.entity();

            if (!entity.isRemoved()) {
                entity.discard();
            }
        }

        /*
         * Настоящий серверный взрыв.
         *
         * BLOCK разрешает разрушать блоки.
         * true включает возможность возникновения огня.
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

        /*
         * Дополнительная ударная вспышка.
         */
        level.sendParticles(
                ParticleTypes.EXPLOSION_EMITTER,
                position.x,
                position.y,
                position.z,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        level.sendParticles(
                ColorParticleOption.create(
                        ParticleTypes.FLASH,
                        0xFFFFAA
                ),
                position.x,
                position.y,
                position.z,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        /*
         * Огненный выброс.
         */
        level.sendParticles(
                ParticleTypes.FLAME,
                position.x,
                position.y,
                position.z,
                65,
                2.0D,
                1.3D,
                2.0D,
                0.12D
        );

        /*
         * Раскалённые осколки.
         */
        level.sendParticles(
                ParticleTypes.LAVA,
                position.x,
                position.y,
                position.z,
                35,
                1.8D,
                1.2D,
                1.8D,
                0.12D
        );

        /*
         * Большое облако дыма.
         */
        level.sendParticles(
                ParticleTypes.LARGE_SMOKE,
                position.x,
                position.y,
                position.z,
                48,
                1.8D,
                1.3D,
                1.8D,
                0.055D
        );

        /*
         * Дополнительный громовой акцент.
         */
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
     * Проигрывает звук через серверную команду.
     *
     * Это также позволяет воспроизводить звук
     * непосредственно в измерении катсцены.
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

    private static double lerp(
            double start,
            double end,
            double progress
    ) {

        return start
                + (end - start) * progress;
    }

    /**
     * Останавливает активные метеориты.
     *
     * Вызывается при досрочном завершении катсцены.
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
                "Cinematic meteor shower stopped and cleaned up."
        );
    }
}