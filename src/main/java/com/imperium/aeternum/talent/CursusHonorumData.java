package com.imperium.aeternum.talent;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Pure data model for a player's Cursus Honorum progression (Gloria XP, Rank, Talent Points, Unlocked Nodes).
 * Unit-tested independently of Minecraft runtime.
 */
public class CursusHonorumData {
    public enum RomanRank {
        TIRO("Tiro (Rekrut)", 0),
        MILES("Miles (Legionär)", 100),
        OPTIO("Optio (Unteroffizier)", 300),
        CENTURIO("Centurio", 650),
        TRIBUNUS("Tribunus Militum", 1200),
        LEGATUS("Legatus Legionis", 2000),
        IMPERATOR("Imperator Aeternus", 3500);

        public final String title;
        public final int requiredGloria;

        RomanRank(String title, int requiredGloria) {
            this.title = title;
            this.requiredGloria = requiredGloria;
        }

        public static RomanRank forGloria(int gloria) {
            RomanRank current = TIRO;
            for (RomanRank rank : values()) {
                if (gloria >= rank.requiredGloria) {
                    current = rank;
                }
            }
            return current;
        }
    }

    private int gloria = 0;
    private int spentPoints = 0;
    private final Set<String> unlockedTalents = new HashSet<>();

    public int getGloria() {
        return gloria;
    }

    public void setGloria(int gloria) {
        this.gloria = Math.max(0, gloria);
    }

    public int addGloria(int amount) {
        int mult = unlockedTalents.contains(TalentNode.ARENAE_CROWD_FAVORITE.id) ? 125 : 100;
        int gained = Math.max(0, (amount * mult) / 100);
        this.gloria += gained;
        return gained;
    }

    public RomanRank getRank() {
        return RomanRank.forGloria(gloria);
    }

    /** Players start with 1 talent point + 1 point per 100 Gloria XP. */
    public int getTotalEarnedPoints() {
        return 1 + (gloria / 100);
    }

    public int getAvailablePoints() {
        return Math.max(0, getTotalEarnedPoints() - spentPoints);
    }

    public int getSpentPoints() {
        return spentPoints;
    }

    public void setSpentPoints(int spentPoints) {
        this.spentPoints = Math.max(0, spentPoints);
    }

    public Set<String> getUnlockedTalents() {
        return Collections.unmodifiableSet(unlockedTalents);
    }

    public boolean hasTalent(TalentNode node) {
        return unlockedTalents.contains(node.id);
    }

    public boolean canUnlock(TalentNode node) {
        if (node == null || unlockedTalents.contains(node.id)) return false;
        if (getAvailablePoints() < node.cost) return false;
        if (node.prerequisiteId != null && !unlockedTalents.contains(node.prerequisiteId)) return false;
        return true;
    }

    public boolean unlock(TalentNode node) {
        if (!canUnlock(node)) return false;
        unlockedTalents.add(node.id);
        spentPoints += node.cost;
        return true;
    }

    public void loadUnlocked(Set<String> ids) {
        unlockedTalents.clear();
        unlockedTalents.addAll(ids);
    }

    public double getBonusHealth() {
        double hp = 0;
        if (hasTalent(TalentNode.MARTIS_IRON_DISCIPLINE)) hp += 4.0;
        if (hasTalent(TalentNode.MARTIS_LEGATUS_MIGHT)) hp += 8.0;
        if (hasTalent(TalentNode.IMPERII_FEAST_MASTER)) hp += 4.0;
        if (hasTalent(TalentNode.IMPERII_IMPERATOR)) hp += 12.0;
        return hp;
    }

    public double getBonusAttackDamage() {
        double dmg = 0;
        if (hasTalent(TalentNode.MARTIS_GLADIUS_MASTERY)) dmg += 1.5;
        if (hasTalent(TalentNode.MARTIS_PILUM_BREAKER)) dmg += 2.0;
        if (hasTalent(TalentNode.MARTIS_LEGATUS_MIGHT)) dmg += 3.0;
        if (hasTalent(TalentNode.ARENAE_CRITICAL_LUNGE)) dmg += 2.5;
        if (hasTalent(TalentNode.ARENAE_PRIMUS_PALUS)) dmg += 4.0;
        if (hasTalent(TalentNode.IMPERII_COMMANDER_AURA)) dmg += 2.0;
        return dmg;
    }

    public double getBonusArmor() {
        double armor = 0;
        if (hasTalent(TalentNode.MARTIS_TESTUDO_WALL)) armor += 2.0;
        if (hasTalent(TalentNode.IMPERII_SENATE_FAVOR)) armor += 2.0;
        if (hasTalent(TalentNode.IMPERII_COMMANDER_AURA)) armor += 2.0;
        if (hasTalent(TalentNode.IMPERII_IMPERATOR)) armor += 4.0;
        return armor;
    }

    public double getBonusSpeedRatio() {
        double spd = 0;
        if (hasTalent(TalentNode.ARENAE_SAND_RUNNER)) spd += 0.08;
        if (hasTalent(TalentNode.ARENAE_PRIMUS_PALUS)) spd += 0.15;
        return spd;
    }

    public double getBonusAttackSpeedRatio() {
        double aspd = 0;
        if (hasTalent(TalentNode.MARTIS_WAR_CRY)) aspd += 0.10;
        if (hasTalent(TalentNode.ARENAE_NET_MASTER)) aspd += 0.10;
        return aspd;
    }

    public double getBonusBlockBreakSpeedRatio() {
        double breakSpd = 0;
        if (hasTalent(TalentNode.IMPERII_ARCHITECT)) breakSpd += 0.20;
        return breakSpd;
    }

    public double getBonusLuck() {
        double luck = 0;
        if (hasTalent(TalentNode.IMPERII_DENARIUS_BLESSING)) luck += 1.0;
        if (hasTalent(TalentNode.IMPERII_SENATE_FAVOR)) luck += 1.0;
        return luck;
    }

    public double getBonusKnockbackResistance() {
        double kb = 0;
        if (hasTalent(TalentNode.MARTIS_TESTUDO_WALL)) kb += 0.35;
        return kb;
    }

    public float getBonusCoinChance() {
        if (!hasTalent(TalentNode.IMPERII_DENARIUS_BLESSING)) return 0.0f;
        return hasTalent(TalentNode.IMPERII_SENATE_FAVOR) ? 0.60f : 0.45f;
    }

    /**
     * Refunds all spent talent points and clears unlocked nodes while preserving Gloria XP and RomanRank.
     *
     * @return number of refunded talent points
     */
    public int resetTalents() {
        int refunded = this.spentPoints;
        this.unlockedTalents.clear();
        this.spentPoints = 0;
        return refunded;
    }
}

