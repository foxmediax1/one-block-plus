
package net.foxmediax.oneblockplus.core;

import com.mojang.brigadier.arguments.StringArgumentType;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class PhaseSequenceManager {

    private static final String BLOCK_TAG = "ija-a4-block";
    private static final String COUNTER_OBJECTIVE = "ija-a4-counter";

    private record Rule(
            int minimum,
            int maximum,
            int actionIndex
    ) {
    }

    private record Sequence(
            String[] actions,
            List<Rule> rules
    ) {
    }

    /*
     * Фаза 00: исходная последовательность блоков 1–47.
     */
    private static final String[] PHASE_00_ACTIONS = {

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:grass_block{} replace minecraft:barrier",

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:oak_log{} replace minecraft:barrier",

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:00-regular\"} replace minecraft:barrier",

            "execute at @s run function ija-one-block:generated/helper/00",

            "execute at @s run oneblockplus_internal mob_profile 01-00-pig",

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:gravel{} replace minecraft:barrier",

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{Items:[{Slot:13,id:\"minecraft:water_bucket\",count:1}]} replace minecraft:barrier",

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:00-gift\"} replace minecraft:barrier",

            "execute at @s run function ija-one-block:generated/helper/01"
    };

    private static final String PHASE_00_RULES = """
            1:0 2:0 3:0 4:1 5:1
            6:2 6:3 7:1 8-13:0
            14:1 15:0 16:1 17:1 18:1 18:4
            19:0 20:0 21:0 22:2 22:3 23:1
            24-26:0 27-28:1 29-30:0
            31:1 32:5 33:1 34:5 35:0
            36:6 36:3 37:0 38:5 39:0
            40-42:5 43:1 44-45:0 46:1
            47:7 47:8
            """;

    /*
     * Фаза 01: исходная последовательность блоков 49–282.
     */
    private static final String[] PHASE_01_ACTIONS = {

            "execute run function ija-one-block:generated/helper/04",

            "execute as @a[distance=..200] run function ija-one-block:generated/helper/05 {music:\"music.overworld.flower_forest\"}",

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:grass_block{} replace minecraft:barrier",

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:oak_log{} replace minecraft:barrier",

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:clay{} replace minecraft:barrier",

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:melon{} replace minecraft:barrier",

            "execute at @s run oneblockplus_internal random_block_01",

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:pumpkin{} replace minecraft:barrier",

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:birch_log{} replace minecraft:barrier",

            "execute at @s run oneblockplus_internal mob_profile 01-00-pig",

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:podzol{} replace minecraft:barrier",

            "execute at @s run oneblockplus_internal mob_profile 01-03-chicken",

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:01-regular\"} replace minecraft:barrier",

            "execute at @s run function ija-one-block:generated/helper/06",

            "execute at @s run oneblockplus_internal random_mob 1",

            "execute at @s run oneblockplus_internal mob_profile 01-02-sheep",

            "execute at @s run oneblockplus_internal mob_profile 01-01-cow",

            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:01-gift\"} replace minecraft:barrier",

            "execute at @s run function ija-one-block:generated/helper/01"
    };

    private static final String PHASE_01_RULES = """
            49:0 49:1 49-58:2 59-61:3 62-66:2
            67-69:4 70:5 71-72:6 73:7 74-75:8
            76:2 76:9 77-86:2 87:5 88-89:10
            90-92:3 93-95:6 96-97:8 98:7
            99:2 99:11 100-105:2 106-108:4
            109-115:2 116:12 116:13 117-120:6
            121-122:10 123:3 123:14 124:3
            125-132:2 133-135:4 136-137:10
            138-139:3 140-141:6 142:8 142:15
            143:8 144:5 145:7 146-148:4
            149-150:8 151-152:6 153:5 154-155:8
            156-157:10 158-159:3 160:7 161:10
            161:16 162:10 163-165:6 166:12
            166:13 167-168:3 169-171:4 172:5
            173-174:3 175-179:2 180:7 180:9
            181-183:6 184-185:10 186:5 187-188:8
            189-191:4 192:7 193-194:6 195-197:4
            198-206:2 206:11 207-208:2 209-210:10
            211-213:4 214:2 214:14 215-219:2
            220:12 220:13 221-222:2 223-224:3
            225-228:6 229-230:8 231:5 232:4
            233:10 234:8 235:6 235:15 236-238:6
            239-240:3 241-248:2 249-251:3 252:5
            253-258:2 258:16 259-262:2 263:5
            264:6 265-274:2 275:12 275:13
            276:2 277:5 278-281:2 282:17 282:18
            """;

    private static final Map<String, Sequence> SEQUENCES = Map.of(
            "00",
            new Sequence(
                    PHASE_00_ACTIONS,
                    parseRules(PHASE_00_RULES, PHASE_00_ACTIONS.length)
            ),

            "01",
            new Sequence(
                    PHASE_01_ACTIONS,
                    parseRules(PHASE_01_RULES, PHASE_01_ACTIONS.length)
            )
    );

    private PhaseSequenceManager() {
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .requires(source -> true)
                                    .then(
                                            Commands.literal("phase_sequence")
                                                    .then(
                                                            Commands.argument(
                                                                            "phase",
                                                                            StringArgumentType.word()
                                                                    )
                                                                    .executes(context ->
                                                                            execute(
                                                                                    context.getSource(),
                                                                                    StringArgumentType.getString(
                                                                                            context,
                                                                                            "phase"
                                                                                    )
                                                                            )
                                                                    )
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java phase sequences registered."
        );
    }

    private static int execute(
            CommandSourceStack source,
            String phase
    ) {

        Entity marker = source.getEntity();

        if (marker == null
                || marker.getType() != EntityType.MARKER
                || !marker.entityTags().contains(BLOCK_TAG)) {
            return 0;
        }

        Sequence sequence = SEQUENCES.get(phase);

        if (sequence == null) {

            OneBlockPlus.LOGGER.warn(
                    "Java phase sequence is not migrated yet: {}",
                    phase
            );

            return 0;
        }

        ServerLevel level = source.getLevel();

        Scoreboard scoreboard = level.getScoreboard();

        Objective counterObjective =
                scoreboard.getObjective(COUNTER_OBJECTIVE);

        if (counterObjective == null) {

            OneBlockPlus.LOGGER.error(
                    "Java phase sequence: counter objective is missing."
            );

            return 0;
        }

        ScoreAccess counterScore =
                scoreboard.getOrCreatePlayerScore(
                        marker,
                        counterObjective
                );

        int counter = counterScore.get();

        int executedActions = 0;

        /*
         * Правила выполняются именно в исходном порядке.
         * Если на одном значении счётчика несколько действий,
         * будут выполнены все подходящие правила.
         */
        for (Rule rule : sequence.rules()) {

            if (counter < rule.minimum()
                    || counter > rule.maximum()) {
                continue;
            }

            String command =
                    sequence.actions()[rule.actionIndex()];

            /*
             * Профили мобов вызываются уже через Java.
             * Вспомогательные функции пока остаются резервными
             * совместимыми вызовами.
             */
            try {

                source.getServer()
                        .getCommands()
                        .performPrefixedCommand(
                                source,
                                command
                        );

                executedActions++;

            } catch (RuntimeException exception) {

                OneBlockPlus.LOGGER.error(
                        "Failed phase {} action at counter {}: {}",
                        phase,
                        counter,
                        command,
                        exception
                );
            }
        }

        return executedActions > 0 ? 1 : 0;
    }

    private static List<Rule> parseRules(
            String encoded,
            int actionCount
    ) {

        List<Rule> rules = new ArrayList<>();

        for (String token : encoded.trim().split("\\s+")) {

            String[] parts = token.split(":", 2);

            if (parts.length != 2) {
                throw new IllegalStateException(
                        "Invalid phase rule: " + token
                );
            }

            String[] range = parts[0].split("-", 2);

            int minimum = Integer.parseInt(range[0]);

            int maximum = range.length == 2
                    ? Integer.parseInt(range[1])
                    : minimum;

            int actionIndex =
                    Integer.parseInt(parts[1]);

            if (minimum < 0
                    || maximum < minimum
                    || actionIndex < 0
                    || actionIndex >= actionCount) {

                throw new IllegalStateException(
                        "Invalid phase rule values: " + token
                );
            }

            rules.add(
                    new Rule(
                            minimum,
                            maximum,
                            actionIndex
                    )
            );
        }

        return List.copyOf(rules);
    }
}
