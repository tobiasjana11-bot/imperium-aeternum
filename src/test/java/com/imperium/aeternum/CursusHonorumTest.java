package com.imperium.aeternum;

import com.imperium.aeternum.entity.Faction;
import com.imperium.aeternum.talent.CursusHonorumData;
import com.imperium.aeternum.talent.TalentNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CursusHonorumTest {

    @Test
    void testRankProgressionAndPoints() {
        CursusHonorumData data = new CursusHonorumData();
        assertEquals(CursusHonorumData.RomanRank.TIRO, data.getRank());
        assertEquals(1, data.getAvailablePoints());

        data.addGloria(100);
        assertEquals(CursusHonorumData.RomanRank.MILES, data.getRank());
        assertEquals(2, data.getAvailablePoints());

        data.addGloria(3400);
        assertEquals(CursusHonorumData.RomanRank.IMPERATOR, data.getRank());
    }

    @Test
    void testTalentPrerequisitesAndBonuses() {
        CursusHonorumData data = new CursusHonorumData();
        data.addGloria(500); // 6 points total

        // Cannot skip tier 0
        assertFalse(data.unlock(TalentNode.MARTIS_GLADIUS_MASTERY));
        // Unlock tier 0 then tier 1
        assertTrue(data.unlock(TalentNode.MARTIS_IRON_DISCIPLINE));
        assertTrue(data.unlock(TalentNode.MARTIS_GLADIUS_MASTERY));
        assertEquals(4.0, data.getBonusHealth(), 0.01);
        assertEquals(1.5, data.getBonusAttackDamage(), 0.01);
        assertEquals(4, data.getAvailablePoints());
    }

    @Test
    void testFactionHostilityMatrix() {
        assertTrue(Faction.SPQR.isHostileTo(Faction.CARTHAGE));
        assertTrue(Faction.SPQR.isHostileTo(Faction.ROMAN_REBELS));
        assertTrue(Faction.ROMAN_REBELS.isHostileTo(Faction.SPQR));
        assertFalse(Faction.SPQR.isHostileTo(Faction.SPQR));
        assertTrue(Faction.SPQR.friendlyToPlayerByDefault);
        assertFalse(Faction.PARTHIA.friendlyToPlayerByDefault);
    }
}
