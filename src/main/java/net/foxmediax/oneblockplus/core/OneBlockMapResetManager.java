package net.foxmediax.oneblockplus.core;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.List;
import java.util.Set;

public final class OneBlockMapResetManager {

    private static final double SPAWN_X = 0.5D;
    private static final double SPAWN_Y = 61.3D;
    private static final double SPAWN_Z = 0.5D;

    private static final float SPAWN_YAW = 90.0F;
    private static final float SPAWN_PITCH = 50.0F;

    private static final List<String> RESET_COMMANDS =
            List.of(

                    // Удаляем старый стартовый блок и его маркер.
                    "kill @e[tag=ija-a4-block]",

                    // Удаляем старые декоративные маркеры и сообщения.
                    "kill @e[tag=ija-a4-chest]",
                    "kill @e[tag=ija-a4-upgrade-message]",
                    "kill @e[tag=ija-a4-upgrade-counter]",
                    "kill @e[tag=ija-a4-text]",

                    // Возвращаем стартовый блок.
                    "setblock 0 60 0 minecraft:grass_block",
                    "summon minecraft:marker 0 60 0 {Tags:[\"ija-a4-block\"]}",

                    // Обнуляем счётчик и таймеры нового маркера.
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-counter 0",
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-allmined 0",
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-cooldown 0",
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-upgrade-seconds-left 0",
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-upgrade-second-clock 0",
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-persistent-barrier-counter 0",
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-monster-party-countdown 0",
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-end-portal-effects 0",

                    // Обнуляем статистику игроков.
                    "scoreboard players set @a ija-a4-usermined 0",
                    "scoreboard players set @a ija-a4-tempdeath 0",
                    "scoreboard players set @a ija-a4-alldeath 0",
                    "scoreboard players set @a ija-a4-left-game 0",
                    "scoreboard players set @a ija-a4-first-join-since-reload 1",

                    // Включаем игровой режим One Block+.
                    "scoreboard players set #mode oneblockplus-mode 1",

                    // Возвращаем начало дня и обычную скорость времени.
                    "time rate 1",
                    "time set 0",
                    "weather clear",

                    "gamerule minecraft:advance_time true",
                    "gamerule minecraft:advance_weather true",
                    "gamerule minecraft:spawn_mobs true",

                    // Возвращаем стартовые координаты мира.
                    "setworldspawn 0 61 0 90 50",
                    "spawnpoint @a 0 61 0 90 50"
            );

    private OneBlockMapResetManager() {
    }

    /**
     * Полностью начинает обычный режим One Block+
     * заново после успешного завершения вступительной кат-сцены.
     */
    public static void resetAfterCinematic(
            ServerPlayer player
    ) {

        if (!(player.level() instanceof ServerLevel level)
                || !level.dimension().equals(Level.OVERWORLD)) {

            OneBlockPlus.LOGGER.warn(
                    "One Block+ map reset skipped: player is not in the overworld."
            );

            return;
        }

        /*
         * Сбрасываем сохранённое Java-состояние.
         *
         * Настройки blockCounterVisible и
         * commandFeedbackEnabled не меняются.
         */
        OneBlockState state =
                OneBlockState.get(level);

        state.setBlockCounter(0);
        state.setTotalBlocksMined(0);

        state.setCooldownTicks(0);

        state.setUpgradeSecondsLeft(0);
        state.setUpgradeSecondClock(0);

        state.setPersistentBarrierTicks(0);
        state.setMonsterPartyCountdown(0);

        state.setEndPortalEffects(0);

        state.setModeStatus(
                OneBlockState.MODE_RUNNING
        );

        state.setJavaEngineEnabled(true);

        /*
         * Выполняем команды в основном измерении.
         */
        var source =
                level.getServer()
                        .createCommandSourceStack()
                        .withLevel(level)
                        .withPosition(
                                new Vec3(
                                        0.0D,
                                        60.0D,
                                        0.0D
                                )
                        )
                        .withPermission(
                                PermissionSet.ALL_PERMISSIONS
                        );

        for (String command : RESET_COMMANDS) {

            try {

                level.getServer()
                        .getCommands()
                        .performPrefixedCommand(
                                source,
                                command
                        );

            } catch (RuntimeException exception) {

                OneBlockPlus.LOGGER.error(
                        "Failed to execute One Block+ reset command: {}",
                        command,
                        exception
                );
            }
        }

        /*
         * Возвращаем игрока к новому стартовому блоку.
         */
        player.setGameMode(
                net.minecraft.world.level.GameType.SURVIVAL
        );

        player.teleportTo(
                level,
                SPAWN_X,
                SPAWN_Y,
                SPAWN_Z,
                Set.of(),
                SPAWN_YAW,
                SPAWN_PITCH,
                true
        );

        player.setDeltaMovement(Vec3.ZERO);

        OneBlockPlus.LOGGER.info(
                "One Block+ map restarted after the cinematic intro. Counter, phase state and world time reset."
        );
    }
}