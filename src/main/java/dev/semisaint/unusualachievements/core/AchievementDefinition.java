package dev.semisaint.unusualachievements.core;

import java.util.Map;
import java.util.Objects;

public final class AchievementDefinition {
	public static final String FALLBACK_LOCALE = "en_us";

	private final AchievementId id;
	private final Map<String, LocalizedText> textByLocale;
	private final String themeId;
	private final AchievementRule rule;

	public AchievementDefinition(AchievementId id, Map<String, LocalizedText> textByLocale, String themeId, AchievementRule rule) {
		this.id = id;
		this.textByLocale = textByLocale;
		this.themeId = themeId;
		this.rule = rule;
	}

	public AchievementId id() {
		return id;
	}

	public Map<String, LocalizedText> textByLocale() {
		return textByLocale;
	}

	public String themeId() {
		return themeId;
	}

	public AchievementRule rule() {
		return rule;
	}

	public LocalizedText textFor(String locale) {
		LocalizedText text = textByLocale.get(locale);
		if (text != null) {
			return text;
		}
		LocalizedText fallback = textByLocale.get(FALLBACK_LOCALE);
		return fallback != null ? fallback : textByLocale.values().iterator().next();
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof AchievementDefinition)) return false;
		AchievementDefinition that = (AchievementDefinition) o;
		return Objects.equals(id, that.id);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(id);
	}
}
