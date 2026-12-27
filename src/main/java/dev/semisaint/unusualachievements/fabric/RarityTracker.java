package dev.semisaint.unusualachievements.fabric;

import dev.semisaint.unusualachievements.core.AchievementId;
import dev.semisaint.unusualachievements.core.RarityInfo;
import dev.semisaint.unusualachievements.storage.AchievementStorage;
import dev.semisaint.unusualachievements.storage.PlayerAchievementData;
import dev.semisaint.unusualachievements.util.ModLog;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

public final class RarityTracker {
	private final Map<AchievementId, Integer> unlockCounts = new HashMap<>();
	private int totalPlayers;

	public void initFromSaveDirectory(Path dataDirectory) {
		unlockCounts.clear();
		totalPlayers = 0;
		if (!Files.isDirectory(dataDirectory)) {
			return;
		}
		try (Stream<Path> files = Files.list(dataDirectory)) {
			files.filter(p -> p.getFileName().toString().endsWith(".json")).forEach(file -> {
				PlayerAchievementData data = AchievementStorage.load(file);
				totalPlayers++;
				for (PlayerAchievementData.UnlockedEntry entry : data.unlocked) {
					unlockCounts.merge(new AchievementId(entry.id), 1, Integer::sum);
				}
			});
		} catch (IOException | RuntimeException e) {
			ModLog.error("Could not scan {} for rarity counts; rarity will read as empty", dataDirectory, e);
			unlockCounts.clear();
			totalPlayers = 0;
		}
	}

	public void onUnlock(AchievementId id) {
		unlockCounts.merge(id, 1, Integer::sum);
	}

	public void onNewPlayer() {
		totalPlayers++;
	}

	public RarityInfo rarityFor(AchievementId id) {
		return new RarityInfo(unlockCounts.getOrDefault(id, 0), totalPlayers);
	}

	public int totalPlayers() {
		return totalPlayers;
	}
}
