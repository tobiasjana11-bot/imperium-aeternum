package com.imperium.aeternum;

import com.imperium.aeternum.quest.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QuestSystemTest {
    @Test
    void catalogHasTwentyQuestsAndValidCampaignChain() {
        assertEquals(20, QuestCatalog.all().size());
        assertEquals(10, QuestCatalog.byCategory(QuestCategory.CAMPAIGN).size());
        assertEquals(6, QuestCatalog.byCategory(QuestCategory.SIDE).size());
        assertEquals(4, QuestCatalog.byCategory(QuestCategory.REPEATABLE).size());

        String cur = QuestCatalog.starterCampaignId();
        int chainLength = 0;
        while (cur != null) {
            QuestDefinition def = QuestCatalog.byId(cur);
            assertNotNull(def, "Missing campaign quest: " + cur);
            chainLength++;
            cur = def.nextCampaignId();
        }
        assertEquals(10, chainLength);
    }

    @Test
    void campaignAutoStartsAndChainsOnClaim() {
        PlayerQuestData data = new PlayerQuestData();
        data.ensureStarterCampaign();

        assertTrue(data.isActive("camp_01_call_of_rome"));
        assertEquals("camp_01_call_of_rome", data.getTrackedQuestId());
        assertFalse(data.isReadyToClaim("camp_01_call_of_rome"));

        assertTrue(data.setProgress("camp_01_call_of_rome", 1));
        assertTrue(data.isReadyToClaim("camp_01_call_of_rome"));

        QuestDefinition claimed = data.claim("camp_01_call_of_rome");
        assertNotNull(claimed);
        assertTrue(data.isCompleted("camp_01_call_of_rome"));
        assertTrue(data.isActive("camp_02_stone_of_empire"));
        assertEquals("camp_02_stone_of_empire", data.getTrackedQuestId());
    }

    @Test
    void repeatableQuestsCanBeAcceptedAgainAfterClaim() {
        PlayerQuestData data = new PlayerQuestData();
        QuestDefinition daily = QuestCatalog.byId("daily_01_legion_bounty");
        assertNotNull(daily);
        assertTrue(data.accept(daily.id()));
        assertTrue(data.incrementProgress(daily.id(), 8));
        assertNotNull(data.claim(daily.id()));
        assertTrue(data.isAvailable(daily), "Repeatable quest must be re-acceptable after claim");
        assertTrue(data.accept(daily.id()));
    }
}
