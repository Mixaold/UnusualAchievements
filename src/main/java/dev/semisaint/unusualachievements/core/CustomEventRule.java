package dev.semisaint.unusualachievements.core;

import java.util.Objects;

public final class CustomEventRule implements AchievementRule {
	private final String description;

	public CustomEventRule(String description) {
		this.description = description;
	}

	public String description() {
		return description;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof CustomEventRule)) return false;
		return Objects.equals(description, ((CustomEventRule) o).description);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(description);
	}
}
