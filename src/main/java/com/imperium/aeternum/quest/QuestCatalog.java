package com.imperium.aeternum.quest;

import com.imperium.aeternum.quest.QuestDefinition.RewardItem;

import java.util.*;

/**
 * Complete catalog of 20 WoW-inspired quests:
 * - 10-chapter Tutorial & Story Campaign (Gold [!]) guiding players through every mod feature
 * - 6 Exploration, Diplomacy & Culture Side Quests (Silver [!])
 * - 4 Repeatable Daily Contracts & Bounties (Blue [!])
 */
public final class QuestCatalog {
    private static final List<QuestDefinition> ALL = List.of(
            // ================= 10-CHAPTER TUTORIAL CAMPAIGN =================
            new QuestDefinition(
                    "camp_01_call_of_rome", QuestCategory.CAMPAIGN,
                    "Kapitel I: Ruf der Ewigen Stadt",
                    "Der Senat ruft nach einem neuen Legaten. Studiere die Schriften Roms und mache dich bereit für deine Reise in die Antike.",
                    "Drücke [L] für die Tabula Missionum oder öffne den Codex Imperii mit Rechtsklick.",
                    "Codex Imperii oder Quest-Log [L] öffnen",
                    QuestObjectiveType.OPEN_QUEST_OR_CODEX, "", 1,
                    50, "SPQR", 10,
                    List.of(new RewardItem("imperium:coin_denarius", 8, "Denarii"),
                            new RewardItem("imperium:gladius", 1, "Gladius"),
                            new RewardItem("imperium:panis_quadratus", 4, "Panis Quadratus")),
                    null, "camp_02_stone_of_empire"
            ),
            new QuestDefinition(
                    "camp_02_stone_of_empire", QuestCategory.CAMPAIGN,
                    "Kapitel II: Stein des Imperiums",
                    "Auf Travertin ruhen die Triumphbögen und Kolosseen Roms. Beschaffe den edlen Kalkstein für dein Portal in die Vergangenheit.",
                    "Stelle 4x Travertin aus Sandstein + Calcit her oder finde ihn in verfallenen Overworld-Bögen.",
                    "Travertin sammeln",
                    QuestObjectiveType.COLLECT_ITEM, "imperium:travertine", 4,
                    75, "SPQR", 10,
                    List.of(new RewardItem("imperium:ignis_vestae", 1, "Ignis Vestae"),
                            new RewardItem("imperium:travertine_bricks", 8, "Travertin-Ziegel")),
                    "camp_01_call_of_rome", "camp_03_arcus_temporis"
            ),
            new QuestDefinition(
                    "camp_03_arcus_temporis", QuestCategory.CAMPAIGN,
                    "Kapitel III: Arcus Temporis",
                    "Mit dem Heiligen Feuer der Vesta öffnet sich das Tor nach Antiquitas — einer Welt aus 13 Biomen und 10 antiken Großmächten.",
                    "Platziere Travertin und klicke mit Ignis Vestae darauf (oder Schleichen + Rechtsklick / Befehl /imperium dimension).",
                    "Dimension Antiquitas betreten",
                    QuestObjectiveType.ENTER_ANTIQUITAS, "", 1,
                    100, null, 0,
                    List.of(new RewardItem("imperium:scutum", 1, "Scutum-Schild"),
                            new RewardItem("imperium:pilum", 16, "Pila"),
                            new RewardItem("imperium:coin_aureus", 1, "Aureus")),
                    "camp_02_stone_of_empire", "camp_04_armor_of_legion"
            ),
            new QuestDefinition(
                    "camp_04_armor_of_legion", QuestCategory.CAMPAIGN,
                    "Kapitel IV: Rüstung der Legion",
                    "Zwölf historische Rüstungssets warten in den Schmieden — alle frei einfärbbar und mit 12 Armor-Trim-Materialien verzierbar.",
                    "Schmiede oder trage ein beliebiges Teil einer antiken Rüstung (z. B. Lorica Segmentata oder Hamata).",
                    "Antike Rüstung besitzen oder anlegen",
                    QuestObjectiveType.EQUIP_OR_HOLD_ANCIENT_ARMOR, "", 1,
                    100, null, 0,
                    List.of(new RewardItem("imperium:orichalcum_ingot", 2, "Orichalcum-Barren"),
                            new RewardItem("imperium:tyrian_purple", 2, "Tyrer Purpur")),
                    "camp_03_arcus_temporis", "camp_05_cursus_honorum"
            ),
            new QuestDefinition(
                    "camp_05_cursus_honorum", QuestCategory.CAMPAIGN,
                    "Kapitel V: Cursus Honorum",
                    "Deine gesammelte Gloria öffnet dir die Pfade des Krieges, der Arena und des Senats. Wähle deine erste Berufung!",
                    "Drücke [K], wähle eines der 18 Talente in Via Martis, Via Arenae oder Via Imperii und schalte es frei.",
                    "Erstes Talent im Cursus Honorum [K] freischalten",
                    QuestObjectiveType.UNLOCK_TALENT, "", 1,
                    100, "SPQR", 10,
                    List.of(new RewardItem("imperium:tabula_honorum", 1, "Tabula Honorum"),
                            new RewardItem("imperium:coin_denarius", 12, "Denarii")),
                    "camp_04_armor_of_legion", "camp_06_foedus_cohort"
            ),
            new QuestDefinition(
                    "camp_06_foedus_cohort", QuestCategory.CAMPAIGN,
                    "Kapitel VI: Foedus & Contubernium",
                    "Kein Feldherr kämpft allein! Die Völker der Antike empfangen dich zunächst neutral — heuere treue Krieger an und befehlige sie.",
                    "Rechtsklick mit 4 Denaren (oder 1 Aureus) auf einen neutralen Krieger, dann drücke [R] für Kohorten-Befehle!",
                    "Krieger rekrutieren oder Kohorten-Befehl [R] geben",
                    QuestObjectiveType.RECRUIT_OR_COMMAND_COHORT, "", 1,
                    150, "SPQR", 15,
                    List.of(new RewardItem("imperium:aquila_standard", 1, "Aquila-Standarte"),
                            new RewardItem("imperium:coin_aureus", 2, "Aurei")),
                    "camp_05_cursus_honorum", "camp_07_living_antiquity"
            ),
            new QuestDefinition(
                    "camp_07_living_antiquity", QuestCategory.CAMPAIGN,
                    "Kapitel VII: Wein, Öl & Thermen",
                    "Die Stärke Roms liegt nicht nur im Schwert, sondern in Aquädukten, Weinbergen, edlem Falerner und heißen Hypokaust-Thermen.",
                    "Keltere Trauben/Oliven an einer Culina Press, fülle eine Vintage Amphora oder bade über einem beheizten Hypokaust-Boden.",
                    "Antike Kulinarik, Weinreifung oder Therme nutzen",
                    QuestObjectiveType.USE_LIVING_ANTIQUITY, "", 1,
                    125, null, 0,
                    List.of(new RewardItem("imperium:falernian_wine", 3, "Falerner Wein"),
                            new RewardItem("imperium:aqueduct_channel", 4, "Aquädukt-Rinnen"),
                            new RewardItem("imperium:hypocaust_block", 1, "Hypokaust-Boden")),
                    "camp_06_foedus_cohort", "camp_08_chariot_and_beasts"
            ),
            new QuestDefinition(
                    "camp_08_chariot_and_beasts", QuestCategory.CAMPAIGN,
                    "Kapitel VIII: Streitwagen & Bestien",
                    "Erobere die Straßen mit einer bronzenen Quadriga oder gewinne mit Datteln das Vertrauen eines mächtigen Kriegselefanten!",
                    "Baue/fahre eine Römische Quadriga (quadriga_chariot) oder zähme einen wilden Kriegselefanten mit Datteln.",
                    "Quadriga fahren/besitzen oder Kriegselefanten zähmen",
                    QuestObjectiveType.RIDE_OR_CRAFT_MOUNT, "", 1,
                    150, "NUMIDIA", 15,
                    List.of(new RewardItem("imperium:quadriga_chariot", 1, "Römische Quadriga"),
                            new RewardItem("imperium:dates", 16, "Datteln"),
                            new RewardItem("imperium:coin_aureus", 2, "Aurei")),
                    "camp_07_living_antiquity", "camp_09_blood_and_sand"
            ),
            new QuestDefinition(
                    "camp_09_blood_and_sand", QuestCategory.CAMPAIGN,
                    "Kapitel IX: Blut und Sand",
                    "Die Menge tobt! Errichte dein eigenes Kolosseum und stelle dich dem ungeschlagenen Arena-Champion Maximus, Primus Palus.",
                    "Platziere die Ara Arenae, Schleichen+Rechtsklick baut das Kolosseum. Starte Bronze/Silber-Edikt und besiege Welle 5!",
                    "Maximus, Primus Palus im Kolosseum besiegen",
                    QuestObjectiveType.KILL_ENTITY, "imperium:primus_palus", 1,
                    250, "SPQR", 20,
                    List.of(new RewardItem("imperium:edict_gold", 1, "Gold-Edikt"),
                            new RewardItem("imperium:primus_palus_gladius", 1, "Gladius des Primus Palus"),
                            new RewardItem("imperium:coin_aureus", 4, "Aurei")),
                    "camp_08_chariot_and_beasts", "camp_10_hannibal_ad_portas"
            ),
            new QuestDefinition(
                    "camp_10_hannibal_ad_portas", QuestCategory.CAMPAIGN,
                    "Kapitel X: Hannibal ad Portas!",
                    "Die ultimative Prüfung des Imperiums: Aktiviere das Gold-Edikt und bezwinge Hannibals gepanzerten 3D-Kriegselefanten!",
                    "Nutze das Gold-Edikt an der Ara Arenae, weiche den Boden-Telegraphen aus und bezwinge den Kriegselefanten in Welle 5!",
                    "Hannibals Kriegselefanten besiegen",
                    QuestObjectiveType.KILL_ENTITY, "imperium:war_elephant", 1,
                    500, "SPQR", 35,
                    List.of(new RewardItem("imperium:corona_aurea", 1, "Corona Aurea"),
                            new RewardItem("imperium:coin_aureus", 10, "Aurei"),
                            new RewardItem("imperium:orichalcum_ingot", 8, "Orichalcum-Barren")),
                    "camp_09_blood_and_sand", null
            ),

            // ================= 6 SIDE & EXPLORATION QUESTS =================
            new QuestDefinition(
                    "side_01_tabula_orbis", QuestCategory.SIDE,
                    "Kartograph des Imperiums",
                    "Öffne die Tabula Orbis [M] und lichte den Nebel des Krieges über drei verschiedenen historischen Regionen von Antiquitas.",
                    "Drücke [M] für deine entdeckbare WoW-Weltkarte und reise durch 3 verschiedene Biome in Antiquitas.",
                    "Historische Regionen auf der Karte [M] entdecken",
                    QuestObjectiveType.DISCOVER_REGIONS, "", 3,
                    160, null, 0,
                    List.of(new RewardItem("imperium:coin_aureus", 3, "Aurei"),
                            new RewardItem("imperium:baltic_amber", 2, "Baltischer Bernstein")),
                    null, null
            ),
            new QuestDefinition(
                    "side_02_pompeii_patron", QuestCategory.SIDE,
                    "Mäzen von Pompeji",
                    "Schmücke deine römische Villa mit authentischen Wandfresken und Opus-Tessellatum-Mosaiken.",
                    "Stelle ein Minecraft-Gemälde her oder halte es in der Hand — in 1.21.4 schaltet es alle 7 Pompeji-Fresken frei!",
                    "Gemälde / Römisches Fresko besitzen",
                    QuestObjectiveType.CRAFT_OR_HOLD_PAINTING, "", 1,
                    100, "HELLAS", 15,
                    List.of(new RewardItem("imperium:carrara_marble", 12, "Carrara-Marmor"),
                            new RewardItem("imperium:coin_denarius", 8, "Denarii")),
                    null, null
            ),
            new QuestDefinition(
                    "side_03_pilum_master", QuestCategory.SIDE,
                    "Meister des Pilums",
                    "Ein gezielter Pilum-Wurf durchbricht selbst die stärksten gegnerischen Schilde für fünf volle Sekunden.",
                    "Wirf 3x ein römisches Pilum oder eine germanische Francisca-Wurfaxt per Rechtsklick.",
                    "Pilum oder Francisca werfen",
                    QuestObjectiveType.THROW_PILUM, "", 3,
                    120, null, 0,
                    List.of(new RewardItem("imperium:pilum", 16, "Pila"),
                            new RewardItem("imperium:francisca", 8, "Franciscae")),
                    null, null
            ),
            new QuestDefinition(
                    "side_04_silk_and_purple", QuestCategory.SIDE,
                    "Handel des Mare Nostrum",
                    "Karthagos Purpurfärbereien und die Bernsteinstraßen des Nordens machen geschickte Händler unermesslich reich.",
                    "Finde oder erhandle Baltischen Bernstein oder Tyrer Purpur in Fraktions-Monumenten oder bei Villagern.",
                    "Tyrer Purpur oder Baltischen Bernstein sammeln",
                    QuestObjectiveType.COLLECT_ITEM, "imperium:tyrian_purple|imperium:baltic_amber", 2,
                    150, "CARTHAGE", 20,
                    List.of(new RewardItem("imperium:coin_aureus", 3, "Aurei"),
                            new RewardItem("imperium:mulsum", 4, "Mulsum")),
                    null, null
            ),
            new QuestDefinition(
                    "side_05_orichalcum_forge", QuestCategory.SIDE,
                    "Schmied des Orichalcum",
                    "Das legendäre Goldmetall der Antike glüht tief unter den Bergen. Verhütte es zu Barren für kaiserliche Rüstungen und Armor Trims.",
                    "Baue Orichalcum-Erz ab und schmelze 4 Orichalcum-Barren im Ofen oder Schmelzofen.",
                    "Orichalcum-Barren sammeln",
                    QuestObjectiveType.COLLECT_ITEM, "imperium:orichalcum_ingot", 4,
                    180, null, 0,
                    List.of(new RewardItem("imperium:praetorian_guard_helmet", 1, "Prätorianer-Helm"),
                            new RewardItem("imperium:coin_aureus", 2, "Aurei")),
                    null, null
            ),
            new QuestDefinition(
                    "side_06_testudo_wall", QuestCategory.SIDE,
                    "Schildkröten-Taktik",
                    "Die römische Testudo-Formation lässt feindliche Pfeilhagel wirkungslos abprallen.",
                    "Schleiche + Rechtsklick mit Scutum/Aspis/Punic Shield ODER stelle deine Kohorte per [R] auf TESTUDO.",
                    "Testudo-Formation aktivieren",
                    QuestObjectiveType.USE_TESTUDO, "", 1,
                    120, "SPQR", 15,
                    List.of(new RewardItem("imperium:roman_brazier", 2, "Römische Feuerschalen"),
                            new RewardItem("imperium:coin_denarius", 10, "Denarii")),
                    null, null
            ),

            // ================= 4 REPEATABLE DAILY CONTRACTS (BLUE [!]) =================
            new QuestDefinition(
                    "daily_01_legion_bounty", QuestCategory.REPEATABLE,
                    "Grenzpatrouille der Legion",
                    "Sichere die Grenzen der Provinzen gegen feindliche Plünderer und Arena-Kämpfer.",
                    "Besiege 8 beliebige Gegner. Nach Abholung jederzeit erneut annehmbar!",
                    "Gegner im Kampf besiegen",
                    QuestObjectiveType.KILL_ENTITY, "*", 8,
                    100, "SPQR", 10,
                    List.of(new RewardItem("imperium:coin_denarius", 12, "Denarii")),
                    null, null
            ),
            new QuestDefinition(
                    "daily_02_arena_champion", QuestCategory.REPEATABLE,
                    "Spektakel im Kolosseum",
                    "Das Volk verlangt Brot und Spiele! Bezwinge alle 5 Wellen eines beliebigen Gladiatoren-Edikts.",
                    "Gewinne eine komplette 5-Wellen-Arena an der Ara Arenae.",
                    "5-Wellen-Arena gewinnen",
                    QuestObjectiveType.WIN_ARENA, "", 1,
                    200, null, 0,
                    List.of(new RewardItem("imperium:coin_aureus", 3, "Aurei"),
                            new RewardItem("imperium:falernian_wine", 2, "Falerner Wein")),
                    null, null
            ),
            new QuestDefinition(
                    "daily_03_senate_vintage", QuestCategory.REPEATABLE,
                    "Weinlieferung für den Senat",
                    "Die Senatoren feiern ein Bankett und zahlen fürstlich für feinen Mulsum oder Falerner.",
                    "Halte 3x Mulsum oder Falerner Wein im Inventar und fordere die Belohnung ein.",
                    "Mulsum oder Falerner sammeln",
                    QuestObjectiveType.COLLECT_ITEM, "imperium:mulsum|imperium:falernian_wine", 3,
                    80, "SPQR", 15,
                    List.of(new RewardItem("imperium:coin_denarius", 14, "Denarii")),
                    null, null
            ),
            new QuestDefinition(
                    "daily_04_lion_hunt", QuestCategory.REPEATABLE,
                    "Bestien der Arena",
                    "Entflohene Atlas-Löwen streifen um die Arenen. Stelle dich den Raubtieren!",
                    "Besiege 3 vierbeinige Arena-Löwen (im Kolosseum ab Welle 2).",
                    "Arena-Löwen besiegen",
                    QuestObjectiveType.KILL_ENTITY, "imperium:arena_lion", 3,
                    120, null, 0,
                    List.of(new RewardItem("imperium:coin_aureus", 2, "Aurei")),
                    null, null
            )
    );

    private static final Map<String, QuestDefinition> BY_ID = new LinkedHashMap<>();

    static {
        for (QuestDefinition q : ALL) {
            BY_ID.put(q.id(), q);
        }
    }

    public static List<QuestDefinition> all() {
        return ALL;
    }

    public static List<QuestDefinition> byCategory(QuestCategory category) {
        return ALL.stream().filter(q -> q.category() == category).toList();
    }

    public static QuestDefinition byId(String id) {
        return BY_ID.get(id);
    }

    public static String starterCampaignId() {
        return "camp_01_call_of_rome";
    }
}
