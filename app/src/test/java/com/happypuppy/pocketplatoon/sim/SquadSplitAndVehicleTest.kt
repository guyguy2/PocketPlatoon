package com.happypuppy.pocketplatoon.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SquadSplitAndVehicleTest {

    @Test
    fun splitDividesSquadIntoUpToThreeFireteamsAndRegroupsToAll() {
        val sys = SquadAndVehicleSystem()
        val troopers = (1..6).map { Trooper(it, "T$it", x = it * 10f, y = 100f) }
        val active = sys.splitIntoFireteams(troopers)
        assertEquals(FireteamId.ALPHA, active)
        assertTrue(sys.isSquadSplit(troopers))
        assertEquals(2, troopers.count { it.fireteam == FireteamId.ALPHA })
        assertEquals(2, troopers.count { it.fireteam == FireteamId.BRAVO })
        assertEquals(2, troopers.count { it.fireteam == FireteamId.CHARLIE })

        val regrouped = sys.regroupAll(troopers)
        assertEquals(FireteamId.ALL, regrouped)
        assertFalse(sys.isSquadSplit(troopers))
    }

    @Test
    fun unselectedFireteamOverwatchFiresRiflesWithin210UnitsWithoutMovingFar() {
        val sys = SquadAndVehicleSystem()
        val map = TileMap(20, 20, 32f)
        val roster = RecruitRosterState()
        val alpha = Trooper(1, "JULES", x = 100f, y = 100f, fireteam = FireteamId.ALPHA)
        val bravo = Trooper(2, "PIPS", x = 200f, y = 200f, fireteam = FireteamId.BRAVO)
        val enemy = EnemyUnit(10, EnemyKind.GRUNT, x = 350f, y = 200f) // 150 u away (< 210 u)
        val shots = mutableListOf<Float>()
        val events = mutableListOf<SimEvent>()

        sys.stepControlledAndOverwatch(
            troopers = listOf(alpha, bravo),
            vehicles = emptyList(),
            enemies = listOf(enemy),
            hostages = emptyList(),
            civilians = emptyList(),
            activeTeam = FireteamId.ALPHA,
            input = InputState(),
            tileMap = map,
            ruleset = Ruleset.TACTICAL,
            missionLabel = "T1-M1 P1",
            roster = roster,
            rng = SplitMix64(1L),
            dt = 0.05f,
            events = events,
            onFireRifle = { t, angle -> if (t.id == bravo.id) shots.add(angle) },
            onVehiclePrimaryFire = { _, _ -> },
            onVehicleSecondaryFire = { _, _ -> },
        )
        assertEquals(1, shots.size)
    }

    @Test
    fun overwatchRespectsLineOfSightBehindWalls() {
        val sys = SquadAndVehicleSystem()
        val map = TileMap(20, 20, 32f)
        map.setTile(8, 6, TileType.WALL) // Blocks line between (200,200) and (350,200)
        val bravo = Trooper(2, "PIPS", x = 200f, y = 200f, fireteam = FireteamId.BRAVO)
        val alpha = Trooper(1, "JULES", x = 100f, y = 100f, fireteam = FireteamId.ALPHA)
        val enemy = EnemyUnit(10, EnemyKind.GRUNT, x = 350f, y = 200f)
        var fired = false

        sys.stepControlledAndOverwatch(
            troopers = listOf(alpha, bravo),
            vehicles = emptyList(),
            enemies = listOf(enemy),
            hostages = emptyList(),
            civilians = emptyList(),
            activeTeam = FireteamId.ALPHA,
            input = InputState(),
            tileMap = map,
            ruleset = Ruleset.TACTICAL,
            missionLabel = "T1-M1 P1",
            roster = RecruitRosterState(),
            rng = SplitMix64(2L),
            dt = 0.05f,
            events = mutableListOf(),
            onFireRifle = { t, _ -> if (t.id == bravo.id) fired = true },
            onVehiclePrimaryFire = { _, _ -> },
            onVehicleSecondaryFire = { _, _ -> },
        )
        assertFalse(fired)
    }

    @Test
    fun hostageRescueAndExtractionAtLzPad() {
        val sys = SquadAndVehicleSystem()
        val map = TileMap(20, 20, 32f)
        map.setTile(10, 10, TileType.LZ_PAD)
        val alpha = Trooper(1, "JULES", x = 120f, y = 336f, fireteam = FireteamId.ALPHA)
        val hostage = Hostage(50, x = 136f, y = 336f)
        val events = mutableListOf<SimEvent>()

        sys.stepControlledAndOverwatch(
            troopers = listOf(alpha),
            vehicles = emptyList(),
            enemies = emptyList(),
            hostages = listOf(hostage),
            civilians = emptyList(),
            activeTeam = FireteamId.ALPHA,
            input = InputState(),
            tileMap = map,
            ruleset = Ruleset.TACTICAL,
            missionLabel = "T1-M1 P2",
            roster = RecruitRosterState(),
            rng = SplitMix64(3L),
            dt = 0.05f,
            events = events,
            onFireRifle = { _, _ -> },
            onVehiclePrimaryFire = { _, _ -> },
            onVehicleSecondaryFire = { _, _ -> },
        )
        assertTrue(hostage.rescued)

        // Move squad onto LZ_PAD and verify hostage follows and extracts
        alpha.x = map.tileCenterX(10)
        alpha.y = map.tileCenterY(10)
        for (i in 0 until 120) {
            sys.stepControlledAndOverwatch(
                troopers = listOf(alpha),
                vehicles = emptyList(),
                enemies = emptyList(),
                hostages = listOf(hostage),
                civilians = emptyList(),
                activeTeam = FireteamId.ALPHA,
                input = InputState(),
                tileMap = map,
                ruleset = Ruleset.TACTICAL,
                missionLabel = "T1-M1 P2",
                roster = RecruitRosterState(),
                rng = SplitMix64(3L),
                dt = 1f / 30f,
                events = events,
                onFireRifle = { _, _ -> },
                onVehiclePrimaryFire = { _, _ -> },
                onVehicleSecondaryFire = { _, _ -> },
            )
            if (hostage.extracted) break
        }
        assertTrue(hostage.extracted)
    }

    @Test
    fun jeepBoardsUpTo4SeatsAndBoostsOnRoads() {
        val sys = SquadAndVehicleSystem()
        val map = TileMap(20, 20, 32f)
        for (c in 0 until 20) map.setTile(c, 5, TileType.ROAD)
        val troopers = (1..5).map { Trooper(it, "T$it", x = 100f, y = map.tileCenterY(5)) }
        val jeep = Vehicle(20, VehicleType.JEEP, x = 110f, y = map.tileCenterY(5))
        val events = mutableListOf<SimEvent>()

        assertTrue(sys.toggleBoardOrExit(troopers, listOf(jeep), FireteamId.ALL, map, events))
        assertEquals(4, troopers.count { it.vehicleId == jeep.id })
        assertTrue(jeep.occupiedByPlayer)

        sys.stepControlledAndOverwatch(
            troopers = troopers,
            vehicles = listOf(jeep),
            enemies = emptyList(),
            hostages = emptyList(),
            civilians = emptyList(),
            activeTeam = FireteamId.ALL,
            input = InputState(moveX = 1f, moveY = 0f),
            tileMap = map,
            ruleset = Ruleset.TACTICAL,
            missionLabel = "T1-M2 P2",
            roster = RecruitRosterState(),
            rng = SplitMix64(5L),
            dt = 0.5f,
            events = events,
            onFireRifle = { _, _ -> },
            onVehiclePrimaryFire = { _, _ -> },
            onVehicleSecondaryFire = { _, _ -> },
        )
        // Road boost: 215 * 1.2 = 258 u/s -> +129 u in 0.5s
        assertTrue(jeep.x > 235f)
    }

    @Test
    fun skidooIgnoresIceSlipAndSteersCrisply() {
        val sys = SquadAndVehicleSystem()
        val map = TileMap(20, 20, 32f)
        for (c in 0 until 20) for (r in 0 until 20) map.setTile(c, r, TileType.ICE)
        val trooper = Trooper(1, "JULES", x = 160f, y = 160f)
        val skidoo = Vehicle(21, VehicleType.SKIDOO, x = 160f, y = 160f)
        val events = mutableListOf<SimEvent>()

        assertTrue(sys.toggleBoardOrExit(listOf(trooper), listOf(skidoo), FireteamId.ALL, map, events))
        sys.stepControlledAndOverwatch(
            troopers = listOf(trooper),
            vehicles = listOf(skidoo),
            enemies = emptyList(),
            hostages = emptyList(),
            civilians = emptyList(),
            activeTeam = FireteamId.ALL,
            input = InputState(moveX = 1f, moveY = 0f),
            tileMap = map,
            ruleset = Ruleset.TACTICAL,
            missionLabel = "T2-M4 P1",
            roster = RecruitRosterState(),
            rng = SplitMix64(6L),
            dt = 0.25f,
            events = events,
            onFireRifle = { _, _ -> },
            onVehiclePrimaryFire = { _, _ -> },
            onVehicleSecondaryFire = { _, _ -> },
        )
        // Stop input and verify Skidoo halts crisply without ice drift
        sys.stepControlledAndOverwatch(
            troopers = listOf(trooper),
            vehicles = listOf(skidoo),
            enemies = emptyList(),
            hostages = emptyList(),
            civilians = emptyList(),
            activeTeam = FireteamId.ALL,
            input = InputState(moveX = 0f, moveY = 0f),
            tileMap = map,
            ruleset = Ruleset.TACTICAL,
            missionLabel = "T2-M4 P1",
            roster = RecruitRosterState(),
            rng = SplitMix64(6L),
            dt = 1f / 60f,
            events = events,
            onFireRifle = { _, _ -> },
            onVehiclePrimaryFire = { _, _ -> },
            onVehicleSecondaryFire = { _, _ -> },
        )
        assertEquals(0f, skidoo.vx, 0.001f)
    }

    @Test
    fun tankCrushesSandbagsAndMinesSafely() {
        val sys = SquadAndVehicleSystem()
        val map = TileMap(20, 20, 32f)
        map.setTile(6, 5, TileType.SANDBAGS)
        map.setTile(7, 5, TileType.MINE)
        val trooper = Trooper(1, "JULES", x = map.tileCenterX(5), y = map.tileCenterY(5))
        val tank = Vehicle(22, VehicleType.TANK, x = map.tileCenterX(5), y = map.tileCenterY(5))
        val events = mutableListOf<SimEvent>()
        assertTrue(sys.toggleBoardOrExit(listOf(trooper), listOf(tank), FireteamId.ALL, map, events))

        for (i in 0 until 25) {
            sys.stepControlledAndOverwatch(
                troopers = listOf(trooper),
                vehicles = listOf(tank),
                enemies = emptyList(),
                hostages = emptyList(),
                civilians = emptyList(),
                activeTeam = FireteamId.ALL,
                input = InputState(moveX = 1f, moveY = 0f),
                tileMap = map,
                ruleset = Ruleset.CLASSIC_1993,
                missionLabel = "T2-M5 P2",
                roster = RecruitRosterState(),
                rng = SplitMix64(7L),
                dt = 1f / 30f,
                events = events,
                onFireRifle = { _, _ -> },
                onVehiclePrimaryFire = { _, _ -> },
                onVehicleSecondaryFire = { _, _ -> },
            )
        }
        assertEquals(TileType.GROUND, map.getTile(6, 5))
        assertEquals(TileType.GROUND, map.getTile(7, 5))
        assertTrue(trooper.alive)
        assertEquals(VehicleType.TANK.maxHp, tank.hp, 0.01f)
    }

    @Test
    fun chopperFliesOverDeepWaterAndWalls() {
        val sys = SquadAndVehicleSystem()
        val map = TileMap(20, 20, 32f)
        map.setTile(6, 5, TileType.DEEP_WATER)
        map.setTile(7, 5, TileType.WALL)
        val trooper = Trooper(1, "JULES", x = map.tileCenterX(5), y = map.tileCenterY(5))
        val chopper = Vehicle(23, VehicleType.CHOPPER, x = map.tileCenterX(5), y = map.tileCenterY(5))
        val events = mutableListOf<SimEvent>()
        assertTrue(sys.toggleBoardOrExit(listOf(trooper), listOf(chopper), FireteamId.ALL, map, events))

        for (i in 0 until 20) {
            sys.stepControlledAndOverwatch(
                troopers = listOf(trooper),
                vehicles = listOf(chopper),
                enemies = emptyList(),
                hostages = emptyList(),
                civilians = emptyList(),
                activeTeam = FireteamId.ALL,
                input = InputState(moveX = 1f, moveY = 0f),
                tileMap = map,
                ruleset = Ruleset.TACTICAL,
                missionLabel = "T4-M10 P1",
                roster = RecruitRosterState(),
                rng = SplitMix64(8L),
                dt = 1f / 60f,
                events = events,
                onFireRifle = { _, _ -> },
                onVehiclePrimaryFire = { _, _ -> },
                onVehicleSecondaryFire = { _, _ -> },
            )
        }
        assertTrue(chopper.x > map.tileCenterX(6))
    }

    @Test
    fun chopperBlocksDisembarkOverDeepWaterAndAllowsOverGround() {
        val sys = SquadAndVehicleSystem()
        val map = TileMap(20, 20, 32f)
        map.setTile(6, 5, TileType.DEEP_WATER)
        val trooper = Trooper(1, "JULES", x = map.tileCenterX(5), y = map.tileCenterY(5))
        val chopper = Vehicle(23, VehicleType.CHOPPER, x = map.tileCenterX(5), y = map.tileCenterY(5))
        val events = mutableListOf<SimEvent>()
        assertTrue(sys.toggleBoardOrExit(listOf(trooper), listOf(chopper), FireteamId.ALL, map, events))

        chopper.x = map.tileCenterX(6)
        chopper.y = map.tileCenterY(5)
        assertFalse(sys.toggleBoardOrExit(listOf(trooper), listOf(chopper), FireteamId.ALL, map, events))
        assertEquals(chopper.id, trooper.vehicleId)

        chopper.x = map.tileCenterX(5)
        assertTrue(sys.toggleBoardOrExit(listOf(trooper), listOf(chopper), FireteamId.ALL, map, events))
        assertEquals(null, trooper.vehicleId)
    }

    @Test
    fun boardOutOfRangeReturnsFalse() {
        val sys = SquadAndVehicleSystem()
        val map = TileMap(20, 20, 32f)
        val trooper = Trooper(1, "JULES", x = 64f, y = 64f)
        val jeep = Vehicle(20, VehicleType.JEEP, x = 220f, y = 64f) // > 42 u
        assertFalse(sys.toggleBoardOrExit(listOf(trooper), listOf(jeep), FireteamId.ALL, map, mutableListOf()))
    }

    @Test
    fun destroyedChopperOverWallOrQuicksandEjectsTacticalTrooperToSafeTileAndMovesFreely() {
        val sys = SquadAndVehicleSystem()
        val combat = CombatAndOrdnanceSystem()

        for (hazard in listOf(TileType.WALL, TileType.QUICKSAND)) {
            val map = TileMap(20, 20, 32f)
            map.setTile(6, 5, hazard)
            val trooper = Trooper(1, "JULES", x = map.tileCenterX(5), y = map.tileCenterY(5), hp = 3, maxHp = 3)
            val chopper = Vehicle(24, VehicleType.CHOPPER, x = map.tileCenterX(5), y = map.tileCenterY(5))
            assertTrue(sys.toggleBoardOrExit(listOf(trooper), listOf(chopper), FireteamId.ALL, map, mutableListOf()))

            // Hover directly over the hazard tile with low HP so one enemy bullet destroys the chopper
            chopper.x = map.tileCenterX(6)
            chopper.y = map.tileCenterY(5)
            trooper.x = chopper.x
            trooper.y = chopper.y
            trooper.quicksandTimer = 1.2f
            chopper.hp = 10f

            // Place enemy bullet just outside the wall tile (col 5, GROUND) within the 28 u vehicle hit radius
            val projectiles = mutableListOf(
                Projectile(
                    id = 600,
                    kind = ProjectileKind.ENEMY_BULLET,
                    fromPlayer = false,
                    x = map.tileCenterX(6) - 22f,
                    y = map.tileCenterY(5),
                    vx = 100f,
                    vy = 0f,
                    damage = 1f,
                ),
            )
            combat.stepProjectilesAndExplosions(
                projectiles = projectiles,
                telegraphs = mutableListOf(),
                explosions = mutableListOf(),
                scorches = mutableListOf(),
                troopers = listOf(trooper),
                enemies = mutableListOf(),
                structures = mutableListOf(),
                vehicles = mutableListOf(chopper),
                barrels = mutableListOf(),
                civilians = mutableListOf(),
                boss = null,
                tileMap = map,
                ruleset = Ruleset.TACTICAL,
                missionLabel = "T4-M10 P1",
                roster = RecruitRosterState(),
                dt = 0.016f,
                events = mutableListOf(),
                onScoreGain = {},
                onCivilianPenalty = {},
                onBossDefeated = {},
            )

            assertTrue("Chopper should be destroyed over $hazard", chopper.destroyed)
            assertTrue("Tactical trooper should survive over $hazard", trooper.alive)
            assertEquals(null, trooper.vehicleId)
            assertEquals(1, trooper.hp)
            assertEquals(0f, trooper.quicksandTimer, 0.001f)
            assertFalse("Ejected trooper must not be on blocked tile for $hazard", map.isBlockedForUnit(trooper.x, trooper.y, null))
            assertTrue("Ejected trooper must not land on QUICKSAND for $hazard", map.tileAtWorld(trooper.x, trooper.y) != TileType.QUICKSAND)
            assertTrue("Ejected trooper must not land on DEEP_WATER for $hazard", map.tileAtWorld(trooper.x, trooper.y) != TileType.DEEP_WATER)

            val ejectX = trooper.x
            val ejectY = trooper.y
            repeat(15) {
                sys.stepControlledAndOverwatch(
                    troopers = listOf(trooper),
                    vehicles = listOf(chopper),
                    enemies = emptyList(),
                    hostages = emptyList(),
                    civilians = emptyList(),
                    activeTeam = FireteamId.ALL,
                    input = InputState(moveX = 0f, moveY = 1f),
                    tileMap = map,
                    ruleset = Ruleset.TACTICAL,
                    missionLabel = "T4-M10 P1",
                    roster = RecruitRosterState(),
                    rng = SplitMix64(9L),
                    dt = 1f / 60f,
                    events = mutableListOf(),
                    onFireRifle = { _, _ -> },
                    onVehiclePrimaryFire = { _, _ -> },
                    onVehicleSecondaryFire = { _, _ -> },
                )
            }
            assertTrue(
                "Ejected trooper should move freely after ejection from $hazard",
                trooper.y > ejectY + 15f && trooper.x == ejectX,
            )
        }
    }

    @Test
    fun resetAllProgressClearsLiveEntitiesAndRestoresReadyState() {
        val engine = PlatoonEngine(seed = 99L)
        engine.startNewCampaign(Ruleset.TACTICAL)
        engine.deployFromMemorialHill()
        engine.input.moveX = 1f
        engine.input.aimX = 0.5f
        engine.input.firingRifle = true
        engine.toggleSplitOrRegroup()

        val fresh = SaveData()
        engine.resetAllProgress(fresh)

        assertEquals(GamePhase.READY, engine.phase)
        assertEquals(0, engine.score)
        assertEquals(0, engine.phaseScore)
        assertEquals(1, engine.blitzCombo)
        assertEquals(0f, engine.blitzComboTimer, 0.001f)
        assertEquals(null, engine.boss)
        assertEquals(null, engine.lastDebrief)
        assertFalse(engine.newHighScoreAchieved)
        assertFalse(engine.isSquadSplit)
        assertEquals(FireteamId.ALL, engine.activeFireteam)
        assertEquals(0f, engine.trauma, 0.001f)
        assertEquals(OrdnanceType.GRENADE, engine.selectedOrdnance)
        assertEquals(0f, engine.input.moveX, 0.001f)
        assertEquals(0f, engine.input.aimX, 0.001f)
        assertFalse(engine.input.firingRifle)
        assertTrue(engine.troopers.isEmpty())
        assertTrue(engine.enemies.isEmpty())
        assertTrue(engine.structures.isEmpty())
        assertTrue(engine.vehicles.isEmpty())
        assertTrue(engine.projectiles.isEmpty())
        assertEquals(0, engine.roster.nextRecruitIndex)
        assertTrue(engine.roster.fallenLedger.isEmpty())
    }
}
