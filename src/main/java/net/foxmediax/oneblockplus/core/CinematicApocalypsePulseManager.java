package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class CinematicApocalypsePulseManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    /*
     * Радиус охватывает практически всю область,
     * которую загружает CinematicWorldBuildManager.
     */
    private static final int AREA_RADIUS = 86;

    /*
     * Интервал между ударами.
     * Молнии появляются не синхронно и не в одном месте.
     */
    private static final int MIN_STRIKE_INTERVAL = 20;
    private static final int MAX_STRIKE_INTERVAL = 38;

    /*
     * В центре деревни удары появляются реже,
     * основная часть приходится на окружающую местность.
     */
    private static final int VILLAGE_QUIET_RADIUS = 22;

    /*
     * Вероятность дополнительного близкого удара:
     * 1 из 5.
     */
    private static final int DOUBLE_STRIKE_CHANCE = 5;

    private static final Map<
            ResourceKey<Level>,
            PulseSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicApocalypsePulseManager() {
    }

    private static final class PulseSession {

        private final ServerLevel level;

        private int age;

        private int nextStrikeTick;

        private PulseSession(ServerLevel level) {

            this.level = level;

            this.nextStrikeTick =
                    18 + level.getRandom().nextInt(18);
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
                CinematicApocalypsePulseManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic surface lightning manager registered."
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

        SESSIONS.put(
                level.dimension(),
                new PulseSession(level)
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic surface lightning storm started."
        );
    }

    /*
     * ==============================================
     * СЕРВЕРНЫЙ ЦИКЛ
     * ==============================================
     */

    private static void tick(MinecraftServer server) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                PulseSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            PulseSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                iterator.remove();

                continue;
            }

            session.age++;

            if (session.age < session.nextStrikeTick) {
                continue;
            }

            spawnSurfaceLightning(session);

            int interval =
                    MIN_STRIKE_INTERVAL
                            + session.level.getRandom().nextInt(
                            MAX_STRIKE_INTERVAL
                                    - MIN_STRIKE_INTERVAL + 1
                    );

            session.nextStrikeTick =
                    session.age + interval;
        }
    }

    /*
     * ==============================================
     * МОЛНИЯ В СЛУЧАЙНОЙ ТОЧКЕ МИРА
     * ==============================================
     */

    private static void spawnSurfaceLightning(
            PulseSession session
    ) {

        ServerLevel level =
                session.level;

        var random =
                level.getRandom();

        for (int attempt = 0; attempt < 48; attempt++) {

            int x =
                    CENTER_X
                            - AREA_RADIUS
                            + random.nextInt(AREA_RADIUS * 2 + 1);

            int z =
                    CENTER_Z
                            - AREA_RADIUS
                            + random.nextInt(AREA_RADIUS * 2 + 1);

            /*
             * Реже выбираем сам центр деревни,
             * чтобы молнии не били постоянно над домами.
             */
            int dx =
                    x - CENTER_X;

            int dz =
                    z - CENTER_Z;

            int distanceSquared =
                    dx * dx + dz * dz;

            int quietRadiusSquared =
                    VILLAGE_QUIET_RADIUS
                            * VILLAGE_QUIET_RADIUS;

            if (distanceSquared < quietRadiusSquared
                    && random.nextInt(4) != 0) {

                continue;
            }

            if (!spawnLightningAtSurface(
                    level,
                    x,
                    z
            )) {
                continue;
            }

            /*
             * Иногда рядом с первым ударом
             * появляется второй.
             */
            if (random.nextInt(DOUBLE_STRIKE_CHANCE) == 0) {

                spawnNearbyLightning(
                        level,
                        x,
                        z
                );
            }

            return;
        }

        OneBlockPlus.LOGGER.debug(
                "Cinematic surface lightning skipped: no suitable loaded position."
        );
    }

    /*
     * ==============================================
     * ДОПОЛНИТЕЛЬНЫЙ УДАР РЯДОМ
     * ==============================================
     */

    private static void spawnNearbyLightning(
            ServerLevel level,
            int originX,
            int originZ
    ) {

        var random =
                level.getRandom();

        for (int attempt = 0; attempt < 12; attempt++) {

            int offsetX =
                    6 + random.nextInt(11);

            int offsetZ =
                    6 + random.nextInt(11);

            if (random.nextBoolean()) {
                offsetX = -offsetX;
            }

            if (random.nextBoolean()) {
                offsetZ = -offsetZ;
            }

            int x =
                    originX + offsetX;

            int z =
                    originZ + offsetZ;

            if (Math.abs(x - CENTER_X) > AREA_RADIUS
                    || Math.abs(z - CENTER_Z) > AREA_RADIUS) {

                continue;
            }

            if (spawnLightningAtSurface(level, x, z)) {
                return;
            }
        }
    }

    /*
     * ==============================================
     * СОЗДАНИЕ ВАНИЛЬНОЙ МОЛНИИ
     * ==============================================
     */

    private static boolean spawnLightningAtSurface(
            ServerLevel level,
            int x,
            int z
    ) {

        int chunkX =
                Math.floorDiv(x, 16);

        int chunkZ =
                Math.floorDiv(z, 16);

        /*
         * Не генерируем новые чанки ради молнии.
         * Работаем в уже загруженной области кат-сцены.
         */
        if (!level.hasChunk(chunkX, chunkZ)) {
            return false;
        }

        int surfaceY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        x,
                        z
                );

        if (surfaceY <= level.getMinY()
                || surfaceY >= level.getMaxY()) {

            return false;
        }

        LightningBolt lightning =
                new LightningBolt(
                        EntityType.LIGHTNING_BOLT,
                        level
                );

        /*
         * Визуальный удар без урона и поджога.
         */
        lightning.setVisualOnly(true);

        /*
         * Молния появляется непосредственно
         * на высоте поверхности, а не в небе.
         */
        lightning.setPos(
                x + 0.5D,
                surfaceY,
                z + 0.5D
        );

        boolean added =
                level.addFreshEntity(lightning);

        if (added) {

            OneBlockPlus.LOGGER.debug(
                    "Cinematic surface lightning: {}, {}, {}.",
                    x,
                    surfaceY,
                    z
            );
        }

        return added;
    }

    /*
     * ==============================================
     * ОСТАНОВКА
     * ==============================================
     */

    public static void stop(ServerLevel level) {

        PulseSession session =
                SESSIONS.remove(level.dimension());

        if (session == null) {
            return;
        }

        OneBlockPlus.LOGGER.info(
                "Cinematic surface lightning storm stopped."
        );
    }
}