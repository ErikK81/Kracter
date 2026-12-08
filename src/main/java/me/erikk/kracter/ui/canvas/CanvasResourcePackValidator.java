package me.erikk.kracter.ui.canvas;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Validates references without modifying another plugin's Resource Pack. */
public final class CanvasResourcePackValidator {

    private CanvasResourcePackValidator() {
    }

    public static Validation validate(Path packRoot, String namespace, Iterable<CanvasDefinition> canvases) {
        List<String> errors = new ArrayList<>();
        if (packRoot == null || !Files.isDirectory(packRoot)) {
            errors.add("Diretório do Resource Pack não existe: " + packRoot);
            return new Validation(errors);
        }
        String normalizedNamespace = namespace == null || namespace.isBlank() ? "karacter" : namespace;
        Path namespaceRoot = packRoot.resolve("assets").resolve(normalizedNamespace);
        if (!Files.isDirectory(namespaceRoot)) {
            errors.add("Namespace ausente: assets/" + normalizedNamespace);
        }
        for (CanvasDefinition canvas : canvases) {
            for (CanvasLayer layer : canvas.layers()) {
                validateLayer(namespaceRoot, normalizedNamespace, layer, errors);
            }
        }
        return new Validation(errors);
    }

    private static void validateLayer(Path namespaceRoot, String namespace, CanvasLayer layer, List<String> errors) {
        if ((layer.type() == CanvasComponentType.TEXTURE || layer.type() == CanvasComponentType.ICON)
                && !layer.texture().isBlank()) {
            NamespacedPath texture = NamespacedPath.parse(layer.texture(), namespace, "textures", ".png");
            if (texture != null && !Files.isRegularFile(namespaceRoot.resolve(texture.path()))) {
                errors.add("Textura ausente para " + layer.id() + ": " + texture.path());
            }
        }
        if (!layer.font().isBlank()) {
            NamespacedPath font = NamespacedPath.parse(layer.font(), namespace, "font", ".json");
            if (font != null && !Files.isRegularFile(namespaceRoot.resolve(font.path()))) {
                errors.add("Fonte ausente para " + layer.id() + ": " + font.path());
            }
        }
        for (CanvasLayer child : layer.children()) {
            validateLayer(namespaceRoot, namespace, child, errors);
        }
    }

    public record Validation(List<String> errors) {
        public Validation {
            errors = List.copyOf(errors);
        }

        public boolean valid() {
            return errors.isEmpty();
        }
    }

    private record NamespacedPath(String path) {
        private static NamespacedPath parse(String raw, String defaultNamespace, String directory, String extension) {
            String value = raw.trim();
            int separator = value.indexOf(':');
            String namespace = separator < 0 ? defaultNamespace : value.substring(0, separator);
            String path = separator < 0 ? value : value.substring(separator + 1);
            if (!namespace.equals(defaultNamespace) || path.isBlank() || path.contains("..")) return null;
            return new NamespacedPath(directory + "/" + path + extension);
        }
    }
}
