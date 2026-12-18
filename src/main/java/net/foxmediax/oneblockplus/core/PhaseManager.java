package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class PhaseManager {

    private static final String BLOCK_TAG = "ija-a4-block";
    private static final String MINED_TAG = "ija-a4-mined";
    private static final String JAVA_MANAGED_TAG = "ija-a4-java-managed";

    private static final String PHASE_PROCESSED_TAG =
            "ija-a4-phase-java-processed";

    private static final String UPGRADE_STARTED_TAG =
            "ija-a4-phase-upgrade-started";

    private static final String COUNTER_OBJECTIVE =
            "ija-a4-counter";

    private static final String COOLDOWN_OBJECTIVE =
            "ija-a4-cooldown";

    private static final String UPGRADE_SECONDS_OBJECTIVE =
            "ija-a4-upgrade-seconds-left";

    private static boolean registered;
    private static boolean missingObjectivesLogged;

    private PhaseManager() {
    }

    /**
     * Регистрирует Java-диспетчер в начале серверного тика.
     */
    public static void register() {

        if (registered) {
            return;
        }

        registered = true;

        ServerTickEvents.START_SERVER_TICK.register(
                PhaseManager::tick
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java phase manager registered."
        );
    }

    /**
     * Проверяет состояние бесконечного блока.
     *
     * Вызывается после Java-менеджера бесконечного блока.
     */
    private static void tick(MinecraftServer server) {

        ServerLevel level = server.overworld();

        if (level == null) {
            return;
        }

        Scoreboard scoreboard = level.getScoreboard();

        Objective counterObjective =
                scoreboard.getObjective(COUNTER_OBJECTIVE);

        Objective cooldownObjective =
                scoreboard.getObjective(COOLDOWN_OBJECTIVE);

        Objective upgradeSecondsObjective =
                scoreboard.getObjective(UPGRADE_SECONDS_OBJECTIVE);

        if (counterObjective == null
                || cooldownObjective == null
                || upgradeSecondsObjective == null) {

            if (!missingObjectivesLogged) {
                OneBlockPlus.LOGGER.error(
                        "Java phase manager: required scoreboard objectives are missing."
                );

                missingObjectivesLogged = true;
            }

            return;
        }

        for (Entity marker : level.getAllEntities()) {

            if (marker.getType() != EntityType.MARKER) {
                continue;
            }

            if (!marker.entityTags().contains(BLOCK_TAG)) {
                continue;
            }

            if (!marker.entityTags().contains(JAVA_MANAGED_TAG)) {
                continue;
            }

            /*
             * Оригинальная система сначала обрабатывает добычу
             * и устанавливает кулдаун. Пока маркер помечен
             * как добытый, диспетчер фаз не запускаем.
             */
            if (marker.entityTags().contains(MINED_TAG)) {
                continue;
            }

            ScoreAccess cooldownScore =
                    scoreboard.getOrCreatePlayerScore(
                            marker,
                            cooldownObjective
                    );

            if (cooldownScore.get() != 1) {
                continue;
            }

            ScoreAccess upgradeSecondsScore =
                    scoreboard.getOrCreatePlayerScore(
                            marker,
                            upgradeSecondsObjective
                    );

            /*
             * Во время улучшения выбор следующей фазы
             * не выполняется.
             */
            if (upgradeSecondsScore.get() > 0) {
                continue;
            }

            ScoreAccess counterScore =
                    scoreboard.getOrCreatePlayerScore(
                            marker,
                            counterObjective
                    );

            int counter = counterScore.get();

            CommandSourceStack source =
                    server.createCommandSourceStack()
                            .withLevel(level)
                            .withPosition(marker.position())
                            .withEntity(marker)
                            .withPermission(PermissionSet.ALL_PERMISSIONS);

            dispatchPhase(
                    server,
                    level,
                    marker,
                    source,
                    counter,
                    counterScore,
                    upgradeSecondsScore
            );
        }
    }

    /**
     * Выбирает фазу по оригинальным значениям счётчика.
     */
    private static void dispatchPhase(
            MinecraftServer server,
            ServerLevel level,
            Entity marker,
            CommandSourceStack source,
            int counter,
            ScoreAccess counterScore,
            ScoreAccess upgradeSecondsScore
    ) {

        // Фаза 00: блоки 1–47.
        if (counter >= 1 && counter <= 47) {

            runFunction(
                    server,
                    source,
                    "ija-one-block:generated/phase/00"
            );
        }

        // Улучшение после 48-го блока.
        else if (counter == 48) {

            startUpgrade(
                    server,
                    source,
                    marker,
                    upgradeSecondsScore,
                    10
            );
        }

        // Фаза 01: блоки 49–282.
        else if (counter >= 49 && counter <= 282) {

            runFunction(
                    server,
                    source,
                    "ija-one-block:generated/phase/01"
            );
        }

        // Улучшение после 283-го блока.
        else if (counter == 283) {

            startUpgrade(
                    server,
                    source,
                    marker,
                    upgradeSecondsScore,
                    20
            );
        }

        // Фаза 02: блоки 284–673.
        else if (counter >= 284 && counter <= 673) {

            runFunction(
                    server,
                    source,
                    "ija-one-block:generated/phase/02"
            );
        }

        // Улучшение после 674-го блока.
        else if (counter == 674) {

            startUpgrade(
                    server,
                    source,
                    marker,
                    upgradeSecondsScore,
                    30
            );
        }

        // Фаза 03: блоки 675–1150.
        else if (counter >= 675 && counter <= 1150) {

            runFunction(
                    server,
                    source,
                    "ija-one-block:generated/phase/03"
            );
        }

        // Улучшение после 1151-го блока.
        else if (counter == 1151) {

            startUpgrade(
                    server,
                    source,
                    marker,
                    upgradeSecondsScore,
                    40
            );
        }

        // Фаза 04: блоки 1152–1703.
        else if (counter >= 1152 && counter <= 1703) {

            runFunction(
                    server,
                    source,
                    "ija-one-block:generated/phase/04"
            );
        }

        // Улучшение после 1704-го блока.
        else if (counter == 1704) {

            startUpgrade(
                    server,
                    source,
                    marker,
                    upgradeSecondsScore,
                    50
            );
        }

        // Фаза 05: блоки 1705–2328.
        else if (counter >= 1705 && counter <= 2328) {

            runFunction(
                    server,
                    source,
                    "ija-one-block:generated/phase/05"
            );
        }

        // Улучшение после 2329-го блока.
        else if (counter == 2329) {

            startUpgrade(
                    server,
                    source,
                    marker,
                    upgradeSecondsScore,
                    60
            );
        }

        // Фаза 06: блоки 2330–3074.
        else if (counter >= 2330 && counter <= 3074) {

            runFunction(
                    server,
                    source,
                    "ija-one-block:generated/phase/06"
            );
        }

        // Улучшение после 3075-го блока.
        else if (counter == 3075) {

            startUpgrade(
                    server,
                    source,
                    marker,
                    upgradeSecondsScore,
                    70
            );
        }

        // Фаза 07: блоки 3076–3814.
        else if (counter >= 3076 && counter <= 3814) {

            runFunction(
                    server,
                    source,
                    "ija-one-block:generated/phase/07"
            );
        }

        // Улучшение после 3815-го блока.
        else if (counter == 3815) {

            startUpgrade(
                    server,
                    source,
                    marker,
                    upgradeSecondsScore,
                    80
            );
        }

        // Фаза 08: блоки 3816–4589.
        else if (counter >= 3816 && counter <= 4589) {

            runFunction(
                    server,
                    source,
                    "ija-one-block:generated/phase/08"
            );
        }

        // Улучшение после 4590-го блока.
        else if (counter == 4590) {

            startUpgrade(
                    server,
                    source,
                    marker,
                    upgradeSecondsScore,
                    90
            );
        }

        // Фаза 09: блоки 4591–5367.
        else if (counter >= 4591 && counter <= 5367) {

            runFunction(
                    server,
                    source,
                    "ija-one-block:generated/phase/09"
            );
        }

        // Улучшение после 5368-го блока.
        else if (counter == 5368) {

            startUpgrade(
                    server,
                    source,
                    marker,
                    upgradeSecondsScore,
                    100
            );
        }

        // Фаза 10: блоки 5369–6248.
        else if (counter >= 5369 && counter <= 6248) {

            runFunction(
                    server,
                    source,
                    "ija-one-block:generated/phase/10"
            );
        }

        // Последнее улучшение.
        else if (counter == 6249) {

            startUpgrade(
                    server,
                    source,
                    marker,
                    upgradeSecondsScore,
                    110
            );
        }

        /*
         * Оригинальная проверка портала Края.
         * Выполняется после обработки фазы 10.
         */
        if (counter == 6247) {

            BlockPos portalPosition =
                    marker.blockPosition().offset(2, -2, 0);

            if (!level.getBlockState(portalPosition)
                    .is(Blocks.END_PORTAL_FRAME)) {

                runFunction(
                        server,
                        source,
                        "ija-one-block:end-portal/spawn"
                );
            }
        }

        /*
         * Ограничение счётчика после завершения основных фаз.
         */
        if (counter >= 6262) {

            counterScore.set(6261);

            counter = 6261;
        }

        /*
         * Бесконечная генерация после основных фаз.
         */
        if (counter >= 6250) {

            runFunction(
                    server,
                    source,
                    "ija-one-block:generated/phase/afterphases"
            );
        }

        /*
         * Сообщаем datapack-менеджеру, что Java уже обработала
         * этот вызов. Благодаря этому не будет двойного запуска.
         */
        marker.addTag(PHASE_PROCESSED_TAG);
    }

    /**
     * Запускает интервал улучшения.
     */
    private static void startUpgrade(
            MinecraftServer server,
            CommandSourceStack source,
            Entity marker,
            ScoreAccess upgradeSecondsScore,
            int seconds
    ) {

        upgradeSecondsScore.set(seconds);

        /*
         * datapack не должен запускать таймер улучшения
         * в тот же тик, когда Java только создала улучшение.
         */
        marker.addTag(UPGRADE_STARTED_TAG);

        runFunction(
                server,
                source,
                "ija-one-block:generated/phase/start-upgrade"
        );
    }

    /**
     * Выполняет исходную функцию от имени маркера
     * и в его координатах.
     */
    private static void runFunction(
            MinecraftServer server,
            CommandSourceStack source,
            String function
    ) {

        server.getCommands().performPrefixedCommand(
                source,
                "function " + function
        );
    }
}