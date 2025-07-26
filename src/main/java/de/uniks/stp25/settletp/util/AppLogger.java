package de.uniks.stp25.settletp.util;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.spi.ExtendedLogger;

public class AppLogger {

    private static final String FQCN = AppLogger.class.getName();

    private final ExtendedLogger logger;

    private AppLogger(Class<?> clazz) {
        this.logger = (ExtendedLogger) LogManager.getLogger(clazz);
    }

    public static AppLogger of(Class<?> clazz) {
        return new AppLogger(clazz);
    }

    // DEBUG
    public void debug(String prefix, String msg, Object... params) {
        if (logger.isEnabled(Level.DEBUG, null, null)) {
            logger.logIfEnabled(
                FQCN,
                Level.DEBUG,
                null,
                format(prefix, msg),
                params
            );
        }
    }

    // INFO
    public void info(String prefix, String msg, Object... params) {
        if (logger.isEnabled(Level.INFO, null, null)) {
            logger.logIfEnabled(FQCN, Level.INFO, null, format(prefix, msg), params);
        }
    }

    // WARN
    public void warn(String prefix, String msg, Object... params) {
        if (logger.isEnabled(Level.WARN, null, null)) {
            logger.logIfEnabled(FQCN, Level.WARN, null, format(prefix, msg), params);
        }
    }

    // ERROR without Exception
    public void error(String prefix, String msg, Object... params) {
        if (logger.isEnabled(Level.ERROR, null, null)) {
            logger.logIfEnabled(FQCN, Level.ERROR, null, format(prefix, msg), params);
        }
    }

    // ERROR with Throwable
    public void error(String prefix, String msg, Throwable t) {
        if (logger.isEnabled(Level.ERROR, null, null)) {
            logger.logIfEnabled(FQCN, Level.ERROR, null, format(prefix, msg), t);
        }
    }

    public void errorF(String prefix, String msg, Throwable t, Object... params) {
        if (logger.isEnabled(Level.ERROR, null, null)) {
            logger.logIfEnabled(FQCN, Level.ERROR, null, format(prefix, msg), t, params);
        }
    }

    private String format(String prefix, String msg) {
        return '[' + prefix + "] " + msg;
    }
}