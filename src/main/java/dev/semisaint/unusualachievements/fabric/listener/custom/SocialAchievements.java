package dev.semisaint.unusualachievements.fabric.listener.custom;

import dev.semisaint.unusualachievements.compat.Compat;
import dev.semisaint.unusualachievements.compat.PlatformEvents;
import dev.semisaint.unusualachievements.core.TimedFlag;
import dev.semisaint.unusualachievements.fabric.listener.UnlockDispatcher;
import dev.semisaint.unusualachievements.fabric.registry.AchievementDefinitions;
import dev.semisaint.unusualachievements.util.Guard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;
import java.util.UUID;

public final class SocialAchievements {
	private static final long LAST_WORDS_WINDOW_TICKS = 600; // 30s
	private static final String[] LAST_WORDS_SUFFIXES = {"прощайте", "farewell", "goodbye"};

	private static final Guard.Site CHAT_SITE = new Guard.Site("social chat listener");

	static final TimedFlag<UUID> LAST_WORDS_ARMED = new TimedFlag<>();

	private SocialAchievements() {
	}

	public static void register() {
		PlatformEvents.onChatMessage((content, sender) -> Guard.run(CHAT_SITE, () ->
			onChatMessage(content, sender)));
	}

	public static void reset() {
		LAST_WORDS_ARMED.clearAll();
	}

	private static void onChatMessage(String content, ServerPlayer sender) {
		if (sender == null || !(Compat.level(sender) instanceof ServerLevel)) {
			return;
		}
		ServerLevel level = (ServerLevel) Compat.level(sender);
		String trimmed = content.trim();
		if (trimmed.equals("?")) {
			UnlockDispatcher.unlock(sender, AchievementDefinitions.SINGLE_QUESTION);
		}
		if (isFarewell(trimmed)) {
			LAST_WORDS_ARMED.mark(sender.getUUID(), level.getServer().getTickCount(), LAST_WORDS_WINDOW_TICKS);
		}
	}

	private static boolean isFarewell(String trimmed) {
		String lowered = trimmed.toLowerCase(Locale.ROOT);
		for (String suffix : LAST_WORDS_SUFFIXES) {
			if (lowered.endsWith(suffix)) {
				return true;
			}
		}
		return false;
	}
}
