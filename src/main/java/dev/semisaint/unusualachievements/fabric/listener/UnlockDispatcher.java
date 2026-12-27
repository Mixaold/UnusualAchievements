package dev.semisaint.unusualachievements.fabric.listener;

import dev.semisaint.unusualachievements.compat.Compat;
import dev.semisaint.unusualachievements.core.AchievementDefinition;
import dev.semisaint.unusualachievements.core.AchievementId;
import dev.semisaint.unusualachievements.core.AchievementRegistry;
import dev.semisaint.unusualachievements.core.LocalizedText;
import dev.semisaint.unusualachievements.core.PlayerAchievementProgress;
import dev.semisaint.unusualachievements.fabric.ServerLifecycleHooks;
import dev.semisaint.unusualachievements.fabric.network.NetworkingInit;
import dev.semisaint.unusualachievements.fabric.network.UnlockNotifyPayload;
import dev.semisaint.unusualachievements.util.ModLog;
import net.minecraft.server.level.ServerPlayer;

public final class UnlockDispatcher {
	private UnlockDispatcher() {
	}

	public static void unlock(ServerPlayer player, AchievementId id) {
		if (!ServerLifecycleHooks.ready()) {
			return;
		}
		AchievementDefinition definition = AchievementRegistry.get(id).orElse(null);
		if (definition == null) {
			ModLog.warn("Ignoring unlock of unregistered achievement {}", id.path());
			return;
		}
		PlayerAchievementProgress progress = ServerLifecycleHooks.dataManager().get(player.getUUID());
		if (progress == null) {
			return;
		}
		if (!progress.unlock(id, System.currentTimeMillis())) {
			return;
		}
		ServerLifecycleHooks.dataManager().markDirty(player.getUUID());
		ServerLifecycleHooks.rarityTracker().onUnlock(id);

		LocalizedText text = definition.textFor(Compat.playerLanguage(player));
		NetworkingInit.sendUnlockNotify(player, new UnlockNotifyPayload(id.path(), text.name()));
	}
}
