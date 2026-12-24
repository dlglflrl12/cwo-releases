package dev.cwoclient.module;

public enum Category {
    HUD("HUD"),
    VISUAL("Visual"),
    PVP("PvP"),
    UTILITY("Utility"),
    CLIENT("Client");

    public final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }
}
