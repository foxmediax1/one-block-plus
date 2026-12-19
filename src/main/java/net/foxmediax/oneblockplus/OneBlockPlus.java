package net.foxmediax.oneblockplus;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import net.foxmediax.oneblockplus.core.InfiniteBlockManager;
import net.foxmediax.oneblockplus.core.MobSpawnEffectManager;
import net.foxmediax.oneblockplus.core.OneBlockTickManager;
import net.foxmediax.oneblockplus.core.PhaseManager;
import net.foxmediax.oneblockplus.core.UpgradeManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.foxmediax.oneblockplus.core.MonsterPartyGuardManager;
import net.foxmediax.oneblockplus.core.RandomBlockManager;
import net.foxmediax.oneblockplus.core.CounterHudManager;

public class OneBlockPlus implements ModInitializer {

	public static final String MOD_ID = "one-block-plus";

	public static final Logger LOGGER =
			LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {

		OneBlockTickManager.registerHandler(
				new InfiniteBlockManager()
		);

		OneBlockTickManager.registerHandler(
				new InfiniteBlockManager()
		);

		OneBlockTickManager.registerHandler(
				new MonsterPartyGuardManager()
		);

		OneBlockTickManager.registerHandler(
				new CounterHudManager()
		);

		OneBlockTickManager.register();

		PhaseManager.register();

		UpgradeManager.register();

		MobSpawnEffectManager.register();

		RandomBlockManager.register();

		LOGGER.info("One Block+ initialized.");
	}

	public static Identifier id(String path) {

		return Identifier.fromNamespaceAndPath(
				MOD_ID,
				path
		);
	}
}