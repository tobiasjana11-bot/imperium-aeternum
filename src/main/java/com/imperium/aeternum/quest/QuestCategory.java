package com.imperium.aeternum.quest;

/**
 * World-of-Warcraft-inspired Quest categories with iconic visual markers.
 */
public enum QuestCategory {
    CAMPAIGN("Kampagne", "!", 0xFFFFD24A),
    SIDE("Nebenquests", "!", 0xFFD9E1E8),
    REPEATABLE("Aufträge", "!", 0xFF5CC8FF);

    public final String displayName;
    public final String marker;
    public final int color;

    QuestCategory(String displayName, String marker, int color) {
        this.displayName = displayName;
        this.marker = marker;
        this.color = color;
    }
}
