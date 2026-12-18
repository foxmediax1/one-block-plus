package net.foxmediax1.oneblockplus;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import net.foxmediax1.oneblockplus.core.InfiniteBlockManager;
import net.foxmediax1.oneblockplus.core.OneBlockTickManager;
import net.foxmediax1.oneblockplus.core.PhaseManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OneBlockPlus implements ModInitializer {

	public static final String MOD_ID = "one-block-plus";

	public static final Logger LOGGER =
			LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {

		// Java-диспетчер фаз.
		PhaseManager.register();

		// Java-менеджер бесконечного блока.
		OneBlockTickManager.registerHandler(
				new InfiniteBlockManager()
		);

		OneBlockTickManager.register();

		LOGGER.info("One Block+ initialized.");
	}

	public static Identifier id(String path) {

		return Identifier.fromNamespaceAndPath(
				MOD_ID,
				path
		);
	}
}