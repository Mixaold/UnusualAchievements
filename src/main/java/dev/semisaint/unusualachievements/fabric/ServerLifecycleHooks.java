package dev.semisaint.unusualachievements.fabric;

import dev.semisaint.unusualachievements.UnusualAchievementsMod;
import dev.semisaint.unusualachievements.compat.PlatformEvents;
import dev.semisaint.unusualachievements.fabric.listener.LavaStandPoller;
import dev.semisaint.unusualachievements.fabric.listener.custom.CustomAchievementListeners;
import dev.semisaint.unusualachievements.storage.AchievementDataManager;
import dev.semisaint.unusualachievements.util.Guard;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Path;
import java.util.UUID;

public final class ServerLifecycleHooks {
	private static final int AUTOSAVE_INTERVAL_TICKS = 6000;

	private static final Guard.Site START_SITE = new Guard.Site("server start");
	private static final Guard.Site JOIN_SITE = new Guard.Site("player join");
	private static final Guard.Site DISCONNECT_SITE = new Guard.Site("player disconnect");
	private static final Guard.Site AUTOSAVE_SITE = new Guard.Site("autosave tick");
	private static final Guard.Site STOP_SITE = new Guard.Site("server stop");

	private static volatile AchievementDataManager dataManager;
	private static volatile RarityTracker rarityTracker;

	private ServerLifecycleHooks() {
	}

	public static AchievementDataManager dataManager() {
		return dataManager;
	}

	public static RarityTracker rarityTracker() {
		return rarityTracker;
	}

	public static boolean ready() {
		return dataManager != null && rarityTracker != null;
	}

	public static void registerAll() {
		PlatformEvents.onServerStarted(server -> Guard.run(START_SITE, () -> {
			Path dataDirectory = server.getWorldPath(LevelResource.ROOT).resolve(UnusualAchievementsMod.MOD_ID);
			AchievementDataManager manager = new AchievementDataManager(dataDirectory);
			RarityTracker tracker = new RarityTracker();
			tracker.initFromSaveDirectory(dataDirectory);
			dataManager = manager;
			rarityTracker = tracker;
		}));

		PlatformEvents.onPlayerJoin(player -> Guard.run(JOIN_SITE, () -> {
			if (!ready() || player == null) {
				return;
			}
			UUID playerId = player.getUUID();
			boolean isNewPlayer = !dataManager.isKnownPlayer(playerId);
			dataManager.loadOrCreate(playerId);
			if (isNewPlayer) {
				dataManager.markDirty(playerId);
				dataManager.flushOne(playerId);
				rarityTracker.onNewPlayer();
			}
		}));

		PlatformEvents.onPlayerDisconnect(player -> Guard.run(DISCONNECT_SITE, () -> {
			if (player == null) {
				return;
			}
			LavaStandPoller.forget(player.getUUID());
			if (dataManager != null) {
				dataManager.unload(player.getUUID());
			}
		}));

		PlatformEvents.onServerTick(server -> Guard.run(AUTOSAVE_SITE, () -> {
			if (dataManager != null && server.getTickCount() % AUTOSAVE_INTERVAL_TICKS == 0) {
				dataManager.flushAllDirty();
			}
		}));

		PlatformEvents.onServerStopping(server -> Guard.run(STOP_SITE, () -> {
			if (dataManager != null) {
				dataManager.flushAllDirty();
			}
		}));

		PlatformEvents.onServerStopped(server -> {
			dataManager = null;
			rarityTracker = null;
			LavaStandPoller.reset();
			CustomAchievementListeners.resetAll();
		});
	}
}
