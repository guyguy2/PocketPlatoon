package com.happypuppy.pocketplatoon.sim

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class CombatAndOrdnanceSystem {

    fun fireTrooperRifle(
        trooper: Trooper,
        baseAngleRad: Float,
        nextProjectileId: () -> Int,
        projectiles: MutableList<Projectile>,
        rng: SplitMix64,
        events: MutableList<SimEvent>,
    ) {
        val spec = RankTable.specFor(trooper.rank)
        val spreadRad = (spec.spreadHalfAngleDeg * 0.017453292f)
        val angle = baseAngleRad + rng.range(-spreadRad, spreadRad)
        val speed = RIFLE_BULLET_SPEED
        projectiles.add(
            Projectile(
                id = nextProjectileId(),
                kind = ProjectileKind.PLAYER_BULLET,
                fromPlayer = true,
                x = trooper.x + cos(angle) * 10f,
                y = trooper.y + sin(angle) * 10f,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                maxRange = spec.effectiveRange,
                damage = 30f,
                ownerTrooperId = trooper.id,
            ),
        )
        events.add(if (trooper.rank >= 10) SimEvent.VetBurstShot else SimEvent.RifleShot)
    }

    fun fireOrdnance(
        type: OrdnanceType,
        originX: Float,
        originY: Float,
        aimAngleRad: Float,
        aimDistRatio: Float,
        leadRank: Int,
        ownerTrooperId: Int,
        inventory: OrdnanceInventory,
        nextId: () -> Int,
        projectiles: MutableList<Projectile>,
        telegraphs: MutableList<TelegraphZone>,
        events: MutableList<SimEvent>,
    ): Boolean {
        if (!inventory.consume(type)) return false
        val spec = RankTable.specFor(leadRank)
        val clampedDist = aimDistRatio.coerceIn(0.35f, 1.0f)

        when (type) {
            OrdnanceType.GRENADE, OrdnanceType.EMP -> {
                val throwDist = type.maxRange * clampedDist
                val speed = 190f * spec.grenadeSpeedMult
                val flightDur = (throwDist / speed).coerceIn(0.32f, 1.05f)
                val vz = 0.5f * GRAVITY * flightDur
                projectiles.add(
                    Projectile(
                        id = nextId(),
                        kind = if (type == OrdnanceType.EMP) ProjectileKind.EMP_GRENADE else ProjectileKind.GRENADE,
                        fromPlayer = true,
                        x = originX,
                        y = originY,
                        z = 8f,
                        vx = cos(aimAngleRad) * (throwDist / flightDur),
                        vy = sin(aimAngleRad) * (throwDist / flightDur),
                        vz = vz,
                        maxRange = throwDist,
                        blastRadius = type.blastRadius,
                        damage = type.baseDamage,
                        flightDuration = flightDur,
                        ownerTrooperId = ownerTrooperId,
                    ),
                )
                events.add(SimEvent.GrenadeThrow)
            }

            OrdnanceType.ROCKET -> {
                projectiles.add(
                    Projectile(
                        id = nextId(),
                        kind = ProjectileKind.ROCKET,
                        fromPlayer = true,
                        x = originX + cos(aimAngleRad) * 14f,
                        y = originY + sin(aimAngleRad) * 14f,
                        vx = cos(aimAngleRad) * ROCKET_SPEED,
                        vy = sin(aimAngleRad) * ROCKET_SPEED,
                        maxRange = type.maxRange,
                        blastRadius = type.blastRadius,
                        damage = type.baseDamage,
                        ownerTrooperId = ownerTrooperId,
                    ),
                )
                events.add(SimEvent.RocketFire)
            }

            OrdnanceType.HOMING -> {
                projectiles.add(
                    Projectile(
                        id = nextId(),
                        kind = ProjectileKind.HOMING_MISSILE,
                        fromPlayer = true,
                        x = originX + cos(aimAngleRad) * 14f,
                        y = originY + sin(aimAngleRad) * 14f,
                        vx = cos(aimAngleRad) * HOMING_SPEED,
                        vy = sin(aimAngleRad) * HOMING_SPEED,
                        maxRange = type.maxRange,
                        blastRadius = type.blastRadius,
                        damage = type.baseDamage,
                        ownerTrooperId = ownerTrooperId,
                    ),
                )
                events.add(SimEvent.HomingLock)
            }

            OrdnanceType.AIRSTRIKE -> {
                val targetX = originX + cos(aimAngleRad) * (type.maxRange * clampedDist)
                val targetY = originY + sin(aimAngleRad) * (type.maxRange * clampedDist)
                // 1.2s smoke telegraph followed by 4 staggered heavy bombs
                for (i in 0 until 4) {
                    val spreadAngle = aimAngleRad + (i - 1.5f) * 0.28f
                    val ox = targetX + cos(spreadAngle) * (i * 22f - 28f)
                    val oy = targetY + sin(spreadAngle) * (i * 22f - 28f)
                    telegraphs.add(
                        TelegraphZone(
                            id = nextId(),
                            x = ox,
                            y = oy,
                            radius = type.blastRadius,
                            remaining = AIRSTRIKE_TELEGRAPH_SECONDS + i * 0.22f,
                            totalDuration = AIRSTRIKE_TELEGRAPH_SECONDS + i * 0.22f,
                            damage = type.baseDamage,
                            isAirstrike = true,
                            isPlayerStrike = true,
                        ),
                    )
                }
                events.add(SimEvent.AirstrikeWhistle)
            }
        }
        return true
    }

    fun fillAimPreview(
        out: AimPreview,
        ordnance: OrdnanceType,
        originX: Float,
        originY: Float,
        aimAngleRad: Float,
        aimDistRatio: Float,
        leadRank: Int,
        troopers: List<Trooper>,
    ): AimPreview {
        val spec = RankTable.specFor(leadRank)
        val distRatio = aimDistRatio.coerceIn(0.35f, 1.0f)
        val targetDist = ordnance.maxRange * distRatio
        val targetX = originX + cos(aimAngleRad) * targetDist
        val targetY = originY + sin(aimAngleRad) * targetDist
        val xs = out.arcPointsX
        val ys = out.arcPointsY
        val arcHeight = if (ordnance == OrdnanceType.GRENADE || ordnance == OrdnanceType.EMP) {
            28f * spec.grenadeSpeedMult
        } else {
            0f
        }
        for (i in 0 until 10) {
            val u = i / 9f
            xs[i] = originX + (targetX - originX) * u
            ys[i] = originY + (targetY - originY) * u + (4f * arcHeight * u * (1f - u))
        }
        var allyInside = false
        if (ordnance != OrdnanceType.EMP) {
            val blastSq = ordnance.blastRadius * ordnance.blastRadius
            for (i in 0 until troopers.size) {
                val t = troopers[i]
                if (t.alive && t.vehicleId == null && distSq(t.x, t.y, targetX, targetY) <= blastSq) {
                    allyInside = true
                    break
                }
            }
        }
        out.active = true
        out.ordnance = ordnance
        out.targetX = targetX
        out.targetY = targetY
        out.blastRadius = ordnance.blastRadius
        out.allyInBlast = allyInside
        return out
    }

    fun computeAimPreview(
        ordnance: OrdnanceType,
        originX: Float,
        originY: Float,
        aimAngleRad: Float,
        aimDistRatio: Float,
        leadRank: Int,
        troopers: List<Trooper>,
    ): AimPreview = fillAimPreview(
        out = AimPreview(),
        ordnance = ordnance,
        originX = originX,
        originY = originY,
        aimAngleRad = aimAngleRad,
        aimDistRatio = aimDistRatio,
        leadRank = leadRank,
        troopers = troopers,
    )

    fun stepProjectilesAndExplosions(
        projectiles: MutableList<Projectile>,
        telegraphs: MutableList<TelegraphZone>,
        explosions: MutableList<ExplosionFx>,
        scorches: MutableList<ScorchMark>,
        troopers: List<Trooper>,
        enemies: MutableList<EnemyUnit>,
        structures: MutableList<Structure>,
        vehicles: MutableList<Vehicle>,
        barrels: MutableList<FuelBarrel>,
        civilians: MutableList<Civilian>,
        boss: BossEntity?,
        tileMap: TileMap,
        ruleset: Ruleset,
        missionLabel: String,
        roster: RecruitRosterState,
        dt: Float,
        events: MutableList<SimEvent>,
        onScoreGain: (Int) -> Unit,
        onCivilianPenalty: () -> Unit,
        onBossDefeated: (BossEntity) -> Unit,
    ) {
        val iterator = projectiles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            if (!p.active) {
                iterator.remove()
                continue
            }

            p.elapsed += dt
            if (p.kind == ProjectileKind.HOMING_MISSILE && p.fromPlayer) {
                steerHomingMissile(p, structures, vehicles, enemies, boss, dt)
            }

            val stepDx = p.vx * dt
            val stepDy = p.vy * dt
            p.x += stepDx
            p.y += stepDy
            p.distanceTraveled += sqrt(stepDx * stepDx + stepDy * stepDy)

            if (p.kind == ProjectileKind.GRENADE || p.kind == ProjectileKind.EMP_GRENADE) {
                p.vz -= GRAVITY * dt
                p.z = (p.z + p.vz * dt).coerceAtLeast(0f)
                if (p.elapsed >= p.flightDuration || p.z <= 0f) {
                    p.active = false
                    triggerBlast(
                        cx = p.x,
                        cy = p.y,
                        radius = p.blastRadius,
                        damage = p.damage,
                        isEmp = p.kind == ProjectileKind.EMP_GRENADE,
                        armorBonus = false,
                        fromPlayer = p.fromPlayer,
                        ownerTrooperId = p.ownerTrooperId,
                        troopers = troopers,
                        enemies = enemies,
                        structures = structures,
                        vehicles = vehicles,
                        barrels = barrels,
                        civilians = civilians,
                        boss = boss,
                        tileMap = tileMap,
                        ruleset = ruleset,
                        missionLabel = missionLabel,
                        roster = roster,
                        explosions = explosions,
                        scorches = scorches,
                        events = events,
                        onScoreGain = onScoreGain,
                        onCivilianPenalty = onCivilianPenalty,
                        onBossDefeated = onBossDefeated,
                    )
                    iterator.remove()
                    continue
                }
                continue
            }

            // Out of bounds / max range
            if (p.x < 0f || p.y < 0f || p.x >= tileMap.worldWidth || p.y >= tileMap.worldHeight || p.distanceTraveled >= p.maxRange) {
                if (p.kind == ProjectileKind.ROCKET || p.kind == ProjectileKind.HOMING_MISSILE || p.kind == ProjectileKind.TANK_SHELL) {
                    triggerBlast(
                        cx = p.x.coerceIn(8f, tileMap.worldWidth - 8f),
                        cy = p.y.coerceIn(8f, tileMap.worldHeight - 8f),
                        radius = p.blastRadius,
                        damage = p.damage,
                        isEmp = false,
                        armorBonus = p.kind == ProjectileKind.HOMING_MISSILE,
                        fromPlayer = p.fromPlayer,
                        ownerTrooperId = p.ownerTrooperId,
                        troopers = troopers,
                        enemies = enemies,
                        structures = structures,
                        vehicles = vehicles,
                        barrels = barrels,
                        civilians = civilians,
                        boss = boss,
                        tileMap = tileMap,
                        ruleset = ruleset,
                        missionLabel = missionLabel,
                        roster = roster,
                        explosions = explosions,
                        scorches = scorches,
                        events = events,
                        onScoreGain = onScoreGain,
                        onCivilianPenalty = onCivilianPenalty,
                        onBossDefeated = onBossDefeated,
                    )
                }
                iterator.remove()
                continue
            }

            // Solid wall / structure / vehicle collision for straight projectiles
            val col = tileMap.worldToCol(p.x)
            val row = tileMap.worldToRow(p.y)
            if (tileMap.isSolidForBullets(col, row)) {
                if (p.kind == ProjectileKind.PLAYER_BULLET || p.kind == ProjectileKind.ENEMY_BULLET) {
                    if (p.fromPlayer) events.add(SimEvent.MetalRicochet)
                } else {
                    triggerBlast(
                        cx = p.x,
                        cy = p.y,
                        radius = p.blastRadius,
                        damage = p.damage,
                        isEmp = false,
                        armorBonus = p.kind == ProjectileKind.HOMING_MISSILE,
                        fromPlayer = p.fromPlayer,
                        ownerTrooperId = p.ownerTrooperId,
                        troopers = troopers,
                        enemies = enemies,
                        structures = structures,
                        vehicles = vehicles,
                        barrels = barrels,
                        civilians = civilians,
                        boss = boss,
                        tileMap = tileMap,
                        ruleset = ruleset,
                        missionLabel = missionLabel,
                        roster = roster,
                        explosions = explosions,
                        scorches = scorches,
                        events = events,
                        onScoreGain = onScoreGain,
                        onCivilianPenalty = onCivilianPenalty,
                        onBossDefeated = onBossDefeated,
                    )
                }
                iterator.remove()
                continue
            }

            // Entity hits
            var consumed = false
            if (p.fromPlayer) {
                // Fuel barrels can be detonated by bullets or rockets
                for (b in barrels) {
                    if (!b.detonated && distSq(p.x, p.y, b.x, b.y) <= 18f * 18f) {
                        b.hp -= p.damage
                        if (b.hp <= 0f) {
                            detonateBarrel(
                                barrel = b,
                                troopers = troopers,
                                enemies = enemies,
                                structures = structures,
                                vehicles = vehicles,
                                barrels = barrels,
                                civilians = civilians,
                                boss = boss,
                                tileMap = tileMap,
                                ruleset = ruleset,
                                missionLabel = missionLabel,
                                roster = roster,
                                explosions = explosions,
                                scorches = scorches,
                                events = events,
                                onScoreGain = onScoreGain,
                                onCivilianPenalty = onCivilianPenalty,
                                onBossDefeated = onBossDefeated,
                            )
                        }
                        consumed = true
                        break
                    }
                }
                if (!consumed) {
                    for (e in enemies) {
                        if (!e.alive) continue
                        if (distSq(p.x, p.y, e.x, e.y) <= 16f * 16f) {
                            if (p.blastRadius > 0f) {
                                triggerBlast(
                                    cx = p.x, cy = p.y, radius = p.blastRadius, damage = p.damage,
                                    isEmp = false, armorBonus = p.kind == ProjectileKind.HOMING_MISSILE,
                                    fromPlayer = true, ownerTrooperId = p.ownerTrooperId,
                                    troopers = troopers, enemies = enemies, structures = structures,
                                    vehicles = vehicles, barrels = barrels, civilians = civilians, boss = boss,
                                    tileMap = tileMap, ruleset = ruleset, missionLabel = missionLabel,
                                    roster = roster, explosions = explosions, scorches = scorches,
                                    events = events, onScoreGain = onScoreGain,
                                    onCivilianPenalty = onCivilianPenalty, onBossDefeated = onBossDefeated,
                                )
                            } else {
                                e.hp -= p.damage
                                if (e.hp <= 0f) {
                                    e.alive = false
                                    troopers.firstOrNull { it.id == p.ownerTrooperId }?.let { it.kills++ }
                                    onScoreGain(e.kind.scoreValue)
                                    events.add(SimEvent.ExplosionSmall)
                                }
                            }
                            consumed = true
                            break
                        }
                    }
                }
                if (!consumed) {
                    for (s in structures) {
                        if (s.destroyed) continue
                        if (distSq(p.x, p.y, s.x, s.y) <= s.radius * s.radius) {
                            if (p.blastRadius > 0f) {
                                triggerBlast(
                                    cx = p.x, cy = p.y, radius = p.blastRadius, damage = p.damage,
                                    isEmp = false, armorBonus = p.kind == ProjectileKind.HOMING_MISSILE,
                                    fromPlayer = true, ownerTrooperId = p.ownerTrooperId,
                                    troopers = troopers, enemies = enemies, structures = structures,
                                    vehicles = vehicles, barrels = barrels, civilians = civilians, boss = boss,
                                    tileMap = tileMap, ruleset = ruleset, missionLabel = missionLabel,
                                    roster = roster, explosions = explosions, scorches = scorches,
                                    events = events, onScoreGain = onScoreGain,
                                    onCivilianPenalty = onCivilianPenalty, onBossDefeated = onBossDefeated,
                                )
                            } else {
                                // Rifle bullets ricochet harmlessly off buildings & turrets
                                events.add(SimEvent.MetalRicochet)
                            }
                            consumed = true
                            break
                        }
                    }
                }
                if (!consumed && boss != null && !boss.defeated && distSq(p.x, p.y, boss.x, boss.y) <= 44f * 44f) {
                    if (p.blastRadius > 0f) {
                        triggerBlast(
                            cx = p.x, cy = p.y, radius = p.blastRadius, damage = p.damage,
                            isEmp = false, armorBonus = p.kind == ProjectileKind.HOMING_MISSILE,
                            fromPlayer = true, ownerTrooperId = p.ownerTrooperId,
                            troopers = troopers, enemies = enemies, structures = structures,
                            vehicles = vehicles, barrels = barrels, civilians = civilians, boss = boss,
                            tileMap = tileMap, ruleset = ruleset, missionLabel = missionLabel,
                            roster = roster, explosions = explosions, scorches = scorches,
                            events = events, onScoreGain = onScoreGain,
                            onCivilianPenalty = onCivilianPenalty, onBossDefeated = onBossDefeated,
                        )
                    } else {
                        // Small arms chip unshielded boss slightly only if no shield, else ricochet
                        if (boss.shieldHp <= 0f) {
                            boss.hp -= 4f
                            if (boss.hp <= 0f) {
                                boss.hp = 0f
                                boss.defeated = true
                                onBossDefeated(boss)
                            }
                        } else {
                            events.add(SimEvent.MetalRicochet)
                        }
                    }
                    consumed = true
                }
            } else {
                // Enemy projectile vs player vehicles or troopers (note: player rifles NEVER hit allies)
                for (v in vehicles) {
                    if (!v.destroyed && v.occupiedByPlayer && distSq(p.x, p.y, v.x, v.y) <= 28f * 28f) {
                        val vehDmg = if (p.blastRadius > 0f) p.damage else p.damage * 14f
                        v.hp -= vehDmg
                        if (p.blastRadius > 0f) {
                            explosions.add(ExplosionFx(p.x, p.y, p.blastRadius))
                            events.add(SimEvent.ExplosionSmall)
                        } else {
                            events.add(SimEvent.MetalRicochet)
                        }
                        if (v.hp <= 0f) {
                            destroyVehicle(v, troopers, tileMap, ruleset, missionLabel, roster, explosions, events)
                        }
                        consumed = true
                        break
                    }
                }
                if (!consumed) {
                    for (t in troopers) {
                        if (!t.alive || t.vehicleId != null) continue
                        if (distSq(p.x, p.y, t.x, t.y) <= 14f * 14f) {
                            damageTrooperFromEnemy(t, ruleset, missionLabel, roster, events)
                            consumed = true
                            break
                        }
                    }
                }
            }
            if (consumed) {
                iterator.remove()
            }
        }

        // Step telegraph danger zones (airstrikes & boss mortars)
        val teleIt = telegraphs.iterator()
        while (teleIt.hasNext()) {
            val z = teleIt.next()
            z.remaining -= dt
            if (z.remaining <= 0f && !z.detonated) {
                z.detonated = true
                triggerBlast(
                    cx = z.x,
                    cy = z.y,
                    radius = z.radius,
                    damage = z.damage,
                    isEmp = false,
                    armorBonus = z.isPlayerStrike,
                    fromPlayer = z.isPlayerStrike,
                    ownerTrooperId = -1,
                    troopers = troopers,
                    enemies = enemies,
                    structures = structures,
                    vehicles = vehicles,
                    barrels = barrels,
                    civilians = civilians,
                    boss = boss,
                    tileMap = tileMap,
                    ruleset = ruleset,
                    missionLabel = missionLabel,
                    roster = roster,
                    explosions = explosions,
                    scorches = scorches,
                    events = events,
                    onScoreGain = onScoreGain,
                    onCivilianPenalty = onCivilianPenalty,
                    onBossDefeated = onBossDefeated,
                )
                teleIt.remove()
            }
        }

        // Step explosion animations
        val fxIt = explosions.iterator()
        while (fxIt.hasNext()) {
            val fx = fxIt.next()
            fx.elapsed += dt
            if (fx.elapsed >= fx.duration) {
                fxIt.remove()
            }
        }
    }

    private fun steerHomingMissile(
        p: Projectile,
        structures: List<Structure>,
        vehicles: List<Vehicle>,
        enemies: List<EnemyUnit>,
        boss: BossEntity?,
        dt: Float,
    ) {
        var tx: Float? = null
        var ty: Float? = null
        var bestDistSq = 460f * 460f

        if (boss != null && !boss.defeated) {
            val d2 = distSq(p.x, p.y, boss.x, boss.y)
            if (d2 < bestDistSq) {
                bestDistSq = d2
                tx = boss.x
                ty = boss.y
            }
        }
        for (s in structures) {
            if (s.destroyed) continue
            val d2 = distSq(p.x, p.y, s.x, s.y)
            if (d2 < bestDistSq) {
                bestDistSq = d2
                tx = s.x
                ty = s.y
            }
        }
        if (tx == null) {
            for (e in enemies) {
                if (!e.alive) continue
                val d2 = distSq(p.x, p.y, e.x, e.y)
                if (d2 < bestDistSq) {
                    bestDistSq = d2
                    tx = e.x
                    ty = e.y
                }
            }
        }
        if (tx != null && ty != null) {
            val curAngle = atan2(p.vy, p.vx)
            val targetAngle = atan2(ty - p.y, tx - p.x)
            var diff = targetAngle - curAngle
            while (diff > 3.1415927f) diff -= 6.2831855f
            while (diff < -3.1415927f) diff += 6.2831855f
            val maxTurn = HOMING_TURN_RAD_PER_SEC * dt
            val newAngle = curAngle + diff.coerceIn(-maxTurn, maxTurn)
            p.vx = cos(newAngle) * HOMING_SPEED
            p.vy = sin(newAngle) * HOMING_SPEED
        }
    }

    fun triggerBlast(
        cx: Float,
        cy: Float,
        radius: Float,
        damage: Float,
        isEmp: Boolean,
        armorBonus: Boolean,
        fromPlayer: Boolean,
        ownerTrooperId: Int,
        troopers: List<Trooper>,
        enemies: MutableList<EnemyUnit>,
        structures: MutableList<Structure>,
        vehicles: MutableList<Vehicle>,
        barrels: MutableList<FuelBarrel>,
        civilians: MutableList<Civilian>,
        boss: BossEntity?,
        tileMap: TileMap,
        ruleset: Ruleset,
        missionLabel: String,
        roster: RecruitRosterState,
        explosions: MutableList<ExplosionFx>,
        scorches: MutableList<ScorchMark>,
        events: MutableList<SimEvent>,
        onScoreGain: (Int) -> Unit,
        onCivilianPenalty: () -> Unit,
        onBossDefeated: (BossEntity) -> Unit,
    ) {
        explosions.add(ExplosionFx(cx, cy, radius, isEmp = isEmp))
        if (!isEmp && scorches.size < 90) {
            scorches.add(ScorchMark(cx, cy, radius * 0.65f))
        }
        events.add(SimEvent.HapticPulse(heavy = radius >= 60f))
        events.add(if (isEmp) SimEvent.EmpBlast else if (radius >= 60f) SimEvent.ExplosionBuilding else SimEvent.ExplosionSmall)

        if (isEmp) {
            tileMap.disableAllLaserGatesTemporarilyOrClear(cx, cy, radius, events)
            val rSq = radius * radius
            for (s in structures) {
                if (!s.destroyed && distSq(cx, cy, s.x, s.y) <= (radius + s.radius) * (radius + s.radius)) {
                    s.empTimer = EMP_DURATION_SECONDS
                }
            }
            for (e in enemies) {
                if (e.alive && e.kind == EnemyKind.XENO && distSq(cx, cy, e.x, e.y) <= rSq) {
                    e.empTimer = EMP_DURATION_SECONDS
                }
            }
            for (v in vehicles) {
                if (!v.destroyed && distSq(cx, cy, v.x, v.y) <= (radius + 24f) * (radius + 24f)) {
                    if (v.occupiedByPlayer) {
                        v.friendlySlowTimer = 0.8f
                    } else {
                        v.empTimer = EMP_DURATION_SECONDS
                    }
                }
            }
            if (boss != null && !boss.defeated && distSq(cx, cy, boss.x, boss.y) <= (radius + 54f) * (radius + 54f)) {
                boss.empTimer = EMP_DURATION_SECONDS
                boss.shieldHp = 0f
                events.add(SimEvent.Toast("BOSS SHIELDS DISRUPTED!"))
            }
            // EMP causes ZERO flesh damage
            return
        }

        tileMap.applyBlastToTiles(cx, cy, radius, damage, events)
        val rSq = radius * radius

        // Damage enemies
        for (e in enemies) {
            if (!e.alive) continue
            if (distSq(cx, cy, e.x, e.y) <= (radius + 14f) * (radius + 14f)) {
                e.hp -= damage
                if (e.hp <= 0f) {
                    e.alive = false
                    if (ownerTrooperId >= 0) {
                        troopers.firstOrNull { it.id == ownerTrooperId }?.let { it.kills++ }
                    }
                    onScoreGain(e.kind.scoreValue)
                }
            }
        }

        // Damage structures (+50% armor penetration for Homing Missiles)
        val structDamage = if (armorBonus) damage * 1.5f else damage
        for (s in structures) {
            if (s.destroyed) continue
            if (distSq(cx, cy, s.x, s.y) <= (radius + s.radius) * (radius + s.radius)) {
                s.hp -= structDamage
                if (s.hp <= 0f) {
                    s.destroyed = true
                    onScoreGain(s.kind.scoreValue)
                    events.add(SimEvent.ExplosionBuilding)
                }
            }
        }

        // Damage Boss
        if (boss != null && !boss.defeated && distSq(cx, cy, boss.x, boss.y) <= (radius + 48f) * (radius + 48f)) {
            val effective = if (boss.shieldHp > 0f && !armorBonus) structDamage * 0.45f else structDamage
            if (boss.shieldHp > 0f) {
                val absorbed = minOf(boss.shieldHp, effective)
                boss.shieldHp -= absorbed
                val overflow = effective - absorbed
                boss.hp -= overflow
            } else {
                boss.hp -= effective
            }
            if (boss.hp <= 0f) {
                boss.hp = 0f
                boss.defeated = true
                onBossDefeated(boss)
            }
        }

        // Chain-react fuel barrels (64 u chain)
        for (b in barrels) {
            if (!b.detonated && distSq(cx, cy, b.x, b.y) <= rSq) {
                detonateBarrel(
                    barrel = b,
                    troopers = troopers,
                    enemies = enemies,
                    structures = structures,
                    vehicles = vehicles,
                    barrels = barrels,
                    civilians = civilians,
                    boss = boss,
                    tileMap = tileMap,
                    ruleset = ruleset,
                    missionLabel = missionLabel,
                    roster = roster,
                    explosions = explosions,
                    scorches = scorches,
                    events = events,
                    onScoreGain = onScoreGain,
                    onCivilianPenalty = onCivilianPenalty,
                    onBossDefeated = onBossDefeated,
                )
            }
        }

        // Friendly fire on foot troopers
        for (t in troopers) {
            if (!t.alive || t.vehicleId != null) continue
            if (distSq(cx, cy, t.x, t.y) <= rSq) {
                if (fromPlayer && ruleset == Ruleset.TACTICAL) {
                    // TACTICAL caps friendly splash to 35% warning damage (at least 1 HP remaining unless already 1 HP)
                    val dmg = (t.maxHp * 0.35f).toInt().coerceAtLeast(1)
                    t.hp = (t.hp - dmg).coerceAtLeast(1)
                    events.add(SimEvent.TrooperHit)
                    events.add(SimEvent.Toast("WATCH FRIENDLY BLAST!", isWarning = true))
                } else {
                    damageTrooperFromEnemy(t, ruleset, missionLabel, roster, events)
                }
            }
        }

        // Civilians (careless explosive penalty)
        for (c in civilians) {
            if (!c.alive) continue
            if (distSq(cx, cy, c.x, c.y) <= rSq) {
                c.alive = false
                onCivilianPenalty()
            }
        }
    }

    private fun detonateBarrel(
        barrel: FuelBarrel,
        troopers: List<Trooper>,
        enemies: MutableList<EnemyUnit>,
        structures: MutableList<Structure>,
        vehicles: MutableList<Vehicle>,
        barrels: MutableList<FuelBarrel>,
        civilians: MutableList<Civilian>,
        boss: BossEntity?,
        tileMap: TileMap,
        ruleset: Ruleset,
        missionLabel: String,
        roster: RecruitRosterState,
        explosions: MutableList<ExplosionFx>,
        scorches: MutableList<ScorchMark>,
        events: MutableList<SimEvent>,
        onScoreGain: (Int) -> Unit,
        onCivilianPenalty: () -> Unit,
        onBossDefeated: (BossEntity) -> Unit,
    ) {
        if (barrel.detonated) return
        barrel.detonated = true
        events.add(SimEvent.ExplosionChain)
        triggerBlast(
            cx = barrel.x,
            cy = barrel.y,
            radius = BARREL_CHAIN_RADIUS,
            damage = BARREL_CHAIN_DAMAGE,
            isEmp = false,
            armorBonus = false,
            fromPlayer = true,
            ownerTrooperId = -1,
            troopers = troopers,
            enemies = enemies,
            structures = structures,
            vehicles = vehicles,
            barrels = barrels,
            civilians = civilians,
            boss = boss,
            tileMap = tileMap,
            ruleset = ruleset,
            missionLabel = missionLabel,
            roster = roster,
            explosions = explosions,
            scorches = scorches,
            events = events,
            onScoreGain = onScoreGain,
            onCivilianPenalty = onCivilianPenalty,
            onBossDefeated = onBossDefeated,
        )
    }

    fun stepEnemiesAndStructures(
        enemies: MutableList<EnemyUnit>,
        structures: MutableList<Structure>,
        troopers: List<Trooper>,
        vehicles: List<Vehicle>,
        tileMap: TileMap,
        projectiles: MutableList<Projectile>,
        nextId: () -> Int,
        rng: SplitMix64,
        defaultEnemyKind: EnemyKind,
        dt: Float,
    ) {
        val aliveTargets = troopers.filter { it.alive }
        if (aliveTargets.isEmpty()) return

        // Spawner huts & stationary turrets
        val activeHostiles = enemies.count { it.alive }
        var spawnedCount = activeHostiles
        for (s in structures) {
            if (s.destroyed) continue
            if (s.empTimer > 0f) {
                s.empTimer = (s.empTimer - dt).coerceAtLeast(0f)
                continue
            }
            if (s.kind.spawner) {
                s.spawnTimer -= dt
                if (s.spawnTimer <= 0f) {
                    s.spawnTimer = rng.range(5.5f, 8.0f)
                    if (spawnedCount < MAX_ACTIVE_HOSTILES) {
                        val sx = s.x + rng.range(-18f, 18f)
                        val sy = s.y - 30f
                        if (!tileMap.isBlockedForUnit(sx, sy, null)) {
                            enemies.add(
                                EnemyUnit(
                                    id = nextId(),
                                    kind = when (s.kind) {
                                        StructureKind.CASTLE_TOWER -> EnemyKind.KNIGHT
                                        StructureKind.XENO_HIVE -> EnemyKind.XENO
                                        StructureKind.BUNKER_CONCRETE -> if (defaultEnemyKind == EnemyKind.MOBSTER) EnemyKind.MOBSTER else EnemyKind.GRUNT
                                        else -> defaultEnemyKind
                                    },
                                    x = sx,
                                    y = sy,
                                    patrolOriginX = sx,
                                    patrolOriginY = sy,
                                ),
                            )
                            spawnedCount++
                        }
                    }
                }
            }
            if (s.kind.turret) {
                s.fireCooldown -= dt
                val nearest = aliveTargets.minByOrNull { distSq(s.x, s.y, it.x, it.y) }
                if (nearest != null) {
                    val d2 = distSq(s.x, s.y, nearest.x, nearest.y)
                    val range = if (s.kind == StructureKind.TURRET_ROCKET) 310f else 255f
                    if (d2 <= range * range) {
                        s.aimAngleRad = atan2(nearest.y - s.y, nearest.x - s.x)
                        if (s.fireCooldown <= 0f) {
                            s.fireCooldown = if (s.kind == StructureKind.TURRET_ROCKET) 2.25f else 1.15f
                            val spd = if (s.kind == StructureKind.TURRET_ROCKET) 260f else 320f
                            projectiles.add(
                                Projectile(
                                    id = nextId(),
                                    kind = if (s.kind == StructureKind.TURRET_ROCKET) ProjectileKind.ROCKET else ProjectileKind.ENEMY_BULLET,
                                    fromPlayer = false,
                                    x = s.x + cos(s.aimAngleRad) * 20f,
                                    y = s.y + sin(s.aimAngleRad) * 20f,
                                    vx = cos(s.aimAngleRad) * spd,
                                    vy = sin(s.aimAngleRad) * spd,
                                    maxRange = range + 20f,
                                    blastRadius = if (s.kind == StructureKind.TURRET_ROCKET) 36f else 0f,
                                    damage = if (s.kind == StructureKind.TURRET_ROCKET) 42f else 1f,
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Mobile enemy AI
        for (e in enemies) {
            if (!e.alive) continue
            if (e.empTimer > 0f) {
                e.empTimer = (e.empTimer - dt).coerceAtLeast(0f)
                continue
            }
            e.fireCooldown -= dt
            val target = aliveTargets.minByOrNull { distSq(e.x, e.y, it.x, it.y) } ?: continue
            val d = dist(e.x, e.y, target.x, target.y)
            val angle = atan2(target.y - e.y, target.x - e.x)

            if (d <= 340f) {
                e.aimAngleRad = angle
                val desiredDist = if (e.kind == EnemyKind.KNIGHT) 28f else 135f
                if (d > desiredDist) {
                    val nx = e.x + cos(angle) * e.kind.speed * dt
                    val ny = e.y + sin(angle) * e.kind.speed * dt
                    if (!tileMap.isBlockedForUnit(nx, e.y, null)) e.x = nx
                    if (!tileMap.isBlockedForUnit(e.x, ny, null)) e.y = ny
                }
                if (d <= e.kind.range && e.fireCooldown <= 0f) {
                    e.fireCooldown = e.kind.fireInterval * rng.range(0.85f, 1.2f)
                    if (e.kind == EnemyKind.KNIGHT && d <= 42f) {
                        // Melee knight slash
                        if (target.vehicleId == null) {
                            // Handled safely via bullet burst right in front
                        }
                    }
                    projectiles.add(
                        Projectile(
                            id = nextId(),
                            kind = ProjectileKind.ENEMY_BULLET,
                            fromPlayer = false,
                            x = e.x + cos(angle) * 10f,
                            y = e.y + sin(angle) * 10f,
                            vx = cos(angle) * 290f,
                            vy = sin(angle) * 290f,
                            maxRange = e.kind.range + 20f,
                            damage = 1f,
                        ),
                    )
                }
            } else {
                e.patrolTimer -= dt
                if (e.patrolTimer <= 0f) {
                    e.patrolTimer = rng.range(1.5f, 3.0f)
                    val pa = rng.range(0f, 6.283185f)
                    e.vx = cos(pa) * e.kind.speed * 0.45f
                    e.vy = sin(pa) * e.kind.speed * 0.45f
                }
                val nx = e.x + e.vx * dt
                val ny = e.y + e.vy * dt
                if (!tileMap.isBlockedForUnit(nx, e.y, null) && distSq(nx, e.y, e.patrolOriginX, e.patrolOriginY) <= 110f * 110f) {
                    e.x = nx
                }
                if (!tileMap.isBlockedForUnit(e.x, ny, null) && distSq(e.x, ny, e.patrolOriginX, e.patrolOriginY) <= 110f * 110f) {
                    e.y = ny
                }
            }
        }
    }

    private fun destroyVehicle(
        v: Vehicle,
        troopers: List<Trooper>,
        tileMap: TileMap,
        ruleset: Ruleset,
        missionLabel: String,
        roster: RecruitRosterState,
        explosions: MutableList<ExplosionFx>,
        events: MutableList<SimEvent>,
    ) {
        v.destroyed = true
        v.occupiedByPlayer = false
        explosions.add(ExplosionFx(v.x, v.y, 56f))
        events.add(SimEvent.ExplosionBuilding)
        var ejectComputed = false
        var ejectX = v.x
        var ejectY = v.y
        for (t in troopers) {
            if (t.alive && t.vehicleId == v.id) {
                t.vehicleId = null
                if (ruleset == Ruleset.CLASSIC_1993) {
                    t.hp = 0
                    t.alive = false
                    roster.recordFallen(t, missionLabel)
                    events.add(SimEvent.TrooperDown)
                } else {
                    if (!ejectComputed) {
                        val pos = FloatArray(2)
                        findSafeEjectPosition(tileMap, v.x, v.y, pos)
                        ejectX = pos[0]
                        ejectY = pos[1]
                        ejectComputed = true
                    }
                    t.x = ejectX
                    t.y = ejectY
                    t.anchorX = ejectX
                    t.anchorY = ejectY
                    t.quicksandTimer = 0f
                    t.hp = 1
                    events.add(SimEvent.TrooperHit)
                }
            }
        }
    }

    private fun findSafeEjectPosition(
        tileMap: TileMap,
        worldX: Float,
        worldY: Float,
        out: FloatArray,
    ) {
        if (!tileMap.isBlockedForUnit(worldX, worldY, null) &&
            tileMap.tileAtWorld(worldX, worldY) != TileType.QUICKSAND
        ) {
            out[0] = worldX
            out[1] = worldY
            return
        }
        val startCol = tileMap.worldToCol(worldX)
        val startRow = tileMap.worldToRow(worldY)
        val maxCells = 256
        val queueCol = IntArray(maxCells)
        val queueRow = IntArray(maxCells)
        val visited = HashSet<Int>(maxCells)
        var head = 0
        var tail = 0

        visited.add(tileMap.index(startCol, startRow))
        queueCol[tail] = startCol
        queueRow[tail] = startRow
        tail++

        var hasFallback = false
        var fallbackX = worldX
        var fallbackY = worldY
        val dCol = intArrayOf(1, -1, 0, 0)
        val dRow = intArrayOf(0, 0, 1, -1)

        while (head < tail) {
            val c = queueCol[head]
            val r = queueRow[head]
            head++

            val cx = tileMap.tileCenterX(c)
            val cy = tileMap.tileCenterY(r)
            if (!tileMap.isBlockedForUnit(cx, cy, null)) {
                val tile = tileMap.getTile(c, r)
                if (tile != TileType.QUICKSAND && tile != TileType.DEEP_WATER) {
                    out[0] = cx
                    out[1] = cy
                    return
                }
                if (!hasFallback) {
                    hasFallback = true
                    fallbackX = cx
                    fallbackY = cy
                }
            }

            for (i in 0 until 4) {
                if (tail >= maxCells) break
                val nc = c + dCol[i]
                val nr = r + dRow[i]
                if (!tileMap.inBounds(nc, nr)) continue
                val key = tileMap.index(nc, nr)
                if (visited.add(key)) {
                    queueCol[tail] = nc
                    queueRow[tail] = nr
                    tail++
                }
            }
        }

        out[0] = fallbackX
        out[1] = fallbackY
    }

    fun damageTrooperFromEnemy(
        t: Trooper,
        ruleset: Ruleset,
        missionLabel: String,
        roster: RecruitRosterState,
        events: MutableList<SimEvent>,
    ) {
        if (!t.alive) return
        if (ruleset == Ruleset.CLASSIC_1993) {
            t.hp = 0
            t.alive = false
            roster.recordFallen(t, missionLabel)
            events.add(SimEvent.TrooperDown)
            events.add(SimEvent.HapticPulse(heavy = true))
        } else {
            t.hp -= 1
            if (t.hp <= 0) {
                t.hp = 0
                t.alive = false
                roster.recordFallen(t, missionLabel)
                events.add(SimEvent.TrooperDown)
                events.add(SimEvent.HapticPulse(heavy = true))
            } else {
                events.add(SimEvent.TrooperHit)
                events.add(SimEvent.HapticPulse(heavy = false))
            }
        }
    }

    companion object {
        const val RIFLE_BULLET_SPEED = 560f
        const val ROCKET_SPEED = 440f
        const val HOMING_SPEED = 360f
        const val HOMING_TURN_RAD_PER_SEC = 4.2f
        const val GRAVITY = 420f
        const val EMP_DURATION_SECONDS = 4.5f
        const val AIRSTRIKE_TELEGRAPH_SECONDS = 1.2f
        const val BARREL_CHAIN_RADIUS = 64f
        const val BARREL_CHAIN_DAMAGE = 120f
        const val MAX_ACTIVE_HOSTILES = 14
    }
}
