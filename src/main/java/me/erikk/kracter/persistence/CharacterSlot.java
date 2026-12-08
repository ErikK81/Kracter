package me.erikk.kracter.persistence;

import java.util.Locale;

/** Stable identifier used to keep more than one character per player. */
public final class CharacterSlot {

    public static final String DEFAULT = "default";

    private CharacterSlot() {
    }

    public static String normalize(String slot) {
        if (slot == null || slot.isBlank()) {
            return DEFAULT;
        }
        String normalized = slot.toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9_-]{1,32}")) {
            throw new IllegalArgumentException(
                    "O slot deve conter somente letras, numeros, '_' ou '-' (1 a 32 caracteres).");
        }
        return normalized;
    }
}
