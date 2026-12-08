package me.erikk.kracter.creation;

import me.erikk.kracter.config.LanguageManager;

public enum CreationStage {
    RACE("race", "Raça"),
    HEIGHT("height", "Altura"),
    ATTRIBUTES("attributes", "Atributos"),
    EQUIPMENT("equipment", "Equipamentos iniciais"),
    INDIVIDUALITIES("individualities", "Individualidades"),
    IDENTITY("identity", "Identidade e confirmação");

    private final String languageKey;
    private final String displayName;

    CreationStage(String languageKey, String displayName) {
        this.languageKey = languageKey;
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public String displayName(LanguageManager language) {
        return language.text("stages." + languageKey, displayName);
    }
}
