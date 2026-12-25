package com.happypuppy.pocketplatoon.sim

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class SquadAndVehicleSystem {

    fun isSquadSplit(troopers: List<Trooper>): Boolean {
        val alive = troopers.filter { it.alive }
        if (alive.size <= 1) return false
        val firstTeam = alive.first().fireteam
        return alive.any { it.fireteam != firstTeam }
    }

    fun splitIntoFireteams(troopers: List<Trooper>): FireteamId {
        val alive = troopers.filter { it.alive }
        if (alive.isEmpty()) return FireteamId.ALL
        val order = arrayOf(FireteamId.ALPHA, FireteamId.BRAVO, FireteamId.CHARLIE)
        alive.forEachIndexed { idx, trooper ->
            val team = order[idx % order.size]
            trooper.fireteam = team
            trooper.anchorX = trooper.x
            trooper.anchorY = trooper.y
        }
        return FireteamId.ALPHA
    }

    fun regroupAll(troopers: List<Trooper>): FireteamId {
        for (t in troopers) {
            if (t.alive) {
                t.fireteam = FireteamId.ALPHA
            }
        }
        return FireteamId.ALL
    }

    fun getControlledTroopers(troopers: List<Trooper>, activeTeam: FireteamId): List<Trooper> {
        val alive = troopers.filter { it.alive }
        if (activeTeam == FireteamId.ALL) return alive
        val teamMembers = alive.filter { it.fireteam == activeTeam }
        return teamMembers.ifEmpty { alive }
    }

    private fun hasAliveInTeam(troopers: List<Trooper>, activeTeam: FireteamId): Boolean {
        if (activeTeam == FireteamId.ALL) return false
        for (i in 0 until troopers.size) {
            val t = troopers[i]
            if (t.alive && t.fireteam == activeTeam) return true
        }
        return false
    }

    private fun findActiveVehicleById(vehicles: List<Vehicle>, vehicleId: Int): Vehicle? {
        for (i in 0 until vehicles.size) {
            val v = vehicles[i]
            if (v.id == vehicleId && !v.destroyed) return v
        }
        return null
    }

    fun findLeadControlledTrooper(troopers: List<Trooper>, activeTeam: FireteamId): Trooper? {
        var firstAlive: Trooper? = null
        for (i in 0 until troopers.size) {
            val t = troopers[i]
            if (!t.alive) continue
            if (activeTeam == FireteamId.ALL) return t
            if (t.fireteam == activeTeam) return t
            if (firstAlive == null) firstAlive = t
        }
        return firstAlive
    }

    fun fillControlledCentroid(
        troopers: List<Trooper>,
        vehicles: List<Vehicle>,
        activeTeam: FireteamId,
        out: FloatArray,
    ): Boolean {
        val filterByTeam = hasAliveInTeam(troopers, activeTeam)
        var sx = 0f
        var sy = 0f
        var count = 0
        for (i in 0 until troopers.size) {
            val t = troopers[i]
            if (!t.alive) continue
            if (filterByTeam && t.fireteam != activeTeam) continue
            val vId = t.vehicleId
            val v = if (vId != null) findActiveVehicleById(vehicles, vId) else null
            if (v != null) {
                sx += v.x
                sy += v.y
            } else {
                sx += t.x
                sy += t.y
            }
            count++
        }
        if (count == 0) {
            out[0] = 0f
            out[1] = 0f
            return false
        }
        out[0] = sx / count
        out[1] = sy / count
        return true
    }

    fun canBoardVehicleState(
        troopers: List<Trooper>,
        vehicles: List<Vehicle>,
        activeTeam: FireteamId,
    ): Int {
        val filterByTeam = hasAliveInTeam(troopers, activeTeam)
        var sx = 0f
        var sy = 0f
        var count = 0
        for (i in 0 until troopers.size) {
            val t = troopers[i]
            if (!t.alive) continue
            if (filterByTeam && t.fireteam != activeTeam) continue
            val vId = t.vehicleId
            if (vId != null) return 2
            sx += t.x
            sy += t.y
            count++
        }
        if (count == 0) return 0
        val cx = sx / count
        val cy = sy / count
        val maxRangeSq = BOARD_RANGE * BOARD_RANGE
        for (i in 0 until vehicles.size) {
            val v = vehicles[i]
            if (!v.destroyed && distSq(cx, cy, v.x, v.y) <= maxRangeSq) {
                return 1
            }
        }
        return 0
    }

    fun controlledVehicleType(
        troopers: List<Trooper>,
        vehicles: List<Vehicle>,
        activeTeam: FireteamId,
    ): VehicleType? {
        val filterByTeam = hasAliveInTeam(troopers, activeTeam)
        for (i in 0 until troopers.size) {
            val t = troopers[i]
            if (!t.alive) continue
            if (filterByTeam && t.fireteam != activeTeam) continue
            val vId = t.vehicleId
            if (vId != null) {
                return findActiveVehicleById(vehicles, vId)?.type
            }
        }
        return null
    }

    fun getControlledCentroid(
        troopers: List<Trooper>,
        vehicles: List<Vehicle>,
        activeTeam: FireteamId,
    ): Pair<Float, Float> {
        val controlled = getControlledTroopers(troopers, activeTeam)
        if (controlled.isEmpty()) return 0f to 0f
        var sx = 0f
        var sy = 0f
        for (t in controlled) {
            val vId = t.vehicleId
            val v = if (vId != null) vehicles.firstOrNull { it.id == vId && !it.destroyed } else null
            if (v != null) {
                sx += v.x
                sy += v.y
            } else {
                sx += t.x
                sy += t.y
            }
        }
        return (sx / controlled.size) to (sy / controlled.size)
    }

    fun findNearestBoardableVehicle(
        troopers: List<Trooper>,
        vehicles: List<Vehicle>,
        activeTeam: FireteamId,
    ): Vehicle? {
        val controlled = getControlledTroopers(troopers, activeTeam)
        if (controlled.isEmpty()) return null
        val alreadyInside = controlled.firstNotNullOfOrNull { t ->
            t.vehicleId?.let { id -> vehicles.firstOrNull { it.id == id && !it.destroyed } }
        }
        if (alreadyInside != null) return alreadyInside

        val (cx, cy) = getControlledCentroid(troopers, vehicles, activeTeam)
        var best: Vehicle? = null
        var bestDistSq = BOARD_RANGE * BOARD_RANGE
        for (v in vehicles) {
            if (v.destroyed) continue
            val d2 = distSq(cx, cy, v.x, v.y)
            if (d2 <= bestDistSq) {
                bestDistSq = d2
                best = v
            }
        }
        return best
    }

    fun toggleBoardOrExit(
        troopers: List<Trooper>,
        vehicles: List<Vehicle>,
        activeTeam: FireteamId,
        tileMap: TileMap,
        events: MutableList<SimEvent>,
    ): Boolean {
        val controlled = getControlledTroopers(troopers, activeTeam)
        if (controlled.isEmpty()) return false

        val mountedId = controlled.firstNotNullOfOrNull { it.vehicleId }
        if (mountedId != null) {
            val vehicle = vehicles.firstOrNull { it.id == mountedId && !it.destroyed }
            if (vehicle != null && vehicle.type == VehicleType.CHOPPER) {
                if (!tileMap.isSafeChopperLanding(vehicle.x, vehicle.y)) {
                    events.add(SimEvent.Toast("CANNOT LAND OVER WATER OR OBSTACLE", isWarning = true))
                    return false
                }
            }
            var offsetIdx = 0
            for (t in controlled) {
                if (t.vehicleId == mountedId) {
                    t.vehicleId = null
                    if (vehicle != null) {
                        val angle = offsetIdx * 1.3f
                        val candX = vehicle.x + cos(angle) * 20f
                        val candY = vehicle.y + sin(angle) * 20f
                        if (!tileMap.isBlockedForUnit(candX, candY, null)) {
                            t.x = candX
                            t.y = candY
                        } else {
                            t.x = vehicle.x
                            t.y = vehicle.y
                        }
                        t.anchorX = t.x
                        t.anchorY = t.y
                    }
                    offsetIdx++
                }
            }
            if (vehicle != null) {
                vehicle.occupiedByPlayer = troopers.any { it.alive && it.vehicleId == vehicle.id }
                vehicle.vx = 0f
                vehicle.vy = 0f
            }
            events.add(SimEvent.VehicleBoard)
            return true
        }

        val target = findNearestBoardableVehicle(troopers, vehicles, activeTeam) ?: return false
        var seatsTaken = troopers.count { it.alive && it.vehicleId == target.id }
        var boardedAny = false
        for (t in controlled) {
            if (seatsTaken >= target.type.capacity) break
            if (t.vehicleId == null) {
                t.vehicleId = target.id
                t.x = target.x
                t.y = target.y
                t.quicksandTimer = 0f
                t.inDeepWater = false
                seatsTaken++
                boardedAny = true
            }
        }
        if (boardedAny) {
            target.occupiedByPlayer = true
            events.add(SimEvent.VehicleBoard)
        }
        return boardedAny
    }

    fun stepControlledAndOverwatch(
        troopers: List<Trooper>,
        vehicles: List<Vehicle>,
        enemies: List<EnemyUnit>,
        hostages: List<Hostage>,
        civilians: List<Civilian>,
        activeTeam: FireteamId,
        input: InputState,
        tileMap: TileMap,
        ruleset: Ruleset,
        missionLabel: String,
        roster: RecruitRosterState,
        rng: SplitMix64,
        dt: Float,
        events: MutableList<SimEvent>,
        onFireRifle: (Trooper, Float) -> Unit,
        onVehiclePrimaryFire: (Vehicle, Float) -> Unit,
        onVehicleSecondaryFire: (Vehicle, Float) -> Unit,
    ) {
        val controlled = getControlledTroopers(troopers, activeTeam)
        val controlledIds = HashSet<Int>(controlled.size)
        for (t in controlled) controlledIds.add(t.id)

        // Determine movement vector (stick or tap-command waypoint)
        var moveX = input.moveX
        var moveY = input.moveY
        val (cx, cy) = getControlledCentroid(troopers, vehicles, activeTeam)
        if (abs(moveX) < 0.01f && abs(moveY) < 0.01f &&
            input.tapMoveTargetX != null && input.tapMoveTargetY != null
        ) {
            val dx = input.tapMoveTargetX!! - cx
            val dy = input.tapMoveTargetY!! - cy
            val d = sqrt(dx * dx + dy * dy)
            if (d <= 12f) {
                input.tapMoveTargetX = null
                input.tapMoveTargetY = null
            } else {
                moveX = dx / d
                moveY = dy / d
            }
        }

        val hasAim = (input.aimX * input.aimX + input.aimY * input.aimY) > 0.04f
        val aimAngle = if (hasAim) atan2(input.aimY, input.aimX) else null

        // Step active vehicle if controlled team has a vehicle driver
        val activeVehicleId = controlled.firstOrNull { it.vehicleId != null }?.vehicleId
        if (activeVehicleId != null) {
            val vehicle = vehicles.firstOrNull { it.id == activeVehicleId && !it.destroyed }
            if (vehicle != null) {
                stepDrivenVehicle(
                    vehicle = vehicle,
                    moveX = moveX,
                    moveY = moveY,
                    aimAngle = aimAngle,
                    firing = input.firingRifle,
                    tileMap = tileMap,
                    dt = dt,
                    events = events,
                    onPrimaryFire = onVehiclePrimaryFire,
                    onSecondaryFire = onVehicleSecondaryFire,
                )
            }
        }

        // Step each trooper
        val controlledFoot = controlled.filter { it.vehicleId == null }
        val footCount = controlledFoot.size
        var footIndex = 0
        for (t in troopers) {
            if (!t.alive) continue
            if (t.fireCooldown > 0f) {
                t.fireCooldown = (t.fireCooldown - dt).coerceAtLeast(0f)
            }

            val vId = t.vehicleId
            if (vId != null) {
                val veh = vehicles.firstOrNull { it.id == vId && !it.destroyed }
                if (veh != null) {
                    t.x = veh.x
                    t.y = veh.y
                    t.aimAngleRad = veh.turretAngleRad
                    t.moving = abs(veh.vx) + abs(veh.vy) > 6f
                    continue
                } else {
                    t.vehicleId = null
                }
            }

            if (t.id in controlledIds) {
                // Controlled foot squad formation offset so soldiers do not stack onto one pixel
                val formAngle = if (footCount <= 1) 0f else (footIndex.toFloat() / footCount.toFloat()) * 6.283185f
                val formRadius = if (footCount <= 1) 0f else 15f
                val targetFormX = cx + cos(formAngle) * formRadius
                val targetFormY = cy + sin(formAngle) * formRadius
                val pullX = if (footCount > 1 && (abs(moveX) + abs(moveY)) > 0.05f) {
                    (targetFormX - t.x) * 1.4f
                } else 0f
                val pullY = if (footCount > 1 && (abs(moveX) + abs(moveY)) > 0.05f) {
                    (targetFormY - t.y) * 1.4f
                } else 0f

                val vx = moveX * TileMap.TROOPER_BASE_SPEED + pullX
                val vy = moveY * TileMap.TROOPER_BASE_SPEED + pullY
                tileMap.moveTrooperWithTerrain(t, vx, vy, dt, ruleset, events, missionLabel, roster)
                if (!t.alive) {
                    footIndex++
                    continue
                }
                t.anchorX = t.x
                t.anchorY = t.y

                if (aimAngle != null) {
                    t.aimAngleRad = aimAngle
                } else if (abs(moveX) + abs(moveY) > 0.1f) {
                    t.aimAngleRad = atan2(moveY, moveX)
                }

                if (input.firingRifle &&
                    tileMap.weaponsEnabledAt(t.x, t.y, inVehicle = false) &&
                    t.fireCooldown <= 0f
                ) {
                    val spec = RankTable.specFor(t.rank)
                    t.fireCooldown = spec.rifleIntervalSec
                    onFireRifle(t, t.aimAngleRad)
                }
                footIndex++
            } else {
                // Idle Fireteam Overwatch AI: hold anchor and fire rifles within 210 u
                val dxAnchor = t.anchorX - t.x
                val dyAnchor = t.anchorY - t.y
                val distAnchor = sqrt(dxAnchor * dxAnchor + dyAnchor * dyAnchor)
                if (distAnchor > 10f) {
                    val returnVx = (dxAnchor / distAnchor) * TileMap.TROOPER_BASE_SPEED * 0.75f
                    val returnVy = (dyAnchor / distAnchor) * TileMap.TROOPER_BASE_SPEED * 0.75f
                    tileMap.moveTrooperWithTerrain(t, returnVx, returnVy, dt, ruleset, events, missionLabel, roster)
                } else {
                    t.moving = false
                }
                if (!t.alive) continue

                if (tileMap.weaponsEnabledAt(t.x, t.y, inVehicle = false)) {
                    var nearestEnemy: EnemyUnit? = null
                    var nearestDistSq = OVERWATCH_RANGE * OVERWATCH_RANGE
                    for (e in enemies) {
                        if (!e.alive) continue
                        val d2 = distSq(t.x, t.y, e.x, e.y)
                        if (d2 <= nearestDistSq && hasLineOfSight(tileMap, t.x, t.y, e.x, e.y)) {
                            nearestDistSq = d2
                            nearestEnemy = e
                        }
                    }
                    if (nearestEnemy != null) {
                        val angle = atan2(nearestEnemy.y - t.y, nearestEnemy.x - t.x)
                        t.aimAngleRad = angle
                        if (t.fireCooldown <= 0f) {
                            val spec = RankTable.specFor(t.rank)
                            t.fireCooldown = spec.rifleIntervalSec * 1.15f
                            onFireRifle(t, angle)
                        }
                    }
                }
            }
        }

        // Non-occupied vehicles cool down & decay timers
        for (v in vehicles) {
            if (v.destroyed) continue
            v.occupiedByPlayer = troopers.any { it.alive && it.vehicleId == v.id }
            if (v.empTimer > 0f) v.empTimer = (v.empTimer - dt).coerceAtLeast(0f)
            if (v.friendlySlowTimer > 0f) v.friendlySlowTimer = (v.friendlySlowTimer - dt).coerceAtLeast(0f)
            if (!v.occupiedByPlayer) {
                v.vx = 0f
                v.vy = 0f
                if (v.primaryCooldown > 0f) v.primaryCooldown = (v.primaryCooldown - dt).coerceAtLeast(0f)
                if (v.secondaryCooldown > 0f) v.secondaryCooldown = (v.secondaryCooldown - dt).coerceAtLeast(0f)
            }
        }

        stepHostagesAndCivilians(troopers, vehicles, hostages, civilians, tileMap, rng, dt, events)
    }

    private fun stepDrivenVehicle(
        vehicle: Vehicle,
        moveX: Float,
        moveY: Float,
        aimAngle: Float?,
        firing: Boolean,
        tileMap: TileMap,
        dt: Float,
        events: MutableList<SimEvent>,
        onPrimaryFire: (Vehicle, Float) -> Unit,
        onSecondaryFire: (Vehicle, Float) -> Unit,
    ) {
        if (vehicle.primaryCooldown > 0f) vehicle.primaryCooldown = (vehicle.primaryCooldown - dt).coerceAtLeast(0f)
        if (vehicle.secondaryCooldown > 0f) vehicle.secondaryCooldown = (vehicle.secondaryCooldown - dt).coerceAtLeast(0f)

        val empSlow = if (vehicle.empTimer > 0f) 0.25f else if (vehicle.friendlySlowTimer > 0f) 0.55f else 1.0f
        val curTile = tileMap.tileAtWorld(vehicle.x, vehicle.y)
        val tileMult = tileMap.walkSpeedMultiplier(curTile, vehicle.type)
        val speed = vehicle.type.speed * tileMult * empSlow

        val desiredVx = moveX * speed
        val desiredVy = moveY * speed
        if (curTile == TileType.ICE && vehicle.type != VehicleType.SKIDOO && vehicle.type != VehicleType.CHOPPER) {
            val carry = 0.94f.pow(dt * 60f)
            vehicle.vx = vehicle.vx * carry + desiredVx * (1f - carry) * 1.4f
            vehicle.vy = vehicle.vy * carry + desiredVy * (1f - carry) * 1.4f
        } else {
            vehicle.vx = desiredVx
            vehicle.vy = desiredVy
        }

        val nextX = vehicle.x + vehicle.vx * dt
        val nextY = vehicle.y + vehicle.vy * dt
        if (!tileMap.isBlockedForUnit(nextX, vehicle.y, vehicle.type)) {
            vehicle.x = nextX
        } else {
            vehicle.vx = 0f
        }
        if (!tileMap.isBlockedForUnit(vehicle.x, nextY, vehicle.type)) {
            vehicle.y = nextY
        } else {
            vehicle.vy = 0f
        }

        if (abs(vehicle.vx) + abs(vehicle.vy) > 10f) {
            vehicle.bodyAngleRad = atan2(vehicle.vy, vehicle.vx)
        }
        vehicle.turretAngleRad = aimAngle ?: vehicle.bodyAngleRad

        // Tank crushes sandbags and safely detonates mines without taking damage
        if (vehicle.type == VehicleType.TANK) {
            val col = tileMap.worldToCol(vehicle.x)
            val row = tileMap.worldToRow(vehicle.y)
            for (dc in -1..1) {
                for (dr in -1..1) {
                    val tc = col + dc
                    val tr = row + dr
                    if (!tileMap.inBounds(tc, tr)) continue
                    val tile = tileMap.getTile(tc, tr)
                    if ((tile == TileType.SANDBAGS || tile == TileType.MINE || tile == TileType.SPIKE_TRAP) &&
                        distSq(vehicle.x, vehicle.y, tileMap.tileCenterX(tc), tileMap.tileCenterY(tr)) <= 26f * 26f
                    ) {
                        tileMap.setTile(tc, tr, TileType.GROUND)
                        if (tile == TileType.MINE) {
                            events.add(SimEvent.ExplosionSmall)
                        }
                    }
                }
            }
        }

        // Vehicle crossing SWITCH_PAD also unlocks gates
        if (tileMap.tileAtWorld(vehicle.x, vehicle.y) == TileType.SWITCH_PAD && vehicle.type != VehicleType.CHOPPER) {
            tileMap.unlockGatesAtSwitch(tileMap.worldToCol(vehicle.x), tileMap.worldToRow(vehicle.y), events)
        }

        if (firing && vehicle.empTimer <= 0f) {
            if (vehicle.primaryCooldown <= 0f) {
                vehicle.primaryCooldown = when (vehicle.type) {
                    VehicleType.JEEP -> 0.14f
                    VehicleType.SKIDOO -> 0.13f
                    VehicleType.TANK -> 0.16f
                    VehicleType.CHOPPER -> 0.12f
                }
                onPrimaryFire(vehicle, vehicle.turretAngleRad)
            }
            if ((vehicle.type == VehicleType.TANK || vehicle.type == VehicleType.CHOPPER || vehicle.type == VehicleType.SKIDOO) &&
                vehicle.secondaryCooldown <= 0f
            ) {
                vehicle.secondaryCooldown = when (vehicle.type) {
                    VehicleType.TANK -> 1.15f
                    VehicleType.CHOPPER -> 0.95f
                    VehicleType.SKIDOO -> 1.35f
                    VehicleType.JEEP -> 999f
                }
                onSecondaryFire(vehicle, vehicle.turretAngleRad)
            }
        }
    }

    private fun stepHostagesAndCivilians(
        troopers: List<Trooper>,
        vehicles: List<Vehicle>,
        hostages: List<Hostage>,
        civilians: List<Civilian>,
        tileMap: TileMap,
        rng: SplitMix64,
        dt: Float,
        events: MutableList<SimEvent>,
    ) {
        val aliveTroopers = troopers.filter { it.alive }
        for (h in hostages) {
            if (!h.alive || h.extracted) continue
            if (!h.rescued) {
                val rescuer = aliveTroopers.firstOrNull { distSq(it.x, it.y, h.x, h.y) <= HOSTAGE_RESCUE_RADIUS * HOSTAGE_RESCUE_RADIUS }
                if (rescuer != null) {
                    h.rescued = true
                    h.followingFireteam = rescuer.fireteam
                    events.add(SimEvent.HostageSaved)
                    events.add(SimEvent.Toast("HOSTAGE RESCUED! ESCORT TO LZ"))
                }
            } else {
                val leader = aliveTroopers.firstOrNull { it.fireteam == h.followingFireteam }
                    ?: aliveTroopers.firstOrNull()
                if (leader != null) {
                    val dx = leader.x - h.x
                    val dy = leader.y - h.y
                    val d = sqrt(dx * dx + dy * dy)
                    if (d > 14f) {
                        val stepX = h.x + (dx / d) * HOSTAGE_FOLLOW_SPEED * dt
                        val stepY = h.y + (dy / d) * HOSTAGE_FOLLOW_SPEED * dt
                        if (!tileMap.isBlockedForUnit(stepX, h.y, null)) h.x = stepX
                        if (!tileMap.isBlockedForUnit(h.x, stepY, null)) h.y = stepY
                    }
                    if (tileMap.tileAtWorld(leader.x, leader.y) == TileType.LZ_PAD && d <= 32f) {
                        h.extracted = true
                        events.add(SimEvent.HostageSaved)
                        events.add(SimEvent.Toast("HOSTAGE EXTRACTED! +500"))
                        continue
                    }
                }
                if (tileMap.tileAtWorld(h.x, h.y) == TileType.LZ_PAD) {
                    h.extracted = true
                    events.add(SimEvent.HostageSaved)
                    events.add(SimEvent.Toast("HOSTAGE EXTRACTED! +500"))
                }
            }
        }

        for (c in civilians) {
            if (!c.alive) continue
            c.wanderTimer -= dt
            if (c.wanderTimer <= 0f) {
                c.wanderTimer = rng.range(1.2f, 2.8f)
                val angle = rng.range(0f, 6.283185f)
                val spd = if (rng.nextFloat() < 0.35f) 0f else 34f
                c.vx = cos(angle) * spd
                c.vy = sin(angle) * spd
            }
            val nx = c.x + c.vx * dt
            val ny = c.y + c.vy * dt
            if (!tileMap.isBlockedForUnit(nx, c.y, null) && tileMap.tileAtWorld(nx, c.y) != TileType.DEEP_WATER) {
                c.x = nx
            } else {
                c.vx = -c.vx
            }
            if (!tileMap.isBlockedForUnit(c.x, ny, null) && tileMap.tileAtWorld(c.x, ny) != TileType.DEEP_WATER) {
                c.y = ny
            } else {
                c.vy = -c.vy
            }
        }
    }

    fun hasLineOfSight(tileMap: TileMap, ax: Float, ay: Float, bx: Float, by: Float): Boolean {
        val d = dist(ax, ay, bx, by)
        if (d < 8f) return true
        val steps = (d / 16f).toInt().coerceIn(1, 32)
        val dx = (bx - ax) / steps
        val dy = (by - ay) / steps
        for (i in 1 until steps) {
            val sx = ax + dx * i
            val sy = ay + dy * i
            val col = tileMap.worldToCol(sx)
            val row = tileMap.worldToRow(sy)
            if (tileMap.isSolidForBullets(col, row)) return false
        }
        return true
    }

    private fun abs(v: Float): Float = if (v < 0f) -v else v

    private fun Float.pow(exp: Float): Float = kotlin.math.exp(exp * kotlin.math.ln(this.toDouble())).toFloat()

    companion object {
        const val BOARD_RANGE = 42f
        const val OVERWATCH_RANGE = 210f
        const val HOSTAGE_RESCUE_RADIUS = 36f
        const val HOSTAGE_FOLLOW_SPEED = 108f
    }
}
