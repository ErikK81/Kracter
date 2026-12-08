package me.erikk.kracter.ui.resourcepack;

public record GlyphRegistration(
        String id,
        String font,
        String texture,
        int codePoint,
        int width,
        int height,
        int ascent
) {
    public GlyphRegistration {
        id = id == null ? "" : id.trim().toLowerCase(java.util.Locale.ROOT);
        font = font == null || font.isBlank() ? "karacter:canvas" : font;
        texture = texture == null ? "" : texture;
        width = Math.max(1, width);
        height = Math.max(1, height);
    }

    public String character() { return new String(Character.toChars(codePoint)); }
}
