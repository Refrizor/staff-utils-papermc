package me.refrizor.help;

public class HelpItem {
    String argLabel;
    String description;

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
