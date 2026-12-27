package dev.semisaint.unusualachievements;

import dev.semisaint.unusualachievements.compat.PlatformEvents;
import dev.semisaint.unusualachievements.core.CardTheme;
import dev.semisaint.unusualachievements.fabric.ServerLifecycleHooks;
import dev.semisaint.unusualachievements.fabric.listener.LavaStandPoller;
import dev.semisaint.unusualachievements.fabric.listener.StatThresholdEvaluator;
import dev.semisaint.unusualachievements.fabric.listener.custom.CustomAchievementListeners;
import dev.semisaint.unusualachievements.fabric.network.NetworkingInit;
import dev.semisaint.unusualachievements.fabric.registry.AchievementDefinitions;
import dev.semisaint.unusualachievements.fabric.registry.RarityBasis;
import dev.semisaint.unusualachievements.util.ModLog;

//? if fabric {
public class UnusualAchievementsMod implements net.fabricmc.api.ModInitializer {
//? } elif forge {
/*@net.minecraftforge.fml.common.Mod(UnusualAchievementsMod.MOD_ID)
public class UnusualAchievementsMod {
*///? } elif neoforge {
/*@net.neoforged.fml.common.Mod(UnusualAchievementsMod.MOD_ID)
public class UnusualAchievementsMod {
*///? }
	public static final String MOD_ID = "unusualachievements";

	//? if fabric {
	@Override
	public void onInitialize() {
		initCommon();
	}
	//? } elif forge {
	/*//? if >=1.21.4 {
	public UnusualAchievementsMod(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext ctx) {
		initCommon();
		if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
			dev.semisaint.unusualachievements.client.UnusualAchievementsClient.initForge(ctx);
		}
	}
	//? } else {
	public UnusualAchievementsMod() {
		initCommon();
		if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
			dev.semisaint.unusualachievements.client.UnusualAchievementsClient.initForgeLegacy();
		}
	}
	//? }
	*///? } elif neoforge {
	/*public UnusualAchievementsMod(net.neoforged.bus.api.IEventBus modBus) {
		NetworkingInit.registerNeoForge(modBus);
		initCommon();
		//? if >=1.21.9 {
		if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) {
		//? } else {
		if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
		//? }
			dev.semisaint.unusualachievements.client.UnusualAchievementsClient.initNeoForge(modBus);
		}
	}
	*///? }

	private static void initCommon() {
		AchievementDefinitions.registerAll();
		CardTheme.verifyPairings();
		RarityBasis.verifyCoverage();
		NetworkingInit.registerCommon();
		NetworkingInit.registerServer();
		ServerLifecycleHooks.registerAll();
		StatThresholdEvaluator.register();
		LavaStandPoller.register();
		CustomAchievementListeners.register();
		PlatformEvents.wire();
		ModLog.info("Unusual Achievements initialized");
	}
}
