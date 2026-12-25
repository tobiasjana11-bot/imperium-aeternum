package com.imperium.aeternum.entity;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * All 10 historical Roman-era diplomatic factions (+ Arena gladiators) in IMPERIUM: AETERNUM.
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

    /**
     * Arena gladiators & beasts are dedicated combat encounters and never participate in Foedus diplomacy.
     */
    public boolean isAlwaysHostileArena() {
        return this == ARENA;
    }

    /**
     * Historical geopolitical rivals whose standing improves (+6) when a player fights this faction.
     */
    public Set<Faction> getRivals() {
        return switch (this) {
            case SPQR -> Collections.unmodifiableSet(EnumSet.of(CARTHAGE, GERMANIA, GALLIA_CELTS, PARTHIA, DACIA, ROMAN_REBELS));
            case CARTHAGE -> Collections.unmodifiableSet(EnumSet.of(SPQR, HELLAS, NUMIDIA));
            case GERMANIA -> Collections.unmodifiableSet(EnumSet.of(SPQR, GALLIA_CELTS));
            case GALLIA_CELTS -> Collections.unmodifiableSet(EnumSet.of(SPQR, GERMANIA));
            case PARTHIA -> Collections.unmodifiableSet(EnumSet.of(SPQR, HELLAS, EGYPT));
            case EGYPT -> Collections.unmodifiableSet(EnumSet.of(PARTHIA, ROMAN_REBELS));
            case HELLAS -> Collections.unmodifiableSet(EnumSet.of(PARTHIA, CARTHAGE));
            case DACIA -> Collections.unmodifiableSet(EnumSet.of(SPQR));
            case ROMAN_REBELS -> Collections.unmodifiableSet(EnumSet.of(SPQR, EGYPT));
            case NUMIDIA -> Collections.unmodifiableSet(EnumSet.of(CARTHAGE));
            case ARENA -> Collections.emptySet();
        };
    }

    public boolean isRivalOf(Faction other) {
        return other != null && getRivals().contains(other);
    }

    public boolean isHostileTo(Faction other) {
        if (other == null || this == other) return false;
        if (this == ARENA || other == ARENA) return true;
        if (this == ROMAN_REBELS || other == ROMAN_REBELS) return true;
        if (this.isRivalOf(other) || other.isRivalOf(this)) return true;
        if (this == SPQR && !other.friendlyToPlayerByDefault) return true;
        if (!this.friendlyToPlayerByDefault && other == SPQR) return true;
        return false;
    }

    public static Faction byName(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String norm = raw.trim().toUpperCase(Locale.ROOT);
        for (Faction f : values()) {
            if (f.name().equals(norm)) return f;
        }
        return null;
    }
}

