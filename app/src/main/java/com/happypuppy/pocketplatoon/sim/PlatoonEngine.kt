package com.happypuppy.pocketplatoon.sim

import kotlin.math.cos
import kotlin.math.sin

class PlatoonEngine(seed: Long = 0x1993_2011L) {
    private val rng = SplitMix64(seed)
    private val squadSystem = SquadAndVehicleSystem()
    private val combatSystem = CombatAndOrdnanceSystem()
    private val bossSystem = BossAiSystem()
    private var nextEntityId = 10_000

    val layout = PlatoonLayout()
    val roster = RecruitRosterState()
    var settings = GameSettings()
    var saveData = SaveData()

    var mode: GameMode = GameMode.CAMPAIGN
        private set
    var activeRuleset: Ruleset = Ruleset.TACTICAL
        private set
    var phase: GamePhase = GamePhase.INTRO
        private set

    var activeTheater: Int = 1
        private set
    var activeMission: Int = 1
        private set
    var activePhaseNum: Int = 1
        private set
    var arcadeWave: Int = 1
        private set

    var score: Int = 0
        private set
    var phaseScore: Int = 0
        private set
    var blitzCombo: Int = 1
        private set
    var blitzComboTimer: Float = 0f

    var currentBlueprint: PhaseBlueprint = MissionCatalog.buildCampaignPhase(1, 1, 1)
        private set
    var tileMap: TileMap = currentBlueprint.tileMap
        private set

    val troopers: MutableList<Trooper> = mutableListOf()
    val enemies: MutableList<EnemyUnit> = mutableListOf()
    val structures: MutableList<Structure> = mutableListOf()
    val vehicles: MutableList<Vehicle> = mutableListOf()
    val hostages: MutableList<Hostage> = mutableListOf()
    val civilians: MutableList<Civilian> = mutableListOf()
    val barrels: MutableList<FuelBarrel> = mutableListOf()
    val pickups: MutableList<PickupItem> = mutableListOf()
    val checkpoints: MutableList<CheckpointBeacon> = mutableListOf()
    val projectiles: MutableList<Projectile> = mutableListOf()
    val telegraphs: MutableList<TelegraphZone> = mutableListOf()
    val explosions: MutableList<ExplosionFx> = mutableListOf()
    val scorches: MutableList<ScorchMark> = mutableListOf()
    val floatingTexts: MutableList<FloatingText> = mutableListOf()
    var boss: BossEntity? = null
        private set

    var activeFireteam: FireteamId = FireteamId.ALL
        private set
    var selectedOrdnance: OrdnanceType = OrdnanceType.GRENADE
        private set
    var inventory: OrdnanceInventory = OrdnanceInventory()
        private set
    val input = InputState()

    var cameraX: Float = 480f
        private set
    var cameraY: Float = 270f
        private set
    var trauma: Float = 0f
        private set
    var elapsedTime: Float = 0f
        private set

    var lastDebrief: PhaseDebriefSummary? = null
        private set
    var newHighScoreAchieved: Boolean = false
        private set
    var isSquadSplit: Boolean = false
        private set

    private var civilianPenaltyInPhase: Boolean = false
    private val phaseFallen: MutableList<FallenTrooper> = mutableListOf()
    private val pendingEvents: MutableList<SimEvent> = mutableListOf()
    private var accumulator: Float = 0f
    private var checkpointSpawnX: Float = 0f
    private var checkpointSpawnY: Float = 0f
    private var hasCapturedCheckpoint: Boolean = false
    private var arcadeWaveClearTimer: Float = 0f
    private val scratchCentroid = FloatArray(2)

    fun loadSaveData(data: SaveData) {
        saveData = data
        settings = data.settings.copy()
    }

    fun resetAllProgress(fresh: SaveData) {
        loadSaveData(fresh)
        roster.resetForNewCampaign()
        troopers.clear()
        enemies.clear()
        structures.clear()
        vehicles.clear()
        hostages.clear()
        civilians.clear()
        barrels.clear()
        pickups.clear()
        checkpoints.clear()
        projectiles.clear()
        telegraphs.clear()
        explosions.clear()
        scorches.clear()
        floatingTexts.clear()
        phaseFallen.clear()
        pendingEvents.clear()
        boss = null
        score = 0
        phaseScore = 0
        blitzCombo = 1
        blitzComboTimer = 0f
        lastDebrief = null
        newHighScoreAchieved = false
        isSquadSplit = false
        activeFireteam = FireteamId.ALL
        trauma = 0f
        hasCapturedCheckpoint = false
        civilianPenaltyInPhase = false
        arcadeWaveClearTimer = 0f
        inventory = OrdnanceInventory()
        selectedOrdnance = OrdnanceType.GRENADE
        input.moveX = 0f
        input.moveY = 0f
        input.aimX = 0f
        input.aimY = 0f
        input.firingRifle = false
        input.tapMoveTargetX = null
        input.tapMoveTargetY = null
        phase = GamePhase.READY
    }

    fun exportSaveData(): SaveData {
        saveData.settings = settings.copy()
        if (mode == GameMode.CAMPAIGN &&
            (phase == GamePhase.MEMORIAL_HILL || phase == GamePhase.PLAYING || phase == GamePhase.PAUSED || phase == GamePhase.PHASE_DEBRIEF)
        ) {
            saveData.activeCampaignSlot = CampaignSaveSlot(
                theater = activeTheater,
                mission = activeMission,
                phase = activePhaseNum,
                ruleset = activeRuleset,
                score = score,
                nextRecruitIndex = roster.nextRecruitIndex,
                roster = troopers.filter { it.alive }.map { TrooperSaveRecord(it.name, it.rank, it.kills) },
                fallenLedger = roster.fallenLedger.toList(),
                inventory = inventory.copy(),
            )
        }
        return saveData
    }

    fun finishIntro() {
        if (phase == GamePhase.INTRO) {
            phase = GamePhase.READY
        }
    }

    fun startNewCampaign(ruleset: Ruleset = settings.preferredRuleset) {
        mode = GameMode.CAMPAIGN
        activeRuleset = ruleset
        activeTheater = 1
        activeMission = 1
        activePhaseNum = 1
        score = 0
        newHighScoreAchieved = false
        roster.resetForNewCampaign()
        troopers.clear()
        for (i in 0 until 4) {
            val name = roster.draftNextRecruit() ?: break
            troopers.add(
                Trooper(
                    id = nextEntityId++,
                    name = name,
                    rank = 1,
                    x = 0f,
                    y = 0f,
                    hp = if (ruleset == Ruleset.CLASSIC_1993) 1 else 3,
                    maxHp = if (ruleset == Ruleset.CLASSIC_1993) 1 else 3,
                ),
            )
        }
        prepareMemorialHillFor(1, 1, 1, OrdnanceInventory(grenades = 6, rockets = 3, homing = 1, emp = 1, airstrike = 0))
    }

    fun continueCampaign(): Boolean {
        val slot = saveData.activeCampaignSlot ?: return false
        mode = GameMode.CAMPAIGN
        activeRuleset = slot.ruleset
        activeTheater = slot.theater.coerceIn(1, MissionCatalog.TOTAL_THEATERS)
        activeMission = slot.mission.coerceIn(1, MissionCatalog.MISSIONS_PER_THEATER)
        activePhaseNum = slot.phase.coerceIn(1, MissionCatalog.PHASES_PER_MISSION)
        score = slot.score
        newHighScoreAchieved = false
        roster.nextRecruitIndex = slot.nextRecruitIndex.coerceIn(0, RecruitNames.POOL.size)
        roster.fallenLedger.clear()
        roster.fallenLedger.addAll(slot.fallenLedger)
        troopers.clear()
        for (rec in slot.roster) {
            troopers.add(
                Trooper(
                    id = nextEntityId++,
                    name = rec.name,
                    rank = rec.rank.coerceIn(1, RankTable.MAX_RANK),
                    x = 0f,
                    y = 0f,
                    hp = if (activeRuleset == Ruleset.CLASSIC_1993) 1 else 3,
                    maxHp = if (activeRuleset == Ruleset.CLASSIC_1993) 1 else 3,
                    kills = rec.kills,
                ),
            )
        }
        prepareMemorialHillFor(activeTheater, activeMission, activePhaseNum, slot.inventory.copy())
        return true
    }

    private fun prepareMemorialHillFor(theater: Int, mission: Int, phaseNum: Int, carried: OrdnanceInventory) {
        activeTheater = theater
        activeMission = mission
        activePhaseNum = phaseNum
        currentBlueprint = MissionCatalog.buildCampaignPhase(theater, mission, phaseNum)
        val targetSize = currentBlueprint.squadSize
        val hpCap = if (activeRuleset == Ruleset.CLASSIC_1993) 1 else 3
        troopers.removeAll { !it.alive }
        for (t in troopers) {
            t.maxHp = hpCap
            t.hp = hpCap
            t.vehicleId = null
            t.quicksandTimer = 0f
            t.inDeepWater = false
        }
        while (troopers.size < targetSize && roster.hasReplacements()) {
            val name = roster.draftNextRecruit() ?: break
            troopers.add(Trooper(id = nextEntityId++, name = name, rank = 1, x = 0f, y = 0f, hp = hpCap, maxHp = hpCap))
        }
        if (troopers.isEmpty()) {
            triggerGameOver()
            return
        }
        inventory = carried
        phase = GamePhase.MEMORIAL_HILL
    }

    fun deployFromMemorialHill() {
        if (phase != GamePhase.MEMORIAL_HILL) return
        loadBlueprintIntoArena(currentBlueprint, mergeCarriedOrdnance = true)
        phase = GamePhase.PLAYING
    }

    fun startArcadeBlitz(ruleset: Ruleset = settings.preferredRuleset) {
        mode = GameMode.ARCADE_BLITZ
        activeRuleset = ruleset
        arcadeWave = 1
        score = 0
        blitzCombo = 1
        blitzComboTimer = 0f
        newHighScoreAchieved = false
        roster.resetForNewCampaign()
        troopers.clear()
        val hpCap = if (ruleset == Ruleset.CLASSIC_1993) 1 else 3
        for (i in 0 until 4) {
            val name = roster.draftNextRecruit() ?: "TROOPER-$i"
            troopers.add(Trooper(id = nextEntityId++, name = name, rank = 1, x = 0f, y = 0f, hp = hpCap, maxHp = hpCap))
        }
        currentBlueprint = MissionCatalog.buildArcadeBlitzArena(1)
        loadBlueprintIntoArena(currentBlueprint, mergeCarriedOrdnance = false)
        phase = GamePhase.PLAYING
    }

    private fun loadBlueprintIntoArena(bp: PhaseBlueprint, mergeCarriedOrdnance: Boolean) {
        tileMap = bp.tileMap
        enemies.clear()
        enemies.addAll(bp.enemies.map { it.copy() })
        structures.clear()
        structures.addAll(bp.structures.map { it.copy() })
        vehicles.clear()
        vehicles.addAll(bp.vehicles.map { it.copy() })
        hostages.clear()
        hostages.addAll(bp.hostages.map { it.copy() })
        civilians.clear()
        civilians.addAll(bp.civilians.map { it.copy() })
        barrels.clear()
        barrels.addAll(bp.barrels.map { it.copy() })
        pickups.clear()
        pickups.addAll(bp.pickups.map { it.copy() })
        checkpoints.clear()
        checkpoints.addAll(bp.checkpoints.map { it.copy() })
        projectiles.clear()
        telegraphs.clear()
        explosions.clear()
        scorches.clear()
        floatingTexts.clear()
        phaseFallen.clear()
        boss = bp.boss?.copy()

        val sx = tileMap.tileCenterX(bp.spawnCol)
        val sy = tileMap.tileCenterY(bp.spawnRow)
        checkpointSpawnX = sx
        checkpointSpawnY = sy
        hasCapturedCheckpoint = false
        phaseScore = 0
        civilianPenaltyInPhase = false
        activeFireteam = FireteamId.ALL
        isSquadSplit = false
        input.moveX = 0f
        input.moveY = 0f
        input.aimX = 0f
        input.aimY = 0f
        input.firingRifle = false
        input.tapMoveTargetX = null
        input.tapMoveTargetY = null

        val hpCap = if (activeRuleset == Ruleset.CLASSIC_1993) 1 else 3
        troopers.forEachIndexed { idx, t ->
            val angle = idx * 1.5707f
            t.x = sx + cos(angle) * 14f
            t.y = sy + sin(angle) * 14f
            t.anchorX = t.x
            t.anchorY = t.y
            t.vx = 0f
            t.vy = 0f
            t.hp = hpCap
            t.maxHp = hpCap
            t.fireteam = FireteamId.ALPHA
            t.vehicleId = null
            t.quicksandTimer = 0f
            t.teleportCooldown = 0f
            t.inDeepWater = false
            t.alive = true
        }

        if (mergeCarriedOrdnance) {
            inventory.grenades = maxOf(inventory.grenades, bp.startingOrdnance.grenades)
            inventory.rockets = maxOf(inventory.rockets, bp.startingOrdnance.rockets)
            inventory.homing = maxOf(inventory.homing, bp.startingOrdnance.homing)
            inventory.emp = maxOf(inventory.emp, bp.startingOrdnance.emp)
            inventory.airstrike = maxOf(inventory.airstrike, bp.startingOrdnance.airstrike)
        } else {
            inventory = bp.startingOrdnance.copy()
        }
        selectedOrdnance = OrdnanceType.ROCKET.takeIf { inventory.rockets > 0 } ?: OrdnanceType.GRENADE
        cameraX = sx
        cameraY = sy
    }

    fun step(rawDt: Float) {
        val clampedDt = rawDt.coerceIn(0f, MAX_RAW_DT)
        if (phase != GamePhase.PLAYING) {
            return
        }
        accumulator += clampedDt
        var substeps = 0
        while (accumulator >= FIXED_STEP && substeps < MAX_SUBSTEPS) {
            stepFixed(FIXED_STEP)
            accumulator -= FIXED_STEP
            substeps++
        }
    }

    private fun stepFixed(dt: Float) {
        if (phase != GamePhase.PLAYING) return
        elapsedTime += dt
        trauma = (trauma - dt * 2.4f).coerceAtLeast(0f)

        if (mode == GameMode.ARCADE_BLITZ && blitzComboTimer > 0f) {
            blitzComboTimer -= dt
            if (blitzComboTimer <= 0f) blitzCombo = 1
        }

        val fallenCountBefore = roster.fallenLedger.size

        // Step troopers, overwatch, vehicles, hostages, civilians
        squadSystem.stepControlledAndOverwatch(
            troopers = troopers,
            vehicles = vehicles,
            enemies = enemies,
            hostages = hostages,
            civilians = civilians,
            activeTeam = activeFireteam,
            input = input,
            tileMap = tileMap,
            ruleset = activeRuleset,
            missionLabel = currentBlueprint.label,
            roster = roster,
            rng = rng,
            dt = dt,
            events = pendingEvents,
            onFireRifle = { trooper, angle ->
                combatSystem.fireTrooperRifle(
                    trooper = trooper,
                    baseAngleRad = angle,
                    nextProjectileId = { nextEntityId++ },
                    projectiles = projectiles,
                    rng = rng,
                    events = pendingEvents,
                )
            },
            onVehiclePrimaryFire = { veh, angle -> fireVehiclePrimary(veh, angle) },
            onVehicleSecondaryFire = { veh, angle -> fireVehicleSecondary(veh, angle) },
        )

        // Step enemies and spawners/turrets
        combatSystem.stepEnemiesAndStructures(
            enemies = enemies,
            structures = structures,
            troopers = troopers,
            vehicles = vehicles,
            tileMap = tileMap,
            projectiles = projectiles,
            nextId = { nextEntityId++ },
            rng = rng,
            defaultEnemyKind = currentBlueprint.defaultEnemyKind,
            dt = dt,
        )

        // Step Sector Boss
        val activeBoss = boss
        if (activeBoss != null && !activeBoss.defeated) {
            bossSystem.stepBoss(
                boss = activeBoss,
                troopers = troopers,
                enemies = enemies,
                projectiles = projectiles,
                telegraphs = telegraphs,
                tileMap = tileMap,
                nextId = { nextEntityId++ },
                rng = rng,
                dt = dt,
                events = pendingEvents,
            )
        }

        // Step projectiles, telegraphs, blasts
        combatSystem.stepProjectilesAndExplosions(
            projectiles = projectiles,
            telegraphs = telegraphs,
            explosions = explosions,
            scorches = scorches,
            troopers = troopers,
            enemies = enemies,
            structures = structures,
            vehicles = vehicles,
            barrels = barrels,
            civilians = civilians,
            boss = activeBoss,
            tileMap = tileMap,
            ruleset = activeRuleset,
            missionLabel = currentBlueprint.label,
            roster = roster,
            dt = dt,
            events = pendingEvents,
            onScoreGain = { basePts -> addScore(basePts) },
            onCivilianPenalty = { handleCivilianPenalty() },
            onBossDefeated = { defeated ->
                addScore(2500)
                explosions.add(ExplosionFx(defeated.x, defeated.y, 92f, duration = 0.7f))
                trauma = 1.0f
                pendingEvents.add(SimEvent.ExplosionBuilding)
                addFloatingText("${defeated.type.title} DESTROYED!", defeated.x, defeated.y + 32f, 3)
            },
        )

        if (roster.fallenLedger.size > fallenCountBefore) {
            for (i in fallenCountBefore until roster.fallenLedger.size) {
                phaseFallen.add(roster.fallenLedger[i])
            }
        }

        // Pickups & Checkpoints
        stepPickupsAndCheckpoints()

        // Step floating texts
        val ftIt = floatingTexts.iterator()
        while (ftIt.hasNext()) {
            val ft = ftIt.next()
            ft.elapsed += dt
            ft.y += 18f * dt
            if (ft.elapsed >= ft.duration) ftIt.remove()
        }

        // Camera tracking active fireteam centroid + +48 u aim look-ahead
        updateCamera(dt)

        // Check wipe / checkpoint respawn / victory
        checkSquadWipeOrPhaseCompletion(dt)
    }

    private fun fireVehiclePrimary(veh: Vehicle, angle: Float) {
        projectiles.add(
            Projectile(
                id = nextEntityId++,
                kind = ProjectileKind.PLAYER_BULLET,
                fromPlayer = true,
                x = veh.x + cos(angle) * 20f,
                y = veh.y + sin(angle) * 20f,
                vx = cos(angle) * 580f,
                vy = sin(angle) * 580f,
                maxRange = 330f,
                damage = if (veh.type == VehicleType.CHOPPER) 36f else 32f,
            ),
        )
        pendingEvents.add(SimEvent.VetBurstShot)
    }

    private fun fireVehicleSecondary(veh: Vehicle, angle: Float) {
        when (veh.type) {
            VehicleType.TANK -> {
                projectiles.add(
                    Projectile(
                        id = nextEntityId++,
                        kind = ProjectileKind.TANK_SHELL,
                        fromPlayer = true,
                        x = veh.x + cos(angle) * 26f,
                        y = veh.y + sin(angle) * 26f,
                        vx = cos(angle) * 430f,
                        vy = sin(angle) * 430f,
                        maxRange = 360f,
                        blastRadius = 54f,
                        damage = 85f,
                    ),
                )
                pendingEvents.add(SimEvent.RocketFire)
            }
            VehicleType.CHOPPER, VehicleType.SKIDOO -> {
                projectiles.add(
                    Projectile(
                        id = nextEntityId++,
                        kind = ProjectileKind.ROCKET,
                        fromPlayer = true,
                        x = veh.x + cos(angle) * 22f,
                        y = veh.y + sin(angle) * 22f,
                        vx = cos(angle) * 440f,
                        vy = sin(angle) * 440f,
                        maxRange = 340f,
                        blastRadius = 46f,
                        damage = 70f,
                    ),
                )
                pendingEvents.add(SimEvent.RocketFire)
            }
            VehicleType.JEEP -> {}
        }
    }

    private fun stepPickupsAndCheckpoints() {
        val alive = troopers.filter { it.alive }
        for (p in pickups) {
            if (p.collected) continue
            val collector = alive.firstOrNull { distSq(it.x, it.y, p.x, p.y) <= 28f * 28f } ?: continue
            p.collected = true
            when (p.kind) {
                PickupKind.AMMO_GRENADE -> {
                    inventory.add(OrdnanceType.GRENADE, p.amount)
                    addFloatingText("+${p.amount} GRENADE", p.x, p.y + 12f, 1)
                    pendingEvents.add(SimEvent.CratePickup)
                }
                PickupKind.AMMO_ROCKET -> {
                    inventory.add(OrdnanceType.ROCKET, p.amount)
                    addFloatingText("+${p.amount} ROCKET", p.x, p.y + 12f, 1)
                    pendingEvents.add(SimEvent.CratePickup)
                }
                PickupKind.AMMO_HOMING -> {
                    inventory.add(OrdnanceType.HOMING, p.amount)
                    addFloatingText("+${p.amount} HOMING", p.x, p.y + 12f, 0)
                    pendingEvents.add(SimEvent.CratePickup)
                }
                PickupKind.AMMO_EMP -> {
                    inventory.add(OrdnanceType.EMP, p.amount)
                    addFloatingText("+${p.amount} EMP", p.x, p.y + 12f, 0)
                    pendingEvents.add(SimEvent.CratePickup)
                }
                PickupKind.AMMO_AIRSTRIKE -> {
                    inventory.add(OrdnanceType.AIRSTRIKE, p.amount)
                    addFloatingText("+${p.amount} AIRSTRIKE", p.x, p.y + 12f, 2)
                    pendingEvents.add(SimEvent.CratePickup)
                }
                PickupKind.MEDKIT -> {
                    if (activeRuleset == Ruleset.TACTICAL) {
                        for (t in alive) {
                            t.hp = (t.hp + p.amount).coerceAtMost(t.maxHp)
                        }
                        addFloatingText("MEDKIT HEAL!", p.x, p.y + 12f, 3)
                    } else {
                        addScore(150)
                        addFloatingText("+150 BONUS", p.x, p.y + 12f, 3)
                    }
                    pendingEvents.add(SimEvent.MedkitHeal)
                }
                PickupKind.RANK_STAR -> {
                    if (roster.promote(collector, p.amount)) {
                        addFloatingText("${collector.name} PROMOTED!", p.x, p.y + 14f, 3)
                        pendingEvents.add(SimEvent.RankPromote)
                    }
                }
                PickupKind.GOLDEN_STAR -> {
                    if (roster.promoteToMax(collector)) {
                        addFloatingText("${collector.name} GEN!", p.x, p.y + 14f, 3)
                        pendingEvents.add(SimEvent.RankPromote)
                    }
                }
            }
        }

        if (activeRuleset == Ruleset.TACTICAL) {
            for (cp in checkpoints) {
                if (cp.captured) continue
                val hit = alive.any { distSq(it.x, it.y, cp.x, cp.y) <= 34f * 34f }
                if (hit) {
                    cp.captured = true
                    hasCapturedCheckpoint = true
                    checkpointSpawnX = cp.x
                    checkpointSpawnY = cp.y
                    addFloatingText("CHECKPOINT!", cp.x, cp.y + 18f, 3)
                    pendingEvents.add(SimEvent.CheckpointCapture)
                    pendingEvents.add(SimEvent.Toast("CHECKPOINT CAPTURED!"))
                }
            }
        }
    }

    private fun checkSquadWipeOrPhaseCompletion(dt: Float) {
        val aliveCount = troopers.count { it.alive }
        if (aliveCount == 0) {
            if (mode == GameMode.CAMPAIGN &&
                activeRuleset == Ruleset.TACTICAL &&
                hasCapturedCheckpoint &&
                roster.hasReplacements()
            ) {
                // Respawn replacement squad at captured checkpoint beacon
                troopers.clear()
                for (i in 0 until currentBlueprint.squadSize.coerceAtMost(4)) {
                    val name = roster.draftNextRecruit() ?: break
                    troopers.add(
                        Trooper(
                            id = nextEntityId++,
                            name = name,
                            rank = 1,
                            x = checkpointSpawnX + (i - 1.5f) * 14f,
                            y = checkpointSpawnY,
                            hp = 3,
                            maxHp = 3,
                        ),
                    )
                }
                activeFireteam = FireteamId.ALL
                isSquadSplit = false
                pendingEvents.add(SimEvent.CheckpointCapture)
                pendingEvents.add(SimEvent.Toast("REINFORCEMENTS AT CHECKPOINT!"))
                return
            }
            triggerGameOver()
            return
        }

        if (mode == GameMode.ARCADE_BLITZ) {
            if (enemies.none { it.alive }) {
                arcadeWaveClearTimer += dt
                if (arcadeWaveClearTimer >= 0.8f) {
                    arcadeWaveClearTimer = 0f
                    advanceArcadeWave()
                }
            }
            return
        }

        val allMandatoryStructuresGone = structures.none { it.mandatory && !it.destroyed }
        val allHostagesDone = hostages.none { it.alive && !it.extracted }
        val bossDone = boss == null || boss!!.defeated
        val hostilesClear = enemies.none { it.alive }

        if (allMandatoryStructuresGone && allHostagesDone && bossDone && (hostilesClear || structures.isNotEmpty() || boss != null)) {
            completeCampaignPhase()
        }
    }

    private fun advanceArcadeWave() {
        arcadeWave++
        addScore(250 * arcadeWave)
        for (t in troopers) {
            if (t.alive) {
                roster.promote(t, 1)
                if (activeRuleset == Ruleset.TACTICAL) {
                    t.hp = (t.hp + 1).coerceAtMost(t.maxHp)
                }
            }
        }
        val nextArena = MissionCatalog.buildArcadeBlitzArena(arcadeWave)
        currentBlueprint = nextArena
        enemies.clear()
        enemies.addAll(nextArena.enemies.map { it.copy() })
        barrels.clear()
        barrels.addAll(nextArena.barrels.map { it.copy() })
        pickups.clear()
        pickups.addAll(nextArena.pickups.map { it.copy() })
        pendingEvents.add(SimEvent.RankPromote)
        pendingEvents.add(SimEvent.Toast("WAVE $arcadeWave INCOMING!"))
    }

    private fun completeCampaignPhase() {
        val promotions = mutableListOf<TrooperPromotionEntry>()
        for (t in troopers) {
            if (t.alive) {
                val oldRank = t.rank
                roster.promote(t, 1)
                promotions.add(TrooperPromotionEntry(t.name, oldRank, t.rank, t.kills))
            }
        }
        val hostagesSaved = hostages.count { it.extracted }
        val cleanBonus = if (!civilianPenaltyInPhase && civilians.isNotEmpty()) 500 else 0
        if (cleanBonus > 0) addScore(cleanBonus)
        addScore(hostagesSaved * 500)

        saveData.bestTheaterReached = maxOf(saveData.bestTheaterReached, activeTheater)
        if (score > saveData.campaignHighScore) {
            saveData.campaignHighScore = score
            newHighScoreAchieved = true
        }

        val isFinalPhase = activeTheater == MissionCatalog.TOTAL_THEATERS &&
            activeMission == MissionCatalog.MISSIONS_PER_THEATER &&
            activePhaseNum == MissionCatalog.PHASES_PER_MISSION

        lastDebrief = PhaseDebriefSummary(
            missionLabel = currentBlueprint.label,
            missionTitle = currentBlueprint.title,
            phaseScore = phaseScore,
            hostagesSaved = hostagesSaved,
            cleanCivilianBonus = cleanBonus,
            promotions = promotions,
            fallenInPhase = phaseFallen.toList(),
            campaignCompleted = isFinalPhase,
        )
        pendingEvents.add(SimEvent.RankPromote)
        phase = if (isFinalPhase) GamePhase.VICTORY else GamePhase.PHASE_DEBRIEF
        if (isFinalPhase) {
            saveData.activeCampaignSlot = null
        }
    }

    fun proceedFromDebrief() {
        if (phase != GamePhase.PHASE_DEBRIEF) return
        val curIdx = MissionCatalog.phaseIndex(activeTheater, activeMission, activePhaseNum)
        val nextIdx = curIdx + 1
        if (nextIdx >= MissionCatalog.TOTAL_PHASES) {
            phase = GamePhase.VICTORY
            saveData.activeCampaignSlot = null
            return
        }
        val (nt, nm, np) = MissionCatalog.coordsFromIndex(nextIdx)
        prepareMemorialHillFor(nt, nm, np, inventory.copy())
    }

    private fun triggerGameOver() {
        if (mode == GameMode.ARCADE_BLITZ) {
            if (score > saveData.arcadeHighScore) {
                saveData.arcadeHighScore = score
                newHighScoreAchieved = true
            }
        } else {
            if (score > saveData.campaignHighScore) {
                saveData.campaignHighScore = score
                newHighScoreAchieved = true
            }
            saveData.activeCampaignSlot = null
        }
        phase = GamePhase.GAME_OVER
    }

    private fun handleCivilianPenalty() {
        civilianPenaltyInPhase = true
        score = (score - 500).coerceAtLeast(0)
        pendingEvents.add(SimEvent.Toast("CIVILIAN HIT! -500", isWarning = true))
        if (activeRuleset == Ruleset.CLASSIC_1993 && currentBlueprint.criticalCivilians) {
            triggerGameOver()
        }
    }

    private fun addScore(basePoints: Int) {
        val mult = activeRuleset.scoreMultiplier * (if (mode == GameMode.ARCADE_BLITZ) blitzCombo else 1)
        val pts = (basePoints * mult).toInt()
        score += pts
        phaseScore += pts
        if (mode == GameMode.ARCADE_BLITZ) {
            blitzCombo = (blitzCombo + 1).coerceAtMost(8)
            blitzComboTimer = 3.2f
        }
    }

    fun fireSelectedGrenade(): Boolean = fireSpecificOrdnance(OrdnanceType.GRENADE)

    fun fireSelectedHeavyOrdnance(): Boolean = fireSpecificOrdnance(selectedOrdnance)

    fun fireSpecificOrdnance(type: OrdnanceType): Boolean {
        if (phase != GamePhase.PLAYING) return false
        val controlled = squadSystem.getControlledTroopers(troopers, activeFireteam)
        val lead = controlled.firstOrNull() ?: return false
        if (!tileMap.weaponsEnabledAt(lead.x, lead.y, inVehicle = lead.vehicleId != null)) {
            pendingEvents.add(SimEvent.Toast("SWIMMING - WEAPONS HOLSTERED!", isWarning = true))
            return false
        }
        val (ox, oy) = squadSystem.getControlledCentroid(troopers, vehicles, activeFireteam)
        val hasAim = (input.aimX * input.aimX + input.aimY * input.aimY) > 0.04f
        val aimAngle = if (hasAim) kotlin.math.atan2(input.aimY, input.aimX) else lead.aimAngleRad
        val mag = kotlin.math.sqrt(input.aimX * input.aimX + input.aimY * input.aimY)
        val distRatio = if (hasAim) mag.coerceIn(0.45f, 1.0f) else 0.72f
        return combatSystem.fireOrdnance(
            type = type,
            originX = ox,
            originY = oy,
            aimAngleRad = aimAngle,
            aimDistRatio = distRatio,
            leadRank = lead.rank,
            ownerTrooperId = lead.id,
            inventory = inventory,
            nextId = { nextEntityId++ },
            projectiles = projectiles,
            telegraphs = telegraphs,
            events = pendingEvents,
        )
    }

    fun cycleOrdnance() {
        val order = arrayOf(
            OrdnanceType.GRENADE,
            OrdnanceType.ROCKET,
            OrdnanceType.HOMING,
            OrdnanceType.EMP,
            OrdnanceType.AIRSTRIKE,
        )
        val startIdx = order.indexOf(selectedOrdnance).coerceAtLeast(0)
        for (offset in 1..order.size) {
            val cand = order[(startIdx + offset) % order.size]
            if (inventory.count(cand) > 0) {
                selectedOrdnance = cand
                pendingEvents.add(SimEvent.UiClick)
                return
            }
        }
        selectedOrdnance = order[(startIdx + 1) % order.size]
        pendingEvents.add(SimEvent.UiClick)
    }

    fun selectFireteam(team: FireteamId) {
        if (team == FireteamId.ALL) {
            activeFireteam = squadSystem.regroupAll(troopers)
            isSquadSplit = false
        } else {
            if (!isSquadSplit) {
                squadSystem.splitIntoFireteams(troopers)
                isSquadSplit = squadSystem.isSquadSplit(troopers)
            }
            activeFireteam = team
        }
        pendingEvents.add(SimEvent.UiClick)
    }

    fun toggleSplitOrRegroup() {
        if (isSquadSplit) {
            activeFireteam = squadSystem.regroupAll(troopers)
            isSquadSplit = false
        } else {
            activeFireteam = squadSystem.splitIntoFireteams(troopers)
            isSquadSplit = squadSystem.isSquadSplit(troopers)
        }
        pendingEvents.add(SimEvent.UiClick)
    }

    fun toggleBoardOrExitVehicle(): Boolean {
        if (phase != GamePhase.PLAYING) return false
        return squadSystem.toggleBoardOrExit(troopers, vehicles, activeFireteam, tileMap, pendingEvents)
    }

    fun canBoardVehicleState(): Int =
        squadSystem.canBoardVehicleState(troopers, vehicles, activeFireteam)

    fun canBoardOrExitVehicle(): Pair<Boolean, Boolean> = when (canBoardVehicleState()) {
        2 -> true to true
        1 -> true to false
        else -> false to false
    }

    fun fillAimPreview(out: AimPreview, forOrdnance: OrdnanceType = selectedOrdnance): AimPreview {
        if (phase != GamePhase.PLAYING) {
            out.active = false
            return out
        }
        val lead = squadSystem.findLeadControlledTrooper(troopers, activeFireteam)
        if (lead == null) {
            out.active = false
            return out
        }
        val aimMagSq = input.aimX * input.aimX + input.aimY * input.aimY
        if (aimMagSq <= 0.04f) {
            out.active = false
            return out
        }
        squadSystem.fillControlledCentroid(troopers, vehicles, activeFireteam, scratchCentroid)
        val aimAngle = kotlin.math.atan2(input.aimY, input.aimX)
        val mag = kotlin.math.sqrt(aimMagSq).coerceIn(0.45f, 1.0f)
        return combatSystem.fillAimPreview(
            out = out,
            ordnance = forOrdnance,
            originX = scratchCentroid[0],
            originY = scratchCentroid[1],
            aimAngleRad = aimAngle,
            aimDistRatio = mag,
            leadRank = lead.rank,
            troopers = troopers,
        )
    }

    fun computeAimPreview(forOrdnance: OrdnanceType = selectedOrdnance): AimPreview =
        fillAimPreview(AimPreview(), forOrdnance)

    fun getControlledCentroid(): Pair<Float, Float> =
        squadSystem.getControlledCentroid(troopers, vehicles, activeFireteam)

    fun isPlayerInChopper(): Boolean =
        squadSystem.controlledVehicleType(troopers, vehicles, activeFireteam) == VehicleType.CHOPPER

    fun isPlayerInGroundVehicle(): Boolean {
        val vType = squadSystem.controlledVehicleType(troopers, vehicles, activeFireteam) ?: return false
        return vType != VehicleType.CHOPPER
    }

    fun pauseGame() {
        if (phase == GamePhase.PLAYING) {
            phase = GamePhase.PAUSED
            input.moveX = 0f
            input.moveY = 0f
            input.aimX = 0f
            input.aimY = 0f
            input.firingRifle = false
        }
    }

    fun resumeGame() {
        if (phase == GamePhase.PAUSED) {
            phase = GamePhase.PLAYING
        }
    }

    fun restartCurrentPhase() {
        if (mode == GameMode.ARCADE_BLITZ) {
            startArcadeBlitz(activeRuleset)
        } else {
            loadBlueprintIntoArena(MissionCatalog.buildCampaignPhase(activeTheater, activeMission, activePhaseNum), mergeCarriedOrdnance = false)
            phase = GamePhase.PLAYING
        }
    }

    fun returnToMainMenu() {
        exportSaveData()
        phase = GamePhase.READY
    }

    fun drainEvents(out: MutableList<SimEvent>) {
        out.clear()
        if (pendingEvents.isNotEmpty()) {
            out.addAll(pendingEvents)
            pendingEvents.clear()
        }
    }

    private fun addFloatingText(text: String, x: Float, y: Float, colorToken: Int) {
        if (floatingTexts.size < 24) {
            floatingTexts.add(FloatingText(text, x, y, colorToken = colorToken))
        }
    }

    private fun updateCamera(dt: Float) {
        val (cx, cy) = squadSystem.getControlledCentroid(troopers, vehicles, activeFireteam)
        val lookX = input.aimX * 48f
        val lookY = input.aimY * 48f
        val halfW = layout.worldW * 0.5f
        val halfH = layout.worldH * 0.5f
        val targetX = (cx + lookX).coerceIn(halfW, (tileMap.worldWidth - halfW).coerceAtLeast(halfW))
        val targetY = (cy + lookY).coerceIn(halfH, (tileMap.worldHeight - halfH).coerceAtLeast(halfH))
        val alpha = (1f - kotlin.math.exp(-8f * dt)).coerceIn(0f, 1f)
        cameraX += (targetX - cameraX) * alpha
        cameraY += (targetY - cameraY) * alpha
    }

    companion object {
        const val FIXED_STEP = 1f / 60f
        const val MAX_RAW_DT = 0.05f
        const val MAX_SUBSTEPS = 4
    }
}
