package me.refrizor.help;

public class HelpItem {
    private final String argLabel;
    private final String description;

    public HelpItem(String argLabel, String description) {
        this.argLabel = argLabel;
        this.description = description;
    }

    public String getArgLabel() {
        return argLabel;
    }

    public String getDescription() {
        return description;
    }
}
