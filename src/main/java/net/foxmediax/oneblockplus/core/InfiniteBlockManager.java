package net.foxmediax.oneblockplus.core;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.PowerParticleOption;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

public final class InfiniteBlockManager
        implements OneBlockTickManager.TickHandler {

    private static final String BLOCK_TAG = "ija-a4-block";
    private static final String MINED_TAG = "ija-a4-mined";
    private static final String JAVA_MANAGED_TAG = "ija-a4-java-managed";

    private static final String CAUGHT_ITEM_TAG = "ija-a4-caught-item";

    private static final String COUNTER_OBJECTIVE = "ija-a4-counter";
    private static final String ALL_MINED_OBJECTIVE = "ija-a4-allmined";
    private static final String USER_MINED_OBJECTIVE = "ija-a4-usermined";
    private static final String COOLDOWN_OBJECTIVE = "ija-a4-cooldown";

    private static final String CHEST_PARTICLES_TAG =
            "ija-a4-chest-has-particles";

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

            if (entity == null) {
                continue;
            }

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

        // Частицы специальных сундуков.
        boolean chestHasParticles = spawnChestParticles(level);

        // Обычные частицы бесконечного блока.
        if (!chestHasParticles) {
            spawnInfiniteBlockParticles(level, marker);
        }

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

            // Общий и личный счётчики увеличиваются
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

            // Обновляем обучающий плавающий текст.
            FloatingTextManager.onBlockMined(
                    level,
                    marker,
                    counterScore.get()
            );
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

            int cooldown = cooldownScore.get();

            state.setCooldownTicks(cooldown);

            // Эффекты появления нового блока.
            // Они воспроизводятся только один раз,
            // когда таймер достигает значения 1.
            if (cooldown == 1) {
                spawnBlockSpawnEffects(level, marker);
            }
        }

        // Отключаем повторную обработку этих операций datapack.
        marker.addTag(JAVA_MANAGED_TAG);

        // Java обрабатывает выпавшие предметы.
        processNearbyItems(level, marker);
    }

    /**
     * Перенесённая логика effects/block-spawn.mcfunction.
     */
    private static void spawnBlockSpawnEffects(
            ServerLevel level,
            Entity blockMarker
    ) {

        double x = blockMarker.getX();
        double y = blockMarker.getY();
        double z = blockMarker.getZ();

        // Облако над блоком.
        level.sendParticles(
                ParticleTypes.CLOUD,
                true,
                false,
                x,
                y + 0.15,
                z,
                6,
                0.4,
                0.4,
                0.4,
                0.01
        );

        // Эффект появления блока.
        level.sendParticles(
                ParticleTypes.POOF,
                true,
                false,
                x,
                y,
                z,
                4,
                0.4,
                0.4,
                0.4,
                0.01
        );

        BlockPos soundPosition = blockMarker.blockPosition();

        // Звук установки бамбукового ростка.
        level.playSound(
                null,
                soundPosition,
                SoundEvents.BAMBOO_SAPLING_PLACE,
                SoundSource.MASTER,
                0.5F,
                1.2F
        );

        // Звук разрушения шерсти.
        level.playSound(
                null,
                soundPosition,
                SoundEvents.WOOL_BREAK,
                SoundSource.MASTER,
                0.5F,
                0.1F
        );
    }

    /**
     * Перенесённая логика infinite-block/catch-item.mcfunction.
     */
    private static void processNearbyItems(
            ServerLevel level,
            Entity blockMarker
    ) {

        // Аналог @e[type=marker,tag=ija-a4-mined].
        // Проверяются маркеры текущего измерения.
        boolean minedMarkerExists = false;

        for (Entity entity : level.getAllEntities()) {

            if (entity == null) {
                continue;
            }

            if (entity.getType() == EntityType.MARKER
                    && entity.entityTags().contains(MINED_TAG)) {

                minedMarkerExists = true;
                break;
            }
        }

        // Аналог @e[type=minecraft:item,distance=..2].
        for (Entity entity : level.getAllEntities()) {

            if (!(entity instanceof ItemEntity item)) {
                continue;
            }

            double dx = item.getX() - blockMarker.getX();
            double dy = item.getY() - blockMarker.getY();
            double dz = item.getZ() - blockMarker.getZ();

            double distanceSquared =
                    dx * dx + dy * dy + dz * dz;

            if (distanceSquared > 4.0D) {
                continue;
            }

            boolean alreadyCaught =
                    item.entityTags().contains(CAUGHT_ITEM_TAG);

            // Уже захваченный предмет не обрабатывается повторно,
            // пока отсутствует маркер добытого блока.
            if (alreadyCaught && !minedMarkerExists) {
                continue;
            }

            // Исходная команда: tp @s .5 61.3 .5
            item.setPos(
                    0.5D,
                    61.3D,
                    0.5D
            );

            // Motion:[.0,.0,.0]
            item.setDeltaMovement(
                    0.0D,
                    0.0D,
                    0.0D
            );

            // Invulnerable:true
            item.setInvulnerable(true);

            // Age:-32768
            item.setUnlimitedLifetime();

            // PickupDelay устанавливается только при первом захвате.
            if (!alreadyCaught) {
                item.setPickUpDelay(15);
            }

            // Помечаем предмет как захваченный.
            item.addTag(CAUGHT_ITEM_TAG);
        }
    }

    /**
     * Создаёт частицы специальных сундуков.
     */
    private static boolean spawnChestParticles(ServerLevel level) {

        boolean chestHasParticles = false;

        for (Entity chest : level.getAllEntities()) {

            if (chest == null) {
                continue;
            }

            if (chest.getType() != EntityType.MARKER) {
                continue;
            }

            if (!chest.entityTags().contains(CHEST_PARTICLES_TAG)) {
                continue;
            }

            chestHasParticles = true;

            double x = chest.getX();
            double y = chest.getY();
            double z = chest.getZ();

            if (chest.entityTags().contains("ija-a4-chest-builder")) {

                level.sendParticles(
                        ParticleTypes.WAX_ON,
                        true,
                        false,
                        x, y, z,
                        2,
                        0.3, 0.3, 0.3,
                        0.7
                );

            } else if (chest.entityTags().contains("ija-a4-chest-gift")) {

                level.sendParticles(
                        ParticleTypes.HEART,
                        true,
                        false,
                        x, y, z,
                        1,
                        0.5, 0.5, 0.5,
                        0.01
                );

            } else if (chest.entityTags().contains("ija-a4-chest-musical")) {

                level.sendParticles(
                        ParticleTypes.NOTE,
                        true,
                        false,
                        x, y + 0.1, z,
                        1,
                        0.4, 0.3, 0.4,
                        1.0
                );

            } else if (chest.entityTags().contains("ija-a4-chest-odd")) {

                level.sendParticles(
                        ParticleTypes.SQUID_INK,
                        true,
                        false,
                        x, y, z,
                        1,
                        0.4, 0.4, 0.4,
                        0.001
                );

            } else if (chest.entityTags().contains("ija-a4-chest-rare")) {

                level.sendParticles(
                        PowerParticleOption.create(
                                ParticleTypes.DRAGON_BREATH,
                                1.0F
                        ),
                        true,
                        false,
                        x, y, z,
                        8,
                        0.0, 0.0, 0.0,
                        0.02
                );

            } else if (chest.entityTags().contains("ija-a4-chest-variety")) {

                level.sendParticles(
                        ParticleTypes.SNEEZE,
                        true,
                        false,
                        x, y, z,
                        2,
                        0.4, 0.4, 0.4,
                        0.001
                );
            }
        }

        return chestHasParticles;
    }

    /**
     * Создаёт обычные частицы пепла над бесконечным блоком.
     */
    private static void spawnInfiniteBlockParticles(
            ServerLevel level,
            Entity block
    ) {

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
}