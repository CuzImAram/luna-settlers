package de.uniks.stp25.settletp.util;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.spi.ExtendedLogger;

public class AppLogger {

    // damit Log4j unsere Wrapper-Klasse überspringt
    private static final String FQCN = AppLogger.class.getName();

    private final ExtendedLogger logger;

    private AppLogger(Class<?> clazz) {
        // LogManager liefert in der Praxis ein ExtendedLogger-Objekt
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
                null,                     // kein Marker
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

    // ERROR ohne Exception
    public void error(String prefix, String msg, Object... params) {
        if (logger.isEnabled(Level.ERROR, null, null)) {
            logger.logIfEnabled(FQCN, Level.ERROR, null, format(prefix, msg), params);
        }
    }

    // ERROR mit Throwable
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