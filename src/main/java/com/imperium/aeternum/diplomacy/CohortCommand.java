package com.imperium.aeternum.diplomacy;

import java.util.Locale;

/**
 * Tactical Contubernium cohort orders issued by a Roman commander to recruited warriors.
 * Pure Java enum so JUnit 5 tests can verify command rotation without Minecraft bootstrap.
 */
public enum CohortCommand {
    SEQUERE("Sequere!", "Folgen in Formation", "+20% Marschtempo auf Stein/Travertin"),
    CONSISTE("Consiste!", "Stellung halten", "Hält und verteidigt die aktuelle Wachposition"),
    TESTUDO("Testudo!", "Schildkröten-Formation", "Enger Schildwall (<3.5m): Resistenz III & 80%+ Projektil-Abwehr"),
    PILA_MITTITE("Pila Mittite!", "Speersalve feuern!", "Koordinierte Fernkampf-Salve im 20m-Radius (6s Cooldown -> Sequere)");

    public final String latinTitle;
    public final String germanTitle;
    public final String tacticalSummary;

    CohortCommand(String latinTitle, String germanTitle, String tacticalSummary) {
        this.latinTitle = latinTitle;
        this.germanTitle = germanTitle;
        this.tacticalSummary = tacticalSummary;
    }

    /**
     * Rotates through the 4 tactical Contubernium commands:
     * SEQUERE -> CONSISTE -> TESTUDO -> PILA_MITTITE -> SEQUERE.
     */
    public CohortCommand next() {
        CohortCommand[] all = values();
        return all[(this.ordinal() + 1) % all.length];
    }

    public static CohortCommand byNameOrDefault(String raw, CohortCommand fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        String norm = raw.trim().toUpperCase(Locale.ROOT);
        for (CohortCommand cmd : values()) {
            if (cmd.name().equals(norm)) return cmd;
        }
        return fallback;
    }
}
