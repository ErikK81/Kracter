package me.erikk.kracter.ui.resourcepack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/** Persistent private-use character allocation. It never reallocates an existing id. */
public final class GlyphRegistry {
    private static final int PRIVATE_USE_START = 0xE000;
    private static final int PRIVATE_USE_END = 0xF8FF;
    private final Map<String, GlyphRegistration> byId = new LinkedHashMap<>();

    public synchronized void load(Path file) throws IOException {
        byId.clear();
        if (file == null || !Files.isRegularFile(file)) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file.toFile());
        ConfigurationSection section = yaml.getConfigurationSection("glyphs");
        if (section == null) return;
        for (String id : section.getKeys(false)) {
            ConfigurationSection glyph = section.getConfigurationSection(id);
            if (glyph == null) continue;
            register(new GlyphRegistration(id, glyph.getString("font", "karacter:canvas"),
                    glyph.getString("texture", ""), parseCodePoint(glyph.getString("codepoint", "")),
                    glyph.getInt("width", 1), glyph.getInt("height", 1), glyph.getInt("ascent", 8)), false);
        }
    }

    public synchronized void save(Path file) throws IOException {
        if (file == null) return;
        Files.createDirectories(file.toAbsolutePath().getParent());
        YamlConfiguration yaml = new YamlConfiguration();
        for (GlyphRegistration glyph : byId.values()) {
            String path = "glyphs." + glyph.id();
            yaml.set(path + ".font", glyph.font());
            yaml.set(path + ".texture", glyph.texture());
            yaml.set(path + ".codepoint", String.format("U+%04X", glyph.codePoint()));
            yaml.set(path + ".width", glyph.width());
            yaml.set(path + ".height", glyph.height());
            yaml.set(path + ".ascent", glyph.ascent());
        }
        yaml.save(file.toFile());
    }

    public synchronized GlyphRegistration register(String id, String font, String texture,
                                                    int width, int height, int ascent) {
        return register(new GlyphRegistration(id, font, texture, nextCodePoint(), width, height, ascent), true);
    }

    public synchronized GlyphRegistration register(GlyphRegistration glyph) {
        return register(glyph, true);
    }

    private GlyphRegistration register(GlyphRegistration glyph, boolean rejectBlank) {
        if (rejectBlank && glyph.id().isBlank()) throw new IllegalArgumentException("ID de glifo vazio");
        GlyphRegistration existing = byId.get(glyph.id());
        if (existing != null && existing.codePoint() != glyph.codePoint()) {
            throw new IllegalArgumentException("ID de glifo já registrado: " + glyph.id());
        }
        for (GlyphRegistration other : byId.values()) {
            if (!other.id().equals(glyph.id()) && other.codePoint() == glyph.codePoint()) {
                throw new IllegalArgumentException("Colisão de caractere privado U+" + Integer.toHexString(glyph.codePoint()));
            }
        }
        byId.put(glyph.id(), glyph);
        return glyph;
    }

    private int nextCodePoint() {
        for (int codePoint = PRIVATE_USE_START; codePoint <= PRIVATE_USE_END; codePoint++) {
            final int candidate = codePoint;
            if (byId.values().stream().noneMatch(glyph -> glyph.codePoint() == candidate)) return candidate;
        }
        throw new IllegalStateException("A faixa Unicode privada de glifos está esgotada");
    }

    private int parseCodePoint(String raw) {
        if (raw == null || raw.isBlank()) return nextCodePoint();
        try { return Integer.decode(raw.startsWith("U+") ? "0x" + raw.substring(2) : raw); }
        catch (NumberFormatException exception) { throw new IllegalArgumentException("Codepoint inválido: " + raw); }
    }

    public synchronized Map<String, GlyphRegistration> all() { return Map.copyOf(byId); }
    public synchronized GlyphRegistration find(String id) { return byId.get(id == null ? "" : id.toLowerCase(java.util.Locale.ROOT)); }
}
