package net.foxmediax.oneblockplus.core;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class MonsterPartyGuardManager
        implements OneBlockTickManager.TickHandler {

    private static final String TIME_OBJECTIVE =
            "ija-a4-party-monster-time-left";

    private static final int MESSAGE_DISTANCE = 180;
    private static final int EFFECT_DISTANCE = 35;

    private static boolean missingObjectiveLogged;

    public MonsterPartyGuardManager() {
    }

    @Override
    public void tick(ServerLevel level, OneBlockState state) {

        Scoreboard scoreboard = level.getScoreboard();

        Objective timeObjective =
                scoreboard.getObjective(TIME_OBJECTIVE);

        if (timeObjective == null) {

            if (!missingObjectiveLogged) {
                OneBlockPlus.LOGGER.error(
                        "Monster Party guard timer objective is missing."
                );

                missingObjectiveLogged = true;
            }

            return;
        }

        missingObjectiveLogged = false;

        for (Entity entity : level.getAllEntities()) {

            ReadOnlyScoreInfo scoreInfo =
                    scoreboard.getPlayerScoreInfo(
                            entity,
                            timeObjective
                    );

            if (scoreInfo == null || scoreInfo.value() < 1) {
                continue;
            }

            ScoreAccess timeScore =
                    scoreboard.getOrCreatePlayerScore(
                            entity,
                            timeObjective
                    );

            // Уменьшаем оставшееся время на один тик.
            timeScore.set(timeScore.get() - 1);

            // Пока осталось две или больше единиц,
            // охранник продолжает существовать.
            if (timeScore.get() >= 2) {
                continue;
            }

            finishGuard(level, entity);
        }
    }

    /**
     * Завершает жизнь Монстра-Охранника.
     */
    private static void finishGuard(
            ServerLevel level,
            Entity guard
    ) {

        double x = guard.getX();
        double y = guard.getY();
        double z = guard.getZ();

        BlockPos position = guard.blockPosition();

        // Звук удара цепи.
        level.playSound(
                null,
                position,
                SoundEvents.CHAIN_HIT,
                SoundSource.MASTER,
                1.0F,
                0.5F
        );

        // Звук телепортации шалкера.
        level.playSound(
                null,
                position,
                SoundEvents.SHULKER_TELEPORT,
                SoundSource.MASTER,
                0.6F,
                0.5F
        );

        // Облако частиц.
        level.sendParticles(
                ParticleTypes.CLOUD,
                true,
                false,
                x,
                y + 1.2,
                z,
                60,
                0.35,
                0.6,
                0.35,
                0.01
        );

        // Сообщение игрокам в радиусе 180 блоков.
        Component message = createDeathMessage(level);

        for (ServerPlayer player : level.players()) {

            if (player.distanceToSqr(guard)
                    <= MESSAGE_DISTANCE * MESSAGE_DISTANCE) {

                player.sendSystemMessage(message);
            }
        }

        // Исходная функция перемещала охранника вниз
        // и затем удаляла его.
        guard.setPos(
                x,
                y - 500.0,
                z
        );

        guard.discard();
    }

    /**
     * Локализованное сообщение об исчезновении охранника.
     */
    private static Component createDeathMessage(ServerLevel level) {

        CompoundTag languageData =
                level.getServer()
                        .getCommandStorage()
                        .get(
                                Identifier.fromNamespaceAndPath(
                                        "ija-one-block",
                                        "lang"
                                )
                        );

        String message;

        if (languageData.contains("ru")) {
            message = "Монстр-Охранник исчез...";
        } else if (languageData.contains("uk")) {
            message = "Охоронець-монстр зник…";
        } else if (languageData.contains("de")) {
            message = "Ein Monster Wächter ist verschwunden...";
        } else if (languageData.contains("fr")) {
            message = "Un Gardien des Monstres a disparu...";
        } else if (languageData.contains("es")) {
            message = "Un monstruo guardián se desvaneció...";
        } else if (languageData.contains("nl")) {
            message = "Een Monsterwacht is verdwenen...";
        } else if (languageData.contains("pl")) {
            message = "Jakiś potwór strażnik zniknął...";
        } else if (languageData.contains("it")) {
            message = "Una guardia monstuosa è scomparsa...";
        } else if (languageData.contains("pt")) {
            message = "Um Guarda dos Monstros desapareceu…";
        } else if (languageData.contains("cs")) {
            message = "Strážce monster zmizel...";
        } else if (languageData.contains("da")) {
            message = "En monstervagt forsvandt...";
        } else if (languageData.contains("hu")) {
            message = "Egy szörny védelmező eltűnt...";
        } else if (languageData.contains("ja")) {
            message = "モンスター ガードが去った...";
        } else if (languageData.contains("ko")) {
            message = "몬스터 경비병이 사라졌습니다...";
        } else if (languageData.contains("tr")) {
            message = "Bir canavar muhafızı kayboldu...";
        } else if (languageData.contains("uk")) {
            message = "Охоронець-монстр зник…";
        } else if (languageData.contains("he")) {
            message = "שומר מפלצות נעלם...";
        } else {
            message = "A Monster Guard vanished...";
        }

        return Component.literal(message)
                .withStyle(ChatFormatting.RED);
    }
}