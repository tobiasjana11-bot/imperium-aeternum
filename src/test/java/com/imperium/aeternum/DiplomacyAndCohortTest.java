package com.imperium.aeternum;

import com.imperium.aeternum.diplomacy.AquilaStateManager;
import com.imperium.aeternum.diplomacy.CohortCommand;
import com.imperium.aeternum.diplomacy.CohortManager;
import com.imperium.aeternum.diplomacy.DiplomacyData;
import com.imperium.aeternum.diplomacy.ReputationTier;
import com.imperium.aeternum.entity.Faction;
import com.imperium.aeternum.talent.CursusHonorumData;
import com.imperium.aeternum.talent.TalentNode;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DiplomacyAndCohortTest {

    @Test
    void testReputationTierBoundaries() {
        assertEquals(ReputationTier.HOSTIS, ReputationTier.fromReputation(-100));
        assertEquals(ReputationTier.HOSTIS, ReputationTier.fromReputation(-40));
        assertTrue(ReputationTier.HOSTIS.isHostile());

        assertEquals(ReputationTier.SUSPECTUS, ReputationTier.fromReputation(-39));
        assertEquals(ReputationTier.SUSPECTUS, ReputationTier.fromReputation(-10));
        assertFalse(ReputationTier.SUSPECTUS.isHostile());

        assertEquals(ReputationTier.PEREGRINUS, ReputationTier.fromReputation(-9));
        assertEquals(ReputationTier.PEREGRINUS, ReputationTier.fromReputation(0));
        assertEquals(ReputationTier.PEREGRINUS, ReputationTier.fromReputation(24));

        assertEquals(ReputationTier.HOSPES, ReputationTier.fromReputation(25));
        assertEquals(ReputationTier.HOSPES, ReputationTier.fromReputation(64));
        assertTrue(ReputationTier.HOSPES.isAllied());

        assertEquals(ReputationTier.SOCIUS, ReputationTier.fromReputation(65));
        assertEquals(ReputationTier.SOCIUS, ReputationTier.fromReputation(100));
        assertTrue(ReputationTier.SOCIUS.isAllied());
    }

    @Test
    void testNeutralDefaultsAndArenaPermanentHostility() {
        DiplomacyData data = new DiplomacyData();

        for (Faction faction : Faction.values()) {
            if (faction.isAlwaysHostileArena()) {
                assertEquals(-100, data.getReputation(faction));
                assertEquals(ReputationTier.HOSTIS, data.getTier(faction));
                assertTrue(data.isHostile(faction));
                assertFalse(data.canRecruitFrom(faction));
            } else {
                assertEquals(0, data.getReputation(faction), "Expected default neutral 0 for " + faction);
                assertEquals(ReputationTier.PEREGRINUS, data.getTier(faction));
                assertFalse(data.isHostile(faction));
                assertTrue(data.canRecruitFrom(faction));
            }
        }

        // Arena cannot have its hostility altered
        data.setReputation(Faction.ARENA, 100);
        assertTrue(data.isHostile(Faction.ARENA));
        assertEquals(-100, data.getReputation(Faction.ARENA));
    }

    @Test
    void testHistoricalRivalryShiftsAndHostisThreshold() {
        DiplomacyData data = new DiplomacyData();

        // Fighting SPQR lowers SPQR by -12 and raises Carthage, Germania, Rebels, Parthia, Celts, Dacia by +6
        data.recordHostileAct(Faction.SPQR);
        assertEquals(-12, data.getReputation(Faction.SPQR));
        assertEquals(ReputationTier.SUSPECTUS, data.getTier(Faction.SPQR));
        assertFalse(data.canRecruitFrom(Faction.SPQR));
        assertEquals(6, data.getReputation(Faction.CARTHAGE));
        assertEquals(6, data.getReputation(Faction.GERMANIA));
        assertEquals(6, data.getReputation(Faction.ROMAN_REBELS));

        // Hellas <-> Parthia historical rivalry
        data.recordHostileAct(Faction.PARTHIA);
        assertEquals(6 - 12, data.getReputation(Faction.PARTHIA)); // +6 from SPQR rivalry, then -12 = -6
        assertEquals(6, data.getReputation(Faction.HELLAS));
        assertEquals(-12 + 6, data.getReputation(Faction.SPQR)); // -6 (back to PEREGRINUS)

        // 4 more hostile acts against Carthage (-12 * 4 = -48, starting from +6 -> -42 = HOSTIS!)
        for (int i = 0; i < 4; i++) {
            data.recordHostileAct(Faction.CARTHAGE);
        }
        assertEquals(-42, data.getReputation(Faction.CARTHAGE));
        assertEquals(ReputationTier.HOSTIS, data.getTier(Faction.CARTHAGE));
        assertTrue(data.isHostile(Faction.CARTHAGE));
        assertEquals(24, data.getReputation(Faction.NUMIDIA)); // Numidia gained +6 * 4 = +24 against rival Carthage

        // Verify [-100..+100] clamping
        data.addReputation(Faction.SPQR, 500);
        assertEquals(100, data.getReputation(Faction.SPQR));
        data.addReputation(Faction.CARTHAGE, -500);
        assertEquals(-100, data.getReputation(Faction.CARTHAGE));
    }

    @Test
    void testCohortRankLimits() {
        assertEquals(2, CohortManager.getMaxCohortSize(CursusHonorumData.RomanRank.TIRO));
        assertEquals(2, CohortManager.getMaxCohortSize(CursusHonorumData.RomanRank.MILES));
        assertEquals(4, CohortManager.getMaxCohortSize(CursusHonorumData.RomanRank.OPTIO));
        assertEquals(4, CohortManager.getMaxCohortSize(CursusHonorumData.RomanRank.CENTURIO));
        assertEquals(6, CohortManager.getMaxCohortSize(CursusHonorumData.RomanRank.TRIBUNUS));
        assertEquals(8, CohortManager.getMaxCohortSize(CursusHonorumData.RomanRank.LEGATUS));
        assertEquals(8, CohortManager.getMaxCohortSize(CursusHonorumData.RomanRank.IMPERATOR));

        CursusHonorumData progression = new CursusHonorumData();
        assertEquals(2, CohortManager.getMaxCohortSize(progression));
        progression.setGloria(650); // Centurio
        assertEquals(4, CohortManager.getMaxCohortSize(progression));
        progression.setGloria(1200); // Tribunus
        assertEquals(6, CohortManager.getMaxCohortSize(progression));
        progression.setGloria(2000); // Legatus
        assertEquals(8, CohortManager.getMaxCohortSize(progression));
    }

    @Test
    void testCohortCommandRotation() {
        CohortCommand cmd = CohortCommand.SEQUERE;
        cmd = cmd.next();
        assertEquals(CohortCommand.CONSISTE, cmd);
        cmd = cmd.next();
        assertEquals(CohortCommand.TESTUDO, cmd);
        cmd = cmd.next();
        assertEquals(CohortCommand.PILA_MITTITE, cmd);
        cmd = cmd.next();
        assertEquals(CohortCommand.SEQUERE, cmd);

        CohortManager state = new CohortManager();
        UUID owner = UUID.randomUUID();
        assertEquals(CohortCommand.SEQUERE, state.getCommandForOwner(owner));
        state.setCommandForOwner(owner, CohortCommand.TESTUDO);
        assertEquals(CohortCommand.TESTUDO, state.getCommandForOwner(owner));
    }

    @Test
    void testAquilaIgnominiaAndReceptaTracking() {
        assertTrue(AquilaStateManager.isAquilaItemId("aquila"));
        assertTrue(AquilaStateManager.isAquilaItemId("imperium:legion_aquila"));
        assertFalse(AquilaStateManager.isAquilaItemId("gladius"));

        AquilaStateManager aquilaState = new AquilaStateManager();
        UUID player = UUID.randomUUID();
        assertFalse(aquilaState.hasIgnominia(player));

        aquilaState.markAquilaLost(player, "imperium:antiquitas", 120, 68, -45, 900L);
        assertTrue(aquilaState.hasIgnominia(player));
        assertNotNull(aquilaState.getLostAquila(player));
        assertEquals(120, aquilaState.getLostAquila(player).x());

        assertTrue(aquilaState.markAquilaRecovered(player));
        assertFalse(aquilaState.hasIgnominia(player));
        assertFalse(aquilaState.markAquilaRecovered(player)); // Idempotent second recovery check
        assertEquals(150, AquilaStateManager.AQUILA_RECEPTA_GLORIA);
    }

    @Test
    void testAll18TalentsWiredAndReset() {
        CursusHonorumData data = new CursusHonorumData();
        data.setGloria(5000); // Plenty of points (51 total)

        for (TalentNode node : TalentNode.values()) {
            assertTrue(data.unlock(node), "Failed to unlock " + node.id);
        }
        assertEquals(18, data.getUnlockedTalents().size());

        // Verify newly wired attributes: Architect (+20% break speed), Denarius Blessing + Senate Favor (+2 Luck & bonus coin chance), Testudo Wall (+0.35 KB resist)
        assertEquals(0.20, data.getBonusBlockBreakSpeedRatio(), 0.001);
        assertEquals(2.0, data.getBonusLuck(), 0.001);
        assertEquals(0.35, data.getBonusKnockbackResistance(), 0.001);
        assertEquals(0.60f, data.getBonusCoinChance(), 0.001f);

        int spentBeforeReset = data.getSpentPoints();
        assertTrue(spentBeforeReset > 0);
        int refunded = data.resetTalents();
        assertEquals(spentBeforeReset, refunded);
        assertEquals(0, data.getSpentPoints());
        assertTrue(data.getUnlockedTalents().isEmpty());
        assertEquals(data.getTotalEarnedPoints(), data.getAvailablePoints());
        assertEquals(0.0, data.getBonusBlockBreakSpeedRatio(), 0.001);
        assertEquals(0.0, data.getBonusLuck(), 0.001);
        assertEquals(0.0, data.getBonusKnockbackResistance(), 0.001);
        assertEquals(0.0f, data.getBonusCoinChance(), 0.001f);
    }
}
