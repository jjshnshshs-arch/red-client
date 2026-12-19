package dev.redclient.module;

public enum Tab {
    MOVEMENT("Movement"),
    BASE_FIND("Base Find"),
    ESP("ESP"),
    UI("UI");

    public final String label;

    Tab(String label) {
        this.label = label;
    }
}
