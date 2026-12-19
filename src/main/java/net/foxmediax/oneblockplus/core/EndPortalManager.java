package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.PowerParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class EndPortalManager
        implements OneBlockTickManager.TickHandler {

    private static final String BLOCK_TAG = "ija-a4-block";

    private static final String EFFECTS_OBJECTIVE =
            "ija-a4-end-portal-effects";

    private static final int PORTAL_SPAWN_EFFECT_TICKS = 400;
    private static final int PORTAL_RESPAWN_EFFECT_TICKS = 200;

    public EndPortalManager() {
    }

    /**
     * Регистрирует команды создания и восстановления портала.
     */
    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    var root = Commands.literal("oneblockplus_internal")
                            .requires(source -> true);

                    root.then(
                            Commands.literal("end_portal_spawn")
                                    .executes(context ->
                                            spawnPortal(context.getSource())
                                    )
                    );

                    root.then(
                            Commands.literal("end_portal_respawn")
                                    .executes(context ->
                                            respawnPortal(context.getSource())
                                    )
                    );

                    dispatcher.register(root);
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java end portal manager registered."
        );
    }

    /**
     * Серверный таймер и частицы драконьего дыхания.
     */
    @Override
    public void tick(ServerLevel level, OneBlockState state) {

        Entity marker = findBlockMarker(level);

        if (marker == null) {
            return;
        }

        Scoreboard scoreboard = level.getScoreboard();

        Objective effectsObjective =
                scoreboard.getObjective(EFFECTS_OBJECTIVE);

        ScoreAccess effectsScore = effectsObjective == null
                ? null
                : scoreboard.getOrCreatePlayerScore(
                marker,
                effectsObjective
        );

        int remaining = state.getEndPortalEffects();

        // Поддержка таймеров, сохранённых старой реализацией datapack.
        if (remaining <= 0 && effectsScore != null) {
            remaining = effectsScore.get();

            if (remaining > 0) {
                state.setEndPortalEffects(remaining);
            }
        }

        if (remaining <= 0) {
            return;
        }

        spawnPortalParticles(level, marker);

        remaining--;

        state.setEndPortalEffects(remaining);

        if (effectsScore != null) {
            effectsScore.set(remaining);
        }
    }

    /**
     * Создаёт портал Края.
     *
     * Вызывается из end-portal/spawn.mcfunction.
     */
    private static int spawnPortal(CommandSourceStack source) {

        Entity marker = getBlockMarker(source);

        if (marker == null) {
            return 0;
        }

        ServerLevel level = source.getLevel();

        BlockPos origin = marker.blockPosition();

        // Удаляем блоки вокруг центральной площадки с выпадением ресурсов.
        clearBlockWithDrops(level, origin.offset(1, 0, 1));
        clearBlockWithDrops(level, origin.offset(1, 0, 0));
        clearBlockWithDrops(level, origin.offset(1, 0, -1));

        clearBlockWithDrops(level, origin.offset(-1, 0, 1));
        clearBlockWithDrops(level, origin.offset(-1, 0, 0));
        clearBlockWithDrops(level, origin.offset(-1, 0, -1));

        clearBlockWithDrops(level, origin.offset(0, 0, 1));
        clearBlockWithDrops(level, origin.offset(0, 0, -1));

        // Освобождаем пространство 5x3x5 под порталом.
        for (int y = -3; y <= -1; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {

                    clearBlockWithDrops(
                            level,
                            origin.offset(x, y, z)
                    );
                }
            }
        }

        // Каменная платформа из Края.
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {

                level.setBlock(
                        origin.offset(x, -3, z),
                        Blocks.END_STONE.defaultBlockState(),
                        3
                );
            }
        }

        // Центральное отверстие.
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {

                level.setBlock(
                        origin.offset(x, -3, z),
                        Blocks.AIR.defaultBlockState(),
                        3
                );
            }
        }

        // Рамка портала.
        placePortalFrame(level, origin);

        // Верхние полублоки из каменных кирпичей Края.
        BlockState topSlab =
                Blocks.END_STONE_BRICK_SLAB.defaultBlockState()
                        .setValue(SlabBlock.TYPE, SlabType.TOP);

        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {

                BlockPos slabPosition =
                        origin.offset(x, -4, z);

                clearBlockWithDrops(level, slabPosition);

                level.setBlock(
                        slabPosition,
                        topSlab,
                        3
                );
            }
        }

        // Оригинальный заголовок со всеми переводами.
        runCommand(
                source,
                "execute as @a[distance=..150] run function ija-one-block:generated/phase/show-end-portal-title"
        );

        // Рёв дракона.
        runCommand(
                source,
                "playsound minecraft:entity.ender_dragon.growl hostile @a[distance=..150] ~ ~ ~ 1 .5 1"
        );

        // Слепота на 6 секунд.
        runCommand(
                source,
                "effect give @a[distance=..150] minecraft:blindness 6 1 true"
        );

        // Запускаем 400-тиковый таймер эффектов.
        setEffectsTimer(
                level,
                marker,
                PORTAL_SPAWN_EFFECT_TICKS
        );

        OneBlockPlus.LOGGER.info(
                "Java End portal created."
        );

        return 1;
    }

    /**
     * Восстанавливает рамку портала через меню.
     *
     * Вызывается из end-portal/respawn.mcfunction.
     */
    private static int respawnPortal(CommandSourceStack source) {

        Entity marker = getBlockMarker(source);

        if (marker == null) {
            return 0;
        }

        ServerLevel level = source.getLevel();

        BlockPos origin = marker.blockPosition();

        // Исходная функция очищает две прямоугольные области
        // без выпадения ресурсов.
        for (int x = -2; x <= 2; x++) {
            for (int z = -1; z <= 1; z++) {

                level.setBlock(
                        origin.offset(x, -3, z),
                        Blocks.AIR.defaultBlockState(),
                        3
                );
            }
        }

        for (int x = -1; x <= 1; x++) {
            for (int z = -2; z <= 2; z++) {

                level.setBlock(
                        origin.offset(x, -3, z),
                        Blocks.AIR.defaultBlockState(),
                        3
                );
            }
        }

        placePortalFrame(level, origin);

        setEffectsTimer(
                level,
                marker,
                PORTAL_RESPAWN_EFFECT_TICKS
        );

        OneBlockPlus.LOGGER.info(
                "Java End portal frame restored."
        );

        return 1;
    }

    /**
     * Создаёт четыре стороны рамки портала.
     */
    private static void placePortalFrame(
            ServerLevel level,
            BlockPos origin
    ) {

        // Восточная сторона.
        for (int z = 1; z >= -1; z--) {

            placeFrame(
                    level,
                    origin.offset(2, -3, z),
                    Direction.WEST,
                    z != 0
            );
        }

        // Западная сторона.
        for (int z = 1; z >= -1; z--) {

            placeFrame(
                    level,
                    origin.offset(-2, -3, z),
                    Direction.EAST,
                    z != 0
            );
        }

        // Южная сторона.
        for (int x = 1; x >= -1; x--) {

            placeFrame(
                    level,
                    origin.offset(x, -3, 2),
                    Direction.NORTH,
                    x != 0
            );
        }

        // Северная сторона.
        for (int x = 1; x >= -1; x--) {

            placeFrame(
                    level,
                    origin.offset(x, -3, -2),
                    Direction.SOUTH,
                    x != 0
            );
        }
    }

    private static void placeFrame(
            ServerLevel level,
            BlockPos position,
            Direction facing,
            boolean hasEye
    ) {

        BlockState frameState =
                Blocks.END_PORTAL_FRAME.defaultBlockState()
                        .setValue(
                                EndPortalFrameBlock.FACING,
                                facing
                        )
                        .setValue(
                                EndPortalFrameBlock.HAS_EYE,
                                hasEye
                        );

        level.setBlock(
                position,
                frameState,
                3
        );
    }

    /**
     * Удаляет блок с выпадением ресурсов.
     */
    private static void clearBlockWithDrops(
            ServerLevel level,
            BlockPos position
    ) {

        BlockState blockState =
                level.getBlockState(position);

        if (blockState.isAir()) {
            return;
        }

        BlockEntity blockEntity =
                level.getBlockEntity(position);

        Block.dropResources(
                blockState,
                level,
                position,
                blockEntity
        );

        level.setBlock(
                position,
                Blocks.AIR.defaultBlockState(),
                3
        );
    }

    /**
     * Частицы драконьего дыхания вокруг портала.
     */
    private static void spawnPortalParticles(
            ServerLevel level,
            Entity marker
    ) {

        double x = marker.getX();
        double y = marker.getY() - 1.0;
        double z = marker.getZ();

        PowerParticleOption dragonBreath =
                PowerParticleOption.create(
                        ParticleTypes.DRAGON_BREATH,
                        1.0F
                );

        // Восточная сторона.
        level.sendParticles(
                dragonBreath,
                true,
                false,
                x - 2.5,
                y,
                z,
                8,
                0.0,
                1.4,
                1.15,
                0.01
        );

        // Западная сторона.
        level.sendParticles(
                dragonBreath,
                true,
                false,
                x + 2.5,
                y,
                z,
                8,
                0.0,
                1.4,
                1.15,
                0.01
        );

        // Северная сторона.
        level.sendParticles(
                dragonBreath,
                true,
                false,
                x,
                y,
                z - 2.5,
                8,
                1.15,
                1.4,
                0.0,
                0.01
        );

        // Южная сторона.
        level.sendParticles(
                dragonBreath,
                true,
                false,
                x,
                y,
                z + 2.5,
                8,
                1.15,
                1.4,
                0.0,
                0.01
        );
    }

    /**
     * Устанавливает таймер Java и синхронизирует scoreboard.
     */
    private static void setEffectsTimer(
            ServerLevel level,
            Entity marker,
            int ticks
    ) {

        OneBlockState state = OneBlockState.get(level);

        state.setEndPortalEffects(ticks);

        Scoreboard scoreboard = level.getScoreboard();

        Objective objective =
                scoreboard.getObjective(EFFECTS_OBJECTIVE);

        if (objective != null) {

            scoreboard.getOrCreatePlayerScore(
                    marker,
                    objective
            ).set(ticks);
        }
    }

    private static Entity findBlockMarker(ServerLevel level) {

        for (Entity entity : level.getAllEntities()) {

            if (entity == null) {
                continue;
            }

            if (entity.getType() == EntityType.MARKER
                    && entity.entityTags().contains(BLOCK_TAG)) {

                return entity;
            }
        }

        return null;
    }

    private static Entity getBlockMarker(
            CommandSourceStack source
    ) {

        Entity marker = source.getEntity();

        if (marker == null
                || marker.getType() != EntityType.MARKER
                || !marker.entityTags().contains(BLOCK_TAG)) {

            OneBlockPlus.LOGGER.warn(
                    "End portal operation requires the One Block marker."
            );

            return null;
        }

        return marker;
    }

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