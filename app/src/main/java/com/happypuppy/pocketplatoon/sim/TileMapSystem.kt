package com.happypuppy.pocketplatoon.sim

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow

class TileMap(
    val cols: Int,
    val rows: Int,
    val tileSize: Float = 32f,
) {
    private val tiles = Array(cols * rows) { TileType.GROUND }
    val teleporters: MutableMap<GridPos, GridPos> = mutableMapOf()
    val switchGates: MutableMap<GridPos, MutableList<GridPos>> = mutableMapOf()
    val mineTriggered: BooleanArray = BooleanArray(cols * rows)
    val tileHp: FloatArray = FloatArray(cols * rows)

    val worldWidth: Float get() = cols * tileSize
    val worldHeight: Float get() = rows * tileSize

    fun inBounds(col: Int, row: Int): Boolean =
        col in 0 until cols && row in 0 until rows

    fun index(col: Int, row: Int): Int = row * cols + col

    fun getTile(col: Int, row: Int): TileType {
        if (!inBounds(col, row)) return TileType.WALL
        return tiles[index(col, row)]
    }

    fun setTile(col: Int, row: Int, type: TileType) {
        if (!inBounds(col, row)) return
        val idx = index(col, row)
        tiles[idx] = type
        tileHp[idx] = when (type) {
            TileType.SANDBAGS -> 60f
            TileType.CRACKED_WALL -> 80f
            TileType.BRIDGE -> 95f
            else -> 0f
        }
        mineTriggered[idx] = false
    }

    fun worldToCol(x: Float): Int = floor(x / tileSize).toInt().coerceIn(0, cols - 1)
    fun worldToRow(y: Float): Int = floor(y / tileSize).toInt().coerceIn(0, rows - 1)
    fun tileCenterX(col: Int): Float = (col + 0.5f) * tileSize
    fun tileCenterY(row: Int): Float = (row + 0.5f) * tileSize

    fun tileAtWorld(x: Float, y: Float): TileType {
        if (x < 0f || y < 0f || x >= worldWidth || y >= worldHeight) return TileType.WALL
        return getTile(worldToCol(x), worldToRow(y))
    }

    fun linkTeleporters(a: GridPos, b: GridPos) {
        setTile(a.col, a.row, TileType.TELEPORTER_PAD)
        setTile(b.col, b.row, TileType.TELEPORTER_PAD)
        teleporters[a] = b
        teleporters[b] = a
    }

    fun linkSwitchToGate(sw: GridPos, gate: GridPos) {
        setTile(sw.col, sw.row, TileType.SWITCH_PAD)
        setTile(gate.col, gate.row, TileType.LASER_GATE)
        switchGates.getOrPut(sw) { mutableListOf() }.add(gate)
    }

    fun isSolidForBullets(col: Int, row: Int): Boolean {
        val t = getTile(col, row)
        return t == TileType.WALL ||
            t == TileType.SANDBAGS ||
            t == TileType.CRACKED_WALL ||
            t == TileType.LASER_GATE ||
            t == TileType.TREE
    }

    fun isBlockedForUnit(x: Float, y: Float, vehicleType: VehicleType?): Boolean {
        if (x < 10f || y < 10f || x > worldWidth - 10f || y > worldHeight - 10f) return true
        val col = worldToCol(x)
        val row = worldToRow(y)
        val t = getTile(col, row)
        if (vehicleType == VehicleType.CHOPPER) {
            return false
        }
        if (vehicleType == VehicleType.TANK) {
            return t == TileType.WALL ||
                t == TileType.CRACKED_WALL ||
                t == TileType.LASER_GATE ||
                t == TileType.DEEP_WATER ||
                t == TileType.BRIDGE_DESTROYED ||
                t == TileType.TREE
        }
        return t == TileType.WALL ||
            t == TileType.SANDBAGS ||
            t == TileType.CRACKED_WALL ||
            t == TileType.LASER_GATE ||
            t == TileType.BRIDGE_DESTROYED ||
            t == TileType.TREE
    }

    fun isSafeChopperLanding(x: Float, y: Float): Boolean {
        if (x < 16f || y < 16f || x > worldWidth - 16f || y > worldHeight - 16f) return false
        val t = tileAtWorld(x, y)
        return t != TileType.DEEP_WATER &&
            t != TileType.WALL &&
            t != TileType.SANDBAGS &&
            t != TileType.CRACKED_WALL &&
            t != TileType.LASER_GATE &&
            t != TileType.BRIDGE_DESTROYED &&
            t != TileType.TREE &&
            t != TileType.QUICKSAND
    }

    fun walkSpeedMultiplier(tile: TileType, vehicleType: VehicleType?): Float {
        if (vehicleType == VehicleType.CHOPPER) return 1.0f
        if (vehicleType == VehicleType.SKIDOO && tile == TileType.ICE) return 1.05f
        if (vehicleType == VehicleType.JEEP && tile == TileType.ROAD) return 1.20f
        if ((vehicleType == VehicleType.JEEP || vehicleType == VehicleType.TANK) && tile == TileType.MUD) {
            return 0.88f
        }
        return when (tile) {
            TileType.ROAD -> 1.15f
            TileType.MUD -> 0.72f
            TileType.SHALLOW_WATER -> 0.65f
            TileType.DEEP_WATER -> 0.45f
            TileType.QUICKSAND -> 0.35f
            TileType.ICE -> 1.05f
            else -> 1.0f
        }
    }

    fun weaponsEnabledAt(x: Float, y: Float, inVehicle: Boolean): Boolean {
        if (inVehicle) return true
        return tileAtWorld(x, y) != TileType.DEEP_WATER
    }

    fun damageDestructibleTileAt(col: Int, row: Int, damage: Float): Boolean {
        if (!inBounds(col, row)) return false
        val idx = index(col, row)
        val t = tiles[idx]
        if (t == TileType.SANDBAGS || t == TileType.CRACKED_WALL || t == TileType.BRIDGE) {
            tileHp[idx] -= damage
            if (tileHp[idx] <= 0f) {
                tiles[idx] = if (t == TileType.BRIDGE) TileType.BRIDGE_DESTROYED else TileType.GROUND
                return true
            }
        }
        if (t == TileType.MINE || t == TileType.SPIKE_TRAP) {
            mineTriggered[idx] = true
            tiles[idx] = TileType.GROUND
            return true
        }
        return false
    }

    fun applyBlastToTiles(cx: Float, cy: Float, radius: Float, damage: Float, events: MutableList<SimEvent>) {
        val minCol = max(0, worldToCol(cx - radius))
        val maxCol = (worldToCol(cx + radius)).coerceAtMost(cols - 1)
        val minRow = max(0, worldToRow(cy - radius))
        val maxRow = (worldToRow(cy + radius)).coerceAtMost(rows - 1)
        val rSq = (radius + tileSize * 0.45f) * (radius + tileSize * 0.45f)
        for (row in minRow..maxRow) {
            for (col in minCol..maxCol) {
                val tx = tileCenterX(col)
                val ty = tileCenterY(row)
                if (distSq(cx, cy, tx, ty) <= rSq) {
                    val prev = getTile(col, row)
                    if (damageDestructibleTileAt(col, row, damage)) {
                        if (prev == TileType.MINE || prev == TileType.SPIKE_TRAP) {
                            events.add(SimEvent.ExplosionSmall)
                        }
                    }
                }
            }
        }
    }

    fun unlockGatesAtSwitch(col: Int, row: Int, events: MutableList<SimEvent>): Boolean {
        val gates = switchGates[GridPos(col, row)] ?: return false
        var unlockedAny = false
        for (g in gates) {
            if (getTile(g.col, g.row) == TileType.LASER_GATE) {
                setTile(g.col, g.row, TileType.GROUND)
                unlockedAny = true
            }
        }
        if (unlockedAny) {
            events.add(SimEvent.GateUnlock)
            events.add(SimEvent.Toast("GATE UNLOCKED!"))
        }
        return unlockedAny
    }

    fun disableAllLaserGatesTemporarilyOrClear(cx: Float, cy: Float, radius: Float, events: MutableList<SimEvent>) {
        val minCol = max(0, worldToCol(cx - radius))
        val maxCol = worldToCol(cx + radius).coerceAtMost(cols - 1)
        val minRow = max(0, worldToRow(cy - radius))
        val maxRow = worldToRow(cy + radius).coerceAtMost(rows - 1)
        val rSq = (radius + tileSize * 0.5f) * (radius + tileSize * 0.5f)
        for (row in minRow..maxRow) {
            for (col in minCol..maxCol) {
                if (getTile(col, row) == TileType.LASER_GATE &&
                    distSq(cx, cy, tileCenterX(col), tileCenterY(row)) <= rSq
                ) {
                    setTile(col, row, TileType.GROUND)
                    events.add(SimEvent.GateUnlock)
                }
            }
        }
    }

    fun moveTrooperWithTerrain(
        trooper: Trooper,
        desiredVx: Float,
        desiredVy: Float,
        dt: Float,
        ruleset: Ruleset,
        events: MutableList<SimEvent>,
        missionLabel: String,
        roster: RecruitRosterState,
    ) {
        val currentTile = tileAtWorld(trooper.x, trooper.y)
        val mult = walkSpeedMultiplier(currentTile, null)
        val targetVx = desiredVx * mult
        val targetVy = desiredVy * mult

        if (currentTile == TileType.ICE) {
            // Frame-rate independent ice slide preserving ~0.94 momentum per 60Hz tick
            val carry = 0.94f.pow(dt * 60f)
            trooper.vx = trooper.vx * carry + targetVx * (1f - carry) * 1.4f
            trooper.vy = trooper.vy * carry + targetVy * (1f - carry) * 1.4f
        } else {
            trooper.vx = targetVx
            trooper.vy = targetVy
        }

        // Quicksand inward pull + 1.8s sink timer
        if (currentTile == TileType.QUICKSAND) {
            val col = worldToCol(trooper.x)
            val row = worldToRow(trooper.y)
            val cx = tileCenterX(col)
            val cy = tileCenterY(row)
            val dx = cx - trooper.x
            val dy = cy - trooper.y
            val d = kotlin.math.sqrt(dx * dx + dy * dy)
            if (d > 1f) {
                trooper.x += (dx / d) * 14f * dt
                trooper.y += (dy / d) * 14f * dt
            }
            if (trooper.quicksandTimer == 0f) {
                events.add(SimEvent.QuicksandPull)
            }
            trooper.quicksandTimer += dt
            if (trooper.quicksandTimer >= QUICKSAND_SINK_SECONDS) {
                trooper.hp = 0
                trooper.alive = false
                roster.recordFallen(trooper, missionLabel)
                events.add(SimEvent.TrooperDown)
                events.add(SimEvent.Toast("${trooper.name} LOST IN QUICKSAND!", isWarning = true))
                return
            }
        } else {
            trooper.quicksandTimer = 0f
        }

        val nextX = trooper.x + trooper.vx * dt
        val nextY = trooper.y + trooper.vy * dt
        if (!isBlockedForUnit(nextX, trooper.y, null)) {
            trooper.x = nextX
        } else {
            trooper.vx = 0f
        }
        if (!isBlockedForUnit(trooper.x, nextY, null)) {
            trooper.y = nextY
        } else {
            trooper.vy = 0f
        }

        val nowTile = tileAtWorld(trooper.x, trooper.y)
        val wasDeep = trooper.inDeepWater
        trooper.inDeepWater = (nowTile == TileType.DEEP_WATER)
        if (!wasDeep && trooper.inDeepWater) {
            events.add(SimEvent.WaterSplash)
        }
        trooper.moving = abs(trooper.vx) + abs(trooper.vy) > 6f

        if (trooper.teleportCooldown > 0f) {
            trooper.teleportCooldown = (trooper.teleportCooldown - dt).coerceAtLeast(0f)
        }
        val col = worldToCol(trooper.x)
        val row = worldToRow(trooper.y)
        if (nowTile == TileType.SWITCH_PAD) {
            unlockGatesAtSwitch(col, row, events)
        }
        if (nowTile == TileType.TELEPORTER_PAD && trooper.teleportCooldown <= 0f) {
            val dest = teleporters[GridPos(col, row)]
            if (dest != null) {
                trooper.x = tileCenterX(dest.col)
                trooper.y = tileCenterY(dest.row)
                trooper.teleportCooldown = TELEPORT_COOLDOWN_SECONDS
                events.add(SimEvent.TeleporterWarp)
            }
        }

        // Mine / Spike trap trigger within 14 u of tile center
        if (nowTile == TileType.MINE || nowTile == TileType.SPIKE_TRAP) {
            val idx = index(col, row)
            if (!mineTriggered[idx] &&
                distSq(trooper.x, trooper.y, tileCenterX(col), tileCenterY(row)) <= 14f * 14f
            ) {
                mineTriggered[idx] = true
                tiles[idx] = TileType.GROUND
                events.add(SimEvent.MineClick)
                events.add(SimEvent.ExplosionSmall)
                events.add(SimEvent.HapticPulse(heavy = true))
                if (ruleset == Ruleset.CLASSIC_1993) {
                    trooper.hp = 0
                    trooper.alive = false
                    roster.recordFallen(trooper, missionLabel)
                    events.add(SimEvent.TrooperDown)
                } else {
                    trooper.hp = (trooper.hp - 1).coerceAtLeast(0)
                    if (trooper.hp <= 0) {
                        trooper.alive = false
                        roster.recordFallen(trooper, missionLabel)
                        events.add(SimEvent.TrooperDown)
                    } else {
                        events.add(SimEvent.TrooperHit)
                    }
                }
            }
        }
    }

    /**
     * BFS flood-fill reachability proof used by MissionFairnessTest.
     * Proves whether a squad starting at (startCol, startRow) can traverse to target tiles,
     * factoring in breachable SANDBAGS/CRACKED_WALL, SWITCH_PAD -> LASER_GATE unlocks,
     * TELEPORTER_PAD warps, and optional Chopper flight access.
     */
    fun findReachableTiles(
        startCol: Int,
        startRow: Int,
        canFly: Boolean = false,
        allowBreachDestructibles: Boolean = true,
        allowSwitchesAndWarps: Boolean = true,
    ): Set<GridPos> {
        val visited = HashSet<GridPos>()
        val unlockedGates = HashSet<GridPos>()
        val queue = ArrayDeque<GridPos>()
        val start = GridPos(startCol, startRow)
        visited.add(start)
        queue.addLast(start)

        var changed = true
        while (changed) {
            changed = false
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                val curTile = getTile(cur.col, cur.row)
                if (allowSwitchesAndWarps && curTile == TileType.SWITCH_PAD) {
                    switchGates[cur]?.forEach { g ->
                        if (unlockedGates.add(g)) {
                            changed = true
                            // Check if any visited neighbor borders this newly unlocked gate
                            for (dir in DIRS) {
                                val nb = GridPos(g.col + dir.col, g.row + dir.row)
                                if (nb in visited && g !in visited) {
                                    visited.add(g)
                                    queue.addLast(g)
                                }
                            }
                        }
                    }
                }
                if (allowSwitchesAndWarps && curTile == TileType.TELEPORTER_PAD) {
                    val dest = teleporters[cur]
                    if (dest != null && dest !in visited) {
                        visited.add(dest)
                        queue.addLast(dest)
                    }
                }
                for (dir in DIRS) {
                    val nc = cur.col + dir.col
                    val nr = cur.row + dir.row
                    if (!inBounds(nc, nr)) continue
                    val next = GridPos(nc, nr)
                    if (next in visited) continue
                    val nt = getTile(nc, nr)
                    val passable = if (canFly) {
                        true
                    } else {
                        when (nt) {
                            TileType.WALL, TileType.TREE, TileType.BRIDGE_DESTROYED -> false
                            TileType.SANDBAGS, TileType.CRACKED_WALL -> allowBreachDestructibles
                            TileType.LASER_GATE -> next in unlockedGates || allowBreachDestructibles
                            else -> true
                        }
                    }
                    if (passable) {
                        visited.add(next)
                        queue.addLast(next)
                    }
                }
            }
        }
        return visited
    }

    companion object {
        const val QUICKSAND_SINK_SECONDS = 1.8f
        const val TELEPORT_COOLDOWN_SECONDS = 1.2f
        const val TROOPER_BASE_SPEED = 128f
        private val DIRS = arrayOf(
            GridPos(1, 0),
            GridPos(-1, 0),
            GridPos(0, 1),
            GridPos(0, -1),
        )
    }
}
