package dev.semisaint.unusualachievements.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.semisaint.unusualachievements.util.ModLog;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class AchievementStorage {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private AchievementStorage() {
	}

	public static PlayerAchievementData load(Path file) {
		if (!Files.isRegularFile(file)) {
			return new PlayerAchievementData();
		}
		try {
			String json = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
			PlayerAchievementData data = GSON.fromJson(json, PlayerAchievementData.class);
			return data != null ? data.sanitized() : new PlayerAchievementData();
		} catch (IOException | RuntimeException e) {
			ModLog.warn("Could not read achievement data from {}, starting empty", file, e);
			return new PlayerAchievementData();
		}
	}

	public static boolean save(Path file, PlayerAchievementData data) {
		Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
		try {
			Files.createDirectories(file.getParent());
			Files.write(temporary, GSON.toJson(data).getBytes(StandardCharsets.UTF_8));
			Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
			return true;
		} catch (IOException | RuntimeException e) {
			ModLog.error("Could not write achievement data to {}", file, e);
			try {
				Files.deleteIfExists(temporary);
			} catch (IOException ignored) {
			}
			return false;
		}
	}
}
