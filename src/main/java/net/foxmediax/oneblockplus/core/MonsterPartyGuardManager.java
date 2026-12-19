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

            if (entity == null
                    || !entity.entityTags().contains(
                    "ija-a4-initialized-monster-guard"
            )) {
                continue;
            }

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

            timeScore.set(timeScore.get() - 1);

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

        String language = "zht";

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

        for (String candidate : languages) {

            if (languageData.contains(candidate)) {
                language = candidate;
                break;
            }
        }

        if ("auto".equals(language)) {

            return Component.translatable("ija.oneblock.tl.28")
                    .withStyle(ChatFormatting.RED);
        }

        String message = switch (language) {

            case "cs" ->
                    "Strážce monster zmizel...";

            case "da" ->
                    "En monstervagt forsvandt...";

            case "de" ->
                    "Ein Monster Wächter ist verschwunden...";

            case "en" ->
                    "A Monster Guard vanished...";

            case "es" ->
                    "Un monstruo guardián se desvaneció...";

            case "fa" ->
                    "Yek Mohafez Mojodat Vahshi Gheib Shod...";

            case "fr" ->
                    "Un Gardien des Monstres a disparu...";

            case "he" ->
                    "שומר מפלצות נעלם...";

            case "hu" ->
                    "Egy szörny védelmező eltűnt...";

            case "it" ->
                    "Una guardia monstuosa è scomparsa...";

            case "ja" ->
                    "モンスター ガードが去った...";

            case "ko" ->
                    "몬스터 경비병이 사라졌습니다...";

            case "nl" ->
                    "Een Monsterwacht is verdwenen...";

            case "pl" ->
                    "Jakiś potwór strażnik zniknął...";

            case "pt" ->
                    "Um Guarda dos Monstros desapareceu…";

            case "ru" ->
                    "Монстр-Охранник исчез...";

            case "sk" ->
                    "Monster strážnik zmizol...";

            case "tr" ->
                    "Bir canavar muhafızı kayboldu...";

            case "uk" ->
                    "Охоронець-монстр зник…";

            case "zhs" ->
                    "一名怪物守卫消失了……";

            default ->
                    "一個怪物守衛消失了...";
        };

        return Component.literal(message)
                .withStyle(ChatFormatting.RED);
    }
}