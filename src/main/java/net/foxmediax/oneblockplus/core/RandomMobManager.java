package net.foxmediax.oneblockplus.core;

import com.mojang.brigadier.arguments.StringArgumentType;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.List;

public final class RandomMobManager {

    private static final String BLOCK_TAG =
            "ija-a4-block";

    private record WeightedMob(
            String id,
            int weight
    ) {
    }

    private static WeightedMob mob(
            String id,
            int weight
    ) {
        return new WeightedMob(id, weight);
    }

    /*
     * Фаза 1.
     * Общий вес: 8.
     */
    private static final List<WeightedMob> PHASE_1 = List.of(
            mob("01-00-pig", 2),
            mob("01-01-cow", 2),
            mob("01-02-sheep", 2),
            mob("01-03-chicken", 2)
    );

    /*
     * Фаза 2.
     * Общий вес: 12.
     */
    private static final List<WeightedMob> PHASE_2 = List.of(
            mob("02-00-mooshroom", 2),
            mob("02-01-zombie", 3),
            mob("02-02-rabbit", 3),
            mob("02-03-spider", 2),
            mob("02-04-creeper", 2)
    );

    /*
     * Фаза 3.
     * Общий вес: 18.
     */
    private static final List<WeightedMob> PHASE_3 = List.of(
            mob("03-00-goat", 2),
            mob("03-01-wolf", 1),
            mob("03-02-stray", 7),
            mob("03-03-fox", 2),
            mob("03-04-cow", 1),
            mob("03-05-pig", 2),
            mob("03-06-chicken", 2),
            mob("03-07-polar-bear", 1)
    );

    /*
     * Фаза 4.
     * Общий вес: 23.
     */
    private static final List<WeightedMob> PHASE_4 = List.of(
            mob("04-00-nautilus", 2),
            mob("04-01-squid", 1),
            mob("04-02-glow-squid", 1),
            mob("04-03-tadpole", 1),
            mob("04-04-drowned", 2),
            mob("04-05-zombie-nautilus", 1),
            mob("04-06-zombie-nautilus", 1),
            mob("04-07-axolotl", 2),
            mob("04-08-salmon", 2),
            mob("04-09-tropical-fish", 2),
            mob("04-10-guardian", 3),
            mob("04-11-pufferfish", 2),
            mob("04-12-cod", 2),
            mob("04-13-dolphin", 1)
    );

    /*
     * Фаза 5.
     * Общий вес: 21.
     */
    private static final List<WeightedMob> PHASE_5 = List.of(
            mob("05-00-parrot", 3),
            mob("05-01-vex", 3),
            mob("05-02-ocelot", 2),
            mob("05-03-panda", 2),
            mob("05-04-witch", 3),
            mob("05-05-bogged", 3),
            mob("05-06-horse", 2),
            mob("05-07-frog", 1),
            mob("05-08-frog", 1),
            mob("05-09-frog", 1)
    );

    /*
     * Фаза 6.
     * Общий вес: 27.
     */
    private static final List<WeightedMob> PHASE_6 = List.of(
            mob("06-00-llama", 2),
            mob("06-01-fox", 2),
            mob("06-02-armadillo", 2),
            mob("06-03-villager", 2),
            mob("06-04-camel", 2),
            mob("06-05-husk", 3),
            mob("06-06-parched", 2),
            mob("06-07-camel-husk", 1),
            mob("06-08-pillager", 2),
            mob("06-09-wandering-trader", 2),
            mob("06-10-donkey", 2),
            mob("06-11-cow", 1),
            mob("06-12-pig", 1),
            mob("06-13-chicken", 1),
            mob("06-14-vindicator", 2)
    );

    /*
     * Фаза 7.
     * Общий вес: 20.
     */
    private static final List<WeightedMob> PHASE_7 = List.of(
            mob("07-00-piglin", 2),
            mob("07-01-piglin", 1),
            mob("07-02-piglin-brute", 2),
            mob("07-03-magma-cube", 3),
            mob("07-04-hoglin", 3),
            mob("07-05-blaze", 3),
            mob("07-06-strider", 2),
            mob("07-07-wither-skeleton", 2),
            mob("07-08-ghast", 2)
    );

    /*
     * Фаза 8.
     * Общий вес: 21.
     */
    private static final List<WeightedMob> PHASE_8 = List.of(
            mob("08-00-bee", 3),
            mob("08-01-bee", 3),
            mob("08-02-cat", 2),
            mob("08-03-slime", 8),
            mob("08-04-mule", 2),
            mob("08-05-skeleton-horse", 1),
            mob("08-06-phantom", 2)
    );

    /*
     * Фаза 9.
     * Общий вес: 21.
     */
    private static final List<WeightedMob> PHASE_9 = List.of(
            mob("09-00-silverfish", 3),
            mob("09-01-creeper", 1),
            mob("09-02-cave-spider", 3),
            mob("09-03-skeleton-horse", 1),
            mob("09-04-zombie-villager", 2),
            mob("09-05-creeper", 2),
            mob("09-06-evoker", 2),
            mob("09-07-skeleton", 3),
            mob("09-09-breeze", 2),
            mob("09-10-zombie-horse", 2)
    );

    /*
     * Фаза 10.
     * Общий вес: 20.
     */
    private static final List<WeightedMob> PHASE_10 = List.of(
            mob("10-00-endermite", 9),
            mob("10-01-enderman", 6),
            mob("10-02-endermite", 3),
            mob("10-03-shulker", 2)
    );

    /*
     * Общая таблица случайных мобов после основных фаз.
     *
     * Общий вес: 192.
     *
     * Таблица повторяет диапазоны оригинального
     * generated/random-mob/all.mcfunction.
     */
    private static final List<WeightedMob> ALL = List.of(

            mob("01-00-pig", 2),
            mob("01-01-cow", 2),
            mob("01-02-sheep", 2),
            mob("01-03-chicken", 2),

            mob("02-00-mooshroom", 2),
            mob("02-01-zombie", 3),
            mob("02-02-rabbit", 3),
            mob("02-03-spider", 2),
            mob("02-04-creeper", 2),

            mob("03-00-goat", 2),
            mob("03-01-wolf", 1),
            mob("03-02-stray", 7),
            mob("03-03-fox", 2),
            mob("03-04-cow", 1),
            mob("03-05-pig", 2),
            mob("03-06-chicken", 2),
            mob("03-07-polar-bear", 1),

            mob("04-00-nautilus", 2),
            mob("04-01-squid", 1),
            mob("04-02-glow-squid", 1),
            mob("04-03-tadpole", 1),
            mob("04-04-drowned", 2),
            mob("04-05-zombie-nautilus", 1),
            mob("04-06-zombie-nautilus", 1),
            mob("04-07-axolotl", 2),
            mob("04-08-salmon", 2),
            mob("04-09-tropical-fish", 2),
            mob("04-10-guardian", 3),
            mob("04-11-pufferfish", 2),
            mob("04-12-cod", 2),
            mob("04-13-dolphin", 1),

            mob("05-00-parrot", 3),
            mob("05-01-vex", 3),
            mob("05-02-ocelot", 2),
            mob("05-03-panda", 2),
            mob("05-04-witch", 3),
            mob("05-05-bogged", 3),
            mob("05-06-horse", 2),
            mob("05-07-frog", 1),
            mob("05-08-frog", 1),
            mob("05-09-frog", 1),

            mob("06-00-llama", 2),
            mob("06-01-fox", 2),
            mob("06-02-armadillo", 2),
            mob("06-03-villager", 2),
            mob("06-04-camel", 2),
            mob("06-05-husk", 3),
            mob("06-06-parched", 2),
            mob("06-07-camel-husk", 1),
            mob("06-08-pillager", 2),
            mob("06-09-wandering-trader", 2),
            mob("06-10-donkey", 2),
            mob("06-11-cow", 1),
            mob("06-12-pig", 1),
            mob("06-13-chicken", 1),
            mob("06-14-vindicator", 2),

            mob("07-00-piglin", 2),
            mob("07-01-piglin", 1),
            mob("07-02-piglin-brute", 2),
            mob("07-03-magma-cube", 3),
            mob("07-04-hoglin", 3),
            mob("07-05-blaze", 3),
            mob("07-06-strider", 2),
            mob("07-07-wither-skeleton", 2),
            mob("07-08-ghast", 2),

            mob("08-00-bee", 3),
            mob("08-01-bee", 3),
            mob("08-02-cat", 2),
            mob("08-03-slime", 8),
            mob("08-04-mule", 2),
            mob("08-05-skeleton-horse", 1),
            mob("08-06-phantom", 2),

            mob("09-00-silverfish", 3),
            mob("09-01-creeper", 1),
            mob("09-02-cave-spider", 3),
            mob("09-03-skeleton-horse", 1),
            mob("09-04-zombie-villager", 2),
            mob("09-05-creeper", 2),
            mob("09-06-evoker", 2),
            mob("09-07-skeleton", 3),
            mob("09-08-warden", 1),
            mob("09-09-breeze", 2),
            mob("09-10-zombie-horse", 2),

            mob("10-00-endermite", 9),
            mob("10-01-enderman", 6),
            mob("10-02-endermite", 3),
            mob("10-03-shulker", 2)
    );

    private static final List<List<WeightedMob>> PHASES = List.of(
            PHASE_1,
            PHASE_2,
            PHASE_3,
            PHASE_4,
            PHASE_5,
            PHASE_6,
            PHASE_7,
            PHASE_8,
            PHASE_9,
            PHASE_10
    );

    private RandomMobManager() {
    }

    /**
     * Регистрирует Java-команду случайного появления мобов.
     */
    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .requires(source -> true)
                                    .then(
                                            Commands.literal("random_mob")
                                                    .then(
                                                            Commands.argument(
                                                                            "table",
                                                                            StringArgumentType.word()
                                                                    )
                                                                    .executes(context ->
                                                                            execute(
                                                                                    context.getSource(),
                                                                                    StringArgumentType.getString(
                                                                                            context,
                                                                                            "table"
                                                                                    )
                                                                            )
                                                                    )
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java random mob manager registered."
        );
    }

    /**
     * Выбирает таблицу и случайного моба.
     */
    private static int execute(
            CommandSourceStack source,
            String tableName
    ) {

        Entity marker = source.getEntity();

        if (marker == null
                || marker.getType() != EntityType.MARKER
                || !marker.entityTags().contains(BLOCK_TAG)) {
            return 0;
        }

        List<WeightedMob> table;

        if ("all".equalsIgnoreCase(tableName)) {

            table = ALL;

        } else {

            int phase;

            try {
                phase = Integer.parseInt(tableName);
            } catch (NumberFormatException exception) {
                return 0;
            }

            if (phase < 1 || phase > 10) {
                return 0;
            }

            table = PHASES.get(phase - 1);
        }

        WeightedMob selected = choose(
                source,
                table
        );

        if (selected == null) {
            return 0;
        }

        source.getServer()
                .getCommands()
                .performPrefixedCommand(
                        source,
                        "function ija-one-block:generated/mob/"
                                + selected.id()
                );

        return 1;
    }

    /**
     * Выбирает моба с учётом его веса.
     */
    private static WeightedMob choose(
            CommandSourceStack source,
            List<WeightedMob> table
    ) {

        int totalWeight = 0;

        for (WeightedMob entry : table) {
            totalWeight += entry.weight();
        }

        if (totalWeight <= 0) {
            return null;
        }

        int roll =
                source.getLevel()
                        .getRandom()
                        .nextInt(totalWeight) + 1;

        for (WeightedMob entry : table) {

            roll -= entry.weight();

            if (roll <= 0) {
                return entry;
            }
        }

        return table.get(table.size() - 1);
    }
}