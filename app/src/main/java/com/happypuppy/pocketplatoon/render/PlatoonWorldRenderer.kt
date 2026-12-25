package com.happypuppy.pocketplatoon.render

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.pocketplatoon.sim.AimPreview
import com.happypuppy.pocketplatoon.sim.BossEntity
import com.happypuppy.pocketplatoon.sim.Civilian
import com.happypuppy.pocketplatoon.sim.EnemyUnit
import com.happypuppy.pocketplatoon.sim.FireteamId
import com.happypuppy.pocketplatoon.sim.FuelBarrel
import com.happypuppy.pocketplatoon.sim.Hostage
import com.happypuppy.pocketplatoon.sim.PickupItem
import com.happypuppy.pocketplatoon.sim.PickupKind
import com.happypuppy.pocketplatoon.sim.PlatoonEngine
import com.happypuppy.pocketplatoon.sim.ProjectileKind
import com.happypuppy.pocketplatoon.sim.Ruleset
import com.happypuppy.pocketplatoon.sim.Structure
import com.happypuppy.pocketplatoon.sim.StructureKind
import com.happypuppy.pocketplatoon.sim.TileType
import com.happypuppy.pocketplatoon.sim.Trooper
import com.happypuppy.pocketplatoon.sim.Vehicle
import com.happypuppy.pocketplatoon.sim.VehicleType
import com.happypuppy.pocketplatoon.sim.WeatherType
import com.happypuppy.pocketplatoon.ui.GameUiPalette
import com.happypuppy.pocketplatoon.ui.GameUiPrimitives
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

class PlatoonWorldRenderer(
    private val sprites: PlatoonSprites,
    private val tileRenderer: TileAndBackdropRenderer,
) {
    private val layout = GlyphLayout()
    private val tmpColor = Color()

    private class SortEntry(
        var kind: Int = 0, // 0=tileProp, 1=barrel, 2=pickup, 3=structure, 4=vehicle, 5=boss, 6=hostage, 7=civilian, 8=enemy, 9=trooper
        var sortY: Float = 0f,
        var x: Float = 0f,
        var y: Float = 0f,
        var col: Int = 0,
        var row: Int = 0,
        var ref: Any? = null,
    )

    private val sortPool = ArrayList<SortEntry>(256).apply {
        for (i in 0 until 256) add(SortEntry())
    }
    private val activeSortList = ArrayList<SortEntry>(256)
    private var sortPoolUsed = 0

    private fun sortActiveEntriesByYDescending() {
        val n = activeSortList.size
        for (i in 1 until n) {
            val key = activeSortList[i]
            val keyY = key.sortY
            var j = i - 1
            while (j >= 0 && activeSortList[j].sortY < keyY) {
                activeSortList[j + 1] = activeSortList[j]
                j--
            }
            activeSortList[j + 1] = key
        }
    }

    private fun nextSortEntry(kind: Int, sortY: Float, x: Float, y: Float, ref: Any?, col: Int = 0, row: Int = 0): SortEntry {
        val e = if (sortPoolUsed < sortPool.size) {
            sortPool[sortPoolUsed++]
        } else {
            SortEntry().also { sortPool.add(it); sortPoolUsed++ }
        }
        e.kind = kind
        e.sortY = sortY
        e.x = x
        e.y = y
        e.col = col
        e.row = row
        e.ref = ref
        return e
    }

    fun renderWorld(
        engine: PlatoonEngine,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        worldLeft: Float,
        worldBottom: Float,
        worldW: Float,
        worldH: Float,
        camX: Float,
        camY: Float,
        aimPreview: AimPreview,
        reducedMotion: Boolean = engine.settings.reducedMotion,
    ) {
        val bp = engine.currentBlueprint
        val map = engine.tileMap
        val ts = map.tileSize
        val minCol = floor((camX - worldW * 0.55f) / ts).toInt().coerceIn(0, map.cols - 1)
        val maxCol = floor((camX + worldW * 0.55f) / ts).toInt().coerceIn(0, map.cols - 1)
        val minRow = floor((camY - worldH * 0.55f) / ts).toInt().coerceIn(0, map.rows - 1)
        val maxRow = floor((camY + worldH * 0.55f) / ts).toInt().coerceIn(0, map.rows - 1)

        // Pass 1A: Cover-aspect biome backdrop behind world camera
        batch.begin()
        tileRenderer.drawCoverBackdrop(
            batch = batch,
            tex = sprites.backdropFor(bp.biome),
            leftX = camX - worldW * 0.5f,
            bottomY = camY - worldH * 0.5f,
            worldW = worldW,
            worldH = worldH,
            tint = 0.88f,
        )
        batch.end()

        // Pass 1B: Tilemap ground, roads, rivers, ice, quicksand, bridges, scorch craters
        tileRenderer.drawTileMap(
            shapes = shapes,
            tileMap = map,
            biome = bp.biome,
            camX = camX,
            camY = camY,
            viewW = worldW,
            viewH = worldH,
            elapsed = engine.elapsedTime,
            scorches = engine.scorches,
            reducedMotion = reducedMotion,
        )

        // Pass 2: Ground props & traps (mines, spikes, teleporters, rubble craters, checkpoints)
        batch.begin()
        for (row in minRow..maxRow) {
            for (col in minCol..maxCol) {
                val t = map.getTile(col, row)
                val cx = map.tileCenterX(col)
                val cy = map.tileCenterY(row)
                when (t) {
                    TileType.MINE -> drawSpriteCentered(batch, sprites.propMine, cx, cy, 24f, 24f)
                    TileType.SPIKE_TRAP -> drawSpriteCentered(batch, sprites.propSpikes, cx, cy, 32f, 32f)
                    TileType.TELEPORTER_PAD -> drawSpriteCentered(batch, sprites.propTeleporter, cx, cy, 38f, 38f)
                    else -> {}
                }
            }
        }
        val structures = engine.structures
        for (i in 0 until structures.size) {
            val s = structures[i]
            if (s.destroyed) {
                drawSpriteCentered(batch, sprites.structRubble, s.x, s.y, 64f, 64f)
            }
        }
        val checkpoints = engine.checkpoints
        for (i in 0 until checkpoints.size) {
            val cp = checkpoints[i]
            if (cp.captured) {
                batch.setColor(0.3f, 1f, 0.7f, 1f)
            } else {
                batch.setColor(1f, 1f, 1f, 1f)
            }
            drawSpriteCentered(batch, sprites.propCheckpointFlag, cp.x, cp.y + 8f, 36f, 40f)
            batch.setColor(1f, 1f, 1f, 1f)
        }
        batch.end()

        // Pass 3: Dynamic Shadows Pass (ShapeRenderer with GL_BLEND)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.setColor(0f, 0f, 0f, 0.36f)
        val troopers = engine.troopers
        for (i in 0 until troopers.size) {
            val t = troopers[i]
            if (t.alive && t.vehicleId == null) {
                shapes.ellipse(t.x - 9f, t.y - 12f, 18f, 8f)
            }
        }
        val enemies = engine.enemies
        for (i in 0 until enemies.size) {
            val e = enemies[i]
            if (e.alive) {
                shapes.ellipse(e.x - 9f, e.y - 12f, 18f, 8f)
            }
        }
        val vehicles = engine.vehicles
        for (i in 0 until vehicles.size) {
            val v = vehicles[i]
            if (!v.destroyed) {
                val sy = if (v.type == VehicleType.CHOPPER) v.y - 26f else v.y - 14f
                val sw = if (v.type == VehicleType.CHOPPER) 48f else 42f
                shapes.ellipse(v.x - sw * 0.5f, sy, sw, 16f)
            }
        }
        val projectiles = engine.projectiles
        for (i in 0 until projectiles.size) {
            val p = projectiles[i]
            if (p.kind == ProjectileKind.GRENADE || p.kind == ProjectileKind.EMP_GRENADE) {
                shapes.ellipse(p.x - 5f, p.y - 4f, 10f, 5f)
            }
        }
        shapes.end()

        // Pass 4: Y-Sorted Battlefield Pass (allocation-free reusable pool + in-place insertion sort)
        sortPoolUsed = 0
        activeSortList.clear()
        for (row in minRow..maxRow) {
            for (col in minCol..maxCol) {
                val t = map.getTile(col, row)
                if (t == TileType.SANDBAGS || t == TileType.TREE) {
                    val cx = map.tileCenterX(col)
                    val cy = map.tileCenterY(row)
                    activeSortList.add(nextSortEntry(0, cy, cx, cy, t, col, row))
                }
            }
        }
        val barrels = engine.barrels
        for (i in 0 until barrels.size) {
            val b = barrels[i]
            if (!b.detonated) activeSortList.add(nextSortEntry(1, b.y, b.x, b.y, b))
        }
        val pickups = engine.pickups
        for (i in 0 until pickups.size) {
            val pk = pickups[i]
            if (!pk.collected) activeSortList.add(nextSortEntry(2, pk.y, pk.x, pk.y, pk))
        }
        for (i in 0 until structures.size) {
            val s = structures[i]
            if (!s.destroyed) activeSortList.add(nextSortEntry(3, s.y, s.x, s.y, s))
        }
        for (i in 0 until vehicles.size) {
            val v = vehicles[i]
            if (!v.destroyed && v.type != VehicleType.CHOPPER) {
                activeSortList.add(nextSortEntry(4, v.y, v.x, v.y, v))
            }
        }
        val activeBoss = engine.boss
        if (activeBoss != null && !activeBoss.defeated && !activeBoss.airborne) {
            activeSortList.add(nextSortEntry(5, activeBoss.y, activeBoss.x, activeBoss.y, activeBoss))
        }
        val hostages = engine.hostages
        for (i in 0 until hostages.size) {
            val h = hostages[i]
            if (h.alive && !h.extracted) activeSortList.add(nextSortEntry(6, h.y, h.x, h.y, h))
        }
        val civilians = engine.civilians
        for (i in 0 until civilians.size) {
            val c = civilians[i]
            if (c.alive) activeSortList.add(nextSortEntry(7, c.y, c.x, c.y, c))
        }
        for (i in 0 until enemies.size) {
            val e = enemies[i]
            if (e.alive) activeSortList.add(nextSortEntry(8, e.y, e.x, e.y, e))
        }
        for (i in 0 until troopers.size) {
            val t = troopers[i]
            if (t.alive && t.vehicleId == null) activeSortList.add(nextSortEntry(9, t.y, t.x, t.y, t))
        }
        sortActiveEntriesByYDescending()

        // Draw Fireteam selection rings underneath troopers first via blended ShapeRenderer
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Line)
        for (i in 0 until troopers.size) {
            val t = troopers[i]
            if (!t.alive || t.vehicleId != null) continue
            val ringColor = when (t.fireteam) {
                FireteamId.ALPHA, FireteamId.ALL -> GameUiPalette.ACCENT_PRIMARY
                FireteamId.BRAVO -> GameUiPalette.ACCENT_WARN
                FireteamId.CHARLIE -> GameUiPalette.ACCENT_SUCCESS
            }
            val selected = engine.activeFireteam == FireteamId.ALL || engine.activeFireteam == t.fireteam
            shapes.setColor(ringColor.r, ringColor.g, ringColor.b, if (selected) 0.95f else 0.45f)
            shapes.circle(t.x, t.y - 4f, if (selected) 15f else 12f, 18)
        }
        shapes.end()

        batch.begin()
        for (i in 0 until activeSortList.size) {
            val item = activeSortList[i]
            when (item.kind) {
                0 -> {
                    val t = item.ref as TileType
                    val tex = if (t == TileType.TREE) sprites.propTreeCover else sprites.propSandbags
                    val sz = if (t == TileType.TREE) 52f else 36f
                    drawSpriteCentered(batch, tex, item.x, item.y + (if (t == TileType.TREE) 8f else 0f), sz, sz)
                }
                1 -> drawSpriteCentered(batch, sprites.propFuelBarrel, item.x, item.y + 4f, 30f, 32f)
                2 -> {
                    val pk = item.ref as PickupItem
                    val tex = when (pk.kind) {
                        PickupKind.MEDKIT -> sprites.propMedkit
                        PickupKind.RANK_STAR, PickupKind.GOLDEN_STAR -> sprites.propRankStar
                        else -> sprites.propAmmoCrate
                    }
                    val bob = if (reducedMotion) 0f else sin(engine.elapsedTime * 4f + pk.id) * 2.5f
                    drawSpriteCentered(batch, tex, pk.x, pk.y + bob, 28f, 28f)
                }
                3 -> {
                    val s = item.ref as Structure
                    val tex = sprites.structureTexture(s.kind, destroyed = false)
                    val sz = if (s.kind.turret) 44f else 68f
                    if (s.empTimer > 0f) batch.setColor(0.35f, 0.85f, 1.0f, 1f)
                    if (s.kind.turret) {
                        drawSpriteRotated(batch, tex, s.x, s.y, sz, sz, s.aimAngleRad)
                    } else {
                        drawSpriteCentered(batch, tex, s.x, s.y + 6f, sz, sz)
                    }
                    batch.setColor(1f, 1f, 1f, 1f)
                }
                4 -> {
                    val v = item.ref as Vehicle
                    drawGroundVehicle(batch, v)
                }
                5 -> drawBossSprite(batch, item.ref as BossEntity)
                6 -> {
                    val h = item.ref as Hostage
                    drawSpriteCentered(batch, sprites.npcHostage, h.x, h.y, 30f, 30f)
                }
                7 -> {
                    val c = item.ref as Civilian
                    drawSpriteCentered(batch, sprites.npcCivilian, c.x, c.y, 30f, 30f)
                }
                8 -> {
                    val e = item.ref as EnemyUnit
                    val tex = sprites.enemyTexture(e.kind)
                    if (e.empTimer > 0f) batch.setColor(0.35f, 0.85f, 1f, 1f)
                    val flipX = cos(e.aimAngleRad) < 0f
                    drawSpriteFlipped(batch, tex, e.x, e.y, 32f, 32f, flipX)
                    batch.setColor(1f, 1f, 1f, 1f)
                }
                9 -> {
                    val t = item.ref as Trooper
                    val tex = when {
                        t.inDeepWater -> sprites.trooperAllySwim
                        t.moving && ((engine.elapsedTime * 8f).toInt() % 2 == 0) -> sprites.trooperAllyRun
                        else -> sprites.trooperAllyIdle
                    }
                    val flipX = cos(t.aimAngleRad) < 0f
                    drawSpriteFlipped(batch, tex, t.x, t.y, 32f, 32f, flipX)
                }
            }
        }
        batch.end()

        // Pass 5: Airborne Layer Pass (Choppers + rotor blur, airborne boss, projectiles, explosions)
        batch.begin()
        for (i in 0 until vehicles.size) {
            val v = vehicles[i]
            if (!v.destroyed && v.type == VehicleType.CHOPPER) {
                drawSpriteRotated(batch, sprites.vehChopper, v.x, v.y + 12f, 76f, 76f, v.bodyAngleRad)
            }
        }
        if (activeBoss != null && !activeBoss.defeated && activeBoss.airborne) {
            drawBossSprite(batch, activeBoss, yOffset = 18f)
        }
        for (i in 0 until projectiles.size) {
            val p = projectiles[i]
            when (p.kind) {
                ProjectileKind.GRENADE, ProjectileKind.EMP_GRENADE -> {
                    if (p.kind == ProjectileKind.EMP_GRENADE) batch.setColor(0.2f, 0.9f, 1f, 1f)
                    val scale = 1f + (p.z / 70f).coerceIn(0f, 0.6f)
                    drawSpriteCentered(batch, sprites.fxGrenade, p.x, p.y + p.z, 18f * scale, 18f * scale)
                    batch.setColor(1f, 1f, 1f, 1f)
                }
                ProjectileKind.ROCKET, ProjectileKind.TANK_SHELL -> {
                    val ang = kotlin.math.atan2(p.vy, p.vx)
                    drawSpriteRotated(batch, sprites.fxRocket, p.x, p.y, 24f, 24f, ang)
                }
                ProjectileKind.HOMING_MISSILE -> {
                    val ang = kotlin.math.atan2(p.vy, p.vx)
                    drawSpriteRotated(batch, sprites.fxMissileHoming, p.x, p.y, 26f, 26f, ang)
                }
                else -> {}
            }
        }
        val explosions = engine.explosions
        for (i in 0 until explosions.size) {
            val fx = explosions[i]
            if (!fx.isEmp) {
                val prog = (fx.elapsed / fx.duration).coerceIn(0f, 1f)
                val tex = sprites.explosionTexture(prog)
                val sz = fx.radius * (1.25f + prog * 0.45f)
                drawSpriteCentered(batch, tex, fx.x, fx.y, sz, sz)
            }
        }
        batch.end()

        // Pass 6: Vector FX & Tactical Overlay Pass (tracers, grenade arc, blast warning, HP bars, telegraphs, weather)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Rifle tracers & enemy shots
        for (i in 0 until projectiles.size) {
            val p = projectiles[i]
            if (p.kind == ProjectileKind.PLAYER_BULLET) {
                shapes.setColor(1.0f, 0.92f, 0.45f, 0.95f)
                shapes.rectLine(p.x, p.y, p.x - p.vx * 0.022f, p.y - p.vy * 0.022f, 2.5f)
            } else if (p.kind == ProjectileKind.ENEMY_BULLET) {
                shapes.setColor(1.0f, 0.38f, 0.42f, 0.95f)
                shapes.circle(p.x, p.y, 3.2f, 8)
            }
        }

        // Chopper blurred rotor disc when occupied/airborne
        for (i in 0 until vehicles.size) {
            val v = vehicles[i]
            if (!v.destroyed && v.type == VehicleType.CHOPPER) {
                shapes.setColor(0.85f, 0.95f, 1.0f, 0.16f)
                shapes.circle(v.x, v.y + 12f, 38f, 20)
            }
        }

        // Telegraph danger zones (Boss & Airstrike)
        val telegraphs = engine.telegraphs
        for (i in 0 until telegraphs.size) {
            val z = telegraphs[i]
            val fillRatio = 1f - (z.remaining / z.totalDuration).coerceIn(0f, 1f)
            if (z.isPlayerStrike) {
                shapes.setColor(0.96f, 0.62f, 0.04f, 0.20f)
            } else {
                shapes.setColor(0.98f, 0.25f, 0.35f, 0.22f)
            }
            shapes.circle(z.x, z.y, z.radius, 24)
            shapes.setColor(1f, 0.32f, 0.38f, 0.42f)
            shapes.circle(z.x, z.y, z.radius * fillRatio, 24)
        }

        // Tactical HP bars (troopers in TACTICAL, structures, boss)
        if (engine.activeRuleset == Ruleset.TACTICAL) {
            for (i in 0 until troopers.size) {
                val t = troopers[i]
                if (!t.alive || t.vehicleId != null) continue
                drawMiniBar(shapes, t.x - 12f, t.y + 18f, 24f, 3.5f, t.hp.toFloat() / t.maxHp.toFloat(), GameUiPalette.ACCENT_SUCCESS)
            }
        }
        for (i in 0 until structures.size) {
            val s = structures[i]
            if (!s.destroyed && s.hp < s.maxHp) {
                drawMiniBar(shapes, s.x - 20f, s.y + 34f, 40f, 4f, s.hp / s.maxHp, GameUiPalette.ACCENT_WARN)
            }
        }
        for (i in 0 until vehicles.size) {
            val v = vehicles[i]
            if (!v.destroyed && v.hp < v.maxHp) {
                drawMiniBar(shapes, v.x - 20f, v.y + 28f, 40f, 4f, v.hp / v.maxHp, GameUiPalette.ACCENT_PRIMARY)
            }
        }
        if (activeBoss != null && !activeBoss.defeated) {
            drawMiniBar(shapes, activeBoss.x - 44f, activeBoss.y + 62f, 88f, 6f, activeBoss.hp / activeBoss.maxHp, GameUiPalette.ACCENT_DANGER)
            if (activeBoss.shieldHp > 0f) {
                drawMiniBar(shapes, activeBoss.x - 44f, activeBoss.y + 70f, 88f, 4f, activeBoss.shieldHp / activeBoss.maxShieldHp, GameUiPalette.ACCENT_PRIMARY)
            }
        }

        // Weather particles gated on effective reducedMotion
        if (!reducedMotion && bp.weather != WeatherType.NONE) {
            drawWeatherParticles(shapes, bp.weather, camX - worldW * 0.5f, camY - worldH * 0.5f, worldW, worldH, engine.elapsedTime)
        }
        shapes.end()

        // EMP shockwave rings, telegraph rings, and live grenade arc/blast-warning preview
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Line)
        for (i in 0 until explosions.size) {
            val fx = explosions[i]
            if (fx.isEmp) {
                val prog = (fx.elapsed / fx.duration).coerceIn(0f, 1f)
                shapes.setColor(0.13f, 0.83f, 0.93f, 1f - prog)
                shapes.circle(fx.x, fx.y, fx.radius * (0.25f + 0.85f * prog), 28)
            }
        }
        for (i in 0 until telegraphs.size) {
            val z = telegraphs[i]
            shapes.setColor(0.98f, 0.44f, 0.52f, 0.95f)
            shapes.circle(z.x, z.y, z.radius, 24)
        }
        if (aimPreview.active) {
            val ringCol = if (aimPreview.allyInBlast) GameUiPalette.ACCENT_DANGER else GameUiPalette.ACCENT_WARN
            val pulse = if (aimPreview.allyInBlast) {
                if (reducedMotion) 0.88f else (0.55f + 0.45f * sin(engine.elapsedTime * 14f))
            } else {
                0.78f
            }
            shapes.setColor(ringCol.r, ringCol.g, ringCol.b, pulse)
            shapes.circle(aimPreview.targetX, aimPreview.targetY, aimPreview.blastRadius, 28)
            for (k in 0 until 9) {
                shapes.line(
                    aimPreview.arcPointsX[k],
                    aimPreview.arcPointsY[k],
                    aimPreview.arcPointsX[k + 1],
                    aimPreview.arcPointsY[k + 1],
                )
            }
        }
        shapes.end()

        // Pass 7 (World Space): Floating status popups ("PROMOTED!", "HOSTAGE SAVED!", "CHECKPOINT!")
        val floatingTexts = engine.floatingTexts
        if (floatingTexts.isNotEmpty()) {
            batch.begin()
            for (i in 0 until floatingTexts.size) {
                val ft = floatingTexts[i]
                val col = when (ft.colorToken) {
                    1 -> GameUiPalette.ACCENT_WARN
                    2 -> GameUiPalette.ACCENT_DANGER
                    3 -> GameUiPalette.ACCENT_SUCCESS
                    else -> GameUiPalette.ACCENT_PRIMARY
                }
                val alpha = (1f - ft.elapsed / ft.duration).coerceIn(0f, 1f)
                tmpColor.set(col.r, col.g, col.b, alpha)
                GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, ft.text, ft.x, ft.y, 0.52f, tmpColor)
            }
            batch.end()
        }
    }

    private fun drawGroundVehicle(batch: SpriteBatch, v: Vehicle) {
        if (v.empTimer > 0f) batch.setColor(0.35f, 0.85f, 1f, 1f)
        when (v.type) {
            VehicleType.JEEP -> drawSpriteRotated(batch, sprites.vehJeep, v.x, v.y, 56f, 56f, v.bodyAngleRad)
            VehicleType.SKIDOO -> drawSpriteRotated(batch, sprites.vehSkidoo, v.x, v.y, 48f, 48f, v.bodyAngleRad)
            VehicleType.TANK -> {
                drawSpriteRotated(batch, sprites.vehTankBody, v.x, v.y, 68f, 68f, v.bodyAngleRad)
                drawSpriteRotated(batch, sprites.vehTankTurret, v.x, v.y, 52f, 52f, v.turretAngleRad)
            }
            VehicleType.CHOPPER -> {}
        }
        batch.setColor(1f, 1f, 1f, 1f)
    }

    private fun drawBossSprite(batch: SpriteBatch, b: BossEntity, yOffset: Float = 0f) {
        val tex = sprites.bossTexture(b.type)
        val sz = when (b.type) {
            com.happypuppy.pocketplatoon.sim.BossType.IRON_GOLIATH -> 128f
            com.happypuppy.pocketplatoon.sim.BossType.FROSTFIRE_DREADNOUGHT -> 132f
            com.happypuppy.pocketplatoon.sim.BossType.SYNDICATE_ARMORED_TRAIN -> 144f
            com.happypuppy.pocketplatoon.sim.BossType.XENO_OVERMIND_CORE -> 136f
        }
        if (b.empTimer > 0f) batch.setColor(0.35f, 0.85f, 1f, 1f)
        drawSpriteCentered(batch, tex, b.x, b.y + yOffset, sz, sz)
        batch.setColor(1f, 1f, 1f, 1f)
    }

    private fun drawWeatherParticles(
        shapes: ShapeRenderer,
        weather: WeatherType,
        left: Float,
        bottom: Float,
        w: Float,
        h: Float,
        t: Float,
    ) {
        when (weather) {
            WeatherType.RAIN -> shapes.setColor(0.68f, 0.86f, 1.0f, 0.30f)
            WeatherType.SNOW -> shapes.setColor(0.95f, 0.98f, 1.0f, 0.50f)
            WeatherType.SANDSTORM -> shapes.setColor(0.95f, 0.78f, 0.42f, 0.28f)
            WeatherType.SPORES -> shapes.setColor(0.52f, 0.88f, 0.22f, 0.42f)
            WeatherType.NONE -> return
        }
        for (i in 0 until 26) {
            val seedX = (i * 173 % 997) / 997f
            val seedY = (i * 317 % 991) / 991f
            val speedX = when (weather) {
                WeatherType.SANDSTORM -> 260f
                WeatherType.RAIN -> -90f
                else -> 24f * sin(t + i)
            }
            val speedY = when (weather) {
                WeatherType.RAIN -> -340f
                WeatherType.SNOW -> -65f
                WeatherType.SPORES -> 25f
                else -> -30f
            }
            val px = left + (((seedX * w + t * speedX) % w + w) % w)
            val py = bottom + (((seedY * h + t * speedY) % h + h) % h)
            if (weather == WeatherType.RAIN) {
                shapes.rectLine(px, py, px - 5f, py - 14f, 1.5f)
            } else {
                shapes.circle(px, py, 2.2f, 6)
            }
        }
    }

    private fun drawMiniBar(shapes: ShapeRenderer, x: Float, y: Float, w: Float, h: Float, ratio: Float, fill: Color) {
        shapes.setColor(0.05f, 0.07f, 0.12f, 0.85f)
        shapes.rect(x - 1f, y - 1f, w + 2f, h + 2f)
        shapes.color = fill
        shapes.rect(x, y, w * ratio.coerceIn(0f, 1f), h)
    }

    private fun drawSpriteCentered(batch: SpriteBatch, tex: Texture, cx: Float, cy: Float, maxW: Float, maxH: Float) {
        val ratio = tex.width.toFloat() / tex.height.toFloat().coerceAtLeast(1f)
        val drawW: Float
        val drawH: Float
        if (ratio >= 1f) {
            drawW = maxW
            drawH = maxW / ratio
        } else {
            drawH = maxH
            drawW = maxH * ratio
        }
        batch.draw(tex, cx - drawW * 0.5f, cy - drawH * 0.5f, drawW, drawH)
    }

    private fun drawSpriteFlipped(batch: SpriteBatch, tex: Texture, cx: Float, cy: Float, maxW: Float, maxH: Float, flipX: Boolean) {
        val ratio = tex.width.toFloat() / tex.height.toFloat().coerceAtLeast(1f)
        val drawW = if (ratio >= 1f) maxW else maxH * ratio
        val drawH = if (ratio >= 1f) maxW / ratio else maxH
        batch.draw(tex, cx - drawW * 0.5f, cy - drawH * 0.5f, drawW, drawH, 0, 0, tex.width, tex.height, flipX, false)
    }

    private fun drawSpriteRotated(batch: SpriteBatch, tex: Texture, cx: Float, cy: Float, maxW: Float, maxH: Float, rad: Float) {
        val ratio = tex.width.toFloat() / tex.height.toFloat().coerceAtLeast(1f)
        val drawW = if (ratio >= 1f) maxW else maxH * ratio
        val drawH = if (ratio >= 1f) maxW / ratio else maxH
        val deg = rad * (180f / PI.toFloat())
        batch.draw(
            tex,
            cx - drawW * 0.5f,
            cy - drawH * 0.5f,
            drawW * 0.5f,
            drawH * 0.5f,
            drawW,
            drawH,
            1f,
            1f,
            deg,
            0,
            0,
            tex.width,
            tex.height,
            false,
            false,
        )
    }
}
