package com.happypuppy.pocketplatoon.sim

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class BossAiSystem {

    fun stepBoss(
        boss: BossEntity,
        troopers: List<Trooper>,
        enemies: MutableList<EnemyUnit>,
        projectiles: MutableList<Projectile>,
        telegraphs: MutableList<TelegraphZone>,
        tileMap: TileMap,
        nextId: () -> Int,
        rng: SplitMix64,
        dt: Float,
        events: MutableList<SimEvent>,
    ) {
        if (boss.defeated) return
        if (!boss.phase2 && boss.hp <= boss.maxHp * 0.5f) {
            boss.phase2 = true
            events.add(SimEvent.Toast("${boss.type.title} ENRAGED!"))
        }
        if (boss.empTimer > 0f) {
            boss.empTimer = (boss.empTimer - dt).coerceAtLeast(0f)
            return
        }

        val aliveTargets = troopers.filter { it.alive }
        if (aliveTargets.isEmpty()) return
        val target = aliveTargets.minByOrNull { distSq(boss.x, boss.y, it.x, it.y) } ?: return
        boss.aimAngleRad = atan2(target.y - boss.y, target.x - boss.x)
        boss.stateTimer += dt
        boss.attackTimer -= dt

        when (boss.type) {
            BossType.IRON_GOLIATH -> stepIronGoliath(boss, target, projectiles, telegraphs, tileMap, nextId, rng, dt, events)
            BossType.FROSTFIRE_DREADNOUGHT -> stepFrostfire(boss, target, projectiles, telegraphs, tileMap, nextId, rng, dt, events)
            BossType.SYNDICATE_ARMORED_TRAIN -> stepSyndicateTrain(boss, target, projectiles, telegraphs, tileMap, nextId, rng, dt, events)
            BossType.XENO_OVERMIND_CORE -> stepXenoOvermind(boss, target, enemies, projectiles, telegraphs, tileMap, nextId, rng, dt, events)
        }
    }

    private fun stepIronGoliath(
        boss: BossEntity,
        target: Trooper,
        projectiles: MutableList<Projectile>,
        telegraphs: MutableList<TelegraphZone>,
        tileMap: TileMap,
        nextId: () -> Int,
        rng: SplitMix64,
        dt: Float,
        events: MutableList<SimEvent>,
    ) {
        // Patrol slowly horizontally near fortress plaza
        val patrolVx = cos(boss.stateTimer * 0.65f) * 34f
        val nx = (boss.x + patrolVx * dt).coerceIn(96f, tileMap.worldWidth - 96f)
        if (!tileMap.isBlockedForUnit(nx, boss.y, VehicleType.TANK)) {
            boss.x = nx
        }

        if (boss.attackTimer <= 0f) {
            boss.attackTimer = if (boss.phase2) 1.55f else 2.05f
            // Telegraphed 0.90 s mortar circles (strictly >= 0.75 s)
            val count = if (boss.phase2) 3 else 2
            for (i in 0 until count) {
                val ox = (target.x + rng.range(-56f, 56f)).coerceIn(48f, tileMap.worldWidth - 48f)
                val oy = (target.y + rng.range(-56f, 56f)).coerceIn(48f, tileMap.worldHeight - 48f)
                telegraphs.add(
                    TelegraphZone(
                        id = nextId(),
                        x = ox,
                        y = oy,
                        radius = 46f,
                        remaining = 0.90f,
                        totalDuration = 0.90f,
                        damage = 45f,
                        isPlayerStrike = false,
                    ),
                )
            }
            // Twin hull MG burst
            for (spread in arrayOf(-0.14f, 0.14f)) {
                val a = boss.aimAngleRad + spread
                projectiles.add(
                    Projectile(
                        id = nextId(),
                        kind = ProjectileKind.ENEMY_BULLET,
                        fromPlayer = false,
                        x = boss.x + cos(a) * 36f,
                        y = boss.y + sin(a) * 36f,
                        vx = cos(a) * 280f,
                        vy = sin(a) * 280f,
                        maxRange = 320f,
                        damage = 1f,
                    ),
                )
            }
            events.add(SimEvent.MineClick)
        }
    }

    private fun stepFrostfire(
        boss: BossEntity,
        target: Trooper,
        projectiles: MutableList<Projectile>,
        telegraphs: MutableList<TelegraphZone>,
        tileMap: TileMap,
        nextId: () -> Int,
        rng: SplitMix64,
        dt: Float,
        events: MutableList<SimEvent>,
    ) {
        // Alternates 4s airborne strafing with 3s grounded missile pod reload
        val cycle = boss.stateTimer % 7.0f
        boss.airborne = cycle < 4.0f
        if (boss.airborne) {
            val orbitX = (tileMap.worldWidth * 0.55f) + cos(boss.stateTimer * 0.9f) * 180f
            val orbitY = (tileMap.worldHeight * 0.65f) + sin(boss.stateTimer * 1.1f) * 90f
            val dx = orbitX - boss.x
            val dy = orbitY - boss.y
            boss.x = (boss.x + dx * dt * 1.8f).coerceIn(80f, tileMap.worldWidth - 80f)
            boss.y = (boss.y + dy * dt * 1.8f).coerceIn(80f, tileMap.worldHeight - 80f)
        }

        if (boss.attackTimer <= 0f) {
            boss.attackTimer = if (boss.phase2) 1.45f else 1.9f
            // 0.85 s rocket strafe telegraph line
            val a = boss.aimAngleRad
            for (step in 0..2) {
                val distStep = step * 52f
                val tx = (target.x + cos(a) * (distStep - 40f)).coerceIn(48f, tileMap.worldWidth - 48f)
                val ty = (target.y + sin(a) * (distStep - 40f)).coerceIn(48f, tileMap.worldHeight - 48f)
                telegraphs.add(
                    TelegraphZone(
                        id = nextId(),
                        x = tx,
                        y = ty,
                        radius = 44f,
                        remaining = 0.85f + step * 0.14f,
                        totalDuration = 0.85f + step * 0.14f,
                        damage = 42f,
                        isPlayerStrike = false,
                    ),
                )
            }
            events.add(SimEvent.AirstrikeWhistle)
        }
    }

    private fun stepSyndicateTrain(
        boss: BossEntity,
        target: Trooper,
        projectiles: MutableList<Projectile>,
        telegraphs: MutableList<TelegraphZone>,
        tileMap: TileMap,
        nextId: () -> Int,
        rng: SplitMix64,
        dt: Float,
        events: MutableList<SimEvent>,
    ) {
        // Rolling rail fortress sweeping east-west along upper track corridor
        val trackX = (tileMap.worldWidth * 0.5f) + sin(boss.stateTimer * 0.55f) * (tileMap.worldWidth * 0.28f)
        boss.x = trackX.coerceIn(110f, tileMap.worldWidth - 110f)
        boss.turretCarCount = when {
            boss.hp > boss.maxHp * 0.66f -> 3
            boss.hp > boss.maxHp * 0.33f -> 2
            else -> 1
        }

        if (boss.attackTimer <= 0f) {
            boss.attackTimer = if (boss.phase2) 1.40f else 1.85f
            for (car in 0 until boss.turretCarCount) {
                val ox = (target.x + (car - 1) * 64f + rng.range(-18f, 18f)).coerceIn(48f, tileMap.worldWidth - 48f)
                val oy = (target.y + rng.range(-36f, 36f)).coerceIn(48f, tileMap.worldHeight - 48f)
                telegraphs.add(
                    TelegraphZone(
                        id = nextId(),
                        x = ox,
                        y = oy,
                        radius = 44f,
                        remaining = 0.85f,
                        totalDuration = 0.85f,
                        damage = 44f,
                        isPlayerStrike = false,
                    ),
                )
            }
            val a = boss.aimAngleRad
            projectiles.add(
                Projectile(
                    id = nextId(),
                    kind = ProjectileKind.ENEMY_BULLET,
                    fromPlayer = false,
                    x = boss.x,
                    y = boss.y - 24f,
                    vx = cos(a) * 310f,
                    vy = sin(a) * 310f,
                    maxRange = 340f,
                    damage = 1f,
                ),
            )
            events.add(SimEvent.MineClick)
        }
    }

    private fun stepXenoOvermind(
        boss: BossEntity,
        target: Trooper,
        enemies: MutableList<EnemyUnit>,
        projectiles: MutableList<Projectile>,
        telegraphs: MutableList<TelegraphZone>,
        tileMap: TileMap,
        nextId: () -> Int,
        rng: SplitMix64,
        dt: Float,
        events: MutableList<SimEvent>,
    ) {
        if (boss.phase2 && boss.shieldHp <= 0f && boss.stateTimer.toInt() % 14 == 0 && enemies.count { it.alive } < 6) {
            enemies.add(
                EnemyUnit(
                    id = nextId(),
                    kind = EnemyKind.XENO,
                    x = (boss.x + rng.range(-64f, 64f)).coerceIn(48f, tileMap.worldWidth - 48f),
                    y = (boss.y - 54f).coerceIn(48f, tileMap.worldHeight - 48f),
                ),
            )
        }

        if (boss.attackTimer <= 0f) {
            boss.attackTimer = if (boss.phase2) 1.35f else 1.80f
            // Rotating plasma sweep telegraphs (>= 0.95 s)
            val baseA = boss.stateTimer * 0.9f
            for (k in 0..2) {
                val a = baseA + k * 2.094f
                val zx = (target.x + cos(a) * 36f).coerceIn(48f, tileMap.worldWidth - 48f)
                val zy = (target.y + sin(a) * 36f).coerceIn(48f, tileMap.worldHeight - 48f)
                telegraphs.add(
                    TelegraphZone(
                        id = nextId(),
                        x = zx,
                        y = zy,
                        radius = 48f,
                        remaining = 0.95f,
                        totalDuration = 0.95f,
                        damage = 48f,
                        isPlayerStrike = false,
                    ),
                )
            }
            for (spread in arrayOf(-0.22f, 0f, 0.22f)) {
                val a = boss.aimAngleRad + spread
                projectiles.add(
                    Projectile(
                        id = nextId(),
                        kind = ProjectileKind.ENEMY_BULLET,
                        fromPlayer = false,
                        x = boss.x + cos(a) * 38f,
                        y = boss.y + sin(a) * 38f,
                        vx = cos(a) * 300f,
                        vy = sin(a) * 300f,
                        maxRange = 360f,
                        damage = 1f,
                    ),
                )
            }
            events.add(SimEvent.TeleporterWarp)
        }
    }

    companion object {
        const val MIN_FAIR_TELEGRAPH_SECONDS = 0.75f
    }
}
