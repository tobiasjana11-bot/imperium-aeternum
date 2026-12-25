package com.imperium.aeternum.diplomacy;

import com.imperium.aeternum.entity.Faction;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Pure Java POJO tracking a player's Foedus & Fama reputation (-100..+100) across all 10 historical
 * factions (default 0 = PEREGRINUS / NEUTRAL), while keeping Faction.ARENA permanently hostile.
 * Easily testable in JUnit 5 without Minecraft bootstrap.
 */
public class DiplomacyData {
    public static final int MIN_REPUTATION = -100;
    public static final int MAX_REPUTATION = 100;
    public static final int DEFAULT_REPUTATION = 0;
    public static final int HOSTILE_ACT_PENALTY = -12;
    public static final int RIVAL_BONUS = 6;

    private final EnumMap<Faction, Integer> reputations = new EnumMap<>(Faction.class);

    public DiplomacyData() {
        resetAll();
    }

    public final void resetAll() {
        reputations.clear();
        for (Faction faction : Faction.values()) {
            if (!faction.isAlwaysHostileArena()) {
                reputations.put(faction, DEFAULT_REPUTATION);
            }
        }
    }

    public static int clamp(int value) {
        return Math.max(MIN_REPUTATION, Math.min(MAX_REPUTATION, value));
    }

    public int getReputation(Faction faction) {
        if (faction == null) return DEFAULT_REPUTATION;
        if (faction.isAlwaysHostileArena()) return MIN_REPUTATION;
        return reputations.getOrDefault(faction, DEFAULT_REPUTATION);
    }

    public void setReputation(Faction faction, int value) {
        if (faction == null || faction.isAlwaysHostileArena()) return;
        reputations.put(faction, clamp(value));
    }

    public int addReputation(Faction faction, int delta) {
        if (faction == null || faction.isAlwaysHostileArena()) return MIN_REPUTATION;
        int updated = clamp(getReputation(faction) + delta);
        reputations.put(faction, updated);
        return updated;
    }

    public ReputationTier getTier(Faction faction) {
        if (faction == null) return ReputationTier.PEREGRINUS;
        if (faction.isAlwaysHostileArena()) return ReputationTier.HOSTIS;
        return ReputationTier.fromReputation(getReputation(faction));
    }

    public boolean isHostile(Faction faction) {
        if (faction == null) return false;
        if (faction.isAlwaysHostileArena()) return true;
        return getTier(faction) == ReputationTier.HOSTIS;
    }

    /**
     * Mercenary/cohort recruitment requires non-negative standing (Ruf >= 0) and non-Arena faction.
     */
    public boolean canRecruitFrom(Faction faction) {
        return faction != null && !faction.isAlwaysHostileArena() && getReputation(faction) >= 0;
    }

    /**
     * Applies historical rivalry shifts when the player attacks or kills a member of targetFaction:
     * -12 reputation with targetFaction, +6 reputation with each of targetFaction's historical rivals.
     *
     * @return map of factions whose reputation changed and their new values
     */
    public Map<Faction, Integer> recordHostileAct(Faction targetFaction) {
        if (targetFaction == null || targetFaction.isAlwaysHostileArena()) {
            return Collections.emptyMap();
        }
        EnumMap<Faction, Integer> updated = new EnumMap<>(Faction.class);
        updated.put(targetFaction, addReputation(targetFaction, HOSTILE_ACT_PENALTY));
        for (Faction rival : targetFaction.getRivals()) {
            if (!rival.isAlwaysHostileArena()) {
                updated.put(rival, addReputation(rival, RIVAL_BONUS));
            }
        }
        return Collections.unmodifiableMap(updated);
    }

    /**
     * Convenience alias for combat damage/kill diplomacy shift (-12 target, +6 rivals).
     */
    public Map<Faction, Integer> onHostileAction(Faction targetFaction) {
        return recordHostileAct(targetFaction);
    }

    public Map<Faction, Integer> getAllReputations() {
        return Collections.unmodifiableMap(reputations);
    }
}
