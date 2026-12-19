package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class MonsterPartyManager {

    private static final String BLOCK_TAG =
            "ija-a4-block";

    private static final String PARTY_TAG =
            "ija-a4-party";

    private static final String MONSTER_TAG =
            "ija-a4-monster-party-mob";

    private static final String INITIALIZED_GUARD_TAG =
            "ija-a4-initialized-monster-guard";

    private static final String COUNTDOWN_OBJECTIVE =
            "ija-a4-monster-party-countdown";

    private static final String ENABLED_OBJECTIVE =
            "ija-a4-monster-party-enabled";

    private static final String GUARD_TIME_OBJECTIVE =
            "ija-a4-party-monster-time-left";

    private record SpawnEvent(
            int countdown,
            String mob
    ) {
    }

    private record PhaseSchedule(
            String tag,
            int duration,
            SpawnEvent[] events
    ) {
    }

    private static SpawnEvent event(
            int countdown,
            String mob
    ) {
        return new SpawnEvent(countdown, mob);
    }

    private static PhaseSchedule phase(
            String tag,
            int duration,
            SpawnEvent... events
    ) {
        return new PhaseSchedule(
                tag,
                duration,
                events
        );
    }

    /*
     * Полное расписание вечеринок.
     *
     * Значения таймеров и порядок мобов
     * соответствуют исходным сценариям.
     */
    private static final PhaseSchedule[] PHASES = {

            // Фаза 3.
            phase(
                    "ija-a4-party3",
                    235,
                    event(175, "stray"),
                    event(150, "zombie"),
                    event(125, "stray"),
                    event(100, "zombie")
            ),

            // Фаза 4.
            phase(
                    "ija-a4-party4",
                    260,
                    event(200, "guardian"),
                    event(175, "zombie_nautilus_iron"),
                    event(150, "zombie_nautilus_copper"),
                    event(125, "guardian"),
                    event(100, "guardian")
            ),

            // Фаза 5.
            phase(
                    "ija-a4-party5",
                    310,
                    event(250, "spider"),
                    event(225, "vex"),
                    event(200, "witch"),
                    event(175, "bogged"),
                    event(150, "vex"),
                    event(125, "spider"),
                    event(100, "vex")
            ),

            // Фаза 6.
            phase(
                    "ija-a4-party6",
                    285,
                    event(225, "vindicator"),
                    event(200, "husk"),
                    event(175, "pillager"),
                    event(150, "husk"),
                    event(125, "vindicator"),
                    event(100, "husk")
            ),

            // Фаза 7.
            phase(
                    "ija-a4-party7",
                    310,
                    event(250, "piglin_brute"),
                    event(225, "magma_cube"),
                    event(200, "ghast"),
                    event(175, "blaze"),
                    event(150, "magma_cube"),
                    event(125, "piglin_brute"),
                    event(100, "magma_cube")
            ),

            // Фаза 8.
            phase(
                    "ija-a4-party8",
                    360,
                    event(300, "slime"),
                    event(275, "phantom"),
                    event(250, "bee"),
                    event(225, "slime"),
                    event(200, "bee"),
                    event(175, "bee"),
                    event(150, "phantom"),
                    event(125, "slime"),
                    event(100, "bee")
            ),

            // Фаза 9.
            phase(
                    "ija-a4-party9",
                    360,
                    event(300, "silverfish"),
                    event(275, "cave_spider"),
                    event(250, "skeleton"),
                    event(225, "silverfish"),
                    event(200, "evoker"),
                    event(175, "skeleton"),
                    event(150, "cave_spider"),
                    event(125, "silverfish"),
                    event(100, "skeleton")
            ),

            // Фаза 10.
            phase(
                    "ija-a4-party10",
                    410,
                    event(350, "endermite"),
                    event(325, "enderman"),
                    event(300, "endermite"),
                    event(275, "endermite"),
                    event(250, "enderman"),
                    event(225, "shulker"),
                    event(200, "endermite"),
                    event(175, "endermite"),
                    event(150, "enderman"),
                    event(125, "endermite"),
                    event(100, "endermite")
            )
    };

    private static final String PARTY_MOB_TAG_NBT =
            "{Tags:[\"ija-a4-monster-party-mob\"]}";

    private static final String STRAY_NBT =
            "{equipment:{"
                    + "head:{id:\"minecraft:iron_helmet\",count:1},"
                    + "chest:{id:\"minecraft:leather_chestplate\",count:1},"
                    + "legs:{id:\"minecraft:leather_leggings\",count:1},"
                    + "feet:{id:\"minecraft:leather_boots\",count:1},"
                    + "mainhand:{id:\"minecraft:bow\",count:1}"
                    + "},Tags:[\"ija-a4-monster-party-mob\"]}";

    private static final String ZOMBIE_NBT =
            "{equipment:{"
                    + "head:{id:\"minecraft:iron_helmet\",count:1},"
                    + "chest:{id:\"minecraft:leather_chestplate\",count:1},"
                    + "legs:{id:\"minecraft:leather_leggings\",count:1},"
                    + "feet:{id:\"minecraft:leather_boots\",count:1},"
                    + "mainhand:{id:\"minecraft:stone_sword\",count:1}"
                    + "},Tags:[\"ija-a4-monster-party-mob\"]}";

    private static final String HUSK_NBT =
            "{equipment:{"
                    + "head:{id:\"minecraft:iron_helmet\",count:1},"
                    + "chest:{id:\"minecraft:leather_chestplate\",count:1},"
                    + "legs:{id:\"minecraft:iron_leggings\",count:1},"
                    + "feet:{id:\"minecraft:leather_boots\",count:1},"
                    + "mainhand:{id:\"minecraft:iron_sword\",count:1}"
                    + "},Tags:[\"ija-a4-monster-party-mob\"]}";

    private static final String BOGGED_NBT =
            "{equipment:{"
                    + "head:{id:\"minecraft:iron_helmet\",count:1},"
                    + "mainhand:{id:\"minecraft:bow\",count:1}"
                    + "},Tags:[\"ija-a4-monster-party-mob\"]}";

    private static final String PILLAGER_NBT =
            "{equipment:{"
                    + "mainhand:{id:\"minecraft:crossbow\",count:1}"
                    + "},Tags:[\"ija-a4-monster-party-mob\"]}";

    private static final String VEX_NBT =
            "{equipment:{"
                    + "mainhand:{id:\"minecraft:iron_sword\",count:1}"
                    + "},Tags:[\"ija-a4-monster-party-mob\"]}";

    private static final String VINDICATOR_NBT =
            "{equipment:{"
                    + "mainhand:{id:\"minecraft:iron_axe\",count:1}"
                    + "},Tags:[\"ija-a4-monster-party-mob\"]}";

    private static final String PIGLIN_BRUTE_NBT =
            "{equipment:{"
                    + "head:{id:\"minecraft:golden_helmet\",count:1},"
                    + "chest:{id:\"minecraft:golden_chestplate\",count:1},"
                    + "legs:{id:\"minecraft:golden_leggings\",count:1},"
                    + "feet:{id:\"minecraft:golden_boots\",count:1},"
                    + "mainhand:{id:\"minecraft:golden_axe\",count:1}"
                    + "},Tags:[\"ija-a4-monster-party-mob\"]}";

    private static final String SKELETON_NBT =
            "{equipment:{"
                    + "head:{id:\"minecraft:iron_helmet\",count:1},"
                    + "chest:{id:\"minecraft:iron_chestplate\",count:1},"
                    + "legs:{id:\"minecraft:iron_leggings\",count:1},"
                    + "feet:{id:\"minecraft:iron_boots\",count:1},"
                    + "mainhand:{id:\"minecraft:bow\",count:1}"
                    + "},Tags:[\"ija-a4-monster-party-mob\"]}";

    private static boolean missingObjectiveLogged;

    private MonsterPartyManager() {
    }

    /**
     * Регистрирует команды управления Monster Party.
     */
    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .requires(source -> true)

                                    .then(
                                            Commands.literal("monster_party_tick")
                                                    .executes(context ->
                                                            tick(context.getSource())
                                                    )
                                    )

                                    .then(
                                            Commands.literal("monster_party_start_random")
                                                    .executes(context ->
                                                            startRandom(context.getSource())
                                                    )
                                    )

                                    .then(
                                            Commands.literal("monster_party_guard_init")
                                                    .executes(context ->
                                                            initializeGuard(context.getSource())
                                                    )
                                    )

                                    .then(
                                            Commands.literal("monster_party_enable")
                                                    .executes(context ->
                                                            setEnabled(
                                                                    context.getSource(),
                                                                    2
                                                            )
                                                    )
                                    )

                                    .then(
                                            Commands.literal("monster_party_disable")
                                                    .executes(context ->
                                                            setEnabled(
                                                                    context.getSource(),
                                                                    1
                                                            )
                                                    )
                                    )

                                    .then(
                                            Commands.literal("monster_party_defaults")
                                                    .executes(context ->
                                                            setDefaults(context.getSource())
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java Monster Party manager registered."
        );
    }

    /**
     * Автоматический запуск вечеринки из Java-диспетчера фаз.
     */
    public static void startAutomatic(
            ServerLevel level,
            Entity marker,
            int counter
    ) {

        if (marker == null
                || marker.getType() != EntityType.MARKER
                || !marker.entityTags().contains(BLOCK_TAG)) {
            return;
        }

        int phaseNumber = switch (counter) {
            case 906 -> 3;
            case 1432 -> 4;
            case 2030 -> 5;
            case 2699 -> 6;
            case 3449 -> 7;
            case 4218 -> 8;
            case 4995 -> 9;
            case 5818 -> 10;
            default -> 0;
        };

        if (phaseNumber == 0) {
            return;
        }

        Scoreboard scoreboard = level.getScoreboard();

        Objective enabledObjective =
                scoreboard.getObjective(ENABLED_OBJECTIVE);

        if (enabledObjective == null) {
            return;
        }

        ReadOnlyScoreInfo enabledInfo =
                scoreboard.getPlayerScoreInfo(
                        marker,
                        enabledObjective
                );

        if (enabledInfo == null || enabledInfo.value() != 2) {
            return;
        }

        if (marker.entityTags().contains(PARTY_TAG)) {
            return;
        }

        PhaseSchedule schedule = PHASES[phaseNumber - 3];

        marker.addTag(PARTY_TAG);
        marker.addTag(schedule.tag());

        OneBlockPlus.LOGGER.info(
                "Monster Party automatically started. Phase: {}",
                phaseNumber
        );
    }

    /**
     * Обрабатывает один игровой тик вечеринки.
     *
     * Вызывается из generated/monster-party/manager.mcfunction
     * в контексте маркера бесконечного блока.
     */
    private static int tick(CommandSourceStack source) {

        Entity marker = source.getEntity();

        if (marker == null
                || marker.getType() != EntityType.MARKER
                || !marker.entityTags().contains(PARTY_TAG)) {
            return 0;
        }

        ServerLevel level = source.getLevel();

        Scoreboard scoreboard = level.getScoreboard();

        Objective countdownObjective =
                scoreboard.getObjective(COUNTDOWN_OBJECTIVE);

        if (countdownObjective == null) {

            if (!missingObjectiveLogged) {
                OneBlockPlus.LOGGER.error(
                        "Monster Party countdown objective is missing."
                );

                missingObjectiveLogged = true;
            }

            return 0;
        }

        missingObjectiveLogged = false;

        ScoreAccess countdownScore =
                scoreboard.getOrCreatePlayerScore(
                        marker,
                        countdownObjective
                );

        /*
         * Счётчик уменьшается здесь, а не в datapack.
         */
        int countdown = countdownScore.get();

        if (countdown > 0) {
            countdown--;
            countdownScore.set(countdown);
        }

        /*
         * Начало вечеринки.
         *
         * Значение 0 после уменьшения возможно также
         * при повторном запуске после предыдущей вечеринки.
         */
        if (countdown == 0) {

            PhaseSchedule schedule = getActiveSchedule(marker);

            if (schedule == null) {
                return 0;
            }

            playAppearanceEffects(source, marker);

            countdownScore.set(schedule.duration());

            return 1;
        }

        /*
         * Выполнение запланированных появлений мобов.
         */
        PhaseSchedule schedule = getActiveSchedule(marker);

        if (schedule == null) {
            return 0;
        }

        for (SpawnEvent event : schedule.events()) {

            if (countdown == event.countdown()) {

                spawnMobEvent(
                        source,
                        event.mob()
                );
            }
        }

        /*
         * Дополнительный звук на отметке 75 тиков.
         */
        if (countdown == 75) {

            runCommand(
                    source,
                    "playsound minecraft:block.respawn_anchor.set_spawn master @a[distance=..35] ~ ~ ~ 1 .5 1"
            );
        }

        /*
         * Завершение вечеринки.
         */
        if (countdown == 1) {

            marker.removeTag(PARTY_TAG);

            for (PhaseSchedule phase : PHASES) {
                marker.removeTag(phase.tag());
            }

            OneBlockPlus.LOGGER.info(
                    "Monster Party finished."
            );
        }

        return 1;
    }

    /**
     * Находит активный сценарий по тегу маркера.
     */
    private static PhaseSchedule getActiveSchedule(Entity marker) {

        for (PhaseSchedule phase : PHASES) {

            if (marker.entityTags().contains(phase.tag())) {
                return phase;
            }
        }

        return null;
    }

    /**
     * Запускает случайную вечеринку 3–10 фазы.
     */
    private static int startRandom(CommandSourceStack source) {

        Entity marker = source.getEntity();

        if (marker == null
                || marker.getType() != EntityType.MARKER
                || !marker.entityTags().contains(BLOCK_TAG)) {
            return 0;
        }

        if (marker.entityTags().contains(PARTY_TAG)) {
            return 0;
        }

        int phaseNumber =
                source.getLevel().getRandom().nextInt(8) + 3;

        PhaseSchedule schedule =
                PHASES[phaseNumber - 3];

        marker.addTag(PARTY_TAG);
        marker.addTag(schedule.tag());

        OneBlockPlus.LOGGER.info(
                "Random Monster Party started. Phase: {}",
                phaseNumber
        );

        return 1;
    }

    /**
     * Устанавливает значение включения Monster Party
     * для всех маркеров бесконечного блока.
     */
    private static int setEnabled(
            CommandSourceStack source,
            int value
    ) {

        ServerLevel level = source.getLevel();

        Objective objective =
                level.getScoreboard().getObjective(
                        ENABLED_OBJECTIVE
                );

        if (objective == null) {
            return 0;
        }

        Scoreboard scoreboard = level.getScoreboard();

        for (Entity entity : level.getAllEntities()) {

            if (entity == null
                    || entity.getType() != EntityType.MARKER
                    || !entity.entityTags().contains(BLOCK_TAG)) {
                continue;
            }

            scoreboard.getOrCreatePlayerScore(
                    entity,
                    objective
            ).set(value);
        }

        return 1;
    }

    /**
     * Исходное значение Monster Party по умолчанию — 2.
     */
    private static int setDefaults(CommandSourceStack source) {

        ServerLevel level = source.getLevel();

        Scoreboard scoreboard = level.getScoreboard();

        Objective objective =
                scoreboard.getObjective(ENABLED_OBJECTIVE);

        if (objective == null) {
            return 0;
        }

        for (Entity entity : level.getAllEntities()) {

            if (entity == null
                    || entity.getType() != EntityType.MARKER
                    || !entity.entityTags().contains(BLOCK_TAG)) {
                continue;
            }

            ScoreAccess score =
                    scoreboard.getOrCreatePlayerScore(
                            entity,
                            objective
                    );

            if (score.get() == 0) {
                score.set(2);
            }
        }

        return 1;
    }

    /**
     * Предупреждение о начале Monster Party.
     */
    private static void playAppearanceEffects(
            CommandSourceStack source,
            Entity marker
    ) {

        ServerLevel level = source.getLevel();

        runCommand(
                source,
                "playsound minecraft:entity.evoker.prepare_wololo master @a[distance=..35] ~ ~ ~ 1 .8 1"
        );

        Component message =
                createAppearanceMessage(level);

        for (ServerPlayer player : level.players()) {

            if (player.distanceToSqr(marker) <= 250.0D * 250.0D) {
                player.sendSystemMessage(message);
            }
        }
    }

    /**
     * Локализованное предупреждение о вечеринке.
     */
    private static Component createAppearanceMessage(
            ServerLevel level
    ) {

        String language = getLanguage(level);

        if ("auto".equals(language)) {
            return Component.translatable("ija.oneblock.tl.26")
                    .withStyle(ChatFormatting.RED);
        }

        String message = switch (language) {

            case "cs" ->
                    "Pozor, monster večírek!";

            case "da" ->
                    "Vær opmærksom på et monsterangreb!";

            case "de" ->
                    "Achtung, eine Monster Party!";

            case "en" ->
                    "Beware, a monster party!";

            case "es" ->
                    "¡Cuidado, una fiesta de monstruos!";

            case "fa" ->
                    "Movazeb Bashid! Yek Vahshi Party Shoro Shode!";

            case "fr" ->
                    "Attention, un groupe de monstres!";

            case "he" ->
                    "היזהר, מסיבת מפלצות!";

            case "hu" ->
                    "Vigyázz, egy szörny csapat!";

            case "it" ->
                    "Attento, un party monstruoso!";

            case "ja" ->
                    "警告！ モンスター パーティー！";

            case "ko" ->
                    "몬스터 파티가 등장했습니다!";

            case "nl" ->
                    "Pas op, een monsterfeestje!";

            case "pl" ->
                    "Strzeż się, impreza potworów!";

            case "pt" ->
                    "Cuidado, uma festa de monstros!";

            case "ru" ->
                    "Берегитесь, вечеринка монстров!";

            case "sk" ->
                    "Pozor, monster party!";

            case "tr" ->
                    "Dikkat! Canavar partisi var!";

            case "uk" ->
                    "Обережно, вечірка монстрів!";

            case "zhs" ->
                    "小心，怪物派对就要来了！";

            default ->
                    "小心，怪物派對！";
        };

        return Component.literal(message)
                .withStyle(ChatFormatting.RED);
    }

    /**
     * Обрабатывает появление конкретной группы мобов.
     */
    private static void spawnMobEvent(
            CommandSourceStack source,
            String mob
    ) {

        /*
         * Сначала освобождаем площадку.
         * Блоки уничтожаются с выпадением ресурсов.
         */
        destroySpawnArea(source);

        boolean placeWater = false;
        boolean assignBeeTargets = false;

        switch (mob) {

            case "stray" -> summon(
                    source,
                    "minecraft:stray",
                    STRAY_NBT
            );

            case "zombie" -> summon(
                    source,
                    "minecraft:zombie",
                    ZOMBIE_NBT
            );

            case "guardian" -> summon(
                    source,
                    "minecraft:guardian",
                    PARTY_MOB_TAG_NBT
            );

            case "zombie_nautilus_copper" -> {
                summon(
                        source,
                        "minecraft:zombie_nautilus",
                        "{equipment:{body:{id:\"minecraft:copper_nautilus_armor\",count:1}},"
                                + "variant:\"minecraft:warm\","
                                + "Passengers:[{id:\"minecraft:drowned\",equipment:{"
                                + "head:{id:\"minecraft:copper_helmet\",count:1},"
                                + "chest:{id:\"minecraft:leather_chestplate\",count:1},"
                                + "legs:{id:\"minecraft:leather_leggings\",count:1},"
                                + "feet:{id:\"minecraft:leather_boots\",count:1},"
                                + "mainhand:{id:\"minecraft:trident\",count:1}"
                                + "}}],"
                                + "Tags:[\"ija-a4-monster-party-mob\"]}"
                );

                placeWater = true;
            }

            case "zombie_nautilus_iron" -> {
                summon(
                        source,
                        "minecraft:zombie_nautilus",
                        "{equipment:{body:{id:\"minecraft:iron_nautilus_armor\",count:1}},"
                                + "variant:\"minecraft:temperate\","
                                + "Passengers:[{id:\"minecraft:drowned\",equipment:{"
                                + "head:{id:\"minecraft:iron_helmet\",count:1},"
                                + "chest:{id:\"minecraft:leather_chestplate\",count:1},"
                                + "legs:{id:\"minecraft:leather_leggings\",count:1},"
                                + "feet:{id:\"minecraft:leather_boots\",count:1},"
                                + "mainhand:{id:\"minecraft:trident\",count:1}"
                                + "}}],"
                                + "Tags:[\"ija-a4-monster-party-mob\"]}"
                );

                placeWater = true;
            }

            case "spider" -> summon(
                    source,
                    "minecraft:spider",
                    PARTY_MOB_TAG_NBT
            );

            case "vex" -> summonRandomAmount(
                    source,
                    "minecraft:vex",
                    VEX_NBT,
                    1,
                    2
            );

            case "witch" -> summon(
                    source,
                    "minecraft:witch",
                    PARTY_MOB_TAG_NBT
            );

            case "bogged" -> summon(
                    source,
                    "minecraft:bogged",
                    BOGGED_NBT
            );

            case "husk" -> summon(
                    source,
                    "minecraft:husk",
                    HUSK_NBT
            );

            case "pillager" -> summon(
                    source,
                    "minecraft:pillager",
                    PILLAGER_NBT
            );

            case "vindicator" -> summonRandomAmount(
                    source,
                    "minecraft:vindicator",
                    VINDICATOR_NBT,
                    1,
                    2
            );

            case "piglin_brute" -> summonRandomAmount(
                    source,
                    "minecraft:piglin_brute",
                    PIGLIN_BRUTE_NBT,
                    1,
                    2
            );

            case "magma_cube" -> summonRandomAmount(
                    source,
                    "minecraft:magma_cube",
                    PARTY_MOB_TAG_NBT,
                    1,
                    2
            );

            case "ghast" -> summon(
                    source,
                    "minecraft:ghast",
                    PARTY_MOB_TAG_NBT
            );

            case "blaze" -> summonRandomAmount(
                    source,
                    "minecraft:blaze",
                    PARTY_MOB_TAG_NBT,
                    1,
                    2
            );

            case "bee" -> {
                String beeNbt =
                        "{anger_end_time:3600,"
                                + "Tags:["
                                + "\"ija-a4-monster-party-mob\","
                                + "\"ija-a4-angry-mob\""
                                + "]}";

                summon(source, "minecraft:bee", beeNbt);
                summon(source, "minecraft:bee", beeNbt);

                assignBeeTargets = true;
            }

            case "slime" -> {
                summon(
                        source,
                        "minecraft:slime",
                        PARTY_MOB_TAG_NBT
                );

                summon(
                        source,
                        "minecraft:slime",
                        PARTY_MOB_TAG_NBT
                );
            }

            case "phantom" -> summon(
                    source,
                    "minecraft:phantom",
                    "{attributes:[{id:\"minecraft:burning_time\",base:0}],"
                            + "Tags:[\"ija-a4-monster-party-mob\"]}"
            );

            case "silverfish" -> summonRandomAmount(
                    source,
                    "minecraft:silverfish",
                    PARTY_MOB_TAG_NBT,
                    1,
                    2
            );

            case "skeleton" -> summon(
                    source,
                    "minecraft:skeleton",
                    SKELETON_NBT
            );

            case "cave_spider" -> summonRandomAmount(
                    source,
                    "minecraft:cave_spider",
                    PARTY_MOB_TAG_NBT,
                    1,
                    2
            );

            case "evoker" -> summon(
                    source,
                    "minecraft:evoker",
                    PARTY_MOB_TAG_NBT
            );

            case "endermite" -> summonRandomAmount(
                    source,
                    "minecraft:endermite",
                    PARTY_MOB_TAG_NBT,
                    2,
                    3
            );

            case "enderman" -> summonRandomAmount(
                    source,
                    "minecraft:enderman",
                    PARTY_MOB_TAG_NBT,
                    1,
                    2
            );

            case "shulker" -> summon(
                    source,
                    "minecraft:shulker",
                    PARTY_MOB_TAG_NBT
            );

            default -> {
                OneBlockPlus.LOGGER.warn(
                        "Unknown Monster Party mob: {}",
                        mob
                );
                return;
            }
        }

        /*
         * Инициализируем только новых мобов,
         * появившихся рядом с бесконечным блоком.
         */
        initializeSpawnedGuards(source);

        /*
         * У пчёл назначаем случайную цель.
         */
        if (assignBeeTargets) {

            runCommand(
                    source,
                    "execute as @e[tag=ija-a4-angry-mob,distance=..8] at @s run data modify entity @s angry_at set from entity @r[distance=..20] UUID"
            );

            runCommand(
                    source,
                    "tag @e[tag=ija-a4-angry-mob,distance=..8] remove ija-a4-angry-mob"
            );
        }

        /*
         * Общие эффекты появления мобов.
         * Это уже существующий Java-обработчик.
         */
        runCommand(
                source,
                "oneblockplus_internal mob_spawn_effect"
        );

        /*
         * Зомби-наутилус появляется над водой.
         */
        if (placeWater) {
            runCommand(
                    source,
                    "setblock ~ ~1 ~ minecraft:water"
            );
        }
    }

    /**
     * Создаёт одного моба с исходными NBT-данными.
     */
    private static void summon(
            CommandSourceStack source,
            String entityType,
            String nbt
    ) {

        runCommand(
                source,
                "summon "
                        + entityType
                        + " ~ ~1.6 ~ "
                        + nbt
        );
    }

    /**
     * Создаёт случайное количество одинаковых мобов.
     */
    private static void summonRandomAmount(
            CommandSourceStack source,
            String entityType,
            String nbt,
            int minimum,
            int maximum
    ) {

        int amount =
                source.getLevel()
                        .getRandom()
                        .nextInt(maximum - minimum + 1)
                        + minimum;

        for (int i = 0; i < amount; i++) {

            summon(
                    source,
                    entityType,
                    nbt
            );
        }
    }

    /**
     * Полностью повторяет область расчистки из
     * monster-party/destroy-blocks.mcfunction.
     */
    private static void destroySpawnArea(
            CommandSourceStack source
    ) {

        runCommand(
                source,
                "fill ~1 ~2 ~1 ~-1 ~4 ~-1 minecraft:air{} destroy"
        );

        runCommand(
                source,
                "fill ~1 ~1 ~1 ~-1 ~1 ~1 minecraft:air{} destroy"
        );

        runCommand(
                source,
                "fill ~1 ~1 ~-1 ~-1 ~1 ~-1 minecraft:air{} destroy"
        );

        runCommand(
                source,
                "setblock ~1 ~1 ~ minecraft:air{} destroy"
        );

        runCommand(
                source,
                "setblock ~-1 ~1 ~ minecraft:air{} destroy"
        );

        runCommand(
                source,
                "fill ~2 ~1 ~ ~1 ~ ~ minecraft:air{} destroy"
        );

        runCommand(
                source,
                "fill ~-2 ~1 ~ ~-1 ~ ~ minecraft:air{} destroy"
        );

        runCommand(
                source,
                "fill ~ ~1 ~2 ~ ~ ~1 minecraft:air{} destroy"
        );

        runCommand(
                source,
                "fill ~ ~1 ~-2 ~ ~ ~-1 minecraft:air{} destroy"
        );
    }

    /**
     * Инициализирует охранников, появившихся в текущем событии.
     */
    private static void initializeSpawnedGuards(
            CommandSourceStack source
    ) {

        runCommand(
                source,
                "execute as @e[tag=ija-a4-monster-party-mob,tag=!ija-a4-initialized-monster-guard,distance=..8] at @s run oneblockplus_internal monster_party_guard_init"
        );
    }

    /**
     * Подготовка отдельного Монстра-Охранника.
     */
    private static int initializeGuard(
            CommandSourceStack source
    ) {

        Entity guard = source.getEntity();

        if (guard == null
                || !guard.entityTags().contains(MONSTER_TAG)) {
            return 0;
        }

        if (guard.entityTags().contains(INITIALIZED_GUARD_TAG)) {
            return 1;
        }

        ServerLevel level = source.getLevel();

        Scoreboard scoreboard = level.getScoreboard();

        Objective timeObjective =
                scoreboard.getObjective(GUARD_TIME_OBJECTIVE);

        if (timeObjective == null) {
            return 0;
        }

        guard.addTag(INITIALIZED_GUARD_TAG);

        scoreboard.getOrCreatePlayerScore(
                guard,
                timeObjective
        ).set(9000);

        guard.setCustomName(
                createGuardName(level)
        );

        // Исходные эффекты.
        runCommand(
                source,
                "effect give @s minecraft:resistance 3 100 true"
        );

        runCommand(
                source,
                "effect give @s minecraft:slow_falling 3 7 true"
        );

        runCommand(
                source,
                "effect give @s minecraft:glowing 3 1 true"
        );

        // Исходная команда присоединения к команде.
        runCommand(
                source,
                "team join ija-a4-monster-party-team @s"
        );

        // Частицы вспышки.
        runCommand(
                source,
                "particle minecraft:flash{color:[1,1,1,.4]} ~ ~1.5 ~ 1.3 1.3 1.3 .01 30 force"
        );

        // Звуки появления охранника.
        runCommand(
                source,
                "playsound minecraft:block.ancient_debris.step master @a[distance=..35] ~ ~ ~ 1 .5 1"
        );

        runCommand(
                source,
                "playsound minecraft:block.beacon.power_select master @a[distance=..35] ~ ~ ~ 1 1.5 1"
        );

        return 1;
    }

    /**
     * Локализованное имя охранника.
     */
    private static Component createGuardName(
            ServerLevel level
    ) {

        String language = getLanguage(level);

        if ("auto".equals(language)) {

            return Component.translatable("ija.oneblock.tl.27")
                    .withStyle(ChatFormatting.DARK_RED);
        }

        String name = switch (language) {

            case "cs" -> "Strážce monster";
            case "da" -> "Monstervagt";
            case "de" -> "Monster Wächter";
            case "en" -> "Monster Guard";
            case "es" -> "Monstruo guardián";
            case "fa" -> "Mohafez Mojodat Vahshi";
            case "fr" -> "Gardien des Monstres";
            case "he" -> "שומר מפלצות";
            case "hu" -> "Szörny védelmező";
            case "it" -> "Guardia Mostruosa";
            case "ja" -> "モンスター ガード";
            case "ko" -> "몬스터 경비병";
            case "nl" -> "Monsterwacht";
            case "pl" -> "Potwór Strażnik";
            case "pt" -> "Guarda dos Monstros";
            case "ru" -> "Монстр-Охранник";
            case "sk" -> "Monster strážnik";
            case "tr" -> "Canavar Muhafızı";
            case "uk" -> "Охоронець-монстр";
            case "zhs" -> "怪物守卫";
            default -> "怪物守衛";
        };

        return Component.literal(name)
                .withStyle(ChatFormatting.DARK_RED);
    }

    /**
     * Получает выбранный язык из command storage.
     */
    private static String getLanguage(ServerLevel level) {

        CompoundTag languageData =
                level.getServer()
                        .getCommandStorage()
                        .get(
                                Identifier.fromNamespaceAndPath(
                                        "ija-one-block",
                                        "lang"
                                )
                        );

        String[] languages = {
                "auto",
                "cs",
                "da",
                "de",
                "en",
                "es",
                "fa",
                "fr",
                "he",
                "hu",
                "it",
                "ja",
                "ko",
                "nl",
                "pl",
                "pt",
                "ru",
                "sk",
                "tr",
                "uk",
                "zhs",
                "zht"
        };

        for (String language : languages) {

            if (languageData.contains(language)) {
                return language;
            }
        }

        return "zht";
    }

    /**
     * Выполняет Minecraft-команду в исходном контексте.
     */
    private static void runCommand(
            CommandSourceStack source,
            String command
    ) {

        source.getServer()
                .getCommands()
                .performPrefixedCommand(
                        source,
                        command
                );
    }
}