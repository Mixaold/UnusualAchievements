package dev.semisaint.unusualachievements.util;

//? if >=1.18.2 {
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//? } else {
/*import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
*///? }

/**
 * Tiny logging bridge: Minecraft 1.16.5 (and 1.12.2) ship Log4j2 without SLF4J, while 1.18.2+
 * ship SLF4J. Routing all logs through ModLog keeps core/storage/util 100% portable.
 */
public final class ModLog {
	//? if >=1.18.2 {
	private static final Logger LOGGER = LoggerFactory.getLogger("unusualachievements");
	//? } else {
	/*private static final Logger LOGGER = LogManager.getLogger("unusualachievements");
	*///? }

	private ModLog() {
	}

	public static void info(String msg, Object... args) {
		LOGGER.info(msg, args);
	}

	public static void warn(String msg, Object... args) {
		LOGGER.warn(msg, args);
	}

	public static void error(String msg, Object... args) {
		LOGGER.error(msg, args);
	}
}
