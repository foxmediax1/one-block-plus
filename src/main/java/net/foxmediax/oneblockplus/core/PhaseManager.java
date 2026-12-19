package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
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

    private static final String COUNTER_OBJECTIVE =
            "ija-a4-counter";

    private static final String COOLDOWN_OBJECTIVE =
            "ija-a4-cooldown";

    private static final String UPGRADE_SECONDS_OBJECTIVE =
            "ija-a4-upgrade-seconds-left";

    private PhaseManager() {
    }

    /**
     * Регистрирует внутреннюю команду Java-диспетчера.
     *
     * Команда вызывается непосредственно из оригинальной
     * функции generated/phase/manager.
     */
    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .requires(source -> true)
                                    .then(
                                            Commands.literal("phase")
                                                    .executes(context ->
                                                            execute(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java phase dispatcher registered."
        );
    }

    /**
     * Выполняет диспетчер фаз от имени маркера.
     */
    private static int execute(CommandSourceStack source) {

        Entity marker = source.getEntity();

        if (marker == null) {
            return 0;
        }

        if (marker.getType() != EntityType.MARKER) {
            return 0;
        }

        if (!marker.entityTags().contains(BLOCK_TAG)) {
            return 0;
        }

        if (!marker.entityTags().contains(JAVA_MANAGED_TAG)) {
            return 0;
        }

        if (!(marker.level() instanceof ServerLevel level)) {
            return 0;
        }

        Scoreboard scoreboard = level.getScoreboard();

        Objective counterObjective =
                scoreboard.getObjective(COUNTER_OBJECTIVE);

        Objective cooldownObjective =
                scoreboard.getObjective(COOLDOWN_OBJECTIVE);

        Objective upgradeSecondsObjective =
                scoreboard.getObjective(UPGRADE_SECONDS_OBJECTIVE);

        /*
         * Если нужных целей нет, не устанавливаем маркер
         * успешной обработки. Тогда сработает резервная функция.
         */
        if (counterObjective == null
                || cooldownObjective == null
                || upgradeSecondsObjective == null) {

            OneBlockPlus.LOGGER.error(
                    "Java phase dispatcher: scoreboard objectives are missing."
            );

            return 0;
        }

        /*
         * ТОЧНОЕ ПОВТОРЕНИЕ ПЕРВОЙ КОМАНДЫ
         * ИСХОДНОГО generated/phase/manager:
         *
         * scoreboard players set @e[tag=ija-a4-mined]
         * ija-a4-cooldown 5
         */
        for (Entity entity : level.getAllEntities()) {

            if (entity == null) {
                continue;
            }

            if (entity.entityTags().contains(MINED_TAG)) {
                scoreboard.getOrCreatePlayerScore(
                        entity,
                        cooldownObjective
                ).set(5);
            }
        }

        ScoreAccess counterScore =
                scoreboard.getOrCreatePlayerScore(
                        marker,
                        counterObjective
                );

        ScoreAccess cooldownScore =
                scoreboard.getOrCreatePlayerScore(
                        marker,
                        cooldownObjective
                );

        ScoreAccess upgradeSecondsScore =
                scoreboard.getOrCreatePlayerScore(
                        marker,
                        upgradeSecondsObjective
                );

        int counter = counterScore.get();
        int cooldown = cooldownScore.get();

        /*
         * Исходный диспетчер выполняет переходы
         * исключительно при cooldown == 1.
         */
        if (cooldown == 1) {

            /*
             * Защита на случай, когда таймер улучшения
             * ещё активен.
             */
            if (upgradeSecondsScore.get() <= 0) {

                dispatchPhase(
                        source,
                        level,
                        marker,
                        counter,
                        counterScore,
                        upgradeSecondsScore
                );

                OneBlockPlus.LOGGER.info(
                        "Java phase dispatch completed. Counter: {}",
                        counter
                );
            }
        }

        /*
         * Сообщаем об успешной обработке обёртке datapack.
         * Она не должна запускать старый диспетчер второй раз.
         */
        marker.addTag(PHASE_PROCESSED_TAG);

        return 1;
    }

    /**
     * Выбирает фазу по оригинальным значениям счётчика.
     */
    private static void dispatchPhase(
            CommandSourceStack source,
            ServerLevel level,
            Entity marker,
            int counter,
            ScoreAccess counterScore,
            ScoreAccess upgradeSecondsScore
    ) {

        // Фаза 00: блоки 1–47.
        if (counter >= 1 && counter <= 47) {

            runOriginalFunction(
                    source,
                    "ija-one-block:generated/phase/00"
            );
        }

        // Улучшение после 48-го блока: 10 секунд.
        else if (counter == 48) {

            startUpgrade(
                    source,
                    upgradeSecondsScore,
                    10
            );
        }

        // Фаза 01: блоки 49–282.
        else if (counter >= 49 && counter <= 282) {

            runOriginalFunction(
                    source,
                    "ija-one-block:generated/phase/01"
            );
        }

        // Улучшение после 283-го блока: 20 секунд.
        else if (counter == 283) {

            startUpgrade(
                    source,
                    upgradeSecondsScore,
                    20
            );
        }

        // Фаза 02: блоки 284–673.
        else if (counter >= 284 && counter <= 673) {

            runOriginalFunction(
                    source,
                    "ija-one-block:generated/phase/02"
            );
        }

        // Улучшение после 674-го блока: 30 секунд.
        else if (counter == 674) {

            startUpgrade(
                    source,
                    upgradeSecondsScore,
                    30
            );
        }

        // Фаза 03: блоки 675–1150.
        else if (counter >= 675 && counter <= 1150) {

            runOriginalFunction(
                    source,
                    "ija-one-block:generated/phase/03"
            );
        }

        // Улучшение после 1151-го блока: 40 секунд.
        else if (counter == 1151) {

            startUpgrade(
                    source,
                    upgradeSecondsScore,
                    40
            );
        }

        // Фаза 04: блоки 1152–1703.
        else if (counter >= 1152 && counter <= 1703) {

            runOriginalFunction(
                    source,
                    "ija-one-block:generated/phase/04"
            );
        }

        // Улучшение после 1704-го блока: 50 секунд.
        else if (counter == 1704) {

            startUpgrade(
                    source,
                    upgradeSecondsScore,
                    50
            );
        }

        // Фаза 05: блоки 1705–2328.
        else if (counter >= 1705 && counter <= 2328) {

            runOriginalFunction(
                    source,
                    "ija-one-block:generated/phase/05"
            );
        }

        // Улучшение после 2329-го блока: 60 секунд.
        else if (counter == 2329) {

            startUpgrade(
                    source,
                    upgradeSecondsScore,
                    60
            );
        }

        // Фаза 06: блоки 2330–3074.
        else if (counter >= 2330 && counter <= 3074) {

            runOriginalFunction(
                    source,
                    "ija-one-block:generated/phase/06"
            );
        }

        // Улучшение после 3075-го блока: 70 секунд.
        else if (counter == 3075) {

            startUpgrade(
                    source,
                    upgradeSecondsScore,
                    70
            );
        }

        // Фаза 07: блоки 3076–3814.
        else if (counter >= 3076 && counter <= 3814) {

            runOriginalFunction(
                    source,
                    "ija-one-block:generated/phase/07"
            );
        }

        // Улучшение после 3815-го блока: 80 секунд.
        else if (counter == 3815) {

            startUpgrade(
                    source,
                    upgradeSecondsScore,
                    80
            );
        }

        // Фаза 08: блоки 3816–4589.
        else if (counter >= 3816 && counter <= 4589) {

            runOriginalFunction(
                    source,
                    "ija-one-block:generated/phase/08"
            );
        }

        // Улучшение после 4590-го блока: 90 секунд.
        else if (counter == 4590) {

            startUpgrade(
                    source,
                    upgradeSecondsScore,
                    90
            );
        }

        // Фаза 09: блоки 4591–5367.
        else if (counter >= 4591 && counter <= 5367) {

            runOriginalFunction(
                    source,
                    "ija-one-block:generated/phase/09"
            );
        }

        // Улучшение после 5368-го блока: 100 секунд.
        else if (counter == 5368) {

            startUpgrade(
                    source,
                    upgradeSecondsScore,
                    100
            );
        }

        // Фаза 10: блоки 5369–6248.
        else if (counter >= 5369 && counter <= 6248) {

            runOriginalFunction(
                    source,
                    "ija-one-block:generated/phase/10"
            );
        }

        // Улучшение после 6249-го блока: 110 секунд.
        else if (counter == 6249) {

            startUpgrade(
                    source,
                    upgradeSecondsScore,
                    110
            );
        }

        /*
         * Портал Края.
         * Проверяется координата ~2 ~-2 ~ относительно маркера.
         */
        if (counter == 6247) {

            var portalPosition =
                    marker.blockPosition().offset(2, -2, 0);

            if (!level.getBlockState(portalPosition)
                    .is(Blocks.END_PORTAL_FRAME)) {

                runOriginalFunction(
                        source,
                        "ija-one-block:end-portal/spawn"
                );
            }
        }

        /*
         * Исходное ограничение максимального счётчика.
         */
        if (counter >= 6262) {

            counterScore.set(6261);

            counter = 6261;
        }

        /*
         * Генерация после завершения основных фаз.
         */
        if (counter >= 6250) {

            runOriginalFunction(
                    source,
                    "ija-one-block:generated/phase/afterphases"
            );
        }

        // Java запускает Monster Party на контрольных значениях фаз.
        MonsterPartyManager.startAutomatic(
                level,
                marker,
                counter
        );
    }

    /**
     * Запускает оригинальную функцию улучшения.
     */
    private static void startUpgrade(
            CommandSourceStack source,
            ScoreAccess upgradeSecondsScore,
            int seconds
    ) {

        upgradeSecondsScore.set(seconds);

        UpgradeManager.startUpgradeDisplay(source);
    }

    /**
     * Выполняет оригинальную функцию в контексте
     * маркера бесконечного блока.
     */
    private static void runOriginalFunction(
            CommandSourceStack source,
            String functionId
    ) {

        source.getServer()
                .getCommands()
                .performPrefixedCommand(
                        source,
                        "function " + functionId
                );
    }
}