package com.imperium.aeternum.quest;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Immutable definition of a single WoW-inspired campaign, side, or repeatable quest.
 */
public record QuestDefinition(
        String id,
        QuestCategory category,
        String title,
        String story,
        String tutorialHint,
        String objectiveText,
        QuestObjectiveType objectiveType,
        String targetFilter,
        int targetCount,
        int gloriaReward,
        @Nullable String factionRepId,
        int factionRepBonus,
        List<RewardItem> rewardItems,
        @Nullable String prerequisiteId,
        @Nullable String nextCampaignId
) {
    public record RewardItem(String itemId, int count, String label) {}

    public String rewardSummary() {
        StringBuilder sb = new StringBuilder();
        if (gloriaReward > 0) sb.append("+").append(gloriaReward).append(" Gloria");
        for (RewardItem ri : rewardItems) {
            if (!sb.isEmpty()) sb.append(", ");
            sb.append(ri.count()).append("x ").append(ri.label());
        }
        if (factionRepId != null && factionRepBonus != 0) {
            if (!sb.isEmpty()) sb.append(", ");
            sb.append("+").append(factionRepBonus).append(" ").append(factionRepId).append("-Ruf");
        }
        return sb.toString();
    }
}
