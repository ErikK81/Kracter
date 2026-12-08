package me.erikk.kracter.ui.config;

import java.util.Locale;
import java.util.logging.Logger;

public final class UIConfigValidator {

    private UIConfigValidator() {
    }

    public static UIInterfaceType interfaceType(Logger logger, String stage, String value, UIInterfaceType fallback) {
        try {
            return UIInterfaceType.valueOf(value == null ? "" : value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            logger.warning("interfaces.yml: stages." + stage + ".interface.type invalido; usando " + fallback + ".");
            return fallback;
        }
    }

    public static UILayoutType layout(Logger logger, String stage, String value, UILayoutType fallback) {
        try {
            return UILayoutType.valueOf(value == null ? "" : value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            logger.warning("interfaces.yml: stages." + stage + ".interface.layout invalido; usando " + fallback + ".");
            return fallback;
        }
    }

    public static int bounded(Logger logger, String path, int value, int min, int max, int fallback) {
        if (value < min || value > max) {
            logger.warning("interfaces.yml: " + path + " deve estar entre " + min + " e " + max + "; usando " + fallback + ".");
            return fallback;
        }
        return value;
    }

    public static double bounded(Logger logger, String path, double value, double min, double max, double fallback) {
        if (!Double.isFinite(value) || value < min || value > max) {
            logger.warning("interfaces.yml: " + path + " invalido; usando " + fallback + ".");
            return fallback;
        }
        return value;
    }
}
