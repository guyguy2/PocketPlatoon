package com.happypuppy.pocketplatoon.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TerrainAndHazardPhysicsTest {

    @Test
    fun deepWaterSlowsTrooperAndDisablesWeapons() {
        val map = TileMap(16, 16, 32f)
        map.setTile(5, 5, TileType.DEEP_WATER)
        val t = Trooper(1, "JULES", x = map.tileCenterX(5), y = map.tileCenterY(5))
        assertFalse(map.weaponsEnabledAt(t.x, t.y, inVehicle = false))
        assertTrue(map.weaponsEnabledAt(t.x, t.y, inVehicle = true))
        assertEquals(0.45f, map.walkSpeedMultiplier(TileType.DEEP_WATER, null), 0.001f)

        map.moveTrooperWithTerrain(t, 128f, 0f, 0.1f, Ruleset.TACTICAL, mutableListOf(), "T1-M1 P2", RecruitRosterState())
        assertTrue(t.inDeepWater)
    }

    @Test
    fun quicksandPullsAndSinksAfter1_8Seconds() {
        val map = TileMap(16, 16, 32f)
        map.setTile(5, 5, TileType.QUICKSAND)
        val roster = RecruitRosterState()
        val t = Trooper(1, "JULES", x = map.tileCenterX(5) - 6f, y = map.tileCenterY(5))
        val events = mutableListOf<SimEvent>()
        var elapsed = 0f
        while (elapsed < 1.9f && t.alive) {
            map.moveTrooperWithTerrain(t, 0f, 0f, 0.1f, Ruleset.TACTICAL, events, "T2-M5 P1", roster)
            elapsed += 0.1f
        }
        assertFalse(t.alive)
        assertEquals(1, roster.fallenLedger.size)
    }

    @Test
    fun walkingOutOfQuicksandResetsSinkTimer() {
        val map = TileMap(16, 16, 32f)
        map.setTile(5, 5, TileType.QUICKSAND)
        val t = Trooper(1, "JULES", x = map.tileCenterX(5), y = map.tileCenterY(5))
        val events = mutableListOf<SimEvent>()
        repeat(8) {
            map.moveTrooperWithTerrain(t, 0f, 0f, 0.1f, Ruleset.TACTICAL, events, "T2-M5 P1", RecruitRosterState())
        }
        assertTrue(t.quicksandTimer > 0.7f)
        t.x = map.tileCenterX(6)
        map.moveTrooperWithTerrain(t, 0f, 0f, 0.1f, Ruleset.TACTICAL, events, "T2-M5 P1", RecruitRosterState())
        assertEquals(0f, t.quicksandTimer, 0.001f)
        assertTrue(t.alive)
    }

    @Test
    fun iceCarriesMomentumAfterInputStops() {
        val map = TileMap(16, 16, 32f)
        for (c in 2..10) map.setTile(c, 5, TileType.ICE)
        val t = Trooper(1, "JULES", x = map.tileCenterX(3), y = map.tileCenterY(5))
        val events = mutableListOf<SimEvent>()
        repeat(10) {
            map.moveTrooperWithTerrain(t, 128f, 0f, 1f / 60f, Ruleset.TACTICAL, events, "T2-M4 P1", RecruitRosterState())
        }
        val vxBeforeStop = t.vx
        assertTrue(vxBeforeStop > 60f)
        map.moveTrooperWithTerrain(t, 0f, 0f, 1f / 60f, Ruleset.TACTICAL, events, "T2-M4 P1", RecruitRosterState())
        assertTrue("Ice should preserve momentum", t.vx > vxBeforeStop * 0.85f)
    }

    @Test
    fun destroyingWoodenBridgeBlocksFootCrossing() {
        val map = TileMap(16, 16, 32f)
        map.setTile(6, 5, TileType.BRIDGE)
        assertFalse(map.isBlockedForUnit(map.tileCenterX(6), map.tileCenterY(5), null))
        assertTrue(map.damageDestructibleTileAt(6, 5, 120f))
        assertEquals(TileType.BRIDGE_DESTROYED, map.getTile(6, 5))
        assertTrue(map.isBlockedForUnit(map.tileCenterX(6), map.tileCenterY(5), null))
    }

    @Test
    fun sandbagsAndCrackedWallsBlockBulletsAndBreakFromExplosives() {
        val map = TileMap(16, 16, 32f)
        map.setTile(6, 5, TileType.SANDBAGS)
        map.setTile(7, 5, TileType.CRACKED_WALL)
        assertTrue(map.isSolidForBullets(6, 5))
        assertTrue(map.isSolidForBullets(7, 5))

        map.applyBlastToTiles(map.tileCenterX(6), map.tileCenterY(5), 48f, 95f, mutableListOf())
        assertEquals(TileType.GROUND, map.getTile(6, 5))
        assertEquals(TileType.GROUND, map.getTile(7, 5))
        assertFalse(map.isSolidForBullets(6, 5))
    }

    @Test
    fun mineTriggersLethalInClassic1993AndClearableByGrenade() {
        val map = TileMap(16, 16, 32f)
        map.setTile(6, 5, TileType.MINE)
        map.setTile(9, 5, TileType.MINE)

        // Ranged blast clears mine (9, 5)
        map.applyBlastToTiles(map.tileCenterX(9), map.tileCenterY(5), 46f, 90f, mutableListOf())
        assertEquals(TileType.GROUND, map.getTile(9, 5))

        // Stepping onto mine (6, 5) in CLASSIC_1993 kills trooper
        val roster = RecruitRosterState()
        val t = Trooper(1, "PIPS", hp = 1, maxHp = 1, x = map.tileCenterX(6), y = map.tileCenterY(5))
        map.moveTrooperWithTerrain(t, 0f, 0f, 0.016f, Ruleset.CLASSIC_1993, mutableListOf(), "T2-M5 P2", roster)
        assertFalse(t.alive)
        assertEquals(1, roster.fallenLedger.size)
    }

    @Test
    fun spikeTrapDamagesTacticalTrooperWithoutInstantWipe() {
        val map = TileMap(16, 16, 32f)
        map.setTile(6, 5, TileType.SPIKE_TRAP)
        val t = Trooper(1, "ROOK", hp = 3, maxHp = 3, x = map.tileCenterX(6), y = map.tileCenterY(5))
        map.moveTrooperWithTerrain(t, 0f, 0f, 0.016f, Ruleset.TACTICAL, mutableListOf(), "T3-M7 P1", RecruitRosterState())
        assertTrue(t.alive)
        assertEquals(2, t.hp)
    }

    @Test
    fun teleporterWarpsBetweenPairedPadsWithCooldown() {
        val map = TileMap(20, 20, 32f)
        val padA = GridPos(4, 5)
        val padB = GridPos(14, 12)
        map.linkTeleporters(padA, padB)
        val t = Trooper(1, "JULES", x = map.tileCenterX(4), y = map.tileCenterY(5))
        val events = mutableListOf<SimEvent>()

        map.moveTrooperWithTerrain(t, 0f, 0f, 0.016f, Ruleset.TACTICAL, events, "T4-M10 P2", RecruitRosterState())
        assertEquals(map.tileCenterX(14), t.x, 1f)
        assertEquals(map.tileCenterY(12), t.y, 1f)
        assertTrue(t.teleportCooldown > 1.0f)

        // Immediate tick does NOT bounce back to A
        map.moveTrooperWithTerrain(t, 0f, 0f, 0.1f, Ruleset.TACTICAL, events, "T4-M10 P2", RecruitRosterState())
        assertEquals(map.tileCenterX(14), t.x, 1f)
    }

    @Test
    fun switchPadUnlocksPairedLaserGates() {
        val map = TileMap(20, 20, 32f)
        val sw = GridPos(5, 8)
        val gate = GridPos(10, 5)
        map.linkSwitchToGate(sw, gate)
        assertTrue(map.isBlockedForUnit(map.tileCenterX(10), map.tileCenterY(5), null))

        val t = Trooper(1, "STUBBS", x = map.tileCenterX(5), y = map.tileCenterY(8))
        map.moveTrooperWithTerrain(t, 0f, 0f, 0.016f, Ruleset.TACTICAL, mutableListOf(), "T3-M7 P1", RecruitRosterState())
        assertEquals(TileType.GROUND, map.getTile(10, 5))
        assertFalse(map.isBlockedForUnit(map.tileCenterX(10), map.tileCenterY(5), null))
    }
}
