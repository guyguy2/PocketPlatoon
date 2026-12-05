package com.happypuppy.pocketplatoon.sim

data class PhaseBlueprint(
    val theater: Int,
    val mission: Int,
    val phase: Int,
    val label: String,
    val title: String,
    val briefing: String,
    val biome: BiomeId,
    val weather: WeatherType,
    val defaultEnemyKind: EnemyKind,
    val squadSize: Int,
    val criticalCivilians: Boolean,
    val tileMap: TileMap,
    val spawnCol: Int,
    val spawnRow: Int,
    val lzCol: Int?,
    val lzRow: Int?,
    val startingOrdnance: OrdnanceInventory,
    val enemies: List<EnemyUnit>,
    val structures: List<Structure>,
    val vehicles: List<Vehicle>,
    val hostages: List<Hostage>,
    val civilians: List<Civilian>,
    val barrels: List<FuelBarrel>,
    val pickups: List<PickupItem>,
    val checkpoints: List<CheckpointBeacon>,
    val boss: BossEntity?,
)

object MissionCatalog {
    const val TOTAL_THEATERS = 4
    const val MISSIONS_PER_THEATER = 3
    const val PHASES_PER_MISSION = 2
    const val TOTAL_PHASES = TOTAL_THEATERS * MISSIONS_PER_THEATER * PHASES_PER_MISSION

    fun phaseIndex(theater: Int, mission: Int, phase: Int): Int =
        ((theater - 1) * MISSIONS_PER_THEATER + (mission - 1)) * PHASES_PER_MISSION + (phase - 1)

    fun coordsFromIndex(idx: Int): Triple<Int, Int, Int> {
        val clamped = idx.coerceIn(0, TOTAL_PHASES - 1)
        val theater = clamped / (MISSIONS_PER_THEATER * PHASES_PER_MISSION) + 1
        val rem = clamped % (MISSIONS_PER_THEATER * PHASES_PER_MISSION)
        val mission = rem / PHASES_PER_MISSION + 1
        val phase = rem % PHASES_PER_MISSION + 1
        return Triple(theater, mission, phase)
    }

    fun buildCampaignPhase(theater: Int, mission: Int, phase: Int): PhaseBlueprint {
        val idx = phaseIndex(theater, mission, phase)
        val (t, m, p) = coordsFromIndex(idx)
        val gm = (t - 1) * MISSIONS_PER_THEATER + m
        val label = "T$t-M$gm P$p"
        val rng = SplitMix64(0x504C4154L + idx * 977L)
        var nextId = 1

        val cols = 38 + (t - 1) * 4 + (if (p == 2) 2 else 0)
        val rows = 24 + (t - 1) * 2
        val map = TileMap(cols, rows, 32f)

        val biome = when (t) {
            1 -> BiomeId.JUNGLE
            2 -> if (gm == 4 || (gm == 6 && p == 2)) BiomeId.ARCTIC else BiomeId.DESERT
            3 -> BiomeId.TIMEWARP
            else -> BiomeId.XENO
        }
        val weather = when (biome) {
            BiomeId.JUNGLE -> WeatherType.RAIN
            BiomeId.ARCTIC -> WeatherType.SNOW
            BiomeId.DESERT -> WeatherType.SANDSTORM
            BiomeId.XENO -> WeatherType.SPORES
            BiomeId.TIMEWARP -> if (gm == 8) WeatherType.RAIN else WeatherType.NONE
        }
        val defaultEnemy = when {
            t == 3 && gm == 7 -> EnemyKind.KNIGHT
            t == 3 && gm == 8 -> EnemyKind.MOBSTER
            t == 3 && gm == 9 -> if (p == 1) EnemyKind.KNIGHT else EnemyKind.MOBSTER
            t == 4 -> EnemyKind.XENO
            else -> EnemyKind.GRUNT
        }

        // Border perimeter walls
        for (c in 0 until cols) {
            map.setTile(c, 0, TileType.WALL)
            map.setTile(c, rows - 1, TileType.WALL)
        }
        for (r in 0 until rows) {
            map.setTile(0, r, TileType.WALL)
            map.setTile(cols - 1, r, TileType.WALL)
        }

        // Main road lane across the middle-south
        val roadRow = rows / 2
        for (c in 2 until cols - 2) {
            map.setTile(c, roadRow, TileType.ROAD)
            if (roadRow + 1 < rows - 2) map.setTile(c, roadRow + 1, TileType.ROAD)
        }

        val spawnCol = 3
        val spawnRow = roadRow

        // Theater-specific terrain & tactical puzzle elements
        when (t) {
            1 -> {
                // Emerald Jungle: river crossing with bridge + shallow bank + sandbag lines
                val riverCol = cols / 2 - 2
                for (r in 1 until rows - 1) {
                    map.setTile(riverCol, r, TileType.DEEP_WATER)
                    map.setTile(riverCol + 1, r, TileType.SHALLOW_WATER)
                }
                // Bridge across main road + northern shallow ford
                map.setTile(riverCol, roadRow, TileType.BRIDGE)
                map.setTile(riverCol, roadRow + 1, TileType.BRIDGE)
                map.setTile(riverCol, 4, TileType.SHALLOW_WATER)
                map.setTile(riverCol, 5, TileType.SHALLOW_WATER)

                // Cover & tactical sandbags
                for (r in 5..8) {
                    map.setTile(riverCol + 5, r, TileType.SANDBAGS)
                }
                map.setTile(10, roadRow + 3, TileType.TREE)
                map.setTile(11, roadRow - 3, TileType.TREE)
                map.setTile(cols - 9, roadRow - 4, TileType.MUD)
                map.setTile(cols - 8, roadRow - 4, TileType.MUD)
                if (gm >= 2) {
                    map.setTile(riverCol + 4, roadRow - 2, TileType.MINE)
                    map.setTile(riverCol + 6, roadRow + 3, TileType.MINE)
                }
            }
            2 -> {
                if (biome == BiomeId.ARCTIC) {
                    // Frozen ice lake + snow pine cover + mines
                    for (c in 12..22) {
                        for (r in 5..14) {
                            if (r != roadRow && r != roadRow + 1) {
                                map.setTile(c, r, TileType.ICE)
                            }
                        }
                    }
                    map.setTile(15, roadRow + 4, TileType.MINE)
                    map.setTile(20, roadRow - 4, TileType.MINE)
                    map.setTile(25, roadRow + 3, TileType.CRACKED_WALL)
                    map.setTile(25, roadRow + 4, TileType.CRACKED_WALL)
                } else {
                    // Sandstorm: quicksand hazard pockets + cracked walls + canyon river
                    for (c in 13..16) {
                        map.setTile(c, roadRow - 4, TileType.QUICKSAND)
                        map.setTile(c, roadRow + 4, TileType.QUICKSAND)
                    }
                    for (r in 3..rows - 4) {
                        if (r != roadRow && r != roadRow + 1) {
                            map.setTile(cols / 2, r, TileType.CRACKED_WALL)
                        }
                    }
                    map.setTile(cols / 2 - 4, roadRow + 2, TileType.MINE)
                    map.setTile(cols / 2 + 4, roadRow - 2, TileType.MINE)
                }
            }
            3 -> {
                // Temporal Rift: Switch-gated castle portcullis / laser barrier & cracked stone walls
                val gateCol = cols / 2 + 2
                for (r in 1 until rows - 1) {
                    if (r == roadRow || r == roadRow + 1) {
                        map.linkSwitchToGate(GridPos(gateCol - 6, roadRow + 5), GridPos(gateCol, r))
                    } else if (r == 5 || r == 6) {
                        map.setTile(gateCol, r, TileType.CRACKED_WALL)
                    } else {
                        map.setTile(gateCol, r, TileType.WALL)
                    }
                }
                map.setTile(gateCol - 4, roadRow - 3, TileType.SPIKE_TRAP)
                map.setTile(gateCol + 5, roadRow + 3, TileType.SANDBAGS)
                map.setTile(gateCol + 5, roadRow + 4, TileType.SANDBAGS)
            }
            else -> {
                // Xeno Mothership: Paired teleporter flank pads + switch laser gates + cracked bulkheads
                val wallCol = cols / 2
                for (r in 1 until rows - 1) {
                    if (r == roadRow || r == roadRow + 1) {
                        map.linkSwitchToGate(GridPos(wallCol - 7, 5), GridPos(wallCol, r))
                    } else if (r == rows - 5) {
                        map.setTile(wallCol, r, TileType.CRACKED_WALL)
                    } else {
                        map.setTile(wallCol, r, TileType.WALL)
                    }
                }
                map.linkTeleporters(GridPos(7, rows - 5), GridPos(wallCol + 4, rows - 5))
                map.setTile(wallCol + 6, roadRow - 3, TileType.MINE)
                map.setTile(wallCol + 7, roadRow + 3, TileType.SPIKE_TRAP)
            }
        }

        val structures = mutableListOf<Structure>()
        val enemies = mutableListOf<EnemyUnit>()
        val vehicles = mutableListOf<Vehicle>()
        val hostages = mutableListOf<Hostage>()
        val civilians = mutableListOf<Civilian>()
        val barrels = mutableListOf<FuelBarrel>()
        val pickups = mutableListOf<PickupItem>()
        val checkpoints = mutableListOf<CheckpointBeacon>()

        val isBossPhase = (m % 3 == 0 && p == 2)
        val boss: BossEntity? = if (isBossPhase) {
            val bossType = when (t) {
                1 -> BossType.IRON_GOLIATH
                2 -> BossType.FROSTFIRE_DREADNOUGHT
                3 -> BossType.SYNDICATE_ARMORED_TRAIN
                else -> BossType.XENO_OVERMIND_CORE
            }
            BossEntity(
                type = bossType,
                x = map.tileCenterX(cols - 8),
                y = map.tileCenterY(roadRow),
            )
        } else {
            null
        }

        // Structures placed clearly on passable eastern compound positions
        val structKinds = when (t) {
            1 -> listOf(StructureKind.HUT_JUNGLE, StructureKind.TURRET_GUN)
            2 -> listOf(StructureKind.BUNKER_CONCRETE, StructureKind.TURRET_ROCKET)
            3 -> listOf(if (gm == 8) StructureKind.BUNKER_CONCRETE else StructureKind.CASTLE_TOWER, StructureKind.TURRET_GUN)
            else -> listOf(StructureKind.XENO_HIVE, StructureKind.TURRET_ROCKET)
        }
        val structPositions = listOf(
            GridPos(cols - 12, roadRow + 4),
            GridPos(cols - 10, roadRow - 4),
            GridPos(cols - 6, roadRow + 3),
            GridPos(cols - 6, roadRow - 3),
        )
        val numStructs = if (isBossPhase) 2 else (2 + (idx % 2)).coerceAtMost(4)
        for (i in 0 until numStructs) {
            val sp = structPositions[i]
            clearFootprint(map, sp.col, sp.row)
            val kind = if (i % 2 == 0) structKinds[0] else structKinds[1]
            structures.add(
                Structure(
                    id = nextId++,
                    kind = kind,
                    x = map.tileCenterX(sp.col),
                    y = map.tileCenterY(sp.row),
                    mandatory = true,
                ),
            )
        }

        // Initial enemy patrols
        val enemyCount = 5 + t * 2 + (if (p == 2) 2 else 0)
        for (i in 0 until enemyCount) {
            val ec = (cols / 2 - 2 + i * 2).coerceIn(10, cols - 4)
            val er = (roadRow + ((i % 5) - 2) * 2).coerceIn(3, rows - 4)
            clearFootprint(map, ec, er)
            enemies.add(
                EnemyUnit(
                    id = nextId++,
                    kind = defaultEnemy,
                    x = map.tileCenterX(ec),
                    y = map.tileCenterY(er),
                ),
            )
        }

        // Vehicles per theater
        when (t) {
            1 -> if (gm >= 2) {
                clearFootprint(map, 7, roadRow + 2)
                vehicles.add(Vehicle(nextId++, VehicleType.JEEP, map.tileCenterX(7), map.tileCenterY(roadRow + 2)))
            }
            2 -> {
                val vType = when {
                    biome == BiomeId.ARCTIC && gm == 4 -> VehicleType.SKIDOO
                    gm == 5 -> VehicleType.TANK
                    else -> VehicleType.CHOPPER
                }
                clearFootprint(map, 7, roadRow + 2)
                vehicles.add(Vehicle(nextId++, vType, map.tileCenterX(7), map.tileCenterY(roadRow + 2)))
                if (biome == BiomeId.ARCTIC && isBossPhase) {
                    clearFootprint(map, 7, roadRow - 3)
                    vehicles.add(Vehicle(nextId++, VehicleType.SKIDOO, map.tileCenterX(7), map.tileCenterY(roadRow - 3)))
                }
            }
            3 -> {
                val vType = if (gm == 8) VehicleType.JEEP else VehicleType.TANK
                clearFootprint(map, 7, roadRow + 2)
                vehicles.add(Vehicle(nextId++, vType, map.tileCenterX(7), map.tileCenterY(roadRow + 2)))
            }
            4 -> {
                clearFootprint(map, 7, roadRow + 2)
                vehicles.add(Vehicle(nextId++, VehicleType.CHOPPER, map.tileCenterX(7), map.tileCenterY(roadRow + 2)))
            }
        }

        // Hostages & Extraction LZ on hostage phases (every M1 P2, M2 P1, M5 P1, M7 P2, M10 P2)
        val hasHostages = (gm == 1 && p == 2) || (gm == 2 && p == 1) || (gm == 5 && p == 1) || (gm == 7 && p == 2) || (gm == 10 && p == 2)
        var lzCol: Int? = null
        var lzRow: Int? = null
        if (hasHostages) {
            lzCol = 5
            lzRow = roadRow - 2
            map.setTile(lzCol, lzRow, TileType.LZ_PAD)
            val hc1 = cols - 8
            val hr1 = roadRow + 5
            clearFootprint(map, hc1, hr1)
            hostages.add(Hostage(nextId++, map.tileCenterX(hc1), map.tileCenterY(hr1)))
            if (t >= 2) {
                val hc2 = cols - 11
                val hr2 = roadRow - 5
                clearFootprint(map, hc2, hr2)
                hostages.add(Hostage(nextId++, map.tileCenterX(hc2), map.tileCenterY(hr2)))
            }
        }

        // Civilians in Noir '28 & Village ops
        val hasCivilians = (t == 3 && gm == 8) || (t == 1 && gm == 2 && p == 1)
        if (hasCivilians) {
            for (ci in 0..1) {
                val cc = 12 + ci * 5
                val cr = roadRow - 4 + ci * 7
                clearFootprint(map, cc, cr)
                civilians.add(Civilian(nextId++, map.tileCenterX(cc), map.tileCenterY(cr)))
            }
        }

        // Fuel barrels near compounds for chain-reaction clearances
        for (sp in structPositions.take(numStructs)) {
            val bc = sp.col - 2
            val br = sp.row
            clearFootprint(map, bc, br)
            barrels.add(FuelBarrel(nextId++, map.tileCenterX(bc), map.tileCenterY(br)))
        }

        // Checkpoint beacon in the mid-map staging zone (used by TACTICAL ruleset)
        val cpCol = cols / 2 - 4
        val cpRow = roadRow
        clearFootprint(map, cpCol, cpRow)
        checkpoints.add(CheckpointBeacon(nextId++, map.tileCenterX(cpCol), map.tileCenterY(cpRow)))

        // Pickups: Guarantee >= 1.6x explosive economy + Medkits & Rank Stars
        val minExplosiveNeeded = structures.filter { it.mandatory }.sumOf { it.kind.maxHp.toDouble() } +
            (boss?.let { (it.maxHp + it.maxShieldHp).toDouble() } ?: 0.0)
        // Starting ordnance
        val startOrdnance = OrdnanceInventory(
            grenades = 6 + t,
            rockets = 3 + t,
            homing = if (t >= 2) 2 else 1,
            emp = if (t >= 3 || isBossPhase) 2 else 1,
            airstrike = if (t == 4 || isBossPhase) 1 else 0,
        )

        // Add guaranteed reachable crates along the main advance
        pickups.add(PickupItem(nextId++, PickupKind.AMMO_GRENADE, map.tileCenterX(9), map.tileCenterY(roadRow + 1), 5))
        pickups.add(PickupItem(nextId++, PickupKind.AMMO_ROCKET, map.tileCenterX(cols / 2 - 3), map.tileCenterY(roadRow - 1), 4))
        if (t >= 2 || isBossPhase) {
            pickups.add(PickupItem(nextId++, PickupKind.AMMO_HOMING, map.tileCenterX(cols / 2 + 4), map.tileCenterY(roadRow + 1), 3))
            pickups.add(PickupItem(nextId++, PickupKind.AMMO_EMP, map.tileCenterX(cols / 2 + 3), map.tileCenterY(roadRow - 1), 2))
        }
        if (isBossPhase || t == 4) {
            pickups.add(PickupItem(nextId++, PickupKind.AMMO_AIRSTRIKE, map.tileCenterX(cols - 14), map.tileCenterY(roadRow), 1))
        }
        // Top-up rocket crate if boss phase needs extra margin
        val curExplosiveCapacity = estimateExplosiveCapacity(startOrdnance, pickups, barrels)
        if (curExplosiveCapacity < minExplosiveNeeded * 1.75) {
            pickups.add(PickupItem(nextId++, PickupKind.AMMO_ROCKET, map.tileCenterX(cols - 15), map.tileCenterY(roadRow + 2), 4))
            pickups.add(PickupItem(nextId++, PickupKind.AMMO_HOMING, map.tileCenterX(cols - 15), map.tileCenterY(roadRow - 2), 2))
        }

        pickups.add(PickupItem(nextId++, PickupKind.MEDKIT, map.tileCenterX(cols / 2 - 2), map.tileCenterY(roadRow + 2), 2))
        pickups.add(
            PickupItem(
                nextId++,
                if (t == 4 && p == 2) PickupKind.GOLDEN_STAR else PickupKind.RANK_STAR,
                map.tileCenterX(11),
                map.tileCenterY(roadRow - 2),
                3,
            ),
        )

        val title = missionTitle(t, gm, p)
        val briefing = buildBriefing(t, gm, p, hasHostages, boss)
        val squadSize = (4 + (t - 1).coerceAtMost(2)).coerceIn(4, 6)

        // Ensure RNG is used subtly for repeatable ambient variation
        rng.nextInt(10)

        return PhaseBlueprint(
            theater = t,
            mission = m,
            phase = p,
            label = label,
            title = title,
            briefing = briefing,
            biome = biome,
            weather = weather,
            defaultEnemyKind = defaultEnemy,
            squadSize = squadSize,
            criticalCivilians = hasCivilians,
            tileMap = map,
            spawnCol = spawnCol,
            spawnRow = spawnRow,
            lzCol = lzCol,
            lzRow = lzRow,
            startingOrdnance = startOrdnance,
            enemies = enemies,
            structures = structures,
            vehicles = vehicles,
            hostages = hostages,
            civilians = civilians,
            barrels = barrels,
            pickups = pickups,
            checkpoints = checkpoints,
            boss = boss,
        )
    }

    fun buildArcadeBlitzArena(wave: Int): PhaseBlueprint {
        val cols = 38
        val rows = 24
        val map = TileMap(cols, rows, 32f)
        for (c in 0 until cols) {
            map.setTile(c, 0, TileType.WALL)
            map.setTile(c, rows - 1, TileType.WALL)
        }
        for (r in 0 until rows) {
            map.setTile(0, r, TileType.WALL)
            map.setTile(cols - 1, r, TileType.WALL)
        }
        val roadRow = rows / 2
        for (c in 2 until cols - 2) {
            map.setTile(c, roadRow, TileType.ROAD)
            map.setTile(cols / 2, (c % (rows - 4)) + 2, TileType.ROAD)
        }
        map.setTile(10, 7, TileType.SANDBAGS)
        map.setTile(11, 7, TileType.SANDBAGS)
        map.setTile(cols - 11, rows - 8, TileType.SANDBAGS)
        map.setTile(cols - 12, rows - 8, TileType.SANDBAGS)

        var nextId = 1
        val enemies = mutableListOf<EnemyUnit>()
        val count = (6 + wave * 2).coerceAtMost(14)
        for (i in 0 until count) {
            val angleSide = i % 4
            val ex = when (angleSide) {
                0 -> map.tileCenterX(cols - 5)
                1 -> map.tileCenterX(5)
                2 -> map.tileCenterX(cols / 2)
                else -> map.tileCenterX(cols - 7)
            }
            val ey = when (angleSide) {
                0 -> map.tileCenterY(roadRow + ((i % 3) - 1) * 3)
                1 -> map.tileCenterY(rows - 4)
                2 -> map.tileCenterY(4)
                else -> map.tileCenterY(4 + (i % 4) * 3)
            }
            enemies.add(
                EnemyUnit(
                    id = nextId++,
                    kind = when (wave % 4) {
                        0 -> EnemyKind.XENO
                        2 -> EnemyKind.KNIGHT
                        3 -> EnemyKind.MOBSTER
                        else -> EnemyKind.GRUNT
                    },
                    x = ex,
                    y = ey,
                ),
            )
        }

        val vehicles = listOf(
            Vehicle(nextId++, VehicleType.JEEP, map.tileCenterX(cols / 2 - 4), map.tileCenterY(roadRow)),
        )
        val barrels = listOf(
            FuelBarrel(nextId++, map.tileCenterX(13), map.tileCenterY(roadRow + 3)),
            FuelBarrel(nextId++, map.tileCenterX(cols - 13), map.tileCenterY(roadRow - 3)),
        )
        val pickups = listOf(
            PickupItem(nextId++, PickupKind.AMMO_GRENADE, map.tileCenterX(cols / 2 + 2), map.tileCenterY(roadRow + 2), 5),
            PickupItem(nextId++, PickupKind.AMMO_ROCKET, map.tileCenterX(cols / 2 - 2), map.tileCenterY(roadRow - 2), 3),
            PickupItem(nextId++, PickupKind.MEDKIT, map.tileCenterX(cols / 2), map.tileCenterY(roadRow), 2),
        )

        return PhaseBlueprint(
            theater = 1,
            mission = wave,
            phase = 1,
            label = "BLITZ W$wave",
            title = "ARCADE BLITZ WAVE $wave",
            briefing = "Survive escalating hostile waves and grab parachute ordnance drops.",
            biome = BiomeId.entries[(wave - 1) % BiomeId.entries.size],
            weather = WeatherType.NONE,
            defaultEnemyKind = EnemyKind.GRUNT,
            squadSize = 4,
            criticalCivilians = false,
            tileMap = map,
            spawnCol = cols / 2,
            spawnRow = roadRow,
            lzCol = null,
            lzRow = null,
            startingOrdnance = OrdnanceInventory(grenades = 8, rockets = 4, homing = 2, emp = 1, airstrike = 1),
            enemies = enemies,
            structures = emptyList(),
            vehicles = vehicles,
            hostages = emptyList(),
            civilians = emptyList(),
            barrels = barrels,
            pickups = pickups,
            checkpoints = emptyList(),
            boss = null,
        )
    }

    fun estimateExplosiveCapacity(
        start: OrdnanceInventory,
        pickups: List<PickupItem>,
        barrels: List<FuelBarrel>,
    ): Double {
        val total = start.copy()
        for (p in pickups) {
            when (p.kind) {
                PickupKind.AMMO_GRENADE -> total.add(OrdnanceType.GRENADE, p.amount)
                PickupKind.AMMO_ROCKET -> total.add(OrdnanceType.ROCKET, p.amount)
                PickupKind.AMMO_HOMING -> total.add(OrdnanceType.HOMING, p.amount)
                PickupKind.AMMO_EMP -> total.add(OrdnanceType.EMP, p.amount)
                PickupKind.AMMO_AIRSTRIKE -> total.add(OrdnanceType.AIRSTRIKE, p.amount)
                else -> {}
            }
        }
        return total.grenades * OrdnanceType.GRENADE.baseDamage.toDouble() +
            total.rockets * OrdnanceType.ROCKET.baseDamage.toDouble() +
            total.homing * (OrdnanceType.HOMING.baseDamage * 1.5).toDouble() +
            total.airstrike * (OrdnanceType.AIRSTRIKE.baseDamage * 4.0 * 1.5).toDouble() +
            barrels.size * CombatAndOrdnanceSystem.BARREL_CHAIN_DAMAGE.toDouble()
    }

    private fun clearFootprint(map: TileMap, col: Int, row: Int) {
        if (map.inBounds(col, row)) {
            val t = map.getTile(col, row)
            if (t == TileType.WALL || t == TileType.TREE || t == TileType.DEEP_WATER || t == TileType.QUICKSAND || t == TileType.LASER_GATE) {
                map.setTile(col, row, TileType.GROUND)
            }
        }
    }

    private fun missionTitle(t: Int, m: Int, p: Int): String = when (t) {
        1 -> when (m) {
            1 -> if (p == 1) "FIRST FOOTFALL" else "RIVER RESCUE"
            2 -> if (p == 1) "VILLAGE CROSSING" else "JEEP CONVOY RAID"
            else -> if (p == 1) "JUNGLE CITADEL" else "IRON GOLIATH"
        }
        2 -> when (m) {
            4 -> if (p == 1) "FROSTBITE PASS" else "ICE LAKE ASSAULT"
            5 -> if (p == 1) "DUNE EXTRACT" else "ARMORED SANDSTORM"
            else -> if (p == 1) "TUNDRA OUTPOST" else "FROSTFIRE DREADNOUGHT"
        }
        3 -> when (m) {
            7 -> if (p == 1) "MEDIEVAL BREACH" else "KEEP LIBERATION"
            8 -> if (p == 1) "NOIR '28 ALLEYS" else "SYNDICATE YARD"
            else -> if (p == 1) "RIFT JUNCTION" else "ARMORED TRAIN"
        }
        else -> when (m) {
            10 -> if (p == 1) "HULL BREACH" else "WARP CHAMBERS"
            11 -> if (p == 1) "PLASMA CONDUIT" else "HIVE OVERLOAD"
            else -> if (p == 1) "INNER SANCTUM" else "XENO OVERMIND"
        }
    }

    private fun buildBriefing(t: Int, m: Int, p: Int, hasHostages: Boolean, boss: BossEntity?): String {
        if (boss != null) {
            return "Destroy all Sector defenses and defeat ${boss.type.title}."
        }
        if (hasHostages) {
            return "Demolish hostile spawners, rescue trapped hostages, and escort them to the green LZ."
        }
        return when (t) {
            1 -> "Cross the river bridge, clear bamboo huts and gun turrets with explosives."
            2 -> if (m == 4) "Watch slippery ice lakes; use Skidoos and rockets to shatter bunkers." else "Skirt quicksand pits and clear bunkers."
            3 -> "Flip gate switches or blast cracked stone walls; protect neutral civilians."
            else -> "Use paired teleporter pads and EMP grenades to neutralize Xeno hives."
        }
    }
}
