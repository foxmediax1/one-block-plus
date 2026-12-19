package net.foxmediax.oneblockplus;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

import net.foxmediax.oneblockplus.core.InfiniteBlockManager;
import net.foxmediax.oneblockplus.core.MobSpawnEffectManager;
import net.foxmediax.oneblockplus.core.MonsterPartyGuardManager;
import net.foxmediax.oneblockplus.core.MonsterPartyManager;
import net.foxmediax.oneblockplus.core.OneBlockTickManager;
import net.foxmediax.oneblockplus.core.PhaseManager;
import net.foxmediax.oneblockplus.core.UpgradeManager;
import net.foxmediax.oneblockplus.core.CounterHudManager;
import net.foxmediax.oneblockplus.core.RandomBlockManager;
import net.foxmediax.oneblockplus.core.EndPortalManager;
import net.foxmediax.oneblockplus.core.PlayerRecoveryManager;
import net.foxmediax.oneblockplus.core.PlayerMenuManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OneBlockPlus implements ModInitializer {

	public static final String MOD_ID = "one-block-plus";

	public static final Logger LOGGER =
			LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {

		// Основной менеджер бесконечного блока.
		OneBlockTickManager.registerHandler(
				new InfiniteBlockManager()
		);

		// Управление охранниками Monster Party.
		OneBlockTickManager.registerHandler(
				new MonsterPartyGuardManager()
		);

		// Экранный счётчик.
		OneBlockTickManager.registerHandler(
				new CounterHudManager()
		);

		// Эффекты портала Края.
		OneBlockTickManager.registerHandler(
				new EndPortalManager()
		);

		// Запуск серверного цикла.
		OneBlockTickManager.register();

		// Остальные игровые системы.
		PhaseManager.register();
		UpgradeManager.register();
		MobSpawnEffectManager.register();
		MonsterPartyManager.register();
		RandomBlockManager.register();
		EndPortalManager.register();
		PlayerRecoveryManager.register();
		PlayerMenuManager.register();

		LOGGER.info("One Block+ initialized.");
	}

	public static Identifier id(String path) {

		return Identifier.fromNamespaceAndPath(
				MOD_ID,
				path
		);
	}
}