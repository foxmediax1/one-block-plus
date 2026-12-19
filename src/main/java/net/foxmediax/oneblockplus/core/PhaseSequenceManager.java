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

    private static final String[] PHASE_02_ACTIONS = {
            "execute run function ija-one-block:generated/helper/08",
            "execute as @a[distance=..200] run function ija-one-block:generated/helper/05 {music:\"music.overworld.dripstone_caves\"}",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:stone{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:coal_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:dark_oak_log{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:iron_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:gravel{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal random_block_02",
            "execute at @s run oneblockplus_internal mob_profile 02-02-rabbit",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:granite{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:dirt{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal random_mob 2",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:diorite{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:andesite{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:calcite{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:02-regular\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/09",
            "execute at @s run oneblockplus_internal mob_profile 02-00-mooshroom",
            "execute at @s run oneblockplus_internal mob_profile 02-04-creeper",
            "execute at @s run oneblockplus_internal mob_profile 02-03-spider",
            "execute at @s run oneblockplus_internal mob_profile 02-01-zombie",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:02-variety\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/10",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:02-gift\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/01"
    };

    private static final String PHASE_02_RULES = """
            284:0 284:1 284-295:2 296-297:3 298-301:2 302-305:4 306-313:2 314-315:5 316-320:6 321-323:7 323:8 324-325:7 326-327:9 328-340:2 341:10 341:11 342-344:10 345-347:12 348-349:13 350-351:14 352:15 352:16 353:14 354-356:3 357-361:2 361:17 362-369:2 370-375:6 376-379:7 380-383:10 384-385:4 385:18 386-387:4 388-390:9 391-392:12 393-394:13 395-396:14 397-398:3 399:5 400-404:6 405:15 405:16 406:6 406:19 407-409:7 410-415:2 416-419:10 420-422:4 423-425:9 426-427:12 427:11 428-429:13 430-432:14 433-434:3 435-436:5 437-441:7 442-444:4 445:6 445:20 446-449:6 450-451:4 452:15 452:16 453:4 454-457:10 458-460:9 461-463:12 464-466:13 467-468:14 469:3 469:8 470:3 471-473:7 474:5 475-478:4 479-484:2 485-490:6 490:20 491-495:10 496-498:9 499-500:12 501:15 501:16 502-503:13 504-506:7 507-508:14 509-511:3 511:11 512-513:5 514-516:12 517-518:14 519-521:9 522-526:10 527-530:2 530:17 531-536:2 537-538:3 539-541:7 542-545:4 546:6 547:21 547:22 548-552:6 553-554:13 554:18 555:13 556:5 557-560:10 561-563:9 564-572:2 573:3 573:19 574-575:3 576-578:13 579-581:7 582-594:2 595-599:6 599:11 600:6 601:15 601:16 602-604:12 605-607:14 608:5 609-610:12 611-612:5 613-614:3 615-617:6 617:8 618-619:6 620-622:7 623-626:10 627-628:14 629:5 630-632:4 633-635:13 636-642:2 642:20 643-644:2 645-649:10 650:5 651:15 651:16 652:14 653-655:7 656-665:2 666-667:4 668:3 669-671:2 672:10 673:23 673:24
            """;

    private static final String[] PHASE_03_ACTIONS = {
            "execute run function ija-one-block:generated/helper/12",
            "execute as @a[distance=..200] run function ija-one-block:generated/helper/05 {music:\"music.overworld.frozen_peaks\"}",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:snow_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:spruce_log{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:diorite{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:amethyst_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:grass_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:gold_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal random_block_03",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:andesite{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 03-02-stray",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:stone{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:gravel{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 03-00-goat",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:packed_ice{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:granite{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:calcite{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:coal_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:iron_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 03-03-fox",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:03-builder\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/13",
            "execute at @s run oneblockplus_internal mob_profile 03-06-chicken",
            "execute at @s run oneblockplus_internal random_mob 3",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:03-regular\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/14",
            "execute at @s run oneblockplus_internal mob_profile 03-05-pig",
            "execute at @s run oneblockplus_internal mob_profile 03-01-wolf",
            "execute at @s run oneblockplus_internal mob_profile 03-07-polar-bear",
            "execute at @s run oneblockplus_internal mob_profile 03-04-cow",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:03-variety\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/10",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:03-gift\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/01"
    };

    private static final String PHASE_03_RULES = """
            675:0 675:1 675-682:2 683-684:3 685-693:2 694-696:4 697:5 698-703:6 704:7 705-707:8 708:9 708:10 709:9 710-716:6 717-721:11 722-724:12 725:3 725:13 726-729:3 730-732:14 733-735:15 736-737:16 738-739:17 740-741:18 742-748:6 748:19 749:20 749:21 750:6 751-756:11 757-760:8 761-765:2 766-767:12 768-772:3 772:22 773:3 774-776:14 777-779:15 780-781:4 782-783:9 784-786:16 787-788:17 788:23 789-790:18 791:7 792:5 793-797:8 798:24 798:25 799-800:4 801-802:18 803-805:11 805:26 806-811:11 812-817:3 818-824:11 825:2 825:10 826-829:2 830-832:12 833-835:14 836-837:15 838-840:9 841-843:16 844-845:17 846-847:8 847:10 848-850:8 851:7 852:5 853:24 853:25 854-856:15 857-859:14 860-861:9 862-867:3 868-873:6 873:27 874:6 875-876:17 877-878:12 879-881:14 882-886:2 887-888:4 888:28 889-891:8 892-894:16 895-896:18 897:7 898:5 899-903:11 904:6 905:24 905:25 906-909:6 910-914:11 915-919:2 920-922:12 923-928:3 928:29 929-931:15 932-933:4 934-936:8 937-938:9 939-941:16 942-943:17 944-945:18 946:7 947:5 948:18 948:10 949:18 950-955:3 956-959:2 960-964:6 965:24 965:25 966-968:6 968:10 969-971:14 972-978:11 979-981:8 982-984:12 985-986:15 987:4 987:26 988-989:4 990-991:9 992-994:16 995-996:17 997-1004:6 1005-1006:17 1007-1008:18 1008:23 1009-1012:2 1013-1017:6 1018:24 1018:25 1019-1023:6 1024-1025:12 1026-1027:8 1027:22 1028-1030:8 1031-1035:3 1036-1038:14 1039-1040:15 1041-1042:4 1043-1044:9 1045-1046:16 1047-1053:6 1053:19 1054-1055:6 1056-1060:11 1061-1065:2 1066-1067:12 1068-1071:3 1071:13 1072:3 1073:30 1073:31 1074-1076:14 1077-1081:8 1082-1083:15 1084-1086:4 1087-1088:9 1088:10 1089:16 1090-1091:17 1092:18 1093-1094:2 1095-1096:9 1097-1098:17 1099-1106:6 1107-1112:11 1112:10 1113-1114:11 1115-1119:3 1120-1123:8 1124:14 1125:4 1126:9 1127-1134:11 1135:24 1135:25 1136:11 1137-1140:6 1141-1149:11 1150:32 1150:33
            """;

    private static final String[] PHASE_04_ACTIONS = {
            "execute run function ija-one-block:generated/helper/16",
            "execute as @a[distance=..200] run function ija-one-block:generated/helper/05 {music:\"music.under_water\"}",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:sand{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:prismarine{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:dark_prismarine{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:prismarine_bricks{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:stone{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:mud{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 04-00-nautilus",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:gold_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal random_block_04",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:clay{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:sea_lantern{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 04-04-drowned",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:dripstone_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:horn_coral_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:brain_coral_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:mangrove_log{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:sponge{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:fire_coral_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:bubble_coral_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:tube_coral_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:iron_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 04-10-guardian",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:coal_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:04-regular\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/17",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:diamond_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal random_mob 4",
            "execute at @s run oneblockplus_internal mob_profile 04-08-salmon",
            "execute at @s run oneblockplus_internal mob_profile 04-11-pufferfish",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:04-builder\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/13",
            "execute at @s run oneblockplus_internal mob_profile 04-12-cod",
            "execute at @s run oneblockplus_internal mob_profile 04-09-tropical-fish",
            "execute at @s run oneblockplus_internal mob_profile 04-07-axolotl",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:04-variety\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/10",
            "execute at @s run oneblockplus_internal mob_profile 04-02-glow-squid",
            "execute at @s run oneblockplus_internal mob_profile 04-05-zombie-nautilus",
            "execute at @s run oneblockplus_internal mob_profile 04-13-dolphin",
            "execute at @s run oneblockplus_internal mob_profile 04-06-zombie-nautilus",
            "execute at @s run oneblockplus_internal mob_profile 04-03-tadpole",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:musical\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/18",
            "execute at @s run oneblockplus_internal mob_profile 04-01-squid",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:04-gift\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/01"
    };

    private static final String PHASE_04_RULES = """
            1152:0 1152:1 1152-1164:2 1165-1166:3 1167-1174:2 1175-1180:4 1181-1185:5 1186:6 1187-1193:3 1194-1195:7 1196-1198:2 1198:8 1199-1201:2 1202-1203:9 1204-1206:7 1207-1209:10 1210-1212:4 1213-1214:11 1215:12 1215:13 1216-1217:12 1218-1220:14 1221-1222:15 1223-1224:16 1225-1227:17 1228:18 1229-1230:19 1231:20 1232:21 1233-1234:22 1234:23 1235:24 1236:25 1236:26 1237:24 1238:27 1239:18 1240:20 1241-1243:10 1244-1245:9 1246-1248:7 1249:3 1249:28 1250-1253:3 1254-1258:2 1259-1263:5 1264-1266:4 1267-1268:11 1269-1270:12 1270:29 1271-1273:14 1274-1275:6 1276-1277:15 1278-1279:16 1280-1283:17 1284-1285:19 1286:21 1287:10 1287:30 1288-1289:10 1290-1291:22 1292:31 1292:32 1293:24 1294:27 1295:20 1296-1297:12 1298-1299:15 1300:6 1301-1303:17 1304-1306:14 1306:33 1307-1308:15 1309-1314:3 1315-1323:2 1324-1326:5 1326:34 1327:5 1328-1330:4 1331-1332:11 1333-1334:16 1335-1340:10 1341-1342:18 1342:35 1343-1344:19 1345:21 1346-1347:22 1348:36 1348:37 1349:24 1350-1351:9 1352-1355:5 1356:20 1357-1358:18 1359-1360:6 1360:38 1361-1362:7 1363-1365:14 1366:18 1367-1376:3 1377-1383:2 1383:39 1384-1385:2 1386-1391:10 1392-1395:4 1396-1397:11 1397:23 1398:11 1399-1401:12 1402-1403:16 1404:25 1404:26 1405-1408:17 1409:19 1410:21 1411-1412:22 1413:24 1414:9 1414:28 1415:9 1416-1418:7 1419-1420:6 1421-1423:14 1424-1431:3 1432:24 1433-1435:4 1436-1441:10 1442-1443:7 1444:2 1444:40 1445-1451:2 1452-1456:5 1457-1459:11 1460:25 1460:26 1461-1462:12 1463-1464:15 1465-1466:16 1467-1468:17 1468:41 1469-1470:17 1471-1472:19 1473:20 1474:21 1475-1476:22 1477-1478:9 1479-1482:4 1483:21 1484-1486:2 1486:42 1487-1489:2 1490-1495:10 1496:18 1497-1498:24 1499:21 1500-1504:3 1504:35 1505-1509:3 1510-1513:5 1514:11 1515:43 1515:44 1516-1517:11 1518-1519:12 1520-1522:14 1522:34 1523:6 1524-1525:15 1526-1527:16 1528-1531:17 1532-1533:19 1534:20 1535-1536:22 1537-1539:10 1540:9 1540:30 1541:24 1542:20 1543-1551:3 1552:2 1552:33 1553-1559:2 1560-1561:11 1562:20 1563-1567:5 1568-1570:4 1571-1572:7 1573:25 1573:26 1574:7 1575:12 1575:29 1576-1577:12 1578-1580:14 1581-1582:6 1583-1584:15 1585-1586:16 1587-1589:17 1590-1593:10 1594:18 1594:28 1595:18 1596:19 1597-1598:22 1599:9 1600:21 1601-1604:5 1605:24 1606:16 1607:20 1608-1610:3 1610:23 1611-1615:3 1616-1621:2 1622-1625:4 1626-1627:7 1628:25 1628:26 1629:11 1629:13 1630-1631:11 1632-1633:12 1634-1636:10 1637-1639:14 1640-1641:6 1642:15 1643-1646:17 1647:18 1648:22 1648:45 1649:22 1650-1659:3 1660:14 1661:3 1661:8 1662-1667:3 1668:20 1669:17 1670:6 1671-1674:5 1675:24 1676:12 1677:24 1678-1679:10 1680:21 1681-1682:22 1683:21 1684:25 1684:26 1685-1687:4 1688:18 1689-1696:2 1697:18 1698-1702:2 1703:46 1703:47
            """;

    private static final String[] PHASE_05_ACTIONS = {
            "execute run function ija-one-block:generated/helper/20",
            "execute as @a[distance=..200] run function ija-one-block:generated/helper/05 {music:\"music.overworld.bamboo_jungle\"}",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:cobblestone{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:mossy_cobblestone{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:iron_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:ochre_froglight{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:mud{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:jungle_log{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:redstone_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 05-00-parrot",
            "execute at @s run oneblockplus_internal random_block_05",
            "execute at @s run oneblockplus_internal mob_profile 05-04-witch",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:grass_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:05-variety\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/10",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:moss_block{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal random_mob 5",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:dripstone_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:pearlescent_froglight{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:verdant_froglight{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:coal_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:gold_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:diamond_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 05-05-bogged",
            "execute at @s run oneblockplus_internal mob_profile 05-02-ocelot",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:05-regular\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/21",
            "execute at @s run oneblockplus_internal mob_profile 05-06-horse",
            "execute at @s run oneblockplus_internal mob_profile 05-03-panda",
            "execute at @s run oneblockplus_internal mob_profile 05-01-vex",
            "execute at @s run oneblockplus_internal mob_profile 05-08-frog",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:musical\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/18",
            "execute at @s run oneblockplus_internal mob_profile 05-09-frog",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:05-builder\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/13",
            "execute at @s run oneblockplus_internal mob_profile 05-07-frog",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:odd\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/22",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:05-gift\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/01"
    };

    private static final String PHASE_05_RULES = """
            1705:0 1705:1 1705-1720:2 1721-1723:3 1724-1728:2 1729-1730:4 1731:5 1732-1734:6 1735-1739:7 1740-1742:8 1743-1745:3 1745:9 1746-1752:3 1753-1759:10 1760-1768:2 1768:11 1769-1779:2 1780-1783:12 1784:13 1784:14 1785:12 1786-1788:8 1789-1791:15 1791:16 1792-1793:17 1794:18 1795:19 1796-1797:20 1798:21 1799:22 1800-1807:3 1808:18 1809:19 1810-1812:10 1812:23 1813-1815:10 1816-1818:8 1819-1825:2 1826-1830:12 1831-1833:6 1833:24 1834:25 1834:26 1835-1837:15 1838-1839:17 1840:5 1841-1847:7 1848-1849:4 1850-1851:20 1852:21 1853:22 1854:20 1854:27 1855-1858:10 1859-1862:12 1863:19 1864-1870:3 1871:5 1872-1876:3 1876:28 1877-1880:3 1881:2 1882:25 1882:26 1883-1888:2 1889-1892:6 1893-1895:15 1896:17 1896:16 1897:17 1898:18 1899-1908:7 1909-1910:4 1911:21 1912:10 1912:29 1913-1918:10 1919:22 1920:21 1921-1922:4 1923-1927:3 1928-1938:2 1938:9 1939-1941:12 1942:25 1942:26 1943:12 1944-1947:6 1948-1950:15 1951-1952:17 1953:18 1954:19 1955:5 1956:7 1956:23 1957-1960:7 1961-1965:10 1966-1968:8 1969-1970:20 1971-1973:8 1974-1975:4 1976:19 1977:18 1978-1982:3 1982:30 1983-1985:3 1986-1992:2 1993:31 1993:32 1994-2000:2 2001-2004:12 2004:16 2005:12 2006-2009:6 2010-2012:15 2013-2014:17 2015-2020:10 2021:5 2022-2031:7 2032:20 2033:21 2034-2038:12 2039-2040:4 2041-2042:7 2042:33 2043-2045:7 2046:34 2046:35 2047-2051:7 2052-2059:3 2060-2067:2 2067:36 2068-2072:2 2073-2076:6 2077-2079:15 2080-2081:17 2082-2084:8 2085-2087:10 2087:11 2088:10 2089:20 2090:21 2091-2093:8 2094-2097:12 2098:17 2099:37 2099:38 2100:17 2101-2103:8 2104-2112:2 2112:29 2113-2115:2 2116-2118:6 2119-2121:15 2122-2126:7 2127:4 2127:16 2128:4 2129:20 2130:21 2131-2136:10 2137-2146:3 2147:20 2148-2152:3 2152:24 2153:3 2154:13 2154:14 2155-2158:3 2159-2163:2 2164-2168:12 2169-2171:6 2171:28 2172:6 2173-2175:15 2176:17 2177-2185:7 2186-2187:4 2188:21 2189:8 2190-2195:3 2195:27 2196:3 2197-2200:10 2201-2209:2 2210:25 2210:26 2211-2213:2 2213:23 2214:2 2215-2217:12 2218:6 2219:15 2220-2225:7 2226-2227:4 2228:20 2229-2231:7 2231:16 2232-2235:7 2236-2245:2 2246-2253:7 2253:11 2254:20 2255-2257:7 2258:25 2258:26 2259-2266:3 2267:10 2268:20 2269-2274:2 2274:9 2275-2297:2 2297:29 2298-2306:2 2307:25 2307:26 2308-2327:2 2328:39 2328:40
            """;

    private static final String[] PHASE_06_ACTIONS = {
            "execute run function ija-one-block:generated/helper/24",
            "execute as @a[distance=..200] run function ija-one-block:generated/helper/05 {music:\"music.overworld.badlands\"}",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:red_sand{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:red_sandstone{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:yellow_terracotta{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:copper_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:coal_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:sand{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:orange_terracotta{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:red_terracotta{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 06-00-llama",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:sandstone{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal random_block_06",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:suspicious_sand{LootTable:\"minecraft:archaeology/desert_pyramid\"} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:lapis_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 06-05-husk",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:emerald_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:suspicious_sand{LootTable:\"minecraft:archaeology/desert_well\"} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:suspicious_sand{LootTable:\"minecraft:archaeology/ocean_ruin_warm\"} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal random_mob 6",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:06-regular\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/25",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:suspicious_sand{LootTable:\"minecraft:archaeology/ocean_ruin_cold\"} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:terracotta{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:acacia_log{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:brown_terracotta{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 06-03-villager",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:redstone_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:iron_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:diamond_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 06-06-parched",
            "execute at @s run oneblockplus_internal mob_profile 06-09-wandering-trader",
            "execute at @s run oneblockplus_internal mob_profile 06-10-donkey",
            "execute at @s run oneblockplus_internal mob_profile 06-14-vindicator",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:06-variety\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/10",
            "execute at @s run oneblockplus_internal mob_profile 06-08-pillager",
            "execute at @s run oneblockplus_internal mob_profile 06-04-camel",
            "execute at @s run oneblockplus_internal mob_profile 06-02-armadillo",
            "execute at @s run oneblockplus_internal mob_profile 06-01-fox",
            "execute at @s run oneblockplus_internal mob_profile 06-07-camel-husk",
            "execute at @s run oneblockplus_internal mob_profile 06-12-pig",
            "execute at @s run oneblockplus_internal mob_profile 06-13-chicken",
            "execute at @s run oneblockplus_internal mob_profile 06-11-cow",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:odd\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/22",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:musical\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/18",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:06-builder\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/13",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:06-gift\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/01"
    };

    private static final String PHASE_06_RULES = """
            2330:0 2330:1 2330-2347:2 2348-2351:3 2352-2359:2 2360-2364:4 2365-2366:5 2367:6 2368-2372:7 2373-2377:8 2378-2381:9 2381:10 2382-2383:9 2384-2389:11 2390-2393:12 2394:13 2395:14 2396:3 2396:15 2397-2400:3 2401-2402:16 2403:13 2404-2408:2 2409:17 2410-2414:9 2415:18 2416-2419:7 2419:19 2420:20 2420:21 2421:7 2422:22 2423-2427:23 2428-2432:24 2433-2437:25 2438-2443:12 2443:26 2444-2445:12 2446-2448:27 2449:28 2450:29 2451:22 2452-2456:7 2457-2461:3 2461:30 2462-2464:3 2465-2469:2 2470:11 2471:20 2471:21 2472-2476:11 2477:17 2478:27 2478:31 2479-2480:27 2481:18 2482-2488:23 2489-2493:24 2494-2499:25 2499:32 2500-2507:12 2508-2512:4 2513-2517:8 2518-2519:5 2519:33 2520-2521:16 2522:28 2523:14 2524:6 2525:29 2526:18 2527-2531:23 2532-2533:27 2534:34 2534:35 2535:27 2536:6 2537-2539:23 2539:36 2540-2542:23 2543-2551:3 2552-2556:12 2557-2563:2 2563:19 2564-2566:2 2567-2572:11 2573:13 2574-2579:8 2579:37 2580:17 2581-2582:5 2583:22 2584-2587:24 2588-2590:25 2591:34 2591:35 2592-2594:25 2595:4 2595:38 2596-2600:4 2601-2605:9 2606-2607:16 2608:28 2609:14 2610-2614:12 2615:29 2616:6 2617-2618:16 2619-2622:7 2622:39 2623:7 2624:14 2625-2629:8 2630-2634:7 2635-2639:3 2639:40 2640-2644:3 2645-2649:2 2650:20 2650:21 2651-2654:2 2655:11 2655:41 2656-2660:11 2661-2664:24 2665-2670:25 2671-2675:4 2676-2677:9 2677:19 2678-2681:9 2682-2684:27 2685-2690:12 2691-2692:5 2693:28 2694-2699:11 2700:28 2701-2704:7 2705-2710:3 2711:20 2711:21 2712-2713:3 2714-2718:2 2719-2722:23 2722:42 2723:23 2724-2727:24 2728-2733:25 2734-2739:4 2739:43 2740-2745:8 2746-2751:9 2752-2754:27 2755:12 2755:15 2756-2760:12 2761-2762:5 2763-2764:16 2765:44 2765:45 2766:14 2767:6 2768-2772:23 2773:28 2774:3 2774:10 2775-2780:3 2781-2786:4 2787-2789:27 2790-2793:24 2794-2796:27 2797-2800:2 2800:26 2801-2803:2 2804-2808:11 2809-2813:25 2814-2817:12 2818:8 2819:20 2819:21 2820-2823:8 2823:19 2824:8 2825-2830:9 2831-2832:5 2833-2834:16 2835:14 2836:6 2837-2838:2 2838:30 2839-2842:2 2843:28 2844-2849:9 2850-2855:8 2856:14 2857-2858:11 2858:33 2859-2862:11 2863-2867:9 2868:28 2869-2872:12 2873-2874:5 2875-2879:24 2880-2888:3 2888:31 2889:3 2890:20 2890:21 2891:3 2892-2896:24 2897:7 2897:32 2898-2901:7 2902-2906:23 2907-2912:25 2913-2918:4 2919-2920:16 2920:36 2921-2927:2 2928-2933:8 2934-2938:7 2939:20 2939:21 2940-2946:2 2946:37 2947:2 2948-2956:3 2957-2960:12 2960:19 2961-2965:11 2966-2971:23 2972-2976:25 2977-2978:4 2978:15 2979-2982:4 2983-2985:27 2986-2987:5 2988:16 2989-2992:24 2993:7 2994:3 2994:38 2995-3001:3 3002:46 3002:47 3003-3005:3 3006-3009:11 3010-3014:3 3015-3019:23 3020:27 3020:39 3021:12 3022-3027:23 3028-3034:3 3035-3043:2 3044-3048:3 3049-3050:2 3051:48 3051:49 3052-3057:2 3058-3062:23 3063-3073:2 3074:50 3074:51
            """;

    private static final String[] PHASE_07_ACTIONS = {
            "execute run function ija-one-block:generated/helper/27",
            "execute as @a[distance=..200] run function ija-one-block:generated/helper/05 {music:\"music.nether.nether_wastes\"}",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:netherrack{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:blackstone{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:nether_bricks{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:basalt{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:crimson_stem{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:shroomlight{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 07-03-magma-cube",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:soul_sand{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:warped_nylium{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal random_block_07",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:crimson_nylium{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal random_mob 7",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:red_nether_bricks{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:magma_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:07-builder\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/13",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:glowstone{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:soul_soil{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:gilded_blackstone{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:warped_wart_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:nether_wart_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:warped_stem{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 07-05-blaze",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:obsidian{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:crying_obsidian{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:ancient_debris{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:nether_quartz_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:nether_gold_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 07-04-hoglin",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:07-regular\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/28",
            "execute at @s run oneblockplus_internal mob_profile 07-06-strider",
            "execute at @s run oneblockplus_internal mob_profile 07-08-ghast",
            "execute at @s run oneblockplus_internal mob_profile 07-07-wither-skeleton",
            "execute at @s run oneblockplus_internal mob_profile 07-02-piglin-brute",
            "execute at @s run oneblockplus_internal mob_profile 07-00-piglin",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:odd\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/22",
            "execute at @s run oneblockplus_internal mob_profile 07-01-piglin",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:07-variety\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/10",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:07-gift\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/01"
    };

    private static final String PHASE_07_RULES = """
            3076:0 3076:1 3076-3092:2 3093-3096:3 3097-3101:2 3102-3106:4 3107-3110:5 3111-3116:3 3117-3119:6 3120-3122:7 3123-3125:6 3126-3133:2 3133:8 3134:2 3135-3138:9 3139-3142:10 3143-3148:11 3149:12 3149:13 3150-3152:12 3153-3156:14 3157:15 3158:16 3158:17 3159-3160:15 3161-3163:18 3164-3166:19 3167-3169:20 3170-3171:21 3172-3174:22 3175:23 3175:24 3176-3177:23 3178-3179:25 3180:26 3181:27 3182-3184:28 3185-3187:29 3188-3189:6 3190-3196:2 3197-3201:3 3201:30 3202-3205:9 3206-3209:11 3210-3214:10 3215-3217:12 3218:31 3218:32 3219-3220:12 3221-3225:5 3226-3228:4 3228:33 3229:4 3230-3233:14 3234-3236:15 3237-3239:18 3240-3242:19 3243-3245:7 3246-3248:20 3249-3251:21 3251:34 3252-3253:22 3254-3256:23 3257-3258:25 3259:26 3260:27 3261-3263:28 3264-3266:29 3267-3270:4 3271:11 3272:31 3272:32 3273-3276:11 3276:13 3277-3279:18 3280-3282:6 3283-3292:2 3293-3298:3 3299:9 3299:35 3300-3302:9 3303-3306:10 3307-3311:12 3312-3315:5 3316-3319:14 3320-3322:15 3323-3325:19 3326-3327:7 3327:36 3328:7 3329-3331:20 3332-3333:21 3334:16 3334:17 3335:21 3336-3338:22 3339-3341:23 3342-3343:25 3344:26 3345-3348:11 3349:27 3350-3351:28 3351:37 3352-3353:28 3354-3356:29 3357-3359:15 3360-3363:4 3364-3367:28 3368-3372:3 3373:27 3374-3376:21 3376:13 3377-3379:20 3380:27 3381-3383:7 3384-3386:22 3387-3389:19 3390:25 3391:38 3391:39 3392:25 3393-3395:29 3396-3398:19 3399-3402:2 3402:8 3403-3405:2 3406-3410:9 3411-3415:11 3416-3419:10 3420-3424:12 3425-3426:5 3426:24 3427-3428:5 3429-3432:14 3433-3435:18 3436-3438:23 3439-3441:29 3442-3446:12 3447-3454:2 3455:31 3455:32 3456-3457:2 3458-3461:14 3462-3466:9 3467-3469:18 3470-3473:12 3474-3475:3 3475:30 3476-3478:3 3479-3482:10 3483-3487:5 3488-3491:4 3492-3494:15 3495-3500:11 3501-3502:7 3502:13 3503:7 3504-3506:20 3507:31 3507:32 3508-3510:21 3511-3513:22 3514-3515:6 3516-3518:23 3519:25 3520-3522:28 3523-3525:19 3526-3527:29 3527:40 3528:29 3529-3532:10 3533-3534:25 3535-3539:5 3540-3542:23 3543-3546:10 3547-3551:2 3551:36 3552-3556:2 3557-3561:3 3562-3563:9 3564:31 3564:32 3565-3567:9 3568-3571:4 3572-3573:11 3573:33 3574-3578:11 3579-3583:14 3584-3586:15 3587-3589:18 3590-3592:7 3593-3595:20 3596-3598:21 3599-3600:22 3601-3602:6 3602:34 3603:6 3604-3607:28 3608:25 3609-3611:18 3612-3614:28 3615-3619:14 3620-3622:29 3623:41 3623:42 3624:14 3624:13 3625-3627:14 3628-3633:2 3634-3639:3 3640-3643:9 3644-3650:11 3651-3653:12 3653:35 3654:12 3655-3659:5 3660-3664:4 3665-3667:15 3668-3670:19 3671-3673:7 3674-3676:20 3676:30 3677-3678:21 3679:22 3680:31 3680:32 3681-3682:22 3683-3684:6 3685-3686:23 3687:21 3688-3690:20 3691-3692:6 3693-3696:10 3697-3699:15 3700-3702:5 3702:24 3703-3704:5 3705:22 3706-3708:7 3709-3712:11 3713-3715:19 3716-3718:29 3719-3726:2 3726:13 3727-3731:3 3732-3736:14 3737-3738:9 3739:41 3739:42 3740-3741:9 3742-3746:12 3747-3751:4 3751:8 3752-3754:18 3755-3757:28 3758-3760:5 3761:7 3762:14 3763-3767:9 3768:18 3769-3773:4 3774:20 3775:28 3775:37 3776-3777:28 3778-3779:11 3780-3782:12 3783-3786:10 3787:15 3788-3796:2 3797:31 3797:32 3798-3800:10 3801-3806:3 3807-3810:2 3811:3 3812:19 3813:29 3814:43 3814:44
            """;

    private static final String[] PHASE_08_ACTIONS = {
            "execute run function ija-one-block:generated/helper/30",
            "execute as @a[distance=..200] run function ija-one-block:generated/helper/05 {music:\"music.overworld.cherry_grove\"}",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:quartz_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:emerald_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:lapis_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:cherry_log{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:diamond_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal random_block_08",
            "execute at @s run oneblockplus_internal mob_profile 08-00-bee",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:honey_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:gold_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal random_mob 8",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:redstone_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:08-regular\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/31",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:grass_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:honeycomb_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:amethyst_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:slime_block{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 08-03-slime",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:bee_nest{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:beehive{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:iron_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:copper_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 08-02-cat",
            "execute at @s run oneblockplus_internal mob_profile 08-06-phantom",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:musical\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/18",
            "execute at @s run oneblockplus_internal mob_profile 08-04-mule",
            "execute at @s run oneblockplus_internal mob_profile 08-01-bee",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:08-variety\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/10",
            "execute at @s run oneblockplus_internal mob_profile 08-05-skeleton-horse",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:08-builder\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/13",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:rare\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/32",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:08-gift\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/01"
    };

    private static final String PHASE_08_RULES = """
            3816:0 3816:1 3816-3830:2 3831-3832:3 3833-3840:2 3841-3842:3 3843-3844:4 3845-3850:5 3851:6 3852-3856:7 3856:8 3857-3870:7 3871:9 3872-3874:10 3875-3878:2 3878:11 3879-3894:2 3895:12 3896:13 3896:14 3897-3901:15 3902:9 3903-3904:16 3905:17 3906:18 3907:7 3907:19 3908-3916:7 3917:20 3918:21 3919:22 3920:23 3921-3932:2 3933:22 3934-3938:15 3939:9 3940-3943:7 3943:24 3944:7 3945:13 3945:14 3946-3957:7 3958-3963:5 3964-3965:16 3965:19 3966:17 3967:18 3968-3969:4 3970-3972:10 3973-3974:3 3975:23 3976:12 3977-3989:7 3990:6 3990:25 3991:9 3992:12 3993:17 3994:22 3995-4003:5 4004-4006:10 4007:6 4008:26 4008:27 4009:5 4009:11 4010-4016:5 4017-4031:7 4032-4036:2 4037-4040:15 4040:28 4041-4044:15 4045-4046:16 4047:18 4048-4049:4 4050-4051:3 4052:23 4053-4055:10 4056:18 4057-4058:7 4058:29 4059-4067:7 4068:30 4068:31 4069-4075:7 4076-4084:5 4085-4090:2 4090:19 4091-4096:2 4097-4105:15 4106-4107:16 4108:17 4109-4110:4 4111-4112:3 4113:22 4114-4116:7 4116:11 4117-4118:7 4119:13 4119:14 4120-4125:7 4126:23 4127:12 4128:6 4129:12 4130-4131:10 4132-4133:3 4134:17 4135-4136:3 4137-4144:2 4144:8 4145-4148:2 4149-4159:7 4160:15 4160:19 4161-4166:15 4167-4168:16 4169-4170:4 4171:22 4172:23 4173:6 4174-4177:15 4178:13 4178:14 4179-4180:15 4181-4182:16 4183:23 4184-4186:7 4186:32 4187-4193:7 4194:6 4195-4197:4 4198:22 4199-4201:4 4202-4214:2 4215-4219:5 4220:17 4221-4222:10 4223-4225:7 4226:33 4226:34 4227-4235:7 4236:12 4237-4239:4 4240-4249:2 4249:29 4250:2 4251-4257:15 4258-4262:5 4263-4264:16 4265:17 4265:11 4266-4267:10 4268-4269:3 4270-4281:7 4282:22 4283:23 4284:12 4285:16 4286:2 4286:19 4287-4291:2 4292:33 4292:34 4293-4294:2 4295:12 4296-4304:2 4305-4314:15 4315-4320:5 4320:24 4321:5 4322:7 4322:19 4323-4341:7 4342:17 4343:10 4344:13 4344:14 4345:10 4346:3 4347:22 4348:23 4349-4358:2 4359-4364:15 4365-4370:5 4370:11 4371:5 4372:17 4373-4384:7 4385:4 4386:22 4387:23 4388:17 4389-4394:2 4394:25 4395-4396:2 4397-4402:15 4403:30 4403:31 4404-4406:15 4407-4415:5 4415:28 4416:22 4417-4436:7 4437:23 4438-4442:15 4442:8 4443-4445:15 4446-4449:5 4450:22 4451-4462:2 4463:35 4463:36 4464-4466:2 4466:19 4467-4491:2 4491:11 4492-4500:2 4501:30 4501:31 4502-4513:2 4514-4531:7 4531:29 4532-4533:7 4534-4538:2 4538:19 4539-4579:2 4580:13 4580:14 4581-4588:2 4589:37 4589:38
            """;

    private static final String[] PHASE_09_ACTIONS = {
            "execute run function ija-one-block:generated/helper/34",
            "execute as @a[distance=..200] run function ija-one-block:generated/helper/05 {music:\"music.overworld.deep_dark\"}",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:stone_bricks{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:mossy_stone_bricks{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:mycelium{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:jack_o_lantern{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:deepslate_diamond_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:suspicious_gravel{LootTable:\"minecraft:archaeology/trail_ruins_common\"} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:resin_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:deepslate{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:cracked_stone_bricks{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 09-02-cave-spider",
            "execute at @s run oneblockplus_internal random_block_09",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chiseled_stone_bricks{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:sculk{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:tuff{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 09-00-silverfish",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:09-builder\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/13",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:pale_moss_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:gravel{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:suspicious_gravel{LootTable:\"minecraft:archaeology/trail_ruins_rare\"} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:bone_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:pale_oak_log{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:amethyst_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:deepslate_coal_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal random_mob 9",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:deepslate_iron_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:deepslate_copper_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:deepslate_redstone_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:deepslate_emerald_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:deepslate_lapis_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 09-07-skeleton",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:09-regular\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/35",
            "execute at @s run oneblockplus_internal mob_profile 09-05-creeper",
            "execute at @s run oneblockplus_internal mob_profile 09-09-breeze",
            "execute at @s run oneblockplus_internal mob_profile 09-10-zombie-horse",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:rare\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/32",
            "execute at @s run oneblockplus_internal mob_profile 09-06-evoker",
            "execute at @s run oneblockplus_internal mob_profile 09-04-zombie-villager",
            "execute at @s run oneblockplus_internal mob_profile 09-03-skeleton-horse",
            "execute at @s run oneblockplus_internal mob_profile 09-08-warden",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:odd\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/22",
            "execute at @s run oneblockplus_internal mob_profile 09-01-creeper",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:09-variety\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/10",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:09-gift\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/01"
    };

    private static final String PHASE_09_RULES = """
            4591:0 4591:1 4591-4603:2 4604-4609:3 4610-4617:4 4618:5 4619:6 4620:7 4621:8 4622:5 4623-4630:2 4631-4637:9 4638-4642:10 4642:11 4643:12 4644-4648:13 4649-4654:3 4655-4660:4 4661-4665:14 4666:15 4666:16 4667-4668:15 4669:17 4669:18 4670-4672:15 4673-4676:19 4677-4681:20 4682:21 4683-4685:22 4686-4688:23 4689-4690:24 4691:25 4691:26 4692-4693:25 4694-4695:27 4696-4697:28 4698-4699:29 4700:30 4701:31 4702-4706:19 4707-4708:12 4709-4710:24 4711:21 4712-4716:19 4717-4720:2 4720:32 4721:2 4722:33 4722:34 4723-4726:2 4727-4734:9 4735-4739:10 4740-4742:13 4742:35 4743-4745:13 4746-4750:3 4751-4755:4 4756-4760:14 4761-4765:15 4766-4768:20 4768:36 4769-4770:20 4771:7 4772-4773:22 4774:33 4774:34 4775:22 4776-4778:23 4779:8 4780-4782:25 4783:12 4784-4785:27 4786-4787:28 4788:29 4789:6 4790:30 4791:31 4792:6 4792:37 4793:31 4794-4797:19 4798-4803:2 4804-4809:9 4810-4815:10 4816-4819:13 4819:26 4820-4821:13 4822-4823:3 4824:38 4824:39 4825-4827:3 4828-4832:4 4833-4838:14 4839-4840:15 4840:40 4841-4844:15 4845-4846:12 4847-4850:20 4851:7 4852-4854:22 4855:21 4856-4858:23 4859-4860:24 4861:8 4862:5 4863-4865:25 4866:27 4866:41 4867-4868:27 4869-4870:28 4871-4872:29 4873:30 4874:31 4875:7 4876-4881:2 4882:33 4882:34 4883:2 4884:30 4885-4889:10 4890-4891:12 4892-4895:19 4895:11 4896:19 4897-4904:9 4905-4909:13 4910-4915:3 4916-4919:4 4919:42 4920-4921:4 4922-4927:14 4928-4932:15 4933:17 4933:18 4934:15 4935-4938:20 4939-4941:22 4942-4943:23 4943:43 4944:23 4945-4946:24 4947:8 4948-4950:25 4951-4952:27 4953-4954:28 4955:29 4956:6 4957:12 4958-4962:15 4963:29 4964-4965:3 4965:26 4966-4969:3 4970:30 4971-4972:28 4973-4977:14 4978-4980:13 4981:44 4981:45 4982-4984:13 4985-4989:20 4990:31 4991:7 4992-4996:9 4997-4999:22 5000-5003:19 5004-5014:2 5015-5016:10 5016:32 5017-5019:10 5020-5024:4 5025-5027:23 5028-5029:12 5030-5031:24 5032-5033:25 5034:33 5034:34 5035:25 5036-5038:27 5039:6 5040-5042:9 5042:46 5043-5045:9 5046-5053:2 5054-5058:15 5059-5061:22 5062-5066:14 5067:24 5067:16 5068:24 5069-5073:4 5074-5081:9 5082-5084:10 5085:33 5085:34 5086-5088:10 5089:13 5089:35 5090-5093:13 5094-5098:3 5099-5102:20 5103:7 5104-5106:23 5107:12 5108-5110:25 5111-5112:27 5113-5114:28 5115:29 5116:23 5116:26 5117-5118:23 5119-5124:14 5125-5126:24 5127-5128:27 5129-5131:22 5132:3 5133:44 5133:45 5134-5138:3 5139-5146:2 5146:36 5147-5150:2 5151-5155:19 5156-5160:13 5161-5163:22 5164-5165:10 5165:37 5166-5169:10 5170-5174:4 5175-5180:15 5181-5182:12 5183-5186:20 5187:25 5188:44 5188:45 5189-5190:25 5191-5192:28 5192:40 5193:29 5194-5199:4 5200-5204:9 5205-5206:29 5207-5212:3 5213-5217:9 5217:32 5218-5225:2 5226-5230:10 5231-5236:13 5237-5238:14 5239:47 5239:48 5240:14 5240:26 5241-5243:14 5244-5249:15 5250-5254:19 5255-5258:20 5259-5261:23 5262-5263:12 5264:24 5265-5267:25 5267:41 5268-5269:27 5270-5271:28 5272-5277:13 5278-5282:10 5283-5284:27 5285-5291:9 5292-5294:15 5294:11 5295:15 5296:47 5296:48 5297:15 5298:22 5299-5300:29 5301-5306:4 5307-5311:2 5312-5315:20 5316-5317:27 5317:16 5318:25 5319-5324:14 5325-5329:3 5330:12 5331:29 5332-5333:10 5334:4 5335:23 5336-5338:19 5339:20 5340-5342:2 5343:33 5343:34 5344-5366:2 5367:49 5367:50
            """;

    private static final String[] PHASE_10_ACTIONS = {
            "execute run function ija-one-block:generated/helper/37",
            "execute as @a[distance=..200] run function ija-one-block:generated/helper/05 {music:\"music.end\"}",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:end_stone{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:end_stone_bricks{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:iron_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:emerald_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 10-01-enderman",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:purpur_block{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:musical\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/18",
            "execute at @s run oneblockplus_internal random_mob 10",
            "execute at @s run oneblockplus_internal random_block_10",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:purpur_pillar{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:obsidian{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 10-00-endermite",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:coal_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:gold_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:copper_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:redstone_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:diamond_ore{} replace minecraft:barrier",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:lapis_ore{} replace minecraft:barrier",
            "execute at @s run oneblockplus_internal mob_profile 10-02-endermite",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:10-regular\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/38",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:rare\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/32",
            "execute at @s run oneblockplus_internal mob_profile 10-03-shulker",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:10-variety\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/10",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:10-builder\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/13",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:odd\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/22",
            "execute at @s run fill ~ ~ ~ ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:10-gift\"} replace minecraft:barrier",
            "execute at @s run function ija-one-block:generated/helper/01"
    };

    private static final String PHASE_10_RULES = """
            5369:0 5369:1 5369-5383:2 5384-5395:3 5396-5403:2 5404-5405:4 5406:5 5407-5408:4 5409-5428:2 5429-5441:3 5441:6 5442:3 5443:7 5444:8 5444:9 5445-5448:7 5448:10 5449-5459:7 5460-5469:11 5470-5480:12 5481:13 5481:14 5482:13 5483-5486:15 5487:16 5488-5489:17 5490:18 5491:19 5492:20 5493:19 5494-5495:13 5496-5501:3 5502-5503:4 5504-5506:11 5506:21 5507-5510:11 5511-5525:2 5526:22 5526:23 5527-5528:2 5529-5533:7 5533:10 5534-5539:12 5540-5543:15 5544-5545:16 5546-5547:17 5548:18 5549:20 5550:5 5551-5553:15 5554:18 5555-5556:13 5557:15 5557:14 5558-5560:15 5561:11 5562:24 5562:25 5563-5569:11 5570-5579:2 5580-5582:3 5582:26 5583-5588:3 5589-5593:7 5594-5606:12 5607:16 5608:17 5609:19 5610:20 5611:5 5611:10 5612-5613:16 5614-5615:13 5616:17 5617-5618:11 5619:22 5619:23 5620-5625:11 5626-5629:12 5629:6 5630-5641:12 5642-5649:7 5650:18 5651-5654:15 5655-5658:2 5658:14 5659-5667:2 5668-5675:3 5676:22 5676:23 5677-5686:3 5687-5688:4 5689:19 5689:10 5690:20 5691:5 5692-5693:4 5694-5708:12 5709-5717:7 5717:6 5718-5724:7 5725-5727:11 5728:27 5728:28 5729-5736:11 5737:17 5738:18 5739-5749:7 5749:14 5750-5752:7 5753-5754:2 5754:10 5755-5769:2 5770-5781:3 5782-5783:13 5784:16 5785:19 5786:20 5787:16 5788:29 5788:30 5789:19 5790-5793:7 5793:21 5794-5797:7 5798-5804:11 5805-5814:2 5815-5823:3 5824-5829:12 5830-5831:13 5832-5834:15 5835-5836:4 5837:17 5838:18 5839-5842:7 5843:27 5843:28 5844-5845:7 5845:14 5846-5847:7 5848-5865:2 5866-5876:3 5876:10 5877-5882:3 5883-5890:12 5891-5892:13 5893:11 5893:6 5894-5898:11 5899:22 5899:23 5900-5904:11 5905-5908:15 5909-5910:4 5911:16 5912-5913:17 5914:18 5915-5916:13 5917-5918:4 5919-5923:2 5923:14 5924-5928:2 5929-5930:4 5931-5938:3 5939-5941:12 5941:10 5942-5952:12 5953:22 5953:23 5954-5957:15 5958-5966:11 5967:16 5968-5969:17 5970:18 5971-5975:2 5975:6 5976-5980:2 5981-5988:7 5989:4 5990-5994:3 5995-5996:16 5997-6000:12 6000:26 6001-6005:12 6006-6007:16 6008:22 6008:23 6009-6025:7 6026-6038:3 6038:10 6039-6040:3 6041-6052:7 6053-6058:11 6058:14 6059:11 6060-6072:2 6073:22 6073:23 6074-6076:2 6077-6081:12 6081:21 6082-6084:12 6085-6099:2 6100-6107:12 6107:10 6108-6113:12 6114:2 6115:29 6115:30 6116-6119:2 6120-6130:3 6131-6145:2 6145:14 6146:2 6147:3 6147:6 6148-6158:3 6159-6165:7 6166:12 6167:27 6167:28 6168-6174:12 6175-6181:2 6182-6193:3 6193:10 6194-6195:3 6196-6197:11 6198-6202:7 6203-6204:12 6205:7 6205:14 6206-6210:7 6211-6219:2 6220:31 6220:32 6221-6247:2 6248:33 6248:34
            """;

    private static final Map<String, Sequence> SEQUENCES = Map.ofEntries(
            Map.entry(
                    "00",
                    new Sequence(
                            PHASE_00_ACTIONS,
                            parseRules(PHASE_00_RULES, PHASE_00_ACTIONS.length)
                    )
            ),
            Map.entry(
                    "01",
                    new Sequence(
                            PHASE_01_ACTIONS,
                            parseRules(PHASE_01_RULES, PHASE_01_ACTIONS.length)
                    )
            ),
            Map.entry(
                    "02",
                    new Sequence(
                            PHASE_02_ACTIONS,
                            parseRules(PHASE_02_RULES, PHASE_02_ACTIONS.length)
                    )
            ),
            Map.entry(
                    "03",
                    new Sequence(
                            PHASE_03_ACTIONS,
                            parseRules(PHASE_03_RULES, PHASE_03_ACTIONS.length)
                    )
            ),
            Map.entry(
                    "04",
                    new Sequence(
                            PHASE_04_ACTIONS,
                            parseRules(PHASE_04_RULES, PHASE_04_ACTIONS.length)
                    )
            ),
            Map.entry(
                    "05",
                    new Sequence(
                            PHASE_05_ACTIONS,
                            parseRules(PHASE_05_RULES, PHASE_05_ACTIONS.length)
                    )
            ),
            Map.entry(
                    "06",
                    new Sequence(
                            PHASE_06_ACTIONS,
                            parseRules(PHASE_06_RULES, PHASE_06_ACTIONS.length)
                    )
            ),
            Map.entry(
                    "07",
                    new Sequence(
                            PHASE_07_ACTIONS,
                            parseRules(PHASE_07_RULES, PHASE_07_ACTIONS.length)
                    )
            ),
            Map.entry(
                    "08",
                    new Sequence(
                            PHASE_08_ACTIONS,
                            parseRules(PHASE_08_RULES, PHASE_08_ACTIONS.length)
                    )
            ),
            Map.entry(
                    "09",
                    new Sequence(
                            PHASE_09_ACTIONS,
                            parseRules(PHASE_09_RULES, PHASE_09_ACTIONS.length)
                    )
            ),
            Map.entry(
                    "10",
                    new Sequence(
                            PHASE_10_ACTIONS,
                            parseRules(PHASE_10_RULES, PHASE_10_ACTIONS.length)
                    )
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