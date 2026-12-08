package me.erikk.kracter.ui.input;

public enum UIInputAction {
    PREVIOUS("previous"),
    NEXT("next"),
    LEFT("left"),
    RIGHT("right"),
    SELECT("select"),
    CONFIRM("confirm"),
    BACK("back"),
    INCREASE("increase"),
    DECREASE("decrease"),
    RESET("reset");

    private final String configKey;

    UIInputAction(String configKey) {
        this.configKey = configKey;
    }

    public String configKey() {
        return configKey;
    }
}
