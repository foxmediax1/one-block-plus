package net.foxmediax1.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax1.oneblockplus.OneBlockPlus;

public final class PhaseManager {

    private static final String COMMAND_ROOT = "oneblockplus_internal";

    private static final String BLOCK_TAG = "ija-a4-block";
    private static final String MINED_TAG = "ija-a4-mined";
    private static final String JAVA_MANAGED_TAG = "ija-a4-java-managed";

    private static final String COUNTER_OBJECTIVE = "ija-a4-counter";
    private static final String COOLDOWN_OBJECTIVE = "ija-a4-cooldown";
    private static final String UPGRADE_SECONDS_OBJECTIVE =
            "ija-a4-upgrade-seconds-left";

    private static boolean missingObjectivesLogged;

    private PhaseManager() {
    }

    /**
     * Регистрирует внутреннюю команду диспетчера фаз.
     *
     * Команда вызывается непосредственно из оригинальной функции
     * infinite-block/manager.mcfunction.
     */
    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, buildContext, selection) -> {

                    dispatcher.register(
                            Commands.literal(COMMAND_ROOT)
                                    .requires(PhaseManager::isManagedMarkerSource)
                                    .then(
                                            Commands.literal("phase")
                                                    .executes(context ->
                                                            execute(context.getSource())
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java phase manager registered."
        );
    }

    /**
     * Разрешает выполнение команды только от Java-управляемого
     * маркера бесконечного блока.
     */
    private static boolean isManagedMarkerSource(
            CommandSourceStack source
    ) {

        Entity entity = source.getEntity();

        return entity != null
                && entity.getType() == EntityType.MARKER
                && entity.entityTags().contains(BLOCK_TAG)
                && entity.entityTags().contains(JAVA_MANAGED_TAG);
    }

    /**
     * Главная точка входа диспетчера фаз.
     */
    private static int execute(CommandSourceStack source) {

        Entity marker = source.getEntity();

        if (marker == null
                || marker.getType() != EntityType.MARKER
                || !marker.entityTags().contains(BLOCK_TAG)
                || !marker.entityTags().contains(JAVA_MANAGED_TAG)) {

            return 0;
        }

        ServerLevel level = source.getLevel();

        OneBlockState state = OneBlockState.get(level);

        if (!state.isJavaEngineEnabled()) {
            return 0;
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
                        "Cannot run Java phase manager: required scoreboard objectives are missing."
                );

                missingObjectivesLogged = true;
            }

            return 0;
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

        /*
         * Оригинальная команда:
         *
         * scoreboard players set @e[tag=ija-a4-mined]
         * ija-a4-cooldown 5
         *
         * Устанавливаем задержку для всех сущностей,
         * помеченных как добытые.
         */
        for (Entity entity : level.getAllEntities()) {

            if (entity.entityTags().contains(MINED_TAG)) {

                scoreboard.getOrCreatePlayerScore(
                        entity,
                        cooldownObjective
                ).set(5);
            }
        }

        int counter = counterScore.get();
        int cooldown = cooldownScore.get();
        int upgradeSecondsLeft = upgradeSecondsScore.get();

        state.setBlockCounter(counter);
        state.setCooldownTicks(cooldown);
        state.setUpgradeSecondsLeft(upgradeSecondsLeft);

        /*
         * Оригинальный диспетчер вызывается только тогда,
         * когда таймер улучшения не активен,
         * а кулдаун бесконечного блока равен 1.
         */
        if (upgradeSecondsLeft > 0 || cooldown != 1) {
            return 0;
        }

        processPhase(
                source,
                level,
                marker,
                state,
                counter,
                counterScore,
                upgradeSecondsScore
        );

        state.setBlockCounter(counterScore.get());
        state.setCooldownTicks(cooldownScore.get());
        state.setUpgradeSecondsLeft(upgradeSecondsScore.get());

        return 1;
    }

    /**
     * Выбирает фазу по оригинальному счётчику карты.
     */
    private static void processPhase(
            CommandSourceStack source,
            ServerLevel level,
            Entity marker,
            OneBlockState state,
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
                    state,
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
                    state,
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
                    state,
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
                    state,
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
                    state,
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
                    state,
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
                    state,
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
                    state,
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
                    state,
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
                    state,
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
                    state,
                    upgradeSecondsScore,
                    110
            );
        }

        /*
         * Оригинальная проверка портала Края.
         *
         * Проверяется блок на 2 блока восточнее
         * и на 2 блока ниже маркера.
         */
        if (counter == 6247) {

            BlockPos portalFramePosition =
                    marker.blockPosition().offset(2, -2, 0);

            if (!level.getBlockState(portalFramePosition)
                    .is(Blocks.END_PORTAL_FRAME)) {

                runOriginalFunction(
                        source,
                        "ija-one-block:end-portal/spawn"
                );
            }
        }

        /*
         * После завершения фаз счётчик ограничивается 6261.
         */
        if (counter >= 6262) {

            counterScore.set(6261);
            counter = 6261;

            state.setBlockCounter(6261);
        }

        /*
         * Бесконечная генерация после основных фаз.
         */
        if (counter >= 6250) {

            runOriginalFunction(
                    source,
                    "ija-one-block:generated/phase/afterphases"
            );
        }
    }

    /**
     * Запускает оригинальный интервал улучшения.
     */
    private static void startUpgrade(
            CommandSourceStack source,
            OneBlockState state,
            ScoreAccess upgradeSecondsScore,
            int seconds
    ) {

        upgradeSecondsScore.set(seconds);

        state.setUpgradeSecondsLeft(seconds);

        runOriginalFunction(
                source,
                "ija-one-block:generated/phase/start-upgrade"
        );
    }

    /**
     * Вызывает оригинальную функцию в контексте
     * текущего маркера и его координат.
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