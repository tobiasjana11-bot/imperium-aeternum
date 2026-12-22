package com.imperium.aeternum.entity;

/**
 * All 10 historical Roman-era factions in IMPERIUM: AETERNUM.
 */
public enum Faction {
    SPQR("SPQR (Römisches Reich)", true),
    CARTHAGE("Karthago (Punisches Reich)", false),
    GERMANIA("Germania Magna", false),
    GALLIA_CELTS("Gallia & Kelten", false),
    PARTHIA("Parther & Sassaniden", false),
    EGYPT("Ptolemäisches Ägypten", false),
    HELLAS("Hellas / Magna Graecia", false),
    DACIA("Dacia (Daker)", false),
    ROMAN_REBELS("Römische Bürgerkriegs-Rebellen", false),
    NUMIDIA("Numidien", false),
    ARENA("Amphitheater-Gladiatoren", false);

    public final String displayName;
    public final boolean friendlyToPlayerByDefault;

    Faction(String displayName, boolean friendlyToPlayerByDefault) {
        this.displayName = displayName;
        this.friendlyToPlayerByDefault = friendlyToPlayerByDefault;
    }

    public boolean isHostileTo(Faction other) {
        if (this == other) return false;
        if (this == ARENA || other == ARENA) return true;
        if (this == ROMAN_REBELS || other == ROMAN_REBELS) return true;
        if (this == SPQR && !other.friendlyToPlayerByDefault) return true;
        if (!this.friendlyToPlayerByDefault && other == SPQR) return true;
        return false;
    }
}
