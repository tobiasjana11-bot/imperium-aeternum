package com.imperium.aeternum.quest;

import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Pure POJO holding per-player WoW-style quest state (unit-testable without Minecraft bootstrap).
 */
public final class PlayerQuestData {
    private final Map<String, Integer> activeProgress = new LinkedHashMap<>();
    private final Set<String> completedQuests = new LinkedHashSet<>();
    private String trackedQuestId = "";

    public void ensureStarterCampaign() {
        String first = QuestCatalog.starterCampaignId();
        if (!completedQuests.contains(first) && !activeProgress.containsKey(first)) {
            activeProgress.put(first, 0);
            if (trackedQuestId.isEmpty()) {
                trackedQuestId = first;
            }
        }
    }

    public boolean isAvailable(QuestDefinition def) {
        if (def == null) return false;
        if (activeProgress.containsKey(def.id())) return false;
        if (completedQuests.contains(def.id()) && def.category() != QuestCategory.REPEATABLE) return false;
        if (def.prerequisiteId() != null && !completedQuests.contains(def.prerequisiteId())) return false;
        return true;
    }

    public boolean isActive(String questId) {
        return activeProgress.containsKey(questId);
    }

    public boolean isCompleted(String questId) {
        return completedQuests.contains(questId);
    }

    public int getProgress(String questId) {
        return activeProgress.getOrDefault(questId, 0);
    }

    public boolean isReadyToClaim(String questId) {
        QuestDefinition def = QuestCatalog.byId(questId);
        return def != null && activeProgress.containsKey(questId) && getProgress(questId) >= def.targetCount();
    }

    public boolean accept(String questId) {
        QuestDefinition def = QuestCatalog.byId(questId);
        if (!isAvailable(def)) return false;
        activeProgress.put(questId, 0);
        if (trackedQuestId.isEmpty() || !activeProgress.containsKey(trackedQuestId)) {
            trackedQuestId = questId;
        }
        return true;
    }

    public boolean setProgress(String questId, int newValue) {
        QuestDefinition def = QuestCatalog.byId(questId);
        if (def == null || !activeProgress.containsKey(questId)) return false;
        int clamped = Math.max(0, Math.min(def.targetCount(), newValue));
        int prev = activeProgress.get(questId);
        if (clamped <= prev) return false;
        activeProgress.put(questId, clamped);
        return true;
    }

    public boolean incrementProgress(String questId, int delta) {
        if (delta <= 0 || !activeProgress.containsKey(questId)) return false;
        return setProgress(questId, activeProgress.get(questId) + delta);
    }

    public @Nullable QuestDefinition claim(String questId) {
        QuestDefinition def = QuestCatalog.byId(questId);
        if (def == null || !isReadyToClaim(questId)) return null;
        activeProgress.remove(questId);
        completedQuests.add(questId);
        if (def.nextCampaignId() != null && !completedQuests.contains(def.nextCampaignId())) {
            activeProgress.putIfAbsent(def.nextCampaignId(), 0);
            trackedQuestId = def.nextCampaignId();
        } else if (questId.equals(trackedQuestId)) {
            trackedQuestId = activeProgress.isEmpty() ? "" : activeProgress.keySet().iterator().next();
        }
        return def;
    }

    public void setTrackedQuestId(String questId) {
        if (questId != null && activeProgress.containsKey(questId)) {
            this.trackedQuestId = questId;
        }
    }

    public String getTrackedQuestId() {
        if (!trackedQuestId.isEmpty() && !activeProgress.containsKey(trackedQuestId)) {
            trackedQuestId = activeProgress.isEmpty() ? "" : activeProgress.keySet().iterator().next();
        }
        return trackedQuestId;
    }

    public Map<String, Integer> getActiveProgress() {
        return Collections.unmodifiableMap(activeProgress);
    }

    public Set<String> getCompletedQuests() {
        return Collections.unmodifiableSet(completedQuests);
    }

    public void loadState(Map<String, Integer> active, Collection<String> completed, String tracked) {
        activeProgress.clear();
        activeProgress.putAll(active);
        completedQuests.clear();
        completedQuests.addAll(completed);
        trackedQuestId = tracked == null ? "" : tracked;
    }
}
