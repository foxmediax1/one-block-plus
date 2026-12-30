package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

public final class CinematicBeaconLightningManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int STRIKE_DELAY = 75;
    private static final int WARNING_INTERVAL = 8;

    private static final Map<
            ResourceKey<Level>,
            BeaconSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicBeaconLightningManager() {
    }

    private static final class BeaconSession {

        private final ServerLevel level;

        private final int platformY;

        private final Map<BlockPos, BlockState> decorations =
                new HashMap<>();

        private int age;

        private boolean struck;

        private BeaconSession(
                ServerLevel level,
                int platformY
        ) {

            this.level = level;
            this.platformY = platformY;
        }

        private BlockPos beaconPosition() {

            return new BlockPos(
                    CENTER_X,
                    platformY + 5,
                    CENTER_Z
            );
        }
    }

    /*
     * ==============================================
     * РЕГИСТРАЦИЯ
     * ==============================================
     */

    private static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicBeaconLightningManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic beacon lightning manager registered."
        );
    }

    /*
     * ==============================================
     * ЗАПУСК
     * ==============================================
     */

    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        register();

        stop(level);

        int platformY =
                CinematicSurfaceBeaconManager.getPlatformY(level);

        if (platformY <= level.getMinY()) {

            OneBlockPlus.LOGGER.warn(
                    "Beacon effects cancelled: platform height is unavailable."
            );

            return;
        }

        BlockPos beacon =
                new BlockPos(
                        CENTER_X,
                        platformY + 5,
                        CENTER_Z
                );

        if (!level.getBlockState(beacon).is(Blocks.BEACON)) {

            OneBlockPlus.LOGGER.warn(
                    "Beacon effects cancelled: beacon block was not found."
            );

            return;
        }

        BeaconSession session =
                new BeaconSession(
                        level,
                        platformY
                );

        SESSIONS.put(
                level.dimension(),
                session
        );

        buildAppearance(session);

        OneBlockPlus.LOGGER.info(
                "Beacon appearance completed. Lightning strike scheduled."
        );
    }

    /*
     * ==============================================
     * ДЕКОРАТИВНЫЕ ЭЛЕМЕНТЫ
     * ==============================================
     */

    private static void buildAppearance(
            BeaconSession session
    ) {

        ServerLevel level = session.level;
        int y = session.platformY;

        /*
         * Тёмное обрамление по периметру.
         */
        for (int offset = -7;
             offset <= 7;
             offset++) {

            placeDecoration(
                    session,
                    CENTER_X + offset,
                    y + 1,
                    CENTER_Z - 7,
                    Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
            );

            placeDecoration(
                    session,
                    CENTER_X + offset,
                    y + 1,
                    CENTER_Z + 7,
                    Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
            );

            placeDecoration(
                    session,
                    CENTER_X - 7,
                    y + 1,
                    CENTER_Z + offset,
                    Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
            );

            placeDecoration(
                    session,
                    CENTER_X + 7,
                    y + 1,
                    CENTER_Z + offset,
                    Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
            );
        }

        /*
         * Угловые кристаллы.
         */
        for (int dx : new int[]{-7, 7}) {

            for (int dz : new int[]{-7, 7}) {

                placeDecoration(
                        session,
                        CENTER_X + dx,
                        y + 2,
                        CENTER_Z + dz,
                        Blocks.CRYING_OBSIDIAN.defaultBlockState()
                );
            }
        }

        /*
         * Четыре высокие пилона.
         */
        int[][] pillars = {
                {6, 0},
                {-6, 0},
                {0, 6},
                {0, -6}
        };

        for (int[] pillar : pillars) {

            int x = CENTER_X + pillar[0];
            int z = CENTER_Z + pillar[1];

            placeDecoration(
                    session,
                    x,
                    y + 1,
                    z,
                    Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
            );

            placeDecoration(
                    session,
                    x,
                    y + 2,
                    z,
                    Blocks.CRYING_OBSIDIAN.defaultBlockState()
            );

            placeDecoration(
                    session,
                    x,
                    y + 3,
                    z,
                    Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
            );

            placeDecoration(
                    session,
                    x,
                    y + 4,
                    z,
                    Blocks.AMETHYST_BLOCK.defaultBlockState()
            );

            placeDecoration(
                    session,
                    x,
                    y + 5,
                    z,
                    Blocks.LIGHTNING_ROD.defaultBlockState()
            );
        }

        /*
         * Энергетические стержни вокруг маяка.
         */
        for (int offset : new int[]{-2, 2}) {

            placeDecoration(
                    session,
                    CENTER_X + offset,
                    y + 6,
                    CENTER_Z,
                    Blocks.END_ROD.defaultBlockState()
            );

            placeDecoration(
                    session,
                    CENTER_X,
                    y + 6,
                    CENTER_Z + offset,
                    Blocks.END_ROD.defaultBlockState()
            );
        }

        Vec3 center =
                Vec3.atCenterOf(
                        session.beaconPosition()
                );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                center,
                52,
                4.0D,
                4.0D,
                4.0D,
                0.14D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                center,
                44,
                3.0D,
                3.0D,
                3.0D,
                0.045D
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                center,
                55,
                3.0D,
                3.0D,
                3.0D,
                0.12D
        );

        playSound(
                level,
                center,
                "minecraft:block.beacon.activate",
                2.0F,
                0.7F
        );
    }

    private static void placeDecoration(
            BeaconSession session,
            int x,
            int y,
            int z,
            BlockState state
    ) {

        ServerLevel level =
                session.level;

        if (y < level.getMinY()
                || y >= level.getMaxY()) {
            return;
        }

        BlockPos position =
                new BlockPos(x, y, z);

        if (!level.getBlockState(position).isAir()) {
            return;
        }

        level.setBlock(
                position,
                state,
                3
        );

        session.decorations.put(
                position,
                state
        );
    }

    /*
     * ==============================================
     * СЕРВЕРНЫЙ ЦИКЛ
     * ==============================================
     */

    private static void tick(MinecraftServer server) {

        for (BeaconSession session :
                new ArrayList<>(SESSIONS.values())) {

            if (session.level.players().isEmpty()) {

                stop(session.level);

                continue;
            }

            session.age++;

            if (!session.struck
                    && session.age < STRIKE_DELAY
                    && session.age % WARNING_INTERVAL == 0) {

                emitWarning(session);
            }

            if (!session.struck
                    && session.age >= STRIKE_DELAY) {

                strikeBeacon(session);
            }

            if (session.struck
                    && session.age % 24 == 0) {

                emitAftershock(session);
            }
        }
    }

    /*
     * ==============================================
     * ПРЕДВЕСТНИК УДАРА
     * ==============================================
     */

    private static void emitWarning(
            BeaconSession session
    ) {

        Vec3 center =
                Vec3.atCenterOf(
                        session.beaconPosition()
                );

        double progress =
                Math.min(
                        1.0D,
                        session.age / (double) STRIKE_DELAY
                );

        int count =
                5 + (int) (progress * 24.0D);

        sendParticles(
                session.level,
                ParticleTypes.ELECTRIC_SPARK,
                center,
                count,
                1.2D,
                1.4D,
                1.2D,
                0.15D
        );

        sendParticles(
                session.level,
                ParticleTypes.END_ROD,
                center,
                Math.max(2, count / 3),
                0.8D,
                1.2D,
                0.8D,
                0.05D
        );
    }

    /*
     * ==============================================
     * УДАР МОЛНИИ
     * ==============================================
     */

    private static void strikeBeacon(
            BeaconSession session
    ) {

        ServerLevel level =
                session.level;

        BlockPos beaconPosition =
                session.beaconPosition();

        if (!level.getBlockState(beaconPosition).is(Blocks.BEACON)) {

            session.struck = true;

            OneBlockPlus.LOGGER.warn(
                    "Beacon strike skipped: beacon was already destroyed."
            );

            return;
        }

        session.struck = true;

        Vec3 impact =
                Vec3.atCenterOf(beaconPosition);

        LightningBolt lightning =
                new LightningBolt(
                        EntityType.LIGHTNING_BOLT,
                        level
                );

        lightning.setVisualOnly(true);

        lightning.setPos(
                impact.x,
                impact.y + 0.5D,
                impact.z
        );

        level.addFreshEntity(lightning);

        sendParticles(
                level,
                ColorParticleOption.create(
                        ParticleTypes.FLASH,
                        0xE8F7FF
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
                new BlockParticleOption(
                        ParticleTypes.BLOCK,
                        Blocks.BEACON.defaultBlockState()
                ),
                impact,
                45,
                0.6D,
                0.8D,
                0.6D,
                0.12D
        );

        sendParticles(
                level,
                new BlockParticleOption(
                        ParticleTypes.BLOCK,
                        Blocks.IRON_BLOCK.defaultBlockState()
                ),
                impact,
                75,
                1.2D,
                0.8D,
                1.2D,
                0.16D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                impact,
                100,
                2.0D,
                2.0D,
                2.0D,
                0.3D
        );

        sendParticles(
                level,
                ParticleTypes.LARGE_SMOKE,
                impact,
                45,
                1.2D,
                1.0D,
                1.2D,
                0.055D
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                impact,
                80,
                1.8D,
                1.5D,
                1.8D,
                0.22D
        );

        /*
         * Ломаем маяк.
         */
        level.setBlock(
                beaconPosition,
                Blocks.AIR.defaultBlockState(),
                3
        );

        /*
         * Убираем цветное стекло над маяком.
         */
        level.setBlock(
                beaconPosition.above(),
                Blocks.AIR.defaultBlockState(),
                3
        );

        /*
         * Разрушаем верхний железный слой 3x3.
         */
        for (int dx = -1; dx <= 1; dx++) {

            for (int dz = -1; dz <= 1; dz++) {

                BlockPos position =
                        new BlockPos(
                                CENTER_X + dx,
                                session.platformY + 4,
                                CENTER_Z + dz
                        );

                if (level.getBlockState(position).is(Blocks.IRON_BLOCK)) {

                    level.setBlock(
                            position,
                            Blocks.AIR.defaultBlockState(),
                            3
                    );
                }
            }
        }

        /*
         * Осколки заражённого обсидиана в воронке.
         */
        int[][] corruptionPoints = {
                {1, 0},
                {-1, 0},
                {0, 1},
                {0, -1}
        };

        for (int[] point : corruptionPoints) {

            BlockPos position =
                    new BlockPos(
                            CENTER_X + point[0],
                            session.platformY + 4,
                            CENTER_Z + point[1]
                    );

            level.setBlock(
                    position,
                    Blocks.CRYING_OBSIDIAN.defaultBlockState(),
                    3
            );
        }

        /*
         * Ломаем один из внешних разрядников.
         */
        BlockPos brokenRod =
                new BlockPos(
                        CENTER_X + 6,
                        session.platformY + 5,
                        CENTER_Z
                );

        level.setBlock(
                brokenRod,
                Blocks.AIR.defaultBlockState(),
                3
        );

        playSound(
                level,
                impact,
                "minecraft:entity.lightning_bolt.thunder",
                4.0F,
                0.65F
        );

        playSound(
                level,
                impact,
                "minecraft:entity.generic.explode",
                2.8F,
                0.55F
        );

        playSound(
                level,
                impact,
                "minecraft:block.beacon.deactivate",
                3.0F,
                0.55F
        );

        OneBlockPlus.LOGGER.info(
                "Lightning struck and damaged the cinematic beacon."
        );
    }

    /*
     * ==============================================
     * ПОСЛЕДСТВИЯ УДАРА
     * ==============================================
     */

    private static void emitAftershock(
            BeaconSession session
    ) {

        Vec3 position =
                Vec3.atCenterOf(
                        new BlockPos(
                                CENTER_X,
                                session.platformY + 5,
                                CENTER_Z
                        )
                );

        sendParticles(
                session.level,
                ParticleTypes.ELECTRIC_SPARK,
                position,
                9,
                1.4D,
                1.0D,
                1.4D,
                0.065D
        );

        sendParticles(
                session.level,
                ParticleTypes.ASH,
                position,
                7,
                1.0D,
                1.0D,
                1.0D,
                0.025D
        );
    }

    /*
     * ==============================================
     * ОСТАНОВКА
     * ==============================================
     */

    public static void stop(ServerLevel level) {

        BeaconSession session =
                SESSIONS.remove(level.dimension());

        if (session == null) {
            return;
        }

        for (Map.Entry<BlockPos, BlockState> entry :
                session.decorations.entrySet()) {

            BlockPos position =
                    entry.getKey();

            BlockState expected =
                    entry.getValue();

            if (level.getBlockState(position).equals(expected)) {

                level.setBlock(
                        position,
                        Blocks.AIR.defaultBlockState(),
                        3
                );
            }
        }

        session.decorations.clear();

        OneBlockPlus.LOGGER.info(
                "Cinematic beacon effects stopped."
        );
    }

    /*
     * ==============================================
     * ЧАСТИЦЫ
     * ==============================================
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

    /*
     * ==============================================
     * ЗВУК
     * ==============================================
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
}