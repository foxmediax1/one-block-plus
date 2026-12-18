package net.foxmediax.oneblockplus.client;

import net.fabricmc.api.ClientModInitializer;
import net.foxmediax.oneblockplus.world.OneBlockWorldInstaller;

public final class OneBlockPlusClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        OneBlockWorldInstaller.installIfMissing();
    }
}