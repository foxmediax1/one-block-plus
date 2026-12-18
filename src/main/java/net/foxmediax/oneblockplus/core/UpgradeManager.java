package net.foxmediax.oneblockplus.core;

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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

public final class UpgradeManager {

    private static final String BLOCK_TAG = "ija-a4-block";
    private static final String JAVA_MANAGED_TAG = "ija-a4-java-managed";
    private static final String MINED_TAG = "ija-a4-mined";

    private static final String PROCESSED_TAG =
            "ija-a4-upgrade-java-processed";

    private static final String COUNTER_TAG =
            "ija-a4-upgrade-counter";

    private static final String MESSAGE_TAG =
            "ija-a4-upgrade-message";

    private static final String COUNTER_OBJECTIVE =
            "ija-a4-upgrade-second-clock";

    private static final String SECONDS_OBJECTIVE =
            "ija-a4-upgrade-seconds-left";

    private UpgradeManager() {
    }

    /**
     * Создаёт визуальное оформление начала улучшения.
     *
     * Сохраняет исходное расположение и параметры text_display.
     */
    public static void startUpgradeDisplay(CommandSourceStack source) {

        // Бедрок на месте бесконечного блока.
        runCommand(
                source,
                "setblock ~ ~ ~ minecraft:bedrock{}"
        );

        // Заголовок улучшения.
        runCommand(
                source,
                "summon minecraft:text_display ~ ~1.7 ~ {alignment:\"center\",billboard:\"vertical\",brightness:{block:15,sky:15},line_width:999,see_through:true,Tags:[\"ija-a4-upgrade-message\"]}"
        );

        // Локализованная надпись.
        setUpgradeMessage(source);

        // Крупный счётчик оставшегося времени.
        runCommand(
                source,
                "summon minecraft:text_display ~ ~1.3 ~ {alignment:\"center\",billboard:\"vertical\",brightness:{block:15,sky:15},see_through:true,Tags:[\"ija-a4-upgrade-counter\"],text:{score:{name:\"@e[tag=ija-a4-block,limit=1]\",objective:\"ija-a4-upgrade-seconds-left\"},color:\"gold\",bold:true},transformation:{left_rotation:[0,0,0,1],right_rotation:[0,0,0,1],translation:[0,0,0],scale:[1.3,1.3,1.3]}}"
        );

        OneBlockPlus.LOGGER.info(
                "Java upgrade display initialized."
        );
    }

    /**
     * Регистрирует внутреннюю команду Java-таймера.
     */
    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_upgrade_internal")
                                    .requires(source -> true)
                                    .executes(context ->
                                            execute(context.getSource())
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java upgrade manager registered."
        );
    }

    /**
     * Один шаг оригинального таймера улучшения.
     */
    private static int execute(CommandSourceStack source) {

        Entity marker = source.getEntity();

        if (marker == null) {
            return 0;
        }

        if (marker.getType() != EntityType.MARKER) {
            return 0;
        }

        if (!marker.entityTags().contains(BLOCK_TAG)
                || !marker.entityTags().contains(JAVA_MANAGED_TAG)) {
            return 0;
        }

        ServerLevel level = source.getLevel();

        Scoreboard scoreboard = level.getScoreboard();

        Objective clockObjective =
                scoreboard.getObjective(COUNTER_OBJECTIVE);

        Objective secondsObjective =
                scoreboard.getObjective(SECONDS_OBJECTIVE);

        /*
         * При отсутствии целей Java не помечает обработку успешной.
         * В таком случае будет вызвана исходная функция.
         */
        if (clockObjective == null || secondsObjective == null) {

            OneBlockPlus.LOGGER.error(
                    "Java upgrade manager: scoreboard objectives are missing."
            );

            return 0;
        }

        ScoreAccess clockScore =
                scoreboard.getOrCreatePlayerScore(
                        marker,
                        clockObjective
                );

        ScoreAccess secondsScore =
                scoreboard.getOrCreatePlayerScore(
                        marker,
                        secondsObjective
                );

        int secondsLeft = secondsScore.get();

        if (secondsLeft <= 0) {
            return 0;
        }

        /*
         * Оригинальная команда:
         *
         * tag @s remove ija-a4-mined
         */
        marker.removeTag(MINED_TAG);

        /*
         * scoreboard players add @s ija-a4-upgrade-second-clock 1
         */
        int clock = clockScore.get() + 1;

        /*
         * scoreboard players set @s[scores={
         * ija-a4-upgrade-second-clock=21..
         * }] ija-a4-upgrade-second-clock 1
         */
        if (clock >= 21) {
            clock = 1;
        }

        clockScore.set(clock);

        /*
         * Каждые 20 тиков уменьшаем оставшееся время.
         */
        if (clock == 20) {

            secondsLeft--;

            secondsScore.set(secondsLeft);
        }

        /*
         * Оригинальный звук обратного отсчёта.
         */
        if (clock == 19 && secondsLeft >= 2) {

            runCommand(
                    source,
                    "playsound minecraft:ui.button.click master @a[distance=..12] ~ ~ ~ .2 2 .2"
            );
        }

        /*
         * Обновление числового text_display.
         *
         * Сама функция display-number остаётся оригинальной.
         */
        if (clock == 20) {

            runCommand(
                    source,
                    "execute as @e[tag=" + COUNTER_TAG
                            + "] run function ija-one-block:infinite-block/upgrade/display-number"
            );
        }

        /*
         * Оригинальное условие завершения:
         *
         * clock = 19
         * seconds-left = 1
         */
        if (clock == 19 && secondsLeft == 1) {

            finishUpgrade(
                    source,
                    marker,
                    clockScore,
                    secondsScore
            );
        }

        /*
         * Разрешаем обёртке не запускать legacy-функцию.
         */
        marker.addTag(PROCESSED_TAG);

        return 1;
    }

    /**
     * Завершение улучшения.
     */
    private static void finishUpgrade(
            CommandSourceStack source,
            Entity marker,
            ScoreAccess clockScore,
            ScoreAccess secondsScore
    ) {

        /*
         * Оригинальные команды:
         *
         * tag @s add ija-a4-mined
         * setblock ~ ~ ~ minecraft:air{}
         */
        marker.addTag(MINED_TAG);

        runCommand(
                source,
                "setblock ~ ~ ~ minecraft:air{}"
        );

        /*
         * Удаляем текстовые сущности таймера.
         */
        runCommand(
                source,
                "kill @e[tag=" + MESSAGE_TAG + "]"
        );

        runCommand(
                source,
                "kill @e[tag=" + COUNTER_TAG + "]"
        );

        /*
         * Сбрасываем оба счётчика.
         */
        clockScore.set(0);
        secondsScore.set(0);

        OneBlockPlus.LOGGER.info(
                "One Block+ upgrade completed."
        );
    }

    /**
     * Выполнение команды в исходном контексте маркера.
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

    /**
     * Обновляет цифры таймера и цвет обратного отсчёта.
     */
    private static void updateUpgradeDisplay(CommandSourceStack source) {

        // Четыре и более секунд — золотой цвет.
        runCommand(
                source,
                "execute as @e[tag=ija-a4-upgrade-counter] if entity @e[tag=ija-a4-block,scores={ija-a4-upgrade-seconds-left=4..}] run data modify entity @s text set value {score:{name:\"@e[tag=ija-a4-block,limit=1]\",objective:\"ija-a4-upgrade-seconds-left\"},color:\"gold\",bold:true}"
        );

        // Последние три секунды — зелёный цвет.
        runCommand(
                source,
                "execute as @e[tag=ija-a4-upgrade-counter] unless entity @e[tag=ija-a4-block,scores={ija-a4-upgrade-seconds-left=4..}] run data modify entity @s text set value {score:{name:\"@e[tag=ija-a4-block,limit=1]\",objective:\"ija-a4-upgrade-seconds-left\"},color:\"green\",bold:true}"
        );
    }

    /**
     * Устанавливает локализованную надпись над блоком улучшения.
     */
    private static void setUpgradeMessage(CommandSourceStack source) {
        CompoundTag languageData = source.getServer()
                .getCommandStorage()
                .get(Identifier.fromNamespaceAndPath("ija-one-block", "lang"));

        String textNbt;

        if (languageData.contains("auto")) {
            textNbt = "{translate:\"ija.oneblock.tl.8\",fallback:\"Upgrade in\"}";
        } else if (languageData.contains("cs")) {
            textNbt = "\"Vylepšení za\"";
        } else if (languageData.contains("da")) {
            textNbt = "\"Opgraderer om\"";
        } else if (languageData.contains("de")) {
            textNbt = "\"Aufwertung in\"";
        } else if (languageData.contains("en")) {
            textNbt = "\"Upgrade in\"";
        } else if (languageData.contains("es")) {
            textNbt = "\"Mejora en\"";
        } else if (languageData.contains("fa")) {
            textNbt = "\"Upgrade Shodan Dar\"";
        } else if (languageData.contains("fr")) {
            textNbt = "\"Amélioration dans\"";
        } else if (languageData.contains("he")) {
            textNbt = "\"שדרוג בעוד\"";
        } else if (languageData.contains("hu")) {
            textNbt = "\"Következő fázis:\"";
        } else if (languageData.contains("it")) {
            textNbt = "\"Miglioramento in\"";
        } else if (languageData.contains("ja")) {
            textNbt = "\"次のフェーズ まで\"";
        } else if (languageData.contains("ko")) {
            textNbt = "\"다음 단계까지\"";
        } else if (languageData.contains("nl")) {
            textNbt = "\"Volgende fase in\"";
        } else if (languageData.contains("pl")) {
            textNbt = "\"Ulepszenie za\"";
        } else if (languageData.contains("pt")) {
            textNbt = "\"Melhorando em\"";
        } else if (languageData.contains("ru")) {
            textNbt = "\"Смена через:\"";
        } else if (languageData.contains("sk")) {
            textNbt = "\"Vylepšenie za\"";
        } else if (languageData.contains("tr")) {
            textNbt = "\"Yükseltme\"";
        } else if (languageData.contains("uk")) {
            textNbt = "\"Оновлення через\"";
        } else if (languageData.contains("zhs")) {
            textNbt = "\"将在以下秒数后升级：\"";
        } else {
            // Исходный вариант по умолчанию — традиционный китайский.
            textNbt = "\"將於以下秒數後升級：\"";
        }

        runCommand(
                source,
                "execute as @e[tag=ija-a4-upgrade-message] run data modify entity @s text set value "
                        + textNbt
        );

        OneBlockPlus.LOGGER.info("Java upgrade message initialized.");
    }
}