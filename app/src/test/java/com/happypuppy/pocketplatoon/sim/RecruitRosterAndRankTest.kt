package com.happypuppy.pocketplatoon.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecruitRosterAndRankTest {

    @Test
    fun recruitPoolHas120UniqueNamesStartingWithClassicQuartet() {
        assertEquals(120, RecruitNames.POOL.size)
        assertEquals(120, RecruitNames.POOL.toSet().size)
        assertEquals(listOf("JULES", "PIPS", "STUBBS", "ROOK"), RecruitNames.POOL.take(4))
    }

    @Test
    fun rankTableHas16TiersWithMonotonicStatImprovements() {
        assertEquals(16, RankTable.RANKS.size)
        assertEquals("Private", RankTable.specFor(1).title)
        assertEquals("PVT", RankTable.specFor(1).abbrev)
        assertEquals("General", RankTable.specFor(16).title)
        assertEquals("GEN", RankTable.specFor(16).abbrev)

        for (r in 1 until 16) {
            val cur = RankTable.specFor(r)
            val nxt = RankTable.specFor(r + 1)
            assertTrue("Rifle interval must shrink at rank $r", nxt.rifleIntervalSec < cur.rifleIntervalSec)
            assertTrue("Spread must tighten at rank $r", nxt.spreadHalfAngleDeg < cur.spreadHalfAngleDeg)
            assertTrue("Range must grow at rank $r", nxt.effectiveRange > cur.effectiveRange)
            assertTrue("Grenade speed must increase at rank $r", nxt.grenadeSpeedMult > cur.grenadeSpeedMult)
        }
    }

    @Test
    fun draftingExhaustsAt120AndReturnsNull() {
        val roster = RecruitRosterState()
        assertEquals(120, roster.remainingRecruits())
        for (i in 0 until 120) {
            assertNotNull("Expected recruit #$i", roster.draftNextRecruit())
        }
        assertEquals(0, roster.remainingRecruits())
        assertFalse(roster.hasReplacements())
        assertNull(roster.draftNextRecruit())
    }

    @Test
    fun peekUpcomingQueueDoesNotAdvanceIndex() {
        val roster = RecruitRosterState()
        assertEquals("JULES", roster.draftNextRecruit())
        val upcoming = roster.peekUpcomingQueue(3)
        assertEquals(listOf("PIPS", "STUBBS", "ROOK"), upcoming)
        assertEquals("PIPS", roster.draftNextRecruit())
    }

    @Test
    fun promoteCapsAtRank16() {
        val roster = RecruitRosterState()
        val trooper = Trooper(id = 1, name = "JULES", rank = 14, x = 0f, y = 0f)
        assertTrue(roster.promote(trooper, 3))
        assertEquals(16, trooper.rank)
        assertFalse(roster.promote(trooper, 1))
        assertEquals(16, trooper.rank)
    }

    @Test
    fun goldenStarPromotesStraightToGeneral() {
        val roster = RecruitRosterState()
        val trooper = Trooper(id = 2, name = "PIPS", rank = 2, x = 0f, y = 0f)
        assertTrue(roster.promoteToMax(trooper))
        assertEquals(16, trooper.rank)
    }

    @Test
    fun memorialHillRecordsFallenTrooperWithRankAndMission() {
        val roster = RecruitRosterState()
        val trooper = Trooper(id = 3, name = "STUBBS", rank = 5, x = 0f, y = 0f)
        val marker = roster.recordFallen(trooper, "T1-M2 P1")
        assertEquals(1, roster.fallenLedger.size)
        assertEquals("STUBBS", marker.name)
        assertEquals(5, marker.rankReached)
        assertEquals("T1-M2 P1", marker.missionLabel)
    }

    @Test
    fun resetForNewCampaignClearsLedgerAndRestoresQueue() {
        val roster = RecruitRosterState()
        roster.draftNextRecruit()
        roster.recordFallen(Trooper(1, "JULES", 3, 0f, 0f), "T1-M1 P1")
        roster.resetForNewCampaign()
        assertEquals(0, roster.nextRecruitIndex)
        assertTrue(roster.fallenLedger.isEmpty())
        assertEquals(120, roster.remainingRecruits())
    }

    @Test
    fun newCampaignStartsOnMemorialHillWithFirstFourRecruits() {
        val engine = PlatoonEngine(seed = 42L)
        engine.finishIntro()
        engine.startNewCampaign(Ruleset.TACTICAL)
        assertEquals(GamePhase.MEMORIAL_HILL, engine.phase)
        assertEquals(listOf("JULES", "PIPS", "STUBBS", "ROOK"), engine.troopers.map { it.name })
        assertEquals(116, engine.roster.remainingRecruits())
    }

    @Test
    fun totalWipeWithZeroReplacementsEndsCampaignInGameOver() {
        val engine = PlatoonEngine(seed = 99L)
        engine.finishIntro()
        engine.startNewCampaign(Ruleset.CLASSIC_1993)
        engine.deployFromMemorialHill()
        // Exhaust remaining replacements and wipe active squad
        while (engine.roster.hasReplacements()) {
            engine.roster.draftNextRecruit()
        }
        val combat = CombatAndOrdnanceSystem()
        val events = mutableListOf<SimEvent>()
        for (t in engine.troopers) {
            combat.damageTrooperFromEnemy(t, Ruleset.CLASSIC_1993, "T1-M1 P1", engine.roster, events)
        }
        engine.step(0.05f)
        assertEquals(GamePhase.GAME_OVER, engine.phase)
        assertEquals(4, engine.roster.fallenLedger.size)
    }
}
