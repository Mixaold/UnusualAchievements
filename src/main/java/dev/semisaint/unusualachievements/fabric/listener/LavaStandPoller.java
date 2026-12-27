package dev.semisaint.unusualachievements.fabric.listener;

import dev.semisaint.unusualachievements.compat.PlatformEvents;
import dev.semisaint.unusualachievements.core.SustainedStateTracker;
import dev.semisaint.unusualachievements.util.Guard;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public final class LavaStandPoller {
	private static final int POLL_INTERVAL_TICKS = 20;

	private static final Guard.Site POLL_SITE = new Guard.Site("lava poll tick");
	private static final SustainedStateTracker<UUID> TRACKER = new SustainedStateTracker<>();

	private LavaStandPoller() {
	}

	public static void register() {
		PlatformEvents.onServerTick(server -> Guard.run(POLL_SITE, () -> {
			if (server.getTickCount() % POLL_INTERVAL_TICKS != 0) {
				return;
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				TRACKER.setState(player.getUUID(), player.isInLava(), server.getTickCount());
			}
		}));
	}

	public static boolean hasStoodInLavaFor(UUID playerId, long currentTick, long minTicks) {
		return TRACKER.isSustainedFor(playerId, currentTick, minTicks);
	}

	public static void forget(UUID playerId) {
		TRACKER.clear(playerId);
	}

	public static void reset() {
		TRACKER.clearAll();
	}
}
