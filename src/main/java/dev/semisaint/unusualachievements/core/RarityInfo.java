package dev.semisaint.unusualachievements.core;

public final class RarityInfo {
	private final int unlockedCount;
	private final int totalPlayers;

	public RarityInfo(int unlockedCount, int totalPlayers) {
		this.unlockedCount = unlockedCount;
		this.totalPlayers = totalPlayers;
	}

	public int unlockedCount() {
		return unlockedCount;
	}

	public int totalPlayers() {
		return totalPlayers;
	}

	public double fraction() {
		return totalPlayers <= 0 ? 0.0 : (double) unlockedCount / totalPlayers;
	}
}
