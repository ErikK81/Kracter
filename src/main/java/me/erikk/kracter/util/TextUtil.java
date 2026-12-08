package me.erikk.kracter.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public final class TextUtil {

    private TextUtil() {
    }

    public static String color(String text) {
        return text == null ? "" : text.replace('&', '\u00A7');
    }

    public static Component component(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(color(text));
    }
}
