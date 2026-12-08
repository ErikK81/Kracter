package me.erikk.kracter.ui.resourcepack;

import java.util.List;

public record ResourcePackValidation(List<String> errors, List<String> warnings) {
    public ResourcePackValidation {
        errors = List.copyOf(errors == null ? List.of() : errors);
        warnings = List.copyOf(warnings == null ? List.of() : warnings);
    }
    public boolean valid() { return errors.isEmpty(); }
}
