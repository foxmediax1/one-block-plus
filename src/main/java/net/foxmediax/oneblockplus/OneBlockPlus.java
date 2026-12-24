package net.foxmediax.oneblockplus;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

import net.foxmediax.oneblockplus.core.AdminPanelManager;
import net.foxmediax.oneblockplus.core.InfiniteBlockManager;
import net.foxmediax.oneblockplus.core.MobSpawnEffectManager;
import net.foxmediax.oneblockplus.core.MonsterPartyGuardManager;
import net.foxmediax.oneblockplus.core.MonsterPartyManager;
import net.foxmediax.oneblockplus.core.OneBlockTickManager;
import net.foxmediax.oneblockplus.core.PhaseManager;
import net.foxmediax.oneblockplus.core.UpgradeManager;
import net.foxmediax.oneblockplus.core.CounterHudManager;
import net.foxmediax.oneblockplus.core.RandomBlockManager;
import net.foxmediax.oneblockplus.core.RandomMobManager;
import net.foxmediax.oneblockplus.core.EndPortalManager;
import net.foxmediax.oneblockplus.core.PlayerRecoveryManager;
import net.foxmediax.oneblockplus.core.PlayerSessionManager;
import net.foxmediax.oneblockplus.core.PhaseSequenceManager;
import net.foxmediax.oneblockplus.core.AfterPhasesManager;
import net.foxmediax.oneblockplus.core.SpawnChunkManager;
import net.foxmediax.oneblockplus.core.MainSetupManager;
import net.foxmediax.oneblockplus.core.WelcomeManager;
import net.foxmediax.oneblockplus.core.CinematicVfxTestManager;
import net.foxmediax.oneblockplus.core.CinematicIntroManager;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;
import net.foxmediax.oneblockplus.core.CinematicWorldBuildManager;
import net.foxmediax.oneblockplus.core.CinematicMeteorManager;
import net.foxmediax.oneblockplus.core.CinematicEndermanRampageManager;
import net.foxmediax.oneblockplus.particle.OneBlockParticles;
import net.foxmediax.oneblockplus.particle.OneBlockParticleTestManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OneBlockPlus implements ModInitializer {

	public static final String MOD_ID = "one-block-plus";

	public static final Logger LOGGER =
			LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {

		OneBlockParticles.register();
		OneBlockParticleTestManager.register();

		OneBlockTickManager.registerHandler(
				new InfiniteBlockManager()
		);

		OneBlockTickManager.registerHandler(
				new MonsterPartyGuardManager()
		);

		OneBlockTickManager.registerHandler(
				new CounterHudManager()
		);

		OneBlockTickManager.registerHandler(
				new EndPortalManager()
		);

		OneBlockTickManager.register();

		PhaseManager.register();
		UpgradeManager.register();
		MobSpawnEffectManager.register();
		MonsterPartyManager.register();
		RandomBlockManager.register();
		RandomMobManager.register();
		EndPortalManager.register();
		PlayerRecoveryManager.register();

		WelcomeManager.register();
		AdminPanelManager.register();

		PlayerSessionManager.register();
		PhaseSequenceManager.register();
		AfterPhasesManager.register();
		SpawnChunkManager.register();
		MainSetupManager.register();

		CinematicVfxTestManager.register();
		CinematicIntroManager.register();
		CinematicDimensionManager.register();

		/*
		 * Подготовка отдельного мира и проверка деревни.
		 */
		CinematicWorldBuildManager.register();

		/*
		 * Серверная система метеоритов.
		 */
		CinematicMeteorManager.register();

		/*
		 * Серверная система разрушения зданий эндерменами.
		 */
		CinematicEndermanRampageManager.register();

		LOGGER.info("One Block+ initialized.");
	}

	public static Identifier id(String path) {

		return Identifier.fromNamespaceAndPath(
				MOD_ID,
				path
		);
	}
}