
package net.foxmediax.oneblockplus.core;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class InfiniteBlockManager
        implements OneBlockTickManager.TickHandler {

    private static final String BLOCK_TAG = "ija-a4-block";
    private static final String MINED_TAG = "ija-a4-mined";
    private static final String JAVA_MANAGED_TAG = "ija-a4-java-managed";

    private static final String COUNTER_OBJECTIVE = "ija-a4-counter";
    private static final String ALL_MINED_OBJECTIVE = "ija-a4-allmined";
    private static final String USER_MINED_OBJECTIVE = "ija-a4-usermined";
    private static final String COOLDOWN_OBJECTIVE = "ija-a4-cooldown";

    private static final int MAX_SCORE = 2_000_000_000;

    private static final TagKey<Block> ILLEGAL_BLOCKS =
            TagKey.create(
                    Registries.BLOCK,
                    Identifier.fromNamespaceAndPath(
                            "ija-one-block",
                            "illegal-block"
                    )
            );

    private static boolean missingObjectivesLogged;

    public InfiniteBlockManager() {
    }

    @Override
    public void tick(ServerLevel level, OneBlockState state) {

        Scoreboard scoreboard = level.getScoreboard();

        Objective counterObjective =
                scoreboard.getObjective(COUNTER_OBJECTIVE);

        Objective allMinedObjective =
                scoreboard.getObjective(ALL_MINED_OBJECTIVE);

        Objective userMinedObjective =
                scoreboard.getObjective(USER_MINED_OBJECTIVE);

        if (counterObjective == null
                || allMinedObjective == null
                || userMinedObjective == null) {

            if (!missingObjectivesLogged) {
                OneBlockPlus.LOGGER.error(
                        "Infinite block scoreboard objectives are missing."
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

            if (!entity.entityTags().contains(BLOCK_TAG)) {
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
            Scoreboard scoreboard,
            Entity marker,
            Objective counterObjective,
            Objective allMinedObjective,
            Objective userMinedObjective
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

        // Исходная функция помечает блок при нулевом счётчике.
        if (previousCounter == 0) {
            marker.addTag(MINED_TAG);
        }

        // Обнаружение разрушенного блока.
        if (illegalBlock) {
            marker.addTag(MINED_TAG);
        }

        boolean mined =
                marker.entityTags().contains(MINED_TAG);

        if (mined) {

            // Восстановление защитного барьера.
            if (illegalBlock) {
                level.setBlock(
                        blockPosition,
                        Blocks.BARRIER.defaultBlockState(),
                        3
                );
            }

            // Сохраняем исходное условие:
            // общий и личный счётчики увеличиваются
            // только при предыдущем значении >= 1.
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

                // Аналог ближайшего игрока @p.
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

            // Увеличиваем счётчик бесконечного блока.
            counterScore.add(1);
        }

        // Синхронизация Java-состояния со scoreboard.
        state.setBlockCounter(counterScore.get());

        ReadOnlyScoreInfo allMinedInfo =
                scoreboard.getPlayerScoreInfo(
                        marker,
                        allMinedObjective
                );

        state.setTotalBlocksMined(
                allMinedInfo == null ? 0 : allMinedInfo.value()
        );

        Objective cooldownObjective =
                scoreboard.getObjective(COOLDOWN_OBJECTIVE);

        if (cooldownObjective != null) {

            ScoreAccess cooldownScore =
                    scoreboard.getOrCreatePlayerScore(
                            marker,
                            cooldownObjective
                    );

            state.setCooldownTicks(cooldownScore.get());
        }

        // Важно: тег добавляется после успешной обработки.
        // Оригинальная функция manager.mcfunction
        // больше не должна повторять эти операции.
        marker.addTag(JAVA_MANAGED_TAG);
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
            Scoreboard scoreboard,
            Objective objective
    ) {

        for (ServerPlayer player : level.players()) {

            ReadOnlyScoreInfo existingScore =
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

    private static void spawnInfiniteBlockParticles(ServerLevel level, Entity block) {
        // Проверяем, не должен ли вместо обычных частиц отображаться эффект сундука.
        boolean chestHasParticles = false;

        for (Entity entity : level.getAllEntities()) {
            if (entity.getType() == EntityType.MARKER
                    && entity.entityTags().contains("ija-a4-chest-has-particles")) {
                chestHasParticles = true;
                break;
            }
        }

        if (chestHasParticles) {
            return;
        }

        level.sendParticles(
                ParticleTypes.ASH,
                true,
                false,
                block.getX(),
                block.getY() + 0.8,
                block.getZ(),
                1,
                0.2,
                0.3,
                0.2,
                0.001
        );
    }
}
