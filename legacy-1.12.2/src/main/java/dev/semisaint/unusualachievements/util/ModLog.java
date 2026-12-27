package dev.semisaint.unusualachievements.util;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ModLog {
	private static final Logger LOGGER = LogManager.getLogger("unusualachievements");

	private ModLog() {
	}

	public static void info(String msg, Object... args) { LOGGER.info(msg, args); }
	public static void warn(String msg, Object... args) { LOGGER.warn(msg, args); }
	public static void error(String msg, Object... args) { LOGGER.error(msg, args); }
}
