package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayList;
import java.util.List;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class RandomBlockManager {

    private static final String RANDOM_BLOCK_OBJECTIVE =
            "ija-a4-random-block-type";

    private static boolean missingObjectiveLogged;

    /*
     * Полные таблицы случайной генерации оригинальной карты.
     *
     * Формат:
     * максимальное_значение:блок
     *
     * Для блоков с археологической добычей:
     * максимальное_значение:блок@таблица_добычи
     */

    private static final PhaseTable[] TABLES = new PhaseTable[]{

            null,

            // Фаза 1: 1..181, 7 вариантов.
            createTable(181, """
                    90:grass_block 115:clay 130:podzol 150:oak_log
                    165:birch_log 175:melon 181:pumpkin
                    """),

            // Фаза 2: 1..510, 17 вариантов.
            createTable(510, """
                    90:grass_block 115:clay 130:podzol 150:oak_log
                    165:birch_log 175:melon 181:pumpkin 281:stone
                    326:gravel 366:dirt 396:dark_oak_log 416:granite
                    436:diorite 456:andesite 476:calcite 496:coal_ore
                    510:iron_ore
                    """),

            // Фаза 3: 1..923, 22 варианта.
            createTable(923, """
                    170:grass_block 195:clay 210:podzol 230:oak_log
                    245:birch_log 255:melon 261:pumpkin 436:stone
                    501:gravel 541:dirt 571:dark_oak_log 611:granite
                    651:diorite 691:andesite 731:calcite 769:coal_ore
                    798:iron_ore 838:snow_block 888:spruce_log 913:packed_ice
                    918:gold_ore 923:amethyst_block
                    """),

            // Фаза 4: 1..1391, 37 вариантов.
            createTable(1391, """
                    170:grass_block 215:clay 230:podzol 250:oak_log
                    265:birch_log 275:melon 281:pumpkin 470:stone
                    535:gravel 575:dirt 605:dark_oak_log 645:granite
                    685:diorite 725:andesite 765:calcite 815:coal_ore
                    862:iron_ore 902:snow_block 952:spruce_log 977:packed_ice
                    994:gold_ore 999:amethyst_block 1079:prismarine 1149:sand
                    1189:prismarine_bricks 1219:dark_prismarine 1239:mud
                    1259:sea_lantern 1284:dripstone_block 1299:horn_coral_block
                    1314:brain_coral_block 1344:mangrove_log 1357:sponge
                    1369:fire_coral_block 1379:bubble_coral_block
                    1389:tube_coral_block 1391:diamond_ore
                    """),

            // Фаза 5: 1..1929, 45 вариантов.
            createTable(1929, """
                    210:grass_block 255:clay 270:podzol 290:oak_log
                    305:birch_log 315:melon 321:pumpkin 510:stone
                    575:gravel 615:dirt 645:dark_oak_log 685:granite
                    725:diorite 765:andesite 805:calcite 869:coal_ore
                    934:iron_ore 974:snow_block 1024:spruce_log 1049:packed_ice
                    1074:gold_ore 1079:amethyst_block 1159:prismarine 1229:sand
                    1269:prismarine_bricks 1299:dark_prismarine 1349:mud
                    1369:sea_lantern 1409:dripstone_block 1424:horn_coral_block
                    1439:brain_coral_block 1469:mangrove_log 1482:sponge
                    1494:fire_coral_block 1504:bubble_coral_block
                    1514:tube_coral_block 1519:diamond_ore
                    1689:cobblestone 1779:mossy_cobblestone 1804:moss_block
                    1809:pearlescent_froglight 1814:verdant_froglight
                    1819:ochre_froglight 1904:jungle_log 1929:redstone_ore
                    """),

            // Фаза 6: 1..2576, 61 вариант.
            createTable(2576, """
                    210:grass_block 255:clay 270:podzol 290:oak_log
                    305:birch_log 315:melon 321:pumpkin 510:stone
                    575:gravel 615:dirt 645:dark_oak_log 685:granite
                    725:diorite 765:andesite 805:calcite 875:coal_ore
                    948:iron_ore 988:snow_block 1038:spruce_log 1063:packed_ice
                    1088:gold_ore 1093:amethyst_block 1173:prismarine 1283:sand
                    1323:prismarine_bricks 1353:dark_prismarine 1403:mud
                    1423:sea_lantern 1463:dripstone_block 1478:horn_coral_block
                    1493:brain_coral_block 1523:mangrove_log 1536:sponge
                    1548:fire_coral_block 1558:bubble_coral_block
                    1568:tube_coral_block 1576:diamond_ore
                    1746:cobblestone 1836:mossy_cobblestone 1861:moss_block
                    1866:pearlescent_froglight 1871:verdant_froglight
                    1876:ochre_froglight 1961:jungle_log 2011:redstone_ore
                    2106:red_sandstone 2196:red_sand 2246:sandstone
                    2249:suspicious_sand@archaeology/desert_pyramid
                    2252:suspicious_sand@archaeology/desert_well
                    2255:suspicious_sand@archaeology/ocean_ruin_warm
                    2258:suspicious_sand@archaeology/ocean_ruin_cold
                    2318:terracotta 2358:acacia_log 2403:brown_terracotta
                    2448:yellow_terracotta 2493:orange_terracotta
                    2538:red_terracotta 2554:copper_ore 2569:emerald_ore
                    2576:lapis_ore
                    """),

            // Фаза 7: 1..3226, 83 варианта.
            createTable(3226, """
                    210:grass_block 255:clay 270:podzol 290:oak_log
                    305:birch_log 315:melon 321:pumpkin 510:stone
                    575:gravel 615:dirt 645:dark_oak_log 685:granite
                    725:diorite 765:andesite 805:calcite 875:coal_ore
                    948:iron_ore 988:snow_block 1038:spruce_log 1063:packed_ice
                    1088:gold_ore 1093:amethyst_block 1173:prismarine 1283:sand
                    1323:prismarine_bricks 1353:dark_prismarine 1403:mud
                    1423:sea_lantern 1463:dripstone_block 1478:horn_coral_block
                    1493:brain_coral_block 1523:mangrove_log 1536:sponge
                    1548:fire_coral_block 1558:bubble_coral_block
                    1568:tube_coral_block 1576:diamond_ore
                    1746:cobblestone 1836:mossy_cobblestone 1861:moss_block
                    1866:pearlescent_froglight 1871:verdant_froglight
                    1876:ochre_froglight 1961:jungle_log 2011:redstone_ore
                    2106:red_sandstone 2196:red_sand 2246:sandstone
                    2249:suspicious_sand@archaeology/desert_pyramid
                    2252:suspicious_sand@archaeology/desert_well
                    2255:suspicious_sand@archaeology/ocean_ruin_warm
                    2258:suspicious_sand@archaeology/ocean_ruin_cold
                    2318:terracotta 2358:acacia_log 2403:brown_terracotta
                    2448:yellow_terracotta 2493:orange_terracotta
                    2538:red_terracotta 2554:copper_ore 2569:emerald_ore
                    2576:lapis_ore 2656:netherrack 2706:blackstone
                    2746:soul_sand 2786:warped_nylium 2826:crimson_nylium
                    2866:basalt 2906:nether_bricks 2946:red_nether_bricks
                    2971:magma_block 2996:glowstone 3021:soul_soil
                    3046:shroomlight 3071:gilded_blackstone
                    3091:warped_wart_block 3111:nether_wart_block
                    3131:crimson_stem 3151:warped_stem 3163:obsidian
                    3166:crying_obsidian 3171:ancient_debris
                    3201:nether_quartz_ore 3226:nether_gold_ore
                    """),

            // Фаза 8: 1..3741, 90 вариантов.
            createTable(3741, """
                    290:grass_block 335:clay 350:podzol 370:oak_log
                    385:birch_log 395:melon 401:pumpkin 590:stone
                    655:gravel 695:dirt 725:dark_oak_log 765:granite
                    805:diorite 845:andesite 885:calcite 955:coal_ore
                    1039:iron_ore 1079:snow_block 1129:spruce_log 1154:packed_ice
                    1199:gold_ore 1214:amethyst_block 1294:prismarine 1404:sand
                    1444:prismarine_bricks 1474:dark_prismarine 1524:mud
                    1544:sea_lantern 1584:dripstone_block 1599:horn_coral_block
                    1614:brain_coral_block 1644:mangrove_log 1657:sponge
                    1669:fire_coral_block 1679:bubble_coral_block
                    1689:tube_coral_block 1703:diamond_ore
                    1873:cobblestone 1963:mossy_cobblestone 1988:moss_block
                    1993:pearlescent_froglight 1998:verdant_froglight
                    2003:ochre_froglight 2088:jungle_log 2146:redstone_ore
                    2241:red_sandstone 2331:red_sand 2381:sandstone
                    2384:suspicious_sand@archaeology/desert_pyramid
                    2387:suspicious_sand@archaeology/desert_well
                    2390:suspicious_sand@archaeology/ocean_ruin_warm
                    2393:suspicious_sand@archaeology/ocean_ruin_cold
                    2453:terracotta 2493:acacia_log 2538:brown_terracotta
                    2583:yellow_terracotta 2628:orange_terracotta
                    2673:red_terracotta 2699:copper_ore 2729:emerald_ore
                    2756:lapis_ore 2836:netherrack 2886:blackstone
                    2926:soul_sand 2966:warped_nylium 3006:crimson_nylium
                    3046:basalt 3086:nether_bricks 3126:red_nether_bricks
                    3151:magma_block 3176:glowstone 3201:soul_soil
                    3226:shroomlight 3251:gilded_blackstone
                    3271:warped_wart_block 3291:nether_wart_block
                    3311:crimson_stem 3331:warped_stem 3343:obsidian
                    3346:crying_obsidian 3351:ancient_debris
                    3381:nether_quartz_ore 3406:nether_gold_ore
                    3641:quartz_block 3716:cherry_log 3731:honeycomb_block
                    3735:honey_block 3739:slime_block 3740:bee_nest
                    3741:beehive
                    """),

            // Фаза 9: 1..4459, 112 вариантов.
            createTable(4459, """
                    290:grass_block 335:clay 350:podzol 370:oak_log
                    385:birch_log 395:melon 401:pumpkin 590:stone
                    695:gravel 735:dirt 765:dark_oak_log 805:granite
                    845:diorite 885:andesite 925:calcite 995:coal_ore
                    1079:iron_ore 1119:snow_block 1169:spruce_log 1194:packed_ice
                    1239:gold_ore 1269:amethyst_block 1349:prismarine 1459:sand
                    1499:prismarine_bricks 1529:dark_prismarine 1579:mud
                    1599:sea_lantern 1639:dripstone_block 1654:horn_coral_block
                    1669:brain_coral_block 1699:mangrove_log 1712:sponge
                    1724:fire_coral_block 1734:bubble_coral_block
                    1744:tube_coral_block 1758:diamond_ore
                    1928:cobblestone 2018:mossy_cobblestone 2043:moss_block
                    2048:pearlescent_froglight 2053:verdant_froglight
                    2058:ochre_froglight 2143:jungle_log 2201:redstone_ore
                    2296:red_sandstone 2386:red_sand 2436:sandstone
                    2439:suspicious_sand@archaeology/desert_pyramid
                    2442:suspicious_sand@archaeology/desert_well
                    2445:suspicious_sand@archaeology/ocean_ruin_warm
                    2448:suspicious_sand@archaeology/ocean_ruin_cold
                    2508:terracotta 2548:acacia_log 2593:brown_terracotta
                    2638:yellow_terracotta 2683:orange_terracotta
                    2728:red_terracotta 2754:copper_ore 2784:emerald_ore
                    2811:lapis_ore 2891:netherrack 2941:blackstone
                    2981:soul_sand 3021:warped_nylium 3061:crimson_nylium
                    3101:basalt 3141:nether_bricks 3181:red_nether_bricks
                    3206:magma_block 3231:glowstone 3256:soul_soil
                    3281:shroomlight 3306:gilded_blackstone
                    3326:warped_wart_block 3346:nether_wart_block
                    3366:crimson_stem 3386:warped_stem 3398:obsidian
                    3401:crying_obsidian 3406:ancient_debris
                    3436:nether_quartz_ore 3461:nether_gold_ore
                    3696:quartz_block 3771:cherry_log 3786:honeycomb_block
                    3790:honey_block 3794:slime_block 3795:bee_nest
                    3796:beehive 3896:stone_bricks 3961:deepslate
                    4011:cracked_stone_bricks 4061:chiseled_stone_bricks
                    4111:mossy_stone_bricks 4161:mycelium 4211:sculk
                    4261:tuff 4301:pale_moss_block
                    4307:suspicious_gravel@archaeology/trail_ruins_common
                    4310:suspicious_gravel@archaeology/trail_ruins_rare
                    4335:bone_block 4360:pale_oak_log 4364:resin_block
                    4367:jack_o_lantern 4392:deepslate_coal_ore
                    4414:deepslate_iron_ore 4430:deepslate_copper_ore
                    4444:deepslate_redstone_ore 4449:deepslate_diamond_ore
                    4454:deepslate_emerald_ore 4459:deepslate_lapis_ore
                    """),

            // Фаза 10: 1..5208, 116 вариантов.
            createTable(5208, """
                    290:grass_block 335:clay 350:podzol 370:oak_log
                    385:birch_log 395:melon 401:pumpkin 590:stone
                    695:gravel 735:dirt 765:dark_oak_log 805:granite
                    845:diorite 885:andesite 925:calcite 1025:coal_ore
                    1128:iron_ore 1168:snow_block 1218:spruce_log 1243:packed_ice
                    1302:gold_ore 1332:amethyst_block 1412:prismarine 1522:sand
                    1562:prismarine_bricks 1592:dark_prismarine 1642:mud
                    1662:sea_lantern 1702:dripstone_block 1717:horn_coral_block
                    1732:brain_coral_block 1762:mangrove_log 1775:sponge
                    1787:fire_coral_block 1797:bubble_coral_block
                    1807:tube_coral_block 1827:diamond_ore
                    1997:cobblestone 2087:mossy_cobblestone 2112:moss_block
                    2117:pearlescent_froglight 2122:verdant_froglight
                    2127:ochre_froglight 2212:jungle_log 2278:redstone_ore
                    2373:red_sandstone 2463:red_sand 2513:sandstone
                    2516:suspicious_sand@archaeology/desert_pyramid
                    2519:suspicious_sand@archaeology/desert_well
                    2522:suspicious_sand@archaeology/ocean_ruin_warm
                    2525:suspicious_sand@archaeology/ocean_ruin_cold
                    2585:terracotta 2625:acacia_log 2670:brown_terracotta
                    2715:yellow_terracotta 2760:orange_terracotta
                    2805:red_terracotta 2843:copper_ore 2877:emerald_ore
                    2909:lapis_ore 2989:netherrack 3039:blackstone
                    3079:soul_sand 3119:warped_nylium 3159:crimson_nylium
                    3199:basalt 3239:nether_bricks 3279:red_nether_bricks
                    3304:magma_block 3329:glowstone 3354:soul_soil
                    3379:shroomlight 3404:gilded_blackstone
                    3424:warped_wart_block 3444:nether_wart_block
                    3464:crimson_stem 3484:warped_stem 3512:obsidian
                    3515:crying_obsidian 3520:ancient_debris
                    3550:nether_quartz_ore 3575:nether_gold_ore
                    3810:quartz_block 3885:cherry_log 3900:honeycomb_block
                    3904:honey_block 3908:slime_block 3909:bee_nest
                    3910:beehive 4010:stone_bricks 4075:deepslate
                    4125:cracked_stone_bricks 4175:chiseled_stone_bricks
                    4225:mossy_stone_bricks 4275:mycelium 4325:sculk
                    4375:tuff 4415:pale_moss_block
                    4421:suspicious_gravel@archaeology/trail_ruins_common
                    4424:suspicious_gravel@archaeology/trail_ruins_rare
                    4449:bone_block 4474:pale_oak_log 4478:resin_block
                    4481:jack_o_lantern 4506:deepslate_coal_ore
                    4528:deepslate_iron_ore 4544:deepslate_copper_ore
                    4558:deepslate_redstone_ore 4563:deepslate_diamond_ore
                    4568:deepslate_emerald_ore 4573:deepslate_lapis_ore
                    4793:end_stone 4943:end_stone_bricks
                    5078:purpur_block 5208:purpur_pillar
                    """)
    };

    private RandomBlockManager() {
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    var root = Commands.literal("oneblockplus_internal");

                    for (int phase = 1; phase <= 10; phase++) {

                        final int selectedPhase = phase;

                        String suffix = phase < 10
                                ? "0" + phase
                                : Integer.toString(phase);

                        root.then(
                                Commands.literal("random_block_" + suffix)
                                        .executes(context ->
                                                generateBlock(
                                                        context.getSource(),
                                                        selectedPhase
                                                )
                                        )
                        );
                    }

                    dispatcher.register(root);
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java random block manager registered for phases 1-10."
        );
    }

    private static int generateBlock(
            CommandSourceStack source,
            int phase
    ) {

        Entity marker = source.getEntity();

        if (marker == null || marker.getType() != EntityType.MARKER) {

            OneBlockPlus.LOGGER.warn(
                    "Random block generation requires a marker executor (phase {}).",
                    phase
            );

            return 0;
        }

        if (phase < 1 || phase >= TABLES.length) {
            OneBlockPlus.LOGGER.error(
                    "Unknown random block phase: {}",
                    phase
            );
            return 0;
        }

        ServerLevel level = source.getLevel();

        PhaseTable table = TABLES[phase];

        int randomValue =
                level.getRandom().nextInt(table.maxRoll()) + 1;

        storeRandomValue(
                level,
                marker,
                randomValue
        );

        BlockEntry selected = null;

        for (BlockEntry entry : table.entries()) {

            if (randomValue <= entry.maxValue()) {
                selected = entry;
                break;
            }
        }

        if (selected == null) {

            OneBlockPlus.LOGGER.error(
                    "No random block outcome for phase {} and value {}.",
                    phase,
                    randomValue
            );

            return 0;
        }

        placeBlock(
                level,
                marker.blockPosition(),
                selected
        );

        return 1;
    }

    private static void storeRandomValue(
            ServerLevel level,
            Entity marker,
            int randomValue
    ) {

        Scoreboard scoreboard = level.getScoreboard();

        Objective objective =
                scoreboard.getObjective(RANDOM_BLOCK_OBJECTIVE);

        if (objective == null) {

            if (!missingObjectiveLogged) {

                OneBlockPlus.LOGGER.error(
                        "Random block scoreboard objective is missing."
                );

                missingObjectiveLogged = true;
            }

            return;
        }

        ScoreAccess randomScore =
                scoreboard.getOrCreatePlayerScore(
                        marker,
                        objective
                );

        randomScore.set(randomValue);

        missingObjectiveLogged = false;
    }

    private static void placeBlock(
            ServerLevel level,
            BlockPos position,
            BlockEntry entry
    ) {

        Identifier blockId =
                Identifier.fromNamespaceAndPath(
                        "minecraft",
                        entry.blockId()
                );

        Block block =
                BuiltInRegistries.BLOCK.getValue(blockId);

        if (block == Blocks.AIR
                && !entry.blockId().equals("air")) {

            OneBlockPlus.LOGGER.error(
                    "Unknown block in random table: {}",
                    blockId
            );

            return;
        }

        level.setBlock(
                position,
                block.defaultBlockState(),
                3
        );

        // Обычные блоки не требуют дополнительных данных.
        if (entry.lootTable() == null) {
            return;
        }

        // Настраиваем содержимое подозрительного песка или гравия.
        BlockEntity blockEntity =
                level.getBlockEntity(position);

        if (!(blockEntity instanceof BrushableBlockEntity brushable)) {

            OneBlockPlus.LOGGER.error(
                    "Brushable block entity was not created at {} for loot table {}.",
                    position,
                    entry.lootTable()
            );

            return;
        }

        ResourceKey<LootTable> lootTableKey =
                ResourceKey.create(
                        Registries.LOOT_TABLE,
                        Identifier.fromNamespaceAndPath(
                                "minecraft",
                                entry.lootTable()
                        )
                );

        brushable.setLootTable(
                lootTableKey,
                level.getRandom().nextLong()
        );

        brushable.setChanged();
    }

    private static PhaseTable createTable(
            int maxRoll,
            String encoded
    ) {

        List<BlockEntry> entries = new ArrayList<>();

        int previousMaximum = 0;

        for (String token : encoded.trim().split("\\s+")) {

            String[] lootParts = token.split("@", 2);

            String[] blockParts =
                    lootParts[0].split(":", 2);

            if (blockParts.length != 2) {

                throw new IllegalStateException(
                        "Invalid random block table entry: " + token
                );
            }

            int maximum =
                    Integer.parseInt(blockParts[0]);

            if (maximum <= previousMaximum
                    || maximum > maxRoll) {

                throw new IllegalStateException(
                        "Invalid random block range in entry: " + token
                );
            }

            String lootTable =
                    lootParts.length == 2
                            ? lootParts[1]
                            : null;

            entries.add(
                    new BlockEntry(
                            maximum,
                            blockParts[1],
                            lootTable
                    )
            );

            previousMaximum = maximum;
        }

        if (previousMaximum != maxRoll) {

            throw new IllegalStateException(
                    "Random block table ends at " + previousMaximum
                            + " instead of " + maxRoll
            );
        }

        return new PhaseTable(
                maxRoll,
                List.copyOf(entries)
        );
    }

    private record PhaseTable(
            int maxRoll,
            List<BlockEntry> entries
    ) {
    }

    private record BlockEntry(
            int maxValue,
            String blockId,
            String lootTable
    ) {
    }
}