package com.happypuppy.pocketplatoon.render

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.pocketplatoon.sim.BiomeId
import com.happypuppy.pocketplatoon.sim.ScorchMark
import com.happypuppy.pocketplatoon.sim.TileMap
import com.happypuppy.pocketplatoon.sim.TileType
import com.happypuppy.pocketplatoon.ui.GameUiPrimitives
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

class TileAndBackdropRenderer {
    private val tmpColor = Color()

    fun drawCoverBackdrop(
        batch: SpriteBatch,
        tex: Texture,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        tint: Float = 0.92f,
    ) {
        val scale = max(worldW / tex.width.toFloat(), worldH / tex.height.toFloat())
        val drawW = tex.width * scale
        val drawH = tex.height * scale
        batch.setColor(tint, tint, tint, 1f)
        batch.draw(
            tex,
            leftX + (worldW - drawW) * 0.5f,
            bottomY + (worldH - drawH) * 0.5f,
            drawW,
            drawH,
        )
        batch.setColor(1f, 1f, 1f, 1f)
    }

    fun drawTileMap(
        shapes: ShapeRenderer,
        tileMap: TileMap,
        biome: BiomeId,
        camX: Float,
        camY: Float,
        viewW: Float,
        viewH: Float,
        elapsed: Float,
        scorches: List<ScorchMark>,
        reducedMotion: Boolean = false,
    ) {
        val minCol = floor((camX - viewW * 0.55f) / tileMap.tileSize).toInt().coerceIn(0, tileMap.cols - 1)
        val maxCol = floor((camX + viewW * 0.55f) / tileMap.tileSize).toInt().coerceIn(0, tileMap.cols - 1)
        val minRow = floor((camY - viewH * 0.55f) / tileMap.tileSize).toInt().coerceIn(0, tileMap.rows - 1)
        val maxRow = floor((camY + viewH * 0.55f) / tileMap.tileSize).toInt().coerceIn(0, tileMap.rows - 1)
        val ts = tileMap.tileSize

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Attenuated biome ground base behind visible map bounds
        setGroundColor(biome, tmpColor)
        shapes.color = tmpColor
        shapes.rect(
            minCol * ts,
            minRow * ts,
            (maxCol - minCol + 1) * ts,
            (maxRow - minRow + 1) * ts,
        )

        for (row in minRow..maxRow) {
            for (col in minCol..maxCol) {
                val t = tileMap.getTile(col, row)
                if (t == TileType.GROUND || t == TileType.MINE || t == TileType.SPIKE_TRAP ||
                    t == TileType.TELEPORTER_PAD || t == TileType.SANDBAGS || t == TileType.TREE
                ) {
                    // Subtle checkerboard micro-texture on ground tiles for tactical grid clarity
                    if ((col + row) % 2 == 0) {
                        shapes.setColor(1f, 1f, 1f, 0.035f)
                        shapes.rect(col * ts, row * ts, ts, ts)
                    }
                    continue
                }
                val x = col * ts
                val y = row * ts
                when (t) {
                    TileType.ROAD -> {
                        setRoadColor(biome, tmpColor)
                        shapes.color = tmpColor
                        shapes.rect(x, y, ts, ts)
                        shapes.setColor(1f, 1f, 1f, 0.09f)
                        shapes.rect(x + 2f, y + ts * 0.45f, ts - 4f, 3f)
                    }
                    TileType.MUD -> {
                        shapes.setColor(0.28f, 0.21f, 0.14f, 0.85f)
                        shapes.rect(x, y, ts, ts)
                    }
                    TileType.SHALLOW_WATER -> {
                        val ripple = if (reducedMotion) 0f else 0.04f * sin(elapsed * 3.5f + col * 0.8f)
                        shapes.setColor(0.14f, 0.48f + ripple, 0.62f, 0.82f)
                        shapes.rect(x, y, ts, ts)
                        shapes.setColor(0.65f, 0.90f, 0.98f, 0.35f)
                        shapes.rect(x + 4f, y + ts * 0.6f, ts - 10f, 2f)
                    }
                    TileType.DEEP_WATER -> {
                        val wave = if (reducedMotion) 0f else 0.03f * sin(elapsed * 2.8f + row * 0.7f)
                        shapes.setColor(0.05f, 0.22f + wave, 0.44f, 0.94f)
                        shapes.rect(x, y, ts, ts)
                        shapes.setColor(0.20f, 0.65f, 0.85f, 0.30f)
                        shapes.rect(x + 3f, y + ts * 0.35f, ts - 8f, 2.5f)
                        shapes.rect(x + 8f, y + ts * 0.72f, ts - 14f, 2f)
                    }
                    TileType.QUICKSAND -> {
                        val pulse = if (reducedMotion) 0.5f else 0.5f + 0.5f * sin(elapsed * 4.2f + col)
                        shapes.setColor(0.62f, 0.48f, 0.24f, 0.92f)
                        shapes.rect(x, y, ts, ts)
                        shapes.setColor(0.40f, 0.28f, 0.12f, 0.65f)
                        shapes.circle(x + ts * 0.5f, y + ts * 0.5f, 9f + pulse * 3f, 14)
                    }
                    TileType.ICE -> {
                        shapes.setColor(0.62f, 0.85f, 0.96f, 0.85f)
                        shapes.rect(x, y, ts, ts)
                        shapes.setColor(0.92f, 0.98f, 1.0f, 0.45f)
                        shapes.rect(x + 4f, y + ts - 8f, ts - 12f, 3f)
                    }
                    TileType.BRIDGE -> {
                        shapes.setColor(0.05f, 0.22f, 0.44f, 0.94f)
                        shapes.rect(x, y, ts, ts)
                        shapes.setColor(0.55f, 0.36f, 0.18f, 1f)
                        shapes.rect(x + 1f, y + 2f, ts - 2f, ts - 4f)
                        shapes.setColor(0.36f, 0.22f, 0.10f, 1f)
                        for (plank in 0..3) {
                            shapes.rect(x + 2f + plank * 8f, y + 2f, 2f, ts - 4f)
                        }
                    }
                    TileType.BRIDGE_DESTROYED -> {
                        shapes.setColor(0.05f, 0.22f, 0.44f, 0.96f)
                        shapes.rect(x, y, ts, ts)
                        shapes.setColor(0.28f, 0.16f, 0.08f, 0.9f)
                        shapes.rect(x + 2f, y + 3f, 6f, ts - 6f)
                        shapes.rect(x + ts - 8f, y + 3f, 6f, ts - 6f)
                    }
                    TileType.WALL -> {
                        setWallColor(biome, tmpColor)
                        shapes.color = tmpColor
                        shapes.rect(x, y, ts, ts)
                        shapes.setColor(1f, 1f, 1f, 0.12f)
                        shapes.rect(x + 2f, y + ts - 6f, ts - 4f, 4f)
                        shapes.setColor(0f, 0f, 0f, 0.35f)
                        shapes.rect(x + 2f, y + 2f, ts - 4f, 4f)
                    }
                    TileType.CRACKED_WALL -> {
                        setWallColor(biome, tmpColor)
                        shapes.color = tmpColor
                        shapes.rect(x, y, ts, ts)
                        shapes.setColor(0.96f, 0.62f, 0.04f, 0.78f)
                        shapes.rect(x + 6f, y + 6f, ts - 12f, 3f)
                        shapes.rect(x + 12f, y + 10f, 3f, ts - 16f)
                    }
                    TileType.SWITCH_PAD -> {
                        shapes.setColor(0.15f, 0.20f, 0.30f, 1f)
                        shapes.rect(x + 4f, y + 4f, ts - 8f, ts - 8f)
                        shapes.setColor(0.96f, 0.62f, 0.04f, 1f)
                        shapes.circle(x + ts * 0.5f, y + ts * 0.5f, 8f, 12)
                    }
                    TileType.LASER_GATE -> {
                        shapes.setColor(0.22f, 0.05f, 0.08f, 0.9f)
                        shapes.rect(x, y, ts, ts)
                        val beamAlpha = if (reducedMotion) 0.85f else 0.65f + 0.3f * sin(elapsed * 10f)
                        shapes.setColor(0.98f, 0.44f, 0.52f, beamAlpha)
                        shapes.rect(x + 2f, y + ts * 0.42f, ts - 4f, 5f)
                        shapes.rect(x + 2f, y + ts * 0.72f, ts - 4f, 3f)
                    }
                    TileType.LZ_PAD -> {
                        shapes.setColor(0.08f, 0.28f, 0.20f, 0.92f)
                        shapes.rect(x + 1f, y + 1f, ts - 2f, ts - 2f)
                        shapes.setColor(0.20f, 0.83f, 0.60f, 0.95f)
                        shapes.rect(x + 4f, y + 4f, ts - 8f, 4f)
                        shapes.rect(x + 4f, y + ts - 8f, ts - 8f, 4f)
                        shapes.rect(x + 4f, y + 4f, 4f, ts - 8f)
                        shapes.rect(x + ts - 8f, y + 4f, 4f, ts - 8f)
                    }
                    else -> {}
                }
            }
        }

        // Persistent scorch craters (indexed loop for zero per-frame allocations)
        for (i in 0 until scorches.size) {
            val sc = scorches[i]
            shapes.setColor(0.05f, 0.04f, 0.04f, 0.48f)
            shapes.circle(sc.x, sc.y, sc.radius, 14)
        }
        shapes.end()
    }

    private fun setGroundColor(biome: BiomeId, out: Color) {
        when (biome) {
            BiomeId.JUNGLE -> out.set(0.13f, 0.22f, 0.11f, 0.76f)
            BiomeId.ARCTIC -> out.set(0.32f, 0.40f, 0.48f, 0.76f)
            BiomeId.DESERT -> out.set(0.42f, 0.32f, 0.18f, 0.76f)
            BiomeId.TIMEWARP -> out.set(0.18f, 0.20f, 0.25f, 0.76f)
            BiomeId.XENO -> out.set(0.10f, 0.11f, 0.24f, 0.76f)
        }
    }

    private fun setRoadColor(biome: BiomeId, out: Color) {
        when (biome) {
            BiomeId.JUNGLE -> out.set(0.30f, 0.24f, 0.16f, 0.88f)
            BiomeId.ARCTIC -> out.set(0.26f, 0.30f, 0.36f, 0.88f)
            BiomeId.DESERT -> out.set(0.50f, 0.40f, 0.24f, 0.88f)
            BiomeId.TIMEWARP -> out.set(0.25f, 0.27f, 0.32f, 0.92f)
            BiomeId.XENO -> out.set(0.16f, 0.22f, 0.34f, 0.90f)
        }
    }

    private fun setWallColor(biome: BiomeId, out: Color) {
        when (biome) {
            BiomeId.JUNGLE -> out.set(0.16f, 0.18f, 0.14f, 1f)
            BiomeId.ARCTIC -> out.set(0.24f, 0.30f, 0.38f, 1f)
            BiomeId.DESERT -> out.set(0.36f, 0.24f, 0.14f, 1f)
            BiomeId.TIMEWARP -> out.set(0.30f, 0.32f, 0.38f, 1f)
            BiomeId.XENO -> out.set(0.18f, 0.12f, 0.34f, 1f)
        }
    }
}
