package dev.semisaint.unusualachievements.fabric.listener;

import dev.semisaint.unusualachievements.compat.PlatformEvents;
import dev.semisaint.unusualachievements.core.SustainedStateTracker;
import dev.semisaint.unusualachievements.util.Guard;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class SustainedConditionPoller {
	private static final int POLL_INTERVAL_TICKS = 20;

	private static final Guard.Site POLL_SITE = new Guard.Site("sustained condition poll tick");
	private static final Guard.Site DISCONNECT_SITE = new Guard.Site("sustained condition disconnect cleanup");
	private static final List<Condition> CONDITIONS = new ArrayList<>();

	private SustainedConditionPoller() {
	}

	public static void registerCondition(String name, Predicate<ServerPlayer> isActive, long minTicks, Consumer<ServerPlayer> onSustained) {
		CONDITIONS.add(new Condition(name, isActive, minTicks, onSustained, new SustainedStateTracker<UUID>()));
	}

	public static void register() {
		PlatformEvents.onServerTick(server -> Guard.run(POLL_SITE, () -> {
			if (server.getTickCount() % POLL_INTERVAL_TICKS != 0) {
				return;
			}
			long currentTick = server.getTickCount();
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				for (Condition condition : CONDITIONS) {
					boolean active = condition.isActive.test(player);
					condition.tracker.setState(player.getUUID(), active, currentTick);
					if (active && condition.tracker.isSustainedFor(player.getUUID(), currentTick, condition.minTicks)) {
						condition.onSustained.accept(player);
					}
				}
			}
		}));

		PlatformEvents.onPlayerDisconnect(player -> Guard.run(DISCONNECT_SITE, () -> {
			if (player == null) {
				return;
			}
			for (Condition condition : CONDITIONS) {
				condition.tracker.clear(player.getUUID());
			}
		}));
	}

	public static void reset() {
		for (Condition condition : CONDITIONS) {
			condition.tracker.clearAll();
		}
	}

	private static final class Condition {
		final String name;
		final Predicate<ServerPlayer> isActive;
		final long minTicks;
		final Consumer<ServerPlayer> onSustained;
		final SustainedStateTracker<UUID> tracker;

		Condition(String name, Predicate<ServerPlayer> isActive, long minTicks,
		          Consumer<ServerPlayer> onSustained, SustainedStateTracker<UUID> tracker) {
			this.name = name;
			this.isActive = isActive;
			this.minTicks = minTicks;
			this.onSustained = onSustained;
			this.tracker = tracker;
		}
	}
}
