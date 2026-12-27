package dev.semisaint.unusualachievements.util;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Runs a mod callback so that a failure inside it can never propagate into the caller.
 */
public final class Guard {
	private static final int MAX_LOGGED_PER_SITE = 5;

	private Guard() {
	}

	public static void run(Site site, Runnable body) {
		try {
			body.run();
		} catch (Throwable failure) {
			site.report(failure);
		}
	}

	public static final class Site {
		private final String name;
		private final AtomicInteger logged = new AtomicInteger();

		public Site(String name) {
			this.name = name;
		}

		private void report(Throwable failure) {
			int seen = logged.incrementAndGet();
			if (seen > MAX_LOGGED_PER_SITE) {
				return;
			}
			ModLog.error(
				"unusualachievements: {} failed and was contained (occurrence {}{})",
				name, seen, seen == MAX_LOGGED_PER_SITE ? ", further occurrences silenced" : "", failure);
		}
	}
}
