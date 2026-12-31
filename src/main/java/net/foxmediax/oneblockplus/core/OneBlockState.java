package net.foxmediax.oneblockplus.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class OneBlockState extends SavedData {

    public static final int MODE_STOPPED = -1;
    public static final int MODE_PAUSED = 0;
    public static final int MODE_RUNNING = 1;

    private static final Codec<OneBlockState> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(

                    Codec.BOOL.optionalFieldOf(
                            "initialized",
                            false
                    ).forGetter(OneBlockState::isInitialized),

                    Codec.BOOL.optionalFieldOf(
                            "java_engine_enabled",
                            false
                    ).forGetter(OneBlockState::isJavaEngineEnabled),

                    Codec.INT.optionalFieldOf(
                            "block_counter",
                            0
                    ).forGetter(OneBlockState::getBlockCounter),

                    Codec.INT.optionalFieldOf(
                            "total_blocks_mined",
                            0
                    ).forGetter(OneBlockState::getTotalBlocksMined),

                    Codec.INT.optionalFieldOf(
                            "cooldown_ticks",
                            0
                    ).forGetter(OneBlockState::getCooldownTicks),

                    Codec.INT.optionalFieldOf(
                            "upgrade_seconds_left",
                            0
                    ).forGetter(OneBlockState::getUpgradeSecondsLeft),

                    Codec.INT.optionalFieldOf(
                            "upgrade_second_clock",
                            0
                    ).forGetter(OneBlockState::getUpgradeSecondClock),

                    Codec.INT.optionalFieldOf(
                            "persistent_barrier_ticks",
                            0
                    ).forGetter(OneBlockState::getPersistentBarrierTicks),

                    Codec.INT.optionalFieldOf(
                            "monster_party_countdown",
                            0
                    ).forGetter(OneBlockState::getMonsterPartyCountdown),

                    Codec.INT.optionalFieldOf(
                            "end_portal_effects",
                            0
                    ).forGetter(OneBlockState::getEndPortalEffects),

                    Codec.INT.optionalFieldOf(
                            "mode_status",
                            MODE_RUNNING
                    ).forGetter(OneBlockState::getModeStatus),

                    /*
                     * По умолчанию счётчик блоков выключен.
                     * Сохранённое значение существующего мира
                     * при загрузке не перезаписывается.
                     */
                    Codec.BOOL.optionalFieldOf(
                            "block_counter_visible",
                            false
                    ).forGetter(OneBlockState::isBlockCounterVisible),

                    /*
                     * По умолчанию сообщения о выполнении команд
                     * выключены.
                     */
                    Codec.BOOL.optionalFieldOf(
                            "command_feedback_enabled",
                            false
                    ).forGetter(OneBlockState::isCommandFeedbackEnabled)

            ).apply(instance, OneBlockState::new));

    private static final SavedDataType<OneBlockState> TYPE =
            new SavedDataType<>(
                    Identifier.fromNamespaceAndPath(
                            OneBlockPlus.MOD_ID,
                            "world_state"
                    ),
                    OneBlockState::new,
                    CODEC,
                    null
            );

    private boolean initialized;
    private boolean javaEngineEnabled;

    private int blockCounter;
    private int totalBlocksMined;

    private int cooldownTicks;

    private int upgradeSecondsLeft;
    private int upgradeSecondClock;

    private int persistentBarrierTicks;
    private int monsterPartyCountdown;

    private int endPortalEffects;

    private int modeStatus;

    /*
     * Настройки административной панели.
     */
    private boolean blockCounterVisible;
    private boolean commandFeedbackEnabled;

    public OneBlockState() {
        this(
                false,
                false,
                0,
                0,
                0,
                0,
                0,
                0,
                0,
                0,
                MODE_RUNNING,
                false,
                false
        );
    }

    private OneBlockState(
            boolean initialized,
            boolean javaEngineEnabled,
            int blockCounter,
            int totalBlocksMined,
            int cooldownTicks,
            int upgradeSecondsLeft,
            int upgradeSecondClock,
            int persistentBarrierTicks,
            int monsterPartyCountdown,
            int endPortalEffects,
            int modeStatus,
            boolean blockCounterVisible,
            boolean commandFeedbackEnabled
    ) {

        this.initialized = initialized;

        this.javaEngineEnabled = javaEngineEnabled;

        this.blockCounter = blockCounter;

        this.totalBlocksMined = totalBlocksMined;

        this.cooldownTicks = cooldownTicks;

        this.upgradeSecondsLeft = upgradeSecondsLeft;

        this.upgradeSecondClock = upgradeSecondClock;

        this.persistentBarrierTicks = persistentBarrierTicks;

        this.monsterPartyCountdown = monsterPartyCountdown;

        this.endPortalEffects = endPortalEffects;

        this.modeStatus = normalizeModeStatus(modeStatus);

        this.blockCounterVisible = blockCounterVisible;

        this.commandFeedbackEnabled = commandFeedbackEnabled;
    }

    /**
     * Получает или загружает состояние текущего мира.
     */
    public static OneBlockState get(ServerLevel level) {

        OneBlockState state =
                level.getDataStorage().computeIfAbsent(TYPE);

        if (!state.initialized) {

            state.initialized = true;

            state.setDirty();

            OneBlockPlus.LOGGER.info(
                    "One Block+ world state initialized."
            );
        }

        return state;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public boolean isJavaEngineEnabled() {
        return javaEngineEnabled;
    }

    public void setJavaEngineEnabled(boolean enabled) {

        if (this.javaEngineEnabled == enabled) {
            return;
        }

        this.javaEngineEnabled = enabled;

        setDirty();
    }

    public int getBlockCounter() {
        return blockCounter;
    }

    public void setBlockCounter(int value) {

        if (this.blockCounter == value) {
            return;
        }

        this.blockCounter = value;

        setDirty();
    }

    public int getTotalBlocksMined() {
        return totalBlocksMined;
    }

    public void setTotalBlocksMined(int value) {

        if (this.totalBlocksMined == value) {
            return;
        }

        this.totalBlocksMined = value;

        setDirty();
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }

    public void setCooldownTicks(int value) {

        if (this.cooldownTicks == value) {
            return;
        }

        this.cooldownTicks = value;

        setDirty();
    }

    public int getUpgradeSecondsLeft() {
        return upgradeSecondsLeft;
    }

    public void setUpgradeSecondsLeft(int value) {

        if (this.upgradeSecondsLeft == value) {
            return;
        }

        this.upgradeSecondsLeft = value;

        setDirty();
    }

    public int getUpgradeSecondClock() {
        return upgradeSecondClock;
    }

    public void setUpgradeSecondClock(int value) {

        if (this.upgradeSecondClock == value) {
            return;
        }

        this.upgradeSecondClock = value;

        setDirty();
    }

    public int getPersistentBarrierTicks() {
        return persistentBarrierTicks;
    }

    public void setPersistentBarrierTicks(int value) {

        if (this.persistentBarrierTicks == value) {
            return;
        }

        this.persistentBarrierTicks = value;

        setDirty();
    }

    public int getMonsterPartyCountdown() {
        return monsterPartyCountdown;
    }

    public void setMonsterPartyCountdown(int value) {

        if (this.monsterPartyCountdown == value) {
            return;
        }

        this.monsterPartyCountdown = value;

        setDirty();
    }

    public int getEndPortalEffects() {
        return endPortalEffects;
    }

    public void setEndPortalEffects(int value) {

        if (this.endPortalEffects == value) {
            return;
        }

        this.endPortalEffects = value;

        setDirty();
    }

    public int getModeStatus() {
        return modeStatus;
    }

    public boolean isModeRunning() {
        return modeStatus == MODE_RUNNING;
    }

    public void setModeStatus(int value) {

        int normalized =
                normalizeModeStatus(value);

        if (this.modeStatus == normalized) {
            return;
        }

        this.modeStatus = normalized;

        setDirty();
    }

    private static int normalizeModeStatus(int value) {

        if (value == MODE_RUNNING) {
            return MODE_RUNNING;
        }

        if (value == MODE_PAUSED) {
            return MODE_PAUSED;
        }

        return MODE_STOPPED;
    }

    /**
     * Проверяет, включён ли счётчик блоков.
     */
    public boolean isBlockCounterVisible() {
        return blockCounterVisible;
    }

    /**
     * Включает или отключает счётчик блоков.
     */
    public void setBlockCounterVisible(boolean visible) {

        if (this.blockCounterVisible == visible) {
            return;
        }

        this.blockCounterVisible = visible;

        setDirty();
    }

    /**
     * Проверяет, включена ли обратная связь команд.
     */
    public boolean isCommandFeedbackEnabled() {
        return commandFeedbackEnabled;
    }

    /**
     * Включает или отключает обратную связь команд.
     */
    public void setCommandFeedbackEnabled(boolean enabled) {

        if (this.commandFeedbackEnabled == enabled) {
            return;
        }

        this.commandFeedbackEnabled = enabled;

        setDirty();
    }
}