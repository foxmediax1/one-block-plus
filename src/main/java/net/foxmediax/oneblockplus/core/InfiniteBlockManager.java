
package net.foxmediax.oneblockplus.core;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.scoreboard.ReadableScoreboardScore;
import net.minecraft.scoreboard.ScoreAccess;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ServerScoreboard;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class InfiniteBlockManager
        implements OneBlockTickManager.TickHandler {

    private static final String BLOCK_TAG =
            "ija-a4-block";

    private static final String MINED_TAG =
            "ija-a4-mined";

    private static final String JAVA_MANAGED_TAG =
            "ija-a4-java-managed";

    private static final int MAX_SCORE = 2_000_000_000;

    private static final String COUNTER_OBJECTIVE =
            "ija-a4-counter";

    private static final String ALL_MINED_OBJECTIVE =
            "ija-a4-allmined";

    private static final String USER_MINED_OBJECTIVE =
            "ija-a4-usermined";

    private static final String COOLDOWN_OBJECTIVE =
            "ija-a4-cooldown";

    private static final TagKey<Block> ILLEGAL_BLOCKS =
            TagKey.create(
                    Registries.BLOCK,
                    Identifier.fromNamespaceAndPath(
                            "ija-one-block",
                            "illegal-block"
                    )
            );

    private static boolean missingObjectivesLogged;

    @Override
    public void tick(
            ServerLevel level,
            OneBlockState state
    ) {

        ServerScoreboard scoreboard = level.getScoreboard();

        ScoreboardObjective counterObjective =
                scoreboard.getObjective(COUNTER_OBJECTIVE);

        ScoreboardObjective allMinedObjective =
                scoreboard.getObjective(ALL_MINED_OBJECTIVE);

        ScoreboardObjective userMinedObjective =
                scoreboard.getObjective(USER_MINED_OBJECTIVE);

        if (counterObjective == null
                || allMinedObjective == null
                || userMinedObjective == null) {

            if (!missingObjectivesLogged) {
                OneBlockPlus.LOGGER.error(
                        "Infinite block objectives are missing. "
                                + "Java block manager is waiting "
                                + "for world initialization."
                );

                missingObjectivesLogged = true;
            }

            return;
        }

        missingObjectivesLogged = false;

        for (Entity entity : level.getAllEntities()) {

            if (entity.getType() != EntityType.MARKER) {
                continue;
            }

            if (!entity.getTags().contains(BLOCK_TAG)) {
                continue;
            }

            processBlockMarker(
                    level,
                    state,
                    scoreboard,
                    entity,
                    counterObjective,
                    allMinedObjective,
                    userMinedObjective
            );
        }
    }

    private void processBlockMarker(
            ServerLevel level,
            OneBlockState state,
            ServerScoreboard scoreboard,
            Entity marker,
            ScoreboardObjective counterObjective,
            ScoreboardObjective allMinedObjective,
            ScoreboardObjective userMinedObjective
    ) {

        ScoreAccess counterScore =
                scoreboard.getOrCreatePlayerScore(
                        marker,
                        counterObjective
                );

        BlockPos blockPosition = marker.blockPosition();

        boolean illegalBlock =
                level.getBlockState(blockPosition)
                        .is(ILLEGAL_BLOCKS);

        int previousCounter = counterScore.get();

        // Первый запуск бесконечного блока.
        if (previousCounter == 0) {
            marker.addTag(MINED_TAG);
        }

        // Оригинальное условие обнаружения разрушенного блока:
        // воздух, огонь или вода.
        if (illegalBlock) {
            marker.addTag(MINED_TAG);
        }

        // Только после проверки необходимых scoreboard-целей
        // передаём основную обработку Java.
        if (!marker.getTags().contains(JAVA_MANAGED_TAG)) {
            marker.addTag(JAVA_MANAGED_TAG);
        }

        boolean mined = marker.getTags().contains(MINED_TAG);

        if (mined) {

            // Восстанавливаем защитный барьер только тогда,
            // когда исходный блок принадлежит illegal-block.
            if (illegalBlock) {
                level.setBlock(
                        blockPosition,
                        Blocks.BARRIER.defaultBlockState(),
                        3
                );
            }

            // Оригинальная логика increase-counter:
            // общий и личный счётчики увеличиваются,
            // только если предыдущий счётчик >= 1.
            if (previousCounter >= 1) {

                ScoreAccess allMinedScore =
                        scoreboard.getOrCreatePlayerScore(
                                marker,
                                allMinedObjective
                        );

                allMinedScore.add(1);

                if (allMinedScore.get() > MAX_SCORE) {
                    allMinedScore.set(MAX_SCORE);
                }

                ServerPlayer nearestPlayer =
                        findNearestPlayer(level, marker);

                if (nearestPlayer != null) {

                    ScoreAccess userMinedScore =
                            scoreboard.getOrCreatePlayerScore(
                                    nearestPlayer,
                                    userMinedObjective
                            );

                    userMinedScore.add(1);

                    if (userMinedScore.get() > MAX_SCORE) {
                        userMinedScore.set(MAX_SCORE);
                    }
                }

                clampOnlinePlayerScores(
                        level,
                        scoreboard,
                        userMinedObjective
                );
            }

            // Увеличиваем основной счётчик.
            counterScore.add(1);
        }

        // Синхронизируем Java-состояние с оригинальными
        // scoreboard-значениями, чтобы не создавать
        // два независимых источника игрового прогресса.
        state.setBlockCounter(counterScore.get());

        ReadableScoreboardScore allMinedInfo =
                scoreboard.getPlayerScoreInfo(
                        marker,
                        allMinedObjective
                );

        state.setTotalBlocksMined(
                allMinedInfo == null ? 0 : allMinedInfo.value()
        );

        ScoreboardObjective cooldownObjective =
                scoreboard.getObjective(COOLDOWN_OBJECTIVE);

        if (cooldownObjective != null) {

            ScoreAccess cooldownScore =
                    scoreboard.getOrCreatePlayerScore(
                            marker,
                            cooldownObjective
                    );

            state.setCooldownTicks(cooldownScore.get());
        }
    }

    private static ServerPlayer findNearestPlayer(
            ServerLevel level,
            Entity marker
    ) {

        ServerPlayer nearestPlayer = null;
        double nearestDistance = Double.MAX_VALUE;

        for (ServerPlayer player : level.players()) {

            double dx = player.getX() - marker.getX();
            double dy = player.getY() - marker.getY();
            double dz = player.getZ() - marker.getZ();

            double distance = dx * dx + dy * dy + dz * dz;

            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearestPlayer = player;
            }
        }

        return nearestPlayer;
    }

    private static void clampOnlinePlayerScores(
            ServerLevel level,
            ServerScoreboard scoreboard,
            ScoreboardObjective objective
    ) {

        for (ServerPlayer player : level.players()) {

            ReadableScoreboardScore existingScore =
                    scoreboard.getPlayerScoreInfo(
                            player,
                            objective
                    );

            if (existingScore == null) {
                continue;
            }

            if (existingScore.value() > MAX_SCORE) {

                scoreboard.getOrCreatePlayerScore(
                        player,
                        objective
                ).set(MAX_SCORE);
            }
        }
    }
}
