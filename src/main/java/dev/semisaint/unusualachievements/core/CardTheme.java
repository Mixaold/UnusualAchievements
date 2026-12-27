package dev.semisaint.unusualachievements.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * A card background, earned by unlocking one specific achievement.
 * On legacy eras where a modern block/mob did not exist yet, the thematic replacement artwork
 * is registered automatically (bedrock <=1.16.5, monument <=1.18.2, stormgold <=1.16.5).
 */
public final class CardTheme {
	public static final String NONE = "none";

	private static final Map<String, CardTheme> BY_ID = new LinkedHashMap<>();

	private final String id;
	private final AchievementId requiredAchievement;

	public CardTheme(String id, AchievementId requiredAchievement) {
		this.id = id;
		this.requiredAchievement = requiredAchievement;
	}

	public String id() {
		return id;
	}

	public AchievementId requiredAchievement() {
		return requiredAchievement;
	}

	private static CardTheme define(String id, String requiredAchievement) {
		CardTheme theme = new CardTheme(id, new AchievementId(requiredAchievement));
		BY_ID.put(id, theme);
		return theme;
	}

	public static final CardTheme NETHER = define("nether", "pyromancers_handshake");
	public static final CardTheme END = define("end", "dragon_no_totem");
	public static final CardTheme OCEAN = define("ocean", "buried_alive_escape");
	//? if <=1.18.2 {
	/*public static final CardTheme SCULK = define("monument", "warden_ghost");
	*///? } else {
	public static final CardTheme SCULK = define("sculk", "warden_ghost");
	//? }
	public static final CardTheme ENCHANT = define("enchant", "paperwork_demon");
	public static final CardTheme REDSTONE = define("redstone", "own_tnt_death");
	//? if <=1.16.5 {
	/*public static final CardTheme COPPER = define("stormgold", "lightning_farmer");
	*///? } else {
	public static final CardTheme COPPER = define("copper", "lightning_farmer");
	//? }
	public static final CardTheme LIBRARY = define("library", "last_words");
	public static final CardTheme TAIGA = define("taiga", "snowball_assassin");
	public static final CardTheme MUSHROOM = define("mushroom", "mooshroom_lightning");
	public static final CardTheme CHERRY = define("cherry", "bee_gauntlet");
	//? if <=1.16.5 {
	/*public static final CardTheme AMETHYST = define("bedrock", "world_bottom");
	*///? } else {
	public static final CardTheme AMETHYST = define("amethyst", "world_bottom");
	//? }

	public static Iterable<CardTheme> all() {
		return BY_ID.values();
	}

	public static Optional<CardTheme> byId(String id) {
		return Optional.ofNullable(BY_ID.get(id));
	}

	public static boolean isSelectable(String id) {
		return NONE.equals(id) || BY_ID.containsKey(id);
	}

	public static void verifyPairings() {
		for (CardTheme theme : BY_ID.values()) {
			if (!AchievementRegistry.get(theme.requiredAchievement()).isPresent()) {
				throw new IllegalStateException(
					"Card theme '" + theme.id() + "' requires unknown achievement '" + theme.requiredAchievement().path() + "'");
			}
		}
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof CardTheme)) return false;
		CardTheme that = (CardTheme) o;
		return Objects.equals(id, that.id) && Objects.equals(requiredAchievement, that.requiredAchievement);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, requiredAchievement);
	}
}
