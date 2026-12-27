package dev.semisaint.unusualachievements.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.semisaint.unusualachievements.compat.Compat;
import dev.semisaint.unusualachievements.util.ModLog;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ModConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = Compat.configDir().resolve("unusualachievements.json");

	private static volatile ModConfig instance;

	private ModConfigManager() {
	}

	public static ModConfig get() {
		ModConfig current = instance;
		if (current == null) {
			current = load();
			instance = current;
		}
		return current;
	}

	public static void save() {
		ModConfig current = instance;
		if (current == null) {
			return;
		}
		try {
			Files.createDirectories(FILE.getParent());
			Files.write(FILE, GSON.toJson(current).getBytes(StandardCharsets.UTF_8));
		} catch (IOException | RuntimeException e) {
			ModLog.error("Could not write config to {}", FILE, e);
		}
	}

	public static void preload() {
		get();
	}

	private static ModConfig load() {
		if (!Files.isRegularFile(FILE)) {
			return new ModConfig();
		}
		try {
			String json = new String(Files.readAllBytes(FILE), StandardCharsets.UTF_8);
			ModConfig config = GSON.fromJson(json, ModConfig.class);
			return config != null ? config.sanitized() : new ModConfig();
		} catch (IOException | RuntimeException e) {
			ModLog.warn("Could not read config from {}, using defaults", FILE, e);
			return new ModConfig();
		}
	}
}
