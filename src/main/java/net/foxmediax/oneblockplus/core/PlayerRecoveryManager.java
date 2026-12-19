package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class PlayerRecoveryManager {

    private static final String BLOCK_TAG = "ija-a4-block";

    private static final String COUNTER_OBJECTIVE =
            "ija-a4-counter";

    private static final String ALL_DEATH_OBJECTIVE =
            "ija-a4-alldeath";

    private static final String TEMP_DEATH_OBJECTIVE =
            "ija-a4-tempdeath";

    private static boolean missingObjectivesLogged;

    private PlayerRecoveryManager() {
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .requires(source -> true)
                                    .then(
                                            Commands.literal("recovery_kit")
                                                    .executes(context ->
                                                            giveRecoveryKit(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java player recovery manager registered."
        );
    }

    /**
     * Обработка восстановления после смерти.
     */
    private static int giveRecoveryKit(
            CommandSourceStack source
    ) {

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return 0;
        }

        ServerLevel level = source.getLevel();

        Scoreboard scoreboard = level.getScoreboard();

        Objective allDeathObjective =
                scoreboard.getObjective(ALL_DEATH_OBJECTIVE);

        Objective tempDeathObjective =
                scoreboard.getObjective(TEMP_DEATH_OBJECTIVE);

        Objective counterObjective =
                scoreboard.getObjective(COUNTER_OBJECTIVE);

        if (allDeathObjective == null
                || tempDeathObjective == null
                || counterObjective == null) {

            if (!missingObjectivesLogged) {
                OneBlockPlus.LOGGER.error(
                        "Player recovery scoreboard objectives are missing."
                );

                missingObjectivesLogged = true;
            }

            return 0;
        }

        ReadOnlyScoreInfo tempDeathInfo =
                scoreboard.getPlayerScoreInfo(
                        player,
                        tempDeathObjective
                );

        ReadOnlyScoreInfo allDeathInfo =
                scoreboard.getPlayerScoreInfo(
                        player,
                        allDeathObjective
                );

        int tempDeath = tempDeathInfo == null
                ? 0
                : tempDeathInfo.value();

        int allDeath = allDeathInfo == null
                ? 0
                : allDeathInfo.value();

        // Нет новой смерти — ничего не делаем.
        if (tempDeath < 1) {
            return 0;
        }

        // Бесплатные наборы выдаются максимум за первые три смерти.
        if (allDeath > 3) {
            return 0;
        }

        ScoreAccess allDeathScore =
                scoreboard.getOrCreatePlayerScore(
                        player,
                        allDeathObjective
                );

        // При keepInventory или режиме наблюдателя
        // смерть не засчитывается и набор не выдаётся.
        if (level.getGameRules().get(GameRules.KEEP_INVENTORY)
                || player.isSpectator()) {

            allDeathScore.add(-1);

            return 1;
        }

        int blockCounter = getBlockCounter(
                level,
                scoreboard,
                counterObjective
        );

        // Сохраняем существующие переводы сообщения.
        source.getServer()
                .getCommands()
                .performPrefixedCommand(
                        source,
                        "function ija-one-block:generated/player/show-recovery-kit-message"
                );

        // Выдаём предметы в соответствии с фазой.
        givePhaseKit(player, blockCounter);

        return 1;
    }

    /**
     * Получает текущий счётчик бесконечного блока.
     */
    private static int getBlockCounter(
            ServerLevel level,
            Scoreboard scoreboard,
            Objective counterObjective
    ) {

        for (Entity entity : level.getAllEntities()) {

            if (entity == null
                    || entity.getType() != EntityType.MARKER) {
                continue;
            }

            if (!entity.entityTags().contains(BLOCK_TAG)) {
                continue;
            }

            ReadOnlyScoreInfo scoreInfo =
                    scoreboard.getPlayerScoreInfo(
                            entity,
                            counterObjective
                    );

            return scoreInfo == null
                    ? 0
                    : scoreInfo.value();
        }

        return 0;
    }

    /**
     * Выбирает набор по текущей фазе.
     *
     * Предметы и слоты соответствуют оригинальным helper-функциям 71–81.
     */
    private static void givePhaseKit(
            ServerPlayer player,
            int counter
    ) {

        if (counter <= 48) {

            setItem(player, 0, "wooden_shovel", 1);
            setItem(player, 1, "oak_log", 2);

        } else if (counter <= 283) {

            setItem(player, 0, "wooden_shovel", 1);
            setItem(player, 1, "birch_log", 2);

        } else if (counter <= 674) {

            setItem(player, 0, "wooden_pickaxe", 1);
            setItem(player, 1, "wooden_sword", 1);
            setItem(player, 2, "torch", 1);
            setItem(player, 3, "dark_oak_log", 2);

        } else if (counter <= 1151) {

            setItem(player, 0, "stone_pickaxe", 1);
            setItem(player, 1, "wooden_sword", 1);
            setItem(player, 2, "torch", 1);
            setItem(player, 3, "spruce_log", 2);

        } else if (counter <= 1704) {

            setItem(player, 0, "stone_pickaxe", 1);
            setItem(player, 1, "wooden_sword", 1);
            setItem(player, 2, "torch", 1);
            setItem(player, 3, "mangrove_log", 2);

        } else if (counter <= 2329) {

            setItem(player, 0, "stone_pickaxe", 1);
            setItem(player, 1, "stone_sword", 1);
            setItem(player, 2, "torch", 1);
            setItem(player, 3, "jungle_log", 2);

        } else if (counter <= 3075) {

            setItem(player, 0, "copper_pickaxe", 1);
            setItem(player, 1, "stone_sword", 1);
            setItem(player, 2, "copper_torch", 1);
            setItem(player, 3, "acacia_log", 2);

        } else if (counter <= 3815) {

            setItem(player, 0, "iron_pickaxe", 1);
            setItem(player, 1, "stone_sword", 1);
            setItem(player, 2, "soul_torch", 1);
            setItem(player, 3, "crimson_stem", 2);

        } else if (counter <= 4590) {

            setItem(player, 0, "iron_pickaxe", 1);
            setItem(player, 1, "stone_sword", 1);
            setItem(player, 2, "torch", 1);
            setItem(player, 3, "cherry_log", 2);

        } else if (counter <= 5368) {

            setItem(player, 0, "iron_pickaxe", 1);
            setItem(player, 1, "stone_sword", 1);
            setItem(player, 2, "torch", 1);
            setItem(player, 3, "pale_oak_log", 2);

        } else {

            setItem(player, 0, "iron_pickaxe", 1);
            setItem(player, 1, "stone_sword", 1);
            setItem(player, 2, "torch", 1);
            setItem(player, 3, "oak_log", 2);
        }

        player.getInventory().setChanged();
    }

    /**
     * Устанавливает предмет в конкретный слот хотбара.
     */
    private static void setItem(
            ServerPlayer player,
            int slot,
            String itemId,
            int count
    ) {

        Identifier identifier =
                Identifier.fromNamespaceAndPath(
                        "minecraft",
                        itemId
                );

        Item item =
                BuiltInRegistries.ITEM.getValue(identifier);

        if (item == Items.AIR && !itemId.equals("air")) {

            OneBlockPlus.LOGGER.error(
                    "Recovery kit item not found: {}",
                    identifier
            );

            return;
        }

        player.getInventory().setItem(
                slot,
                new ItemStack(item, count)
        );
    }
}