
package net.foxmediax.oneblockplus.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.Scoreboard;

public final class CounterHudManager
        implements OneBlockTickManager.TickHandler {

    private static final String BLOCK_TAG = "ija-a4-block";

    private static final String COUNTER_OBJECTIVE =
            "ija-a4-counter";

    private static final int UPDATE_INTERVAL = 20;

    private int updateTicks = 0;

    @Override
    public void tick(
            ServerLevel level,
            OneBlockState state
    ) {

        /*
         * Счётчик отключён — не показываем его.
         * Уже отображённый текст очищается непосредственно
         * при переключении в AdminPanelManager.
         */
        if (!state.isBlockCounterVisible()) {

            updateTicks = 0;

            return;
        }

        updateTicks++;

        if (updateTicks < UPDATE_INTERVAL) {
            return;
        }

        updateTicks = 0;

        Scoreboard scoreboard = level.getScoreboard();

        Objective counterObjective =
                scoreboard.getObjective(COUNTER_OBJECTIVE);

        if (counterObjective == null) {
            return;
        }

        /*
         * Ищем маркер бесконечного блока.
         */
        for (Entity entity : level.getAllEntities()) {

            if (entity == null) {
                continue;
            }

            if (entity.getType() != EntityType.MARKER) {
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

            int counter = scoreInfo == null
                    ? 0
                    : scoreInfo.value();

            /*
             * Создаём текст счётчика.
             */
            Component message =
                    Component.literal("Блоки: ")
                            .withStyle(ChatFormatting.GOLD)
                            .append(
                                    Component.literal(
                                            Integer.toString(counter)
                                    ).withStyle(ChatFormatting.WHITE)
                            );

            /*
             * Показываем счётчик всем игрокам.
             */
            for (ServerPlayer player : level.players()) {
                player.sendOverlayMessage(message);
            }

            return;
        }

        /*
         * Если маркер отсутствует, очищаем отображение.
         */
        for (ServerPlayer player : level.players()) {
            player.sendOverlayMessage(Component.empty());
        }
    }
}
