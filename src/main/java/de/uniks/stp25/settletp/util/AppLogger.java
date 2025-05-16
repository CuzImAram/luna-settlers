package de.uniks.stp25.settletp.util;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Lightweight wrapper around Log4j2 Logger to prepend custom prefixes to log messages.
 * Usage:
 *   private static final AppLogger log = AppLogger.of(MyClass.class);
 *   log.debug("Network", "Connected to server");
 */
public class AppLogger {

    private final Logger logger;

    private AppLogger(Class<?> clazz) {
        this.logger = LogManager.getLogger(clazz);
    }

    /**
     * Create a logger for the given class.
     * @param clazz the class
     * @return AppLogger instance
     */
    public static AppLogger of(Class<?> clazz) {
        return new AppLogger(clazz);
    }

    /**
     * Log a DEBUG message with a custom prefix.
     */
    public void debug(String prefix, String message) {
        if (logger.isDebugEnabled()) {
            logger.debug(format(prefix, message));
        }
    }

    /**
     * Log a DEBUG message with a custom prefix and parameters.
     */
    public void debug(String prefix, String format, Object... args) {
        if (logger.isDebugEnabled()) {
            logger.debug(format(prefix, format), args);
        }
    }

    /**
     * Log an INFO message with a custom prefix.
     */
    public void info(String prefix, String message) {
        logger.info(format(prefix, message));
    }

    /**
     * Log an INFO message with a custom prefix and parameters.
     */
    public void info(String prefix, String format, Object... args) {
        logger.info(format(prefix, format), args);
    }

    /**
     * Log a WARN message with a custom prefix.
     */
    public void warn(String prefix, String message) {
        logger.warn(format(prefix, message));
    }

    /**
     * Log a WARN message with a custom prefix and parameters.
     */
    public void warn(String prefix, String format, Object... args) {
        logger.warn(format(prefix, format), args);
    }

    /**
     * Log an ERROR message with a custom prefix.
     */
    public void error(String prefix, String message) {
        logger.error(format(prefix, message));
    }

    /**
     * Log an ERROR message with a custom prefix and parameters.
     */
    public void error(String prefix, String format, Object... args) {
        logger.error(format(prefix, format), args);
    }

    /**
     * Log an ERROR message with a custom prefix and throwable.
     */
    public void error(String prefix, String message, Throwable t) {
        logger.error(format(prefix, message), t);
    }

    /**
     * Prepend the prefix in square brackets.
     */
    private String format(String prefix, String msg) {
        return '[' + prefix + "] " + msg;
    }
}