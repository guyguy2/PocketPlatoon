package com.happypuppy.pocketplatoon.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MissionFairnessTest {

    @Test
    fun campaignHasExact24PhasesAcross4TheatersAnd3MissionsEach() {
        assertEquals(24, MissionCatalog.TOTAL_PHASES)
        val seenLabels = HashSet<String>()
        for (i in 0 until MissionCatalog.TOTAL_PHASES) {
            val (t, m, p) = MissionCatalog.coordsFromIndex(i)
            val bp = MissionCatalog.buildCampaignPhase(t, m, p)
            assertTrue("Duplicate label ${bp.label}", seenLabels.add(bp.label))
        }
        assertEquals(24, seenLabels.size)
    }

    @Test
    fun all24PhasesHaveValidUnblockedSpawnsAndStructures() {
        for (i in 0 until MissionCatalog.TOTAL_PHASES) {
            val (t, m, p) = MissionCatalog.coordsFromIndex(i)
            val bp = MissionCatalog.buildCampaignPhase(t, m, p)
            val map = bp.tileMap
            assertTrue("${bp.label} spawn blocked", !map.isBlockedForUnit(map.tileCenterX(bp.spawnCol), map.tileCenterY(bp.spawnRow), null))
            assertTrue("${bp.label} must have >= 1 mandatory structure", bp.structures.any { it.mandatory })
            for (s in bp.structures) {
                val sc = map.worldToCol(s.x)
                val sr = map.worldToRow(s.y)
                assertTrue("${bp.label} structure out of bounds", map.inBounds(sc, sr))
            }
        }
    }

    @Test
    fun all24PhasesProveGraphTraversabilityToStructuresHostagesPickupsAndLz() {
        for (i in 0 until MissionCatalog.TOTAL_PHASES) {
            val (t, m, p) = MissionCatalog.coordsFromIndex(i)
            val bp = MissionCatalog.buildCampaignPhase(t, m, p)
            val map = bp.tileMap
            val hasChopper = bp.vehicles.any { it.type == VehicleType.CHOPPER }
            val reachable = map.findReachableTiles(
                startCol = bp.spawnCol,
                startRow = bp.spawnRow,
                canFly = hasChopper,
                allowBreachDestructibles = true,
                allowSwitchesAndWarps = true,
            )

            for (s in bp.structures) {
                val pos = GridPos(map.worldToCol(s.x), map.worldToRow(s.y))
                assertTrue("${bp.label} structure ${s.kind} unreachable at $pos", pos in reachable)
            }
            for (h in bp.hostages) {
                val pos = GridPos(map.worldToCol(h.x), map.worldToRow(h.y))
                assertTrue("${bp.label} hostage unreachable at $pos", pos in reachable)
            }
            for (pk in bp.pickups) {
                val pos = GridPos(map.worldToCol(pk.x), map.worldToRow(pk.y))
                assertTrue("${bp.label} pickup ${pk.kind} unreachable at $pos", pos in reachable)
            }
            if (bp.lzCol != null && bp.lzRow != null) {
                assertTrue("${bp.label} LZ unreachable", GridPos(bp.lzCol, bp.lzRow) in reachable)
            }
            if (bp.boss != null) {
                val bPos = GridPos(map.worldToCol(bp.boss.x), map.worldToRow(bp.boss.y))
                assertTrue("${bp.label} boss unreachable at $bPos", bPos in reachable)
            }
        }
    }

    @Test
    fun all24PhasesHaveAtLeast1_6xExplosiveEconomyMargin() {
        for (i in 0 until MissionCatalog.TOTAL_PHASES) {
            val (t, m, p) = MissionCatalog.coordsFromIndex(i)
            val bp = MissionCatalog.buildCampaignPhase(t, m, p)
            val requiredDmg = bp.structures.filter { it.mandatory }.sumOf { it.kind.maxHp.toDouble() } +
                (bp.boss?.let { (it.maxHp + it.maxShieldHp).toDouble() } ?: 0.0)
            val availableDmg = MissionCatalog.estimateExplosiveCapacity(bp.startingOrdnance, bp.pickups, bp.barrels)
            val ratio = availableDmg / requiredDmg.coerceAtLeast(1.0)
            assertTrue(
                "${bp.label} explosive ratio $ratio < 1.60 (available=$availableDmg, required=$requiredDmg)",
                ratio >= 1.60,
            )
        }
    }

    @Test
    fun allFourSectorEndingsFeatureCorrectBosses() {
        assertEquals(BossType.IRON_GOLIATH, MissionCatalog.buildCampaignPhase(1, 3, 2).boss?.type)
        assertEquals(BossType.FROSTFIRE_DREADNOUGHT, MissionCatalog.buildCampaignPhase(2, 3, 2).boss?.type)
        assertEquals(BossType.SYNDICATE_ARMORED_TRAIN, MissionCatalog.buildCampaignPhase(3, 3, 2).boss?.type)
        assertEquals(BossType.XENO_OVERMIND_CORE, MissionCatalog.buildCampaignPhase(4, 3, 2).boss?.type)
    }

    @Test
    fun allFourVehiclesAppearAcrossCampaignAndArcadeBlitz() {
        val vehicles = HashSet<VehicleType>()
        for (i in 0 until MissionCatalog.TOTAL_PHASES) {
            val (t, m, p) = MissionCatalog.coordsFromIndex(i)
            MissionCatalog.buildCampaignPhase(t, m, p).vehicles.forEach { vehicles.add(it.type) }
        }
        assertEquals(VehicleType.entries.toSet(), vehicles)
        assertNotNull(MissionCatalog.buildArcadeBlitzArena(1).vehicles.firstOrNull())
    }

    @Test
    fun arcadeBlitzWavesScaleHostilesWithin14Cap() {
        for (w in 1..10) {
            val bp = MissionCatalog.buildArcadeBlitzArena(w)
            assertTrue("Wave $w enemy count ${bp.enemies.size} > 14", bp.enemies.size <= CombatAndOrdnanceSystem.MAX_ACTIVE_HOSTILES)
            assertTrue("Wave $w must spawn enemies", bp.enemies.isNotEmpty())
        }
    }

    @Test
    fun deterministicEngineProducesIdenticalStateAcrossRuns() {
        fun runSim(): Triple<Float, Float, Int> {
            val e = PlatoonEngine(seed = 7777L)
            e.finishIntro()
            e.startNewCampaign(Ruleset.TACTICAL)
            e.deployFromMemorialHill()
            e.input.moveX = 1f
            e.input.aimX = 1f
            e.input.firingRifle = true
            repeat(90) { e.step(1f / 60f) }
            val (cx, cy) = e.getControlledCentroid()
            return Triple(cx, cy, e.score)
        }
        assertEquals(runSim(), runSim())
    }
}
