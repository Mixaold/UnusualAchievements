package dev.semisaint.unusualachievements.core;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class RollingEventLog<K, V> {
	private final Map<K, Deque<Entry<V>>> entriesByKey = new HashMap<>();

	public int recordAndCountDistinct(K key, V value, long currentTick, long windowTicks) {
		Deque<Entry<V>> entries = entriesByKey.computeIfAbsent(key, k -> new ArrayDeque<Entry<V>>());
		entries.addLast(new Entry<V>(value, currentTick));
		long cutoff = currentTick - windowTicks;
		while (!entries.isEmpty() && entries.peekFirst().tick < cutoff) {
			entries.pollFirst();
		}
		Set<V> distinct = new HashSet<V>();
		for (Entry<V> entry : entries) {
			distinct.add(entry.value);
		}
		return distinct.size();
	}

	public void clear(K key) {
		entriesByKey.remove(key);
	}

	public void pruneExpired(long currentTick, long windowTicks) {
		long cutoff = currentTick - windowTicks;
		entriesByKey.values().removeIf(entries -> {
			while (!entries.isEmpty() && entries.peekFirst().tick < cutoff) {
				entries.pollFirst();
			}
			return entries.isEmpty();
		});
	}

	public void clearAll() {
		entriesByKey.clear();
	}

	private static final class Entry<V> {
		final V value;
		final long tick;

		Entry(V value, long tick) {
			this.value = value;
			this.tick = tick;
		}
	}
}
