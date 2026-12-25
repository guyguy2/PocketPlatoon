package com.happypuppy.pocketplatoon.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class CombatOrdnanceAndBossTest {

    @Test
    fun playerRiflesNeverHarmAlliesAndRicochetOffStructures() {
        val combat = CombatAndOrdnanceSystem()
        val map = TileMap(20, 20, 32f)
        val ally = Trooper(1, "JULES", x = 150f, y = 160f, hp = 3, maxHp = 3)
        val shooter = Trooper(2, "PIPS", x = 100f, y = 160f, hp = 3, maxHp = 3)
        val hut = Structure(30, StructureKind.HUT_JUNGLE, x = 220f, y = 160f)
        val projectiles = mutableListOf(
            Projectile(100, ProjectileKind.PLAYER_BULLET, fromPlayer = true, x = 148f, y = 160f, vx = 560f, vy = 0f, ownerTrooperId = shooter.id),
            Projectile(101, ProjectileKind.PLAYER_BULLET, fromPlayer = true, x = 212f, y = 160f, vx = 560f, vy = 0f, ownerTrooperId = shooter.id),
        )
        val events = mutableListOf<SimEvent>()
        combat.stepProjectilesAndExplosions(
            projectiles = projectiles,
            telegraphs = mutableListOf(),
            explosions = mutableListOf(),
            scorches = mutableListOf(),
            troopers = listOf(shooter, ally),
            enemies = mutableListOf(),
            structures = mutableListOf(hut),
            vehicles = mutableListOf(),
            barrels = mutableListOf(),
            civilians = mutableListOf(),
            boss = null,
            tileMap = map,
            ruleset = Ruleset.CLASSIC_1993,
            missionLabel = "T1-M1 P1",
            roster = RecruitRosterState(),
            dt = 0.016f,
            events = events,
            onScoreGain = {},
            onCivilianPenalty = {},
            onBossDefeated = {},
        )
        assertTrue(ally.alive)
        assertEquals(3, ally.hp)
        assertEquals(hut.maxHp, hut.hp, 0.01f)
        assertTrue(events.any { it is SimEvent.MetalRicochet })
    }

    @Test
    fun grenadeArcsOverWallAndDestroysHutBeyondIt() {
        val combat = CombatAndOrdnanceSystem()
        val map = TileMap(20, 20, 32f)
        map.setTile(6, 5, TileType.WALL) // wall at x=208
        val hut = Structure(31, StructureKind.HUT_JUNGLE, x = 280f, y = map.tileCenterY(5))
        val inv = OrdnanceInventory(grenades = 3)
        val projectiles = mutableListOf<Projectile>()
        val events = mutableListOf<SimEvent>()
        assertTrue(
            combat.fireOrdnance(
                type = OrdnanceType.GRENADE,
                originX = 120f,
                originY = map.tileCenterY(5),
                aimAngleRad = 0f,
                aimDistRatio = 0.76f,
                leadRank = 1,
                ownerTrooperId = 1,
                inventory = inv,
                nextId = { 200 },
                projectiles = projectiles,
                telegraphs = mutableListOf(),
                events = events,
            ),
        )
        assertEquals(2, inv.grenades)
        val structures = mutableListOf(hut)
        repeat(80) {
            combat.stepProjectilesAndExplosions(
                projectiles = projectiles,
                telegraphs = mutableListOf(),
                explosions = mutableListOf(),
                scorches = mutableListOf(),
                troopers = emptyList(),
                enemies = mutableListOf(),
                structures = structures,
                vehicles = mutableListOf(),
                barrels = mutableListOf(),
                civilians = mutableListOf(),
                boss = null,
                tileMap = map,
                ruleset = Ruleset.TACTICAL,
                missionLabel = "T1-M1 P1",
                roster = RecruitRosterState(),
                dt = 1f / 60f,
                events = events,
                onScoreGain = {},
                onCivilianPenalty = {},
                onBossDefeated = {},
            )
        }
        assertTrue("Grenade arc should clear wall and damage/destroy hut", hut.hp < hut.maxHp)
    }

    @Test
    fun homingMissileCurvesAroundAngleToHitArmorWith50PercentBonus() {
        val combat = CombatAndOrdnanceSystem()
        val map = TileMap(24, 24, 32f)
        val bunker = Structure(32, StructureKind.BUNKER_CONCRETE, x = 240f, y = 300f)
        val inv = OrdnanceInventory(homing = 2)
        val projectiles = mutableListOf<Projectile>()
        combat.fireOrdnance(
            type = OrdnanceType.HOMING,
            originX = 120f,
            originY = 180f,
            aimAngleRad = 0f, // Fired due east, bunker is northeast
            aimDistRatio = 1f,
            leadRank = 1,
            ownerTrooperId = 1,
            inventory = inv,
            nextId = { 210 },
            projectiles = projectiles,
            telegraphs = mutableListOf(),
            events = mutableListOf(),
        )
        repeat(90) {
            combat.stepProjectilesAndExplosions(
                projectiles = projectiles,
                telegraphs = mutableListOf(),
                explosions = mutableListOf(),
                scorches = mutableListOf(),
                troopers = emptyList(),
                enemies = mutableListOf(),
                structures = mutableListOf(bunker),
                vehicles = mutableListOf(),
                barrels = mutableListOf(),
                civilians = mutableListOf(),
                boss = null,
                tileMap = map,
                ruleset = Ruleset.TACTICAL,
                missionLabel = "T2-M6 P1",
                roster = RecruitRosterState(),
                dt = 1f / 60f,
                events = mutableListOf(),
                onScoreGain = {},
                onCivilianPenalty = {},
                onBossDefeated = {},
            )
        }
        assertTrue("Homing missile should curve and destroy 170HP bunker (150 * 1.5 = 225 dmg)", bunker.destroyed)
    }

    @Test
    fun empDisablesTurretsLaserGatesAndBossShieldWithZeroFleshDamage() {
        val combat = CombatAndOrdnanceSystem()
        val map = TileMap(20, 20, 32f)
        map.setTile(6, 5, TileType.LASER_GATE)
        val ally = Trooper(1, "JULES", x = map.tileCenterX(6), y = map.tileCenterY(5), hp = 3, maxHp = 3)
        val turret = Structure(33, StructureKind.TURRET_GUN, x = map.tileCenterX(6) + 20f, y = map.tileCenterY(5))
        val boss = BossEntity(BossType.XENO_OVERMIND_CORE, x = map.tileCenterX(6) + 28f, y = map.tileCenterY(5))

        combat.triggerBlast(
            cx = map.tileCenterX(6),
            cy = map.tileCenterY(5),
            radius = OrdnanceType.EMP.blastRadius,
            damage = 0f,
            isEmp = true,
            armorBonus = false,
            fromPlayer = true,
            ownerTrooperId = 1,
            troopers = listOf(ally),
            enemies = mutableListOf(),
            structures = mutableListOf(turret),
            vehicles = mutableListOf(),
            barrels = mutableListOf(),
            civilians = mutableListOf(),
            boss = boss,
            tileMap = map,
            ruleset = Ruleset.CLASSIC_1993,
            missionLabel = "T4-M12 P2",
            roster = RecruitRosterState(),
            explosions = mutableListOf(),
            scorches = mutableListOf(),
            events = mutableListOf(),
            onScoreGain = {},
            onCivilianPenalty = {},
            onBossDefeated = {},
        )
        assertEquals(3, ally.hp)
        assertTrue(ally.alive)
        assertEquals(TileType.GROUND, map.getTile(6, 5))
        assertTrue(turret.empTimer >= 4.4f)
        assertEquals(0f, boss.shieldHp, 0.01f)
    }

    @Test
    fun airstrikeCreatesFourTelegraphsWith1_2SecondLead() {
        val combat = CombatAndOrdnanceSystem()
        val inv = OrdnanceInventory(airstrike = 1)
        val telegraphs = mutableListOf<TelegraphZone>()
        assertTrue(
            combat.fireOrdnance(
                type = OrdnanceType.AIRSTRIKE,
                originX = 100f,
                originY = 200f,
                aimAngleRad = 0f,
                aimDistRatio = 0.8f,
                leadRank = 1,
                ownerTrooperId = 1,
                inventory = inv,
                nextId = { 300 },
                projectiles = mutableListOf(),
                telegraphs = telegraphs,
                events = mutableListOf(),
            ),
        )
        assertEquals(4, telegraphs.size)
        assertTrue(telegraphs.all { it.remaining >= 1.2f && it.isAirstrike })
    }

    @Test
    fun explosiveFriendlyFireCapsAt35PercentInTacticalAndKillsInClassic1993() {
        val combat = CombatAndOrdnanceSystem()
        val map = TileMap(16, 16, 32f)
        val tacticalTrooper = Trooper(1, "JULES", x = 160f, y = 160f, hp = 3, maxHp = 3)
        combat.triggerBlast(
            cx = 165f, cy = 160f, radius = 46f, damage = 90f, isEmp = false, armorBonus = false,
            fromPlayer = true, ownerTrooperId = 1, troopers = listOf(tacticalTrooper),
            enemies = mutableListOf(), structures = mutableListOf(), vehicles = mutableListOf(),
            barrels = mutableListOf(), civilians = mutableListOf(), boss = null, tileMap = map,
            ruleset = Ruleset.TACTICAL, missionLabel = "T1-M1 P1", roster = RecruitRosterState(),
            explosions = mutableListOf(), scorches = mutableListOf(), events = mutableListOf(),
            onScoreGain = {}, onCivilianPenalty = {}, onBossDefeated = {},
        )
        assertTrue(tacticalTrooper.alive)
        assertEquals(2, tacticalTrooper.hp)

        val classicTrooper = Trooper(2, "PIPS", x = 160f, y = 160f, hp = 1, maxHp = 1)
        combat.triggerBlast(
            cx = 165f, cy = 160f, radius = 46f, damage = 90f, isEmp = false, armorBonus = false,
            fromPlayer = true, ownerTrooperId = 2, troopers = listOf(classicTrooper),
            enemies = mutableListOf(), structures = mutableListOf(), vehicles = mutableListOf(),
            barrels = mutableListOf(), civilians = mutableListOf(), boss = null, tileMap = map,
            ruleset = Ruleset.CLASSIC_1993, missionLabel = "T1-M1 P1", roster = RecruitRosterState(),
            explosions = mutableListOf(), scorches = mutableListOf(), events = mutableListOf(),
            onScoreGain = {}, onCivilianPenalty = {}, onBossDefeated = {},
        )
        assertFalse(classicTrooper.alive)
    }

    @Test
    fun fuelBarrelChainReactionDestroysAdjacentStructuresAndBarrels() {
        val combat = CombatAndOrdnanceSystem()
        val map = TileMap(20, 20, 32f)
        val b1 = FuelBarrel(1, x = 200f, y = 200f)
        val b2 = FuelBarrel(2, x = 235f, y = 200f)
        val hut = Structure(3, StructureKind.HUT_JUNGLE, x = 250f, y = 200f)
        val projectiles = mutableListOf(
            Projectile(99, ProjectileKind.PLAYER_BULLET, fromPlayer = true, x = 195f, y = 200f, vx = 560f, vy = 0f, damage = 30f),
        )
        combat.stepProjectilesAndExplosions(
            projectiles = projectiles,
            telegraphs = mutableListOf(),
            explosions = mutableListOf(),
            scorches = mutableListOf(),
            troopers = emptyList(),
            enemies = mutableListOf(),
            structures = mutableListOf(hut),
            vehicles = mutableListOf(),
            barrels = mutableListOf(b1, b2),
            civilians = mutableListOf(),
            boss = null,
            tileMap = map,
            ruleset = Ruleset.TACTICAL,
            missionLabel = "T1-M1 P1",
            roster = RecruitRosterState(),
            dt = 0.016f,
            events = mutableListOf(),
            onScoreGain = {},
            onCivilianPenalty = {},
            onBossDefeated = {},
        )
        assertTrue(b1.detonated)
        assertTrue(b2.detonated)
        assertTrue(hut.destroyed)
    }

    @Test
    fun spawnerCapDoesNotExceed14ActiveHostiles() {
        val combat = CombatAndOrdnanceSystem()
        val map = TileMap(24, 24, 32f)
        val trooper = Trooper(1, "JULES", x = 120f, y = 120f)
        val huts = (1..4).map { Structure(it, StructureKind.HUT_JUNGLE, x = 200f + it * 80f, y = 300f, spawnTimer = 0.01f) }.toMutableList()
        val enemies = (1..14).map { EnemyUnit(100 + it, EnemyKind.GRUNT, x = 400f, y = 400f) }.toMutableList()
        combat.stepEnemiesAndStructures(
            enemies = enemies,
            structures = huts,
            troopers = listOf(trooper),
            vehicles = emptyList(),
            tileMap = map,
            projectiles = mutableListOf(),
            nextId = { 900 },
            rng = SplitMix64(11L),
            defaultEnemyKind = EnemyKind.GRUNT,
            dt = 0.05f,
        )
        assertEquals(14, enemies.count { it.alive })
    }

    @Test
    fun allFourSectorBossesHaveFairTelegraphsAtLeast0_75Seconds() {
        val bossSystem = BossAiSystem()
        val map = TileMap(44, 28, 32f)
        val trooper = Trooper(1, "JULES", x = 300f, y = 400f)
        val rng = SplitMix64(22L)
        var id = 1

        for (type in BossType.entries) {
            val boss = BossEntity(type, x = 900f, y = 400f, attackTimer = 0.01f)
            val telegraphs = mutableListOf<TelegraphZone>()
            val projectiles = mutableListOf<Projectile>()
            bossSystem.stepBoss(
                boss = boss,
                troopers = listOf(trooper),
                enemies = mutableListOf(),
                projectiles = projectiles,
                telegraphs = telegraphs,
                tileMap = map,
                nextId = { id++ },
                rng = rng,
                dt = 0.05f,
                events = mutableListOf(),
            )
            assertTrue("Boss $type must emit telegraphs", telegraphs.isNotEmpty())
            for (z in telegraphs) {
                assertTrue(
                    "Boss $type telegraph ${z.totalDuration}s < 0.75s",
                    z.totalDuration >= BossAiSystem.MIN_FAIR_TELEGRAPH_SECONDS,
                )
            }
        }
    }

    @Test
    fun frostfireDreadnoughtAlternatesAirborneAndGroundedPhases() {
        val bossSystem = BossAiSystem()
        val map = TileMap(44, 28, 32f)
        val trooper = Trooper(1, "JULES", x = 300f, y = 400f)
        val boss = BossEntity(BossType.FROSTFIRE_DREADNOUGHT, x = 900f, y = 400f)
        var sawAirborne = false
        var sawGrounded = false
        for (i in 0 until 150) {
            bossSystem.stepBoss(
                boss = boss,
                troopers = listOf(trooper),
                enemies = mutableListOf(),
                projectiles = mutableListOf(),
                telegraphs = mutableListOf(),
                tileMap = map,
                nextId = { i + 1 },
                rng = SplitMix64(33L),
                dt = 0.05f,
                events = mutableListOf(),
            )
            if (boss.airborne) sawAirborne = true else sawGrounded = true
        }
        assertTrue(sawAirborne && sawGrounded)
    }

    @Test
    fun syndicateArmoredTrainDetachesTurretCarsAsHpDrops() {
        val bossSystem = BossAiSystem()
        val map = TileMap(44, 28, 32f)
        val trooper = Trooper(1, "JULES", x = 300f, y = 400f)
        val boss = BossEntity(BossType.SYNDICATE_ARMORED_TRAIN, x = 700f, y = 400f)
        assertEquals(3, boss.turretCarCount)

        boss.hp = boss.maxHp * 0.5f
        bossSystem.stepBoss(boss, listOf(trooper), mutableListOf(), mutableListOf(), mutableListOf(), map, { 1 }, SplitMix64(4L), 0.05f, mutableListOf())
        assertEquals(2, boss.turretCarCount)

        boss.hp = boss.maxHp * 0.2f
        bossSystem.stepBoss(boss, listOf(trooper), mutableListOf(), mutableListOf(), mutableListOf(), map, { 2 }, SplitMix64(4L), 0.05f, mutableListOf())
        assertEquals(1, boss.turretCarCount)
    }

    @Test
    fun aimPreviewFlagsAllyInsideBlastRadius() {
        val combat = CombatAndOrdnanceSystem()
        val ally = Trooper(1, "JULES", x = 200f, y = 200f)
        val preview = combat.computeAimPreview(
            ordnance = OrdnanceType.GRENADE,
            originX = 100f,
            originY = 200f,
            aimAngleRad = 0f,
            aimDistRatio = 0.48f, // ~100.8 u east -> lands right on ally at x=200.8
            leadRank = 1,
            troopers = listOf(ally),
        )
        assertTrue(preview.active)
        assertTrue(preview.allyInBlast)
    }

    @Test
    fun turretRocketDealsRawDamageToOccupiedTankWhileEnemyBulletDeals14x() {
        val combat = CombatAndOrdnanceSystem()
        val squad = SquadAndVehicleSystem()
        val map = TileMap(20, 20, 32f)
        val trooper = Trooper(1, "JULES", x = 200f, y = 200f, hp = 3, maxHp = 3)
        val tank = Vehicle(20, VehicleType.TANK, x = 200f, y = 200f)
        assertEquals(420f, tank.hp, 0.01f)
        assertTrue(squad.toggleBoardOrExit(listOf(trooper), listOf(tank), FireteamId.ALL, map, mutableListOf()))
        assertTrue(tank.occupiedByPlayer)

        val rocketProjectiles = mutableListOf(
            Projectile(
                id = 500,
                kind = ProjectileKind.ROCKET,
                fromPlayer = false,
                x = 190f,
                y = 200f,
                vx = 260f,
                vy = 0f,
                blastRadius = 36f,
                damage = 42f,
            ),
        )
        val rocketExplosions = mutableListOf<ExplosionFx>()
        val rocketEvents = mutableListOf<SimEvent>()
        combat.stepProjectilesAndExplosions(
            projectiles = rocketProjectiles,
            telegraphs = mutableListOf(),
            explosions = rocketExplosions,
            scorches = mutableListOf(),
            troopers = listOf(trooper),
            enemies = mutableListOf(),
            structures = mutableListOf(),
            vehicles = mutableListOf(tank),
            barrels = mutableListOf(),
            civilians = mutableListOf(),
            boss = null,
            tileMap = map,
            ruleset = Ruleset.TACTICAL,
            missionLabel = "T2-M5 P1",
            roster = RecruitRosterState(),
            dt = 0.016f,
            events = rocketEvents,
            onScoreGain = {},
            onCivilianPenalty = {},
            onBossDefeated = {},
        )
        assertFalse(tank.destroyed)
        assertEquals(378f, tank.hp, 0.01f)
        assertEquals(1, rocketExplosions.size)
        assertEquals(36f, rocketExplosions[0].radius, 0.01f)
        assertTrue(rocketEvents.any { it is SimEvent.ExplosionSmall })

        val bulletProjectiles = mutableListOf(
            Projectile(
                id = 501,
                kind = ProjectileKind.ENEMY_BULLET,
                fromPlayer = false,
                x = 190f,
                y = 200f,
                vx = 290f,
                vy = 0f,
                blastRadius = 0f,
                damage = 1f,
            ),
        )
        val bulletExplosions = mutableListOf<ExplosionFx>()
        val bulletEvents = mutableListOf<SimEvent>()
        combat.stepProjectilesAndExplosions(
            projectiles = bulletProjectiles,
            telegraphs = mutableListOf(),
            explosions = bulletExplosions,
            scorches = mutableListOf(),
            troopers = listOf(trooper),
            enemies = mutableListOf(),
            structures = mutableListOf(),
            vehicles = mutableListOf(tank),
            barrels = mutableListOf(),
            civilians = mutableListOf(),
            boss = null,
            tileMap = map,
            ruleset = Ruleset.TACTICAL,
            missionLabel = "T2-M5 P1",
            roster = RecruitRosterState(),
            dt = 0.016f,
            events = bulletEvents,
            onScoreGain = {},
            onCivilianPenalty = {},
            onBossDefeated = {},
        )
        assertFalse(tank.destroyed)
        assertEquals(364f, tank.hp, 0.01f)
        assertTrue(bulletExplosions.isEmpty())
        assertTrue(bulletEvents.any { it is SimEvent.MetalRicochet })
    }

    @Test
    fun fillAimPreviewMutatesInPlaceAndCanBoardVehicleStateTracks012() {
        val combat = CombatAndOrdnanceSystem()
        val ally = Trooper(1, "JULES", x = 200f, y = 200f)
        val reusable = AimPreview()
        val filled = combat.fillAimPreview(
            out = reusable,
            ordnance = OrdnanceType.GRENADE,
            originX = 100f,
            originY = 200f,
            aimAngleRad = 0f,
            aimDistRatio = 0.48f,
            leadRank = 4,
            troopers = listOf(ally),
        )
        val computed = combat.computeAimPreview(
            ordnance = OrdnanceType.GRENADE,
            originX = 100f,
            originY = 200f,
            aimAngleRad = 0f,
            aimDistRatio = 0.48f,
            leadRank = 4,
            troopers = listOf(ally),
        )
        assertSame(reusable, filled)
        assertEquals(computed.active, filled.active)
        assertEquals(computed.ordnance, filled.ordnance)
        assertEquals(computed.targetX, filled.targetX, 0.001f)
        assertEquals(computed.targetY, filled.targetY, 0.001f)
        assertEquals(computed.blastRadius, filled.blastRadius, 0.001f)
        assertEquals(computed.allyInBlast, filled.allyInBlast)
        for (i in 0 until 10) {
            assertEquals(computed.arcPointsX[i], filled.arcPointsX[i], 0.001f)
            assertEquals(computed.arcPointsY[i], filled.arcPointsY[i], 0.001f)
        }

        val engine = PlatoonEngine(seed = 42L)
        engine.startNewCampaign(Ruleset.TACTICAL)
        engine.deployFromMemorialHill()
        engine.vehicles.clear()
        assertEquals(0, engine.canBoardVehicleState())
        assertFalse(engine.isPlayerInGroundVehicle())
        assertFalse(engine.isPlayerInChopper())

        val (cx, cy) = engine.getControlledCentroid()
        engine.vehicles.add(Vehicle(700, VehicleType.JEEP, x = cx + 8f, y = cy))
        assertEquals(1, engine.canBoardVehicleState())
        assertEquals(true to false, engine.canBoardOrExitVehicle())

        assertTrue(engine.toggleBoardOrExitVehicle())
        assertEquals(2, engine.canBoardVehicleState())
        assertEquals(true to true, engine.canBoardOrExitVehicle())
        assertTrue(engine.isPlayerInGroundVehicle())
        assertFalse(engine.isPlayerInChopper())

        val enginePreview = AimPreview(active = true)
        engine.input.aimX = 0f
        engine.input.aimY = 0f
        assertSame(enginePreview, engine.fillAimPreview(enginePreview))
        assertFalse(enginePreview.active)

        engine.input.aimX = 0.8f
        engine.input.aimY = 0.2f
        val expectedEnginePreview = engine.computeAimPreview(OrdnanceType.ROCKET)
        assertSame(enginePreview, engine.fillAimPreview(enginePreview, OrdnanceType.ROCKET))
        assertEquals(expectedEnginePreview.active, enginePreview.active)
        assertEquals(expectedEnginePreview.ordnance, enginePreview.ordnance)
        assertEquals(expectedEnginePreview.targetX, enginePreview.targetX, 0.001f)
        assertEquals(expectedEnginePreview.targetY, enginePreview.targetY, 0.001f)
    }
}
