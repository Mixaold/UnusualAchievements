package dev.semisaint.unusualachievements.core;

import java.util.Objects;

public final class StatThresholdRule implements AchievementRule {
	private final String vanillaCustomStatPath;
	private final long threshold;

	public StatThresholdRule(String vanillaCustomStatPath, long threshold) {
		this.vanillaCustomStatPath = vanillaCustomStatPath;
		this.threshold = threshold;
	}

	public String vanillaCustomStatPath() {
		return vanillaCustomStatPath;
	}

	public long threshold() {
		return threshold;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof StatThresholdRule)) return false;
		StatThresholdRule that = (StatThresholdRule) o;
		return threshold == that.threshold && Objects.equals(vanillaCustomStatPath, that.vanillaCustomStatPath);
	}

	@Override
	public int hashCode() {
		return Objects.hash(vanillaCustomStatPath, threshold);
	}
}
