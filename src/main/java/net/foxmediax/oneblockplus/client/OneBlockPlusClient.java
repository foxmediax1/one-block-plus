package net.foxmediax.oneblockplus.client;

import net.fabricmc.api.ClientModInitializer;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class OneBlockPlusClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {

        OneBlockPlus.LOGGER.info(
                "One Block+ client initialized."
        );
    }
}