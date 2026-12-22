package com.imperium.aeternum.talent;

import java.util.List;

/**
 * Defines all 18 unlockable talent nodes across the 3 branches of the Cursus Honorum:
 * VIA MARTIS (Legionary Combat), VIA ARENAE (Gladiator Agility), VIA IMPERII (Economy & Leadership).
 */
public enum TalentNode {
    // --- VIA MARTIS (Legionär & Kriegskunst) ---
    MARTIS_IRON_DISCIPLINE("martis_iron_discipline", Branch.VIA_MARTIS, 0, "Eiserne Disziplin", "+2 Maximale Herzen", 1, null),
    MARTIS_GLADIUS_MASTERY("martis_gladius_mastery", Branch.VIA_MARTIS, 1, "Gladius-Meisterschaft", "+1.5 Nahkampfschaden", 1, "martis_iron_discipline"),
    MARTIS_TESTUDO_WALL("martis_testudo_wall", Branch.VIA_MARTIS, 2, "Testudo-Schildwall", "+2 Rüstung & Rückstoßresistenz", 1, "martis_gladius_mastery"),
    MARTIS_PILUM_BREAKER("martis_pilum_breaker", Branch.VIA_MARTIS, 3, "Pilum-Rüstungsbrecher", "+2.0 Nahkampf- & Wurfschaden", 2, "martis_testudo_wall"),
    MARTIS_WAR_CRY("martis_war_cry", Branch.VIA_MARTIS, 4, "Schlachtruf der Legion", "+10% Angriffsgeschwindigkeit", 2, "martis_pilum_breaker"),
    MARTIS_LEGATUS_MIGHT("martis_legatus_might", Branch.VIA_MARTIS, 5, "Macht des Legaten", "+4 Maximale Herzen & +3 Schaden", 3, "martis_war_cry"),

    // --- VIA ARENAE (Gladiator & Agilität) ---
    ARENAE_SAND_RUNNER("arenae_sand_runner", Branch.VIA_ARENAE, 0, "Sandläufer", "+8% Bewegungsgeschwindigkeit", 1, null),
    ARENAE_NET_MASTER("arenae_net_master", Branch.VIA_ARENAE, 1, "Netz-Meister", "+10% Angriffsgeschwindigkeit", 1, "arenae_sand_runner"),
    ARENAE_BLOODTHIRST("arenae_bloodthirst", Branch.VIA_ARENAE, 2, "Blutdurst der Arena", "Heilt 2 HP bei jedem Kill", 1, "arenae_net_master"),
    ARENAE_CRITICAL_LUNGE("arenae_critical_lunge", Branch.VIA_ARENAE, 3, "Kritischer Ausfallschritt", "+2.5 Angriffsschaden", 2, "arenae_bloodthirst"),
    ARENAE_CROWD_FAVORITE("arenae_crowd_favorite", Branch.VIA_ARENAE, 4, "Publikumsliebling", "+25% Bonus-Gloria-XP in Kämpfen", 2, "arenae_critical_lunge"),
    ARENAE_PRIMUS_PALUS("arenae_primus_palus", Branch.VIA_ARENAE, 5, "Primus Palus", "+15% Tempo & +4 Schaden", 3, "arenae_crowd_favorite"),

    // --- VIA IMPERII (Wirtschaft, Bau & Führung) ---
    IMPERII_ARCHITECT("imperii_architect", Branch.VIA_IMPERII, 0, "Römischer Architekt", "+20% Abbaugeschwindigkeit", 1, null),
    IMPERII_DENARIUS_BLESSING("imperii_denarius_blessing", Branch.VIA_IMPERII, 1, "Denar-Segen", "+1 Glück & Extra-Münz-Drops", 1, "imperii_architect"),
    IMPERII_FEAST_MASTER("imperii_feast_master", Branch.VIA_IMPERII, 2, "Festmahl-Meister", "+2 Maximale Herzen", 1, "imperii_denarius_blessing"),
    IMPERII_SENATE_FAVOR("imperii_senate_favor", Branch.VIA_IMPERII, 3, "Gunst des Senats", "+2 Rüstung & +1 Glück", 2, "imperii_feast_master"),
    IMPERII_COMMANDER_AURA("imperii_commander_aura", Branch.VIA_IMPERII, 4, "Feldherrn-Aura", "+2 Schaden & +2 Rüstung", 2, "imperii_senate_favor"),
    IMPERII_IMPERATOR("imperii_imperator", Branch.VIA_IMPERII, 5, "Imperator Aeternus", "+6 Maximale Herzen & +4 Rüstung", 3, "imperii_commander_aura");

    public enum Branch {
        VIA_MARTIS("Via Martis", 0xB8282C),
        VIA_ARENAE("Via Arenae", 0xD49B2A),
        VIA_IMPERII("Via Imperii", 0x3A74B8);

        public final String displayName;
        public final int color;

        Branch(String displayName, int color) {
            this.displayName = displayName;
            this.color = color;
        }
    }

    public final String id;
    public final Branch branch;
    public final int tier;
    public final String title;
    public final String description;
    public final int cost;
    public final String prerequisiteId;

    TalentNode(String id, Branch branch, int tier, String title, String description, int cost, String prerequisiteId) {
        this.id = id;
        this.branch = branch;
        this.tier = tier;
        this.title = title;
        this.description = description;
        this.cost = cost;
        this.prerequisiteId = prerequisiteId;
    }

    public static TalentNode byId(String id) {
        for (TalentNode node : values()) {
            if (node.id.equals(id)) return node;
        }
        return null;
    }

    public static List<TalentNode> byBranch(Branch branch) {
        return List.of(values()).stream().filter(n -> n.branch == branch).toList();
    }
}
