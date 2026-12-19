
package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax.oneblockplus.OneBlockPlus;
import java.util.ArrayList;
import java.util.List;

public final class InfiniteBlockLifecycleManager {

    private static final String BLOCK_TAG =
            "ija-a4-block";

    private static final String JAVA_MANAGED_TAG =
            "ija-a4-java-managed";

    private static final String MINED_TAG =
            "ija-a4-mined";

    private static final String PARTY_TAG =
            "ija-a4-party";

    private static final String CHEST_TAG =
            "ija-a4-chest";

    private static final String PROCESSED_TAG =
            "ija-a4-infinite-block-lifecycle-processed";

    private static final String COUNTER_OBJECTIVE =
            "ija-a4-counter";

    private static final String COOLDOWN_OBJECTIVE =
            "ija-a4-cooldown";

    private static final String UPGRADE_SECONDS_OBJECTIVE =
            "ija-a4-upgrade-seconds-left";

    private static final String PERSISTENT_BARRIER_OBJECTIVE =
            "ija-a4-persistent-barrier-counter";

    private static boolean missingObjectivesLogged;

    private InfiniteBlockLifecycleManager() {
    }

    /**
     * Регистрирует Java-команду обслуживания бесконечного блока.
     */
    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .requires(source -> true)
                                    .then(
                                            Commands.literal(
                                                    "infinite_block_lifecycle"
                                            ).executes(context ->
                                                    execute(
                                                            context.getSource()
                                                    )
                                            )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java infinite block lifecycle manager registered."
        );
    }

    /**
     * Выполняет оставшуюся логику infinite-block/manager.mcfunction.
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

        Scoreboard scoreboard = level.getScoreboard();

        Objective counterObjective =
                scoreboard.getObjective(COUNTER_OBJECTIVE);

        Objective cooldownObjective =
                scoreboard.getObjective(COOLDOWN_OBJECTIVE);

        Objective upgradeSecondsObjective =
                scoreboard.getObjective(UPGRADE_SECONDS_OBJECTIVE);

        Objective persistentBarrierObjective =
                scoreboard.getObjective(
                        PERSISTENT_BARRIER_OBJECTIVE
                );

        if (counterObjective == null
                || cooldownObjective == null
                || upgradeSecondsObjective == null
                || persistentBarrierObjective == null) {

            if (!missingObjectivesLogged) {

                OneBlockPlus.LOGGER.error(
                        "Infinite block lifecycle: scoreboard objectives are missing."
                );

                missingObjectivesLogged = true;
            }

            return 0;
        }

        missingObjectivesLogged = false;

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

        ScoreAccess persistentBarrierScore =
                scoreboard.getOrCreatePlayerScore(
                        marker,
                        persistentBarrierObjective
                );

        BlockPos blockPosition = marker.blockPosition();

        /*
         * 1. farmland заменяется землёй.
         */
        if (level.getBlockState(blockPosition).is(Blocks.FARMLAND)) {

            level.setBlock(
                    blockPosition,
                    Blocks.DIRT.defaultBlockState(),
                    3
            );
        }

        /*
         * 2. Удаляем маркеры специальных сундуков,
         * если на месте бесконечного блока больше нет сундука.
         */
        if (!level.getBlockState(blockPosition).is(Blocks.CHEST)) {

            removeChestMarkers(level);
        }

        /*
         * 3. Сохраняем исходное значение счётчика.
         * scoreboard players add @s ija-a4-counter 0
         */
        int counter = counterScore.get();

        /*
         * 4. В первых 700 блоках погода остаётся ясной.
         */
        if (counter <= 700) {

            runCommand(
                    source,
                    "weather clear 5000"
            );
        }

        /*
         * 5. Обрабатываем таймер улучшения.
         * Сам таймер уже перенесён в UpgradeManager.
         */
        if (upgradeSecondsScore.get() >= 1) {

            runCommand(
                    source,
                    "function ija-one-block:infinite-block/upgrade/manager"
            );
        }

        /*
         * 6. При нулевом счётчике блок помечается как добытый.
         */
        if (counterScore.get() == 0) {

            marker.addTag(MINED_TAG);
        }

        /*
         * После обработки улучшения перечитываем счётчик времени:
         * таймер мог завершиться в предыдущем вызове.
         */
        int upgradeSecondsLeft =
                upgradeSecondsScore.get();

        boolean mined =
                marker.entityTags().contains(MINED_TAG);

        /*
         * 7. Запускаем диспетчер фаз после добычи блока,
         * если улучшение сейчас не выполняется.
         */
        if (mined && upgradeSecondsLeft <= 0) {

            runCommand(
                    source,
                    "function ija-one-block:generated/phase/manager"
            );
        }

        /*
         * 8. Обновляем диспетчер фаз во время cooldown,
         * если блок в этот момент не добыт.
         */
        mined = marker.entityTags().contains(MINED_TAG);

        if (!mined
                && cooldownScore.get() >= 1
                && upgradeSecondsScore.get() <= 0) {

            runCommand(
                    source,
                    "function ija-one-block:generated/phase/manager"
            );
        }

        /*
         * 9. Поднимаем игрока, стоящего в точке бесконечного блока,
         * после его добычи.
         */
        if (marker.entityTags().contains(MINED_TAG)) {

            movePlayersAboveSpawn(level);
        }

        /*
         * 10. Если игрок стоит внутри защитного барьера,
         * поднимаем его на 0.3 блока.
         */
        movePlayersAboveBarrier(level);

        /*
         * 11. Защита от постоянного барьера.
         * Если барьер стоит 20 тиков, заменяем его землёй.
         */
        if (level.getBlockState(blockPosition).is(Blocks.BARRIER)) {

            persistentBarrierScore.add(1);

        } else {

            persistentBarrierScore.set(0);
        }

        if (persistentBarrierScore.get() >= 20) {

            level.setBlock(
                    blockPosition,
                    Blocks.DIRT.defaultBlockState(),
                    3
            );

            persistentBarrierScore.set(0);
        }

        /*
         * 12. Обслуживание Monster Party.
         */
        if (marker.entityTags().contains(PARTY_TAG)) {

            runCommand(
                    source,
                    "function ija-one-block:generated/monster-party/manager"
            );
        }

        /*
         * 13. Уменьшаем cooldown на один тик.
         */
        int cooldown = cooldownScore.get();

        if (cooldown > 0) {

            cooldownScore.set(cooldown - 1);
        }

        /*
         * 14. Завершаем обработку добытого блока.
         */
        marker.removeTag(MINED_TAG);

        marker.addTag(PROCESSED_TAG);

        return 1;
    }

    /**
     * Удаляет маркеры оформления специальных сундуков.
     */
    private static void removeChestMarkers(ServerLevel level) {

        List<Entity> chestMarkers = new ArrayList<>();

        for (Entity entity : level.getAllEntities()) {

            if (entity == null
                    || entity.getType() != EntityType.MARKER
                    || !entity.entityTags().contains(CHEST_TAG)) {

                continue;
            }

            chestMarkers.add(entity);
        }

        for (Entity marker : chestMarkers) {
            marker.discard();
        }
    }

    /**
     * Аналог исходной команды:
     *
     * execute if entity @s[tag=ija-a4-mined]
     * as @a[x=0,dx=0,y=60,dy=1,z=0,dz=0]
     * at @s run tp @s ~ ~.3 ~
     */
    private static void movePlayersAboveSpawn(ServerLevel level) {

        AABB spawnArea = new AABB(
                0.0D, 60.0D, 0.0D,
                1.0D, 62.0D, 1.0D
        );

        for (ServerPlayer player : level.players()) {

            if (!player.getBoundingBox().intersects(spawnArea)) {
                continue;
            }

            player.setPos(
                    player.getX(),
                    player.getY() + 0.3D,
                    player.getZ()
            );
        }
    }

    /**
     * Поднимает игроков, находящихся в области барьера.
     */
    private static void movePlayersAboveBarrier(ServerLevel level) {

        AABB barrierArea = new AABB(
                -2.0D, 60.0D, -2.0D,
                3.0D, 63.0D, 3.0D
        );

        for (ServerPlayer player : level.players()) {

            if (!player.getBoundingBox().intersects(barrierArea)) {
                continue;
            }

            BlockPos playerPosition = player.blockPosition();

            if (!level.getBlockState(playerPosition).is(Blocks.BARRIER)) {
                continue;
            }

            player.setPos(
                    player.getX(),
                    player.getY() + 0.3D,
                    player.getZ()
            );
        }
    }

    /**
     * Выполняет существующую функцию или внутреннюю Java-команду
     * от имени исходного маркера.
     */
    private static void runCommand(
            CommandSourceStack source,
            String command
    ) {

        try {

            source.getServer()
                    .getCommands()
                    .performPrefixedCommand(
                            source,
                            command
                    );

        } catch (RuntimeException exception) {

            OneBlockPlus.LOGGER.error(
                    "Failed to execute infinite block lifecycle command: {}",
                    command,
                    exception
            );
        }
    }
}
