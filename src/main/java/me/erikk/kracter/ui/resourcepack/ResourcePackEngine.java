package me.erikk.kracter.ui.resourcepack;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import me.erikk.kracter.ui.canvas.CanvasDefinition;
import me.erikk.kracter.ui.canvas.CanvasLayer;
import me.erikk.kracter.ui.canvas.CanvasComponentType;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

/** Resource Pack lifecycle owned by administration, not by player interactions. */
public final class ResourcePackEngine {
    private final Logger logger;
    private final GlyphRegistry glyphs = new GlyphRegistry();
    private final Map<String, String> textures = new LinkedHashMap<>();
    private final List<Path> externalRoots = new ArrayList<>();
    private String namespace = "karacter";
    private Path exportDirectory;
    private Path manifestFile;
    private boolean required;
    private String fallbackRenderer = "DIALOG";
    private Map<String, CanvasDefinition> canvases = Map.of();

    public ResourcePackEngine(Logger logger) { this.logger = logger; }

    public synchronized void reload(File configFile, Map<String, CanvasDefinition> canvases) {
        this.canvases = canvases == null ? Map.of() : Map.copyOf(canvases);
        FileConfiguration yaml = configFile != null && configFile.isFile()
                ? YamlConfiguration.loadConfiguration(configFile) : new YamlConfiguration();
        namespace = normalizeNamespace(yaml.getString("namespace", "karacter"));
        required = yaml.getBoolean("required-for-canvas", false);
        fallbackRenderer = yaml.getString("fallback-renderer", "DIALOG").toUpperCase(java.util.Locale.ROOT);
        exportDirectory = Path.of(yaml.getString("export.directory", "resource-pack"));
        if (!exportDirectory.isAbsolute() && configFile != null) exportDirectory = configFile.toPath().getParent().resolve(exportDirectory);
        manifestFile = configFile == null ? exportDirectory.resolve("manifest.yml")
                : configFile.toPath().getParent().resolve(yaml.getString("manifest", "resource-pack/glyphs.yml"));
        externalRoots.clear();
        for (String path : yaml.getStringList("external-packs")) externalRoots.add(Path.of(path));
        try { glyphs.load(manifestFile); } catch (IOException exception) { logger.warning("Falha ao ler registro de glifos: " + exception.getMessage()); }
        textures.clear();
        for (Map<?, ?> raw : yaml.getMapList("textures")) {
            Object id = raw.get("id"); Object path = raw.get("path");
            if (id != null && path != null) textures.put(String.valueOf(id), String.valueOf(path));
        }
        for (Map<?, ?> raw : yaml.getMapList("glyphs")) {
            Object id = raw.get("id");
            if (id == null) continue;
            try {
                Object font = raw.get("font");
                Object texture = raw.get("texture");
                glyphs.register(String.valueOf(id), String.valueOf(font == null ? "karacter:canvas" : font),
                        String.valueOf(texture == null ? "" : texture), number(raw.get("width"), 1),
                        number(raw.get("height"), 1), number(raw.get("ascent"), 8));
            } catch (RuntimeException exception) { logger.warning("Glifo inválido " + id + ": " + exception.getMessage()); }
        }
    }

    public synchronized ResourcePackValidation validate() {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        if (!namespace.matches("[a-z0-9_.-]+")) errors.add("Namespace inválido: " + namespace);
        for (GlyphRegistration glyph : glyphs.all().values()) {
            if (glyph.texture().isBlank()) errors.add("Glifo sem textura: " + glyph.id());
            else if (!resourceExists(glyph.texture())) warnings.add("Textura do glifo não encontrada localmente: " + glyph.texture());
        }
        for (CanvasDefinition canvas : canvases.values()) validateLayers(canvas.layers(), errors, warnings);
        if (exportDirectory == null) errors.add("Diretório de exportação não configurado");
        return new ResourcePackValidation(errors, warnings);
    }

    public synchronized Path export() throws IOException {
        ResourcePackValidation validation = validate();
        if (!validation.valid()) throw new IOException("Resource Pack inválido: " + String.join("; ", validation.errors()));
        Files.createDirectories(exportDirectory);
        Path assets = exportDirectory.resolve("assets").resolve(namespace);
        Files.createDirectories(assets.resolve("font"));
        Files.createDirectories(assets.resolve("textures"));
        Files.writeString(exportDirectory.resolve("pack.mcmeta"), "{\n  \"pack\": {\"pack_format\": 69, \"description\": \"Kracter Canvas\"}\n}\n", StandardCharsets.UTF_8);
        writeFonts(assets.resolve("font"));
        copyConfiguredTextures(assets.resolve("textures"));
        Files.writeString(exportDirectory.resolve("kracter-manifest.json"), manifestJson(), StandardCharsets.UTF_8);
        try { glyphs.save(manifestFile); } catch (IOException exception) { logger.warning("Manifesto de glifos não salvo: " + exception.getMessage()); }
        return exportDirectory;
    }

    private void writeFonts(Path fontDirectory) throws IOException {
        Map<String, List<GlyphRegistration>> byFont = new LinkedHashMap<>();
        glyphs.all().values().forEach(glyph -> byFont.computeIfAbsent(fontPath(glyph.font()), ignored -> new ArrayList<>()).add(glyph));
        for (Map.Entry<String, List<GlyphRegistration>> entry : byFont.entrySet()) {
            StringBuilder json = new StringBuilder("{\n  \"providers\": [\n");
            for (int i = 0; i < entry.getValue().size(); i++) {
                GlyphRegistration glyph = entry.getValue().get(i);
                json.append("    {\"type\":\"bitmap\",\"file\":\"").append(jsonEscape(textureRef(glyph.texture())))
                        .append("\",\"ascent\":").append(glyph.ascent()).append(",\"height\":").append(glyph.height())
                        .append(",\"chars\":[\"").append(jsonEscape(glyph.character())).append("\"]}")
                        .append(i + 1 == entry.getValue().size() ? "\n" : ",\n");
            }
            json.append("  ]\n}\n");
            Files.writeString(fontDirectory.resolve(entry.getKey() + ".json"), json, StandardCharsets.UTF_8);
        }
    }

    private void copyConfiguredTextures(Path target) throws IOException {
        for (String configured : textures.values()) {
            Path source = Path.of(configured);
            if (!source.isAbsolute()) for (Path root : externalRoots) if (Files.isRegularFile(root.resolve(configured))) { source = root.resolve(configured); break; }
            if (!Files.isRegularFile(source)) continue;
            Path destination = target.resolve(stripTexturePrefix(configured)).normalize();
            if (!destination.startsWith(target)) continue;
            Files.createDirectories(destination.getParent());
            Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void validateLayers(List<CanvasLayer> layers, List<String> errors, List<String> warnings) {
        for (CanvasLayer layer : layers) {
            if ((layer.type() == CanvasComponentType.TEXTURE || layer.type() == CanvasComponentType.ICON) && layer.texture().isBlank()) warnings.add("Camada gráfica sem textura: " + layer.id());
            if (!layer.texture().isBlank() && !resourceExists(layer.texture())) warnings.add("Textura referenciada não encontrada: " + layer.texture());
            validateLayers(layer.children(), errors, warnings);
        }
    }

    private boolean resourceExists(String path) {
        String local = stripTexturePrefix(path);
        for (Path root : externalRoots) if (Files.isRegularFile(root.resolve(local))) return true;
        for (String configured : textures.values()) {
            if (configured.equals(path) && Files.isRegularFile(Path.of(configured))) return true;
        }
        return false;
    }
    private String stripTexturePrefix(String value) { return value.replaceFirst("^[a-z0-9_.-]+:", "").replaceFirst("^textures/", "") + (value.endsWith(".png") ? "" : ".png"); }
    private String textureRef(String value) { return namespace + ":" + stripTexturePrefix(value).replaceFirst("\\.png$", ""); }
    private String fontPath(String font) { return font.replaceFirst("^[a-z0-9_.-]+:", "").replaceFirst("^font/", "").replaceFirst("\\.json$", ""); }
    private String manifestJson() { return "{\n  \"namespace\": \"" + namespace + "\",\n  \"required\": " + required + ",\n  \"fallbackRenderer\": \"" + fallbackRenderer + "\",\n  \"glyphs\": " + glyphs.all().size() + "\n}\n"; }
    private String jsonEscape(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n"); }
    private int number(Object value, int fallback) { return value instanceof Number number ? number.intValue() : fallback; }
    private String normalizeNamespace(String value) { return value == null || value.isBlank() ? "karacter" : value.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_.-]", "-"); }
    public synchronized GlyphRegistry glyphs() { return glyphs; }
    public synchronized String namespace() { return namespace; }
    public synchronized String fallbackRenderer() { return fallbackRenderer; }
    public synchronized boolean required() { return required; }
    public synchronized Path exportDirectory() { return exportDirectory; }
}
