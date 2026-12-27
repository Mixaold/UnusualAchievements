package dev.semisaint.unusualachievements.core;

import java.util.Objects;

public final class AchievementId {
	private final String path;

	public AchievementId(String path) {
		if (path == null || path.isEmpty()) {
			throw new IllegalArgumentException("Achievement id path must not be empty");
		}
		this.path = path;
	}

	public String path() {
		return path;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof AchievementId)) return false;
		return path.equals(((AchievementId) o).path);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(path);
	}

	@Override
	public String toString() {
		return "AchievementId[" + path + "]";
	}
}
