package com.happypuppy.pocketplatoon.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.pocketplatoon.render.PlatoonSprites
import com.happypuppy.pocketplatoon.render.TileAndBackdropRenderer
import com.happypuppy.pocketplatoon.sim.PlatoonEngine
import com.happypuppy.pocketplatoon.sim.RankTable
import com.happypuppy.pocketplatoon.sim.SimRect
import kotlin.math.sin

class MemorialHillOverlay(
    private val sprites: PlatoonSprites,
    private val backdropRenderer: TileAndBackdropRenderer,
) {
    private val layout = GlyphLayout()

    var deployButton = SimRect()
        private set
    var menuButton = SimRect()
        private set

    fun render(
        engine: PlatoonEngine,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        worldLeft: Float,
        worldBottom: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val bp = engine.currentBlueprint
        val cx = worldLeft + worldW * 0.5f

        // 1. Cover-aspect Memorial Hill backdrop + fallen grave markers + marching replacements
        batch.begin()
        backdropRenderer.drawCoverBackdrop(batch, sprites.bgMemorialHill, worldLeft, worldBottom, worldW, worldH, 0.90f)

        val fallen = engine.roster.fallenLedger
        val visibleMarkers = fallen.takeLast(18)
        for (i in visibleMarkers.indices) {
            val col = i % 6
            val row = i / 6
            val mx = worldLeft + 90f + col * 68f + (row % 2) * 20f
            val my = worldBottom + 250f - row * 42f
            batch.draw(sprites.propMemorialMarker, mx - 14f, my - 14f, 28f, 28f)
        }

        // Marching replacements along lower footpath
        val upcoming = engine.roster.peekUpcomingQueue(4)
        for (i in upcoming.indices) {
            val bob = if (engine.settings.reducedMotion) 0f else sin(engine.elapsedTime * 7f + i) * 2.5f
            val rx = worldLeft + 80f + i * 52f
            val ry = worldBottom + 96f + i * 16f + bob
            val spr = if (((engine.elapsedTime * 6f).toInt() + i) % 2 == 0) sprites.trooperAllyRun else sprites.trooperAllyIdle
            batch.draw(spr, rx - 16f, ry - 16f, 32f, 32f)
        }
        batch.end()

        // 2. Option A Mission Briefing & Roster Card on right half
        val panelW = 430f.coerceAtMost(worldW * 0.52f)
        val panelH = 440f.coerceAtMost(worldH - 48f)
        val panelX = worldLeft + worldW - panelW - 24f
        val panelY = worldBottom + (worldH - panelH) * 0.5f

        deployButton = SimRect(panelX + 20f, panelY + 18f, panelW - 148f, 52f)
        menuButton = SimRect(panelX + panelW - 116f, panelY + 18f, 96f, 52f)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawRoundedRectFilled(shapes, panelX - 2f, panelY - 2f, panelW + 4f, panelH + 4f, 18f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawRoundedRectFilled(shapes, panelX, panelY, panelW, panelH, 16f, GameUiPalette.SURFACE_CARD)

        // Fallen banner pill on left hillside
        val hillCard = SimRect(worldLeft + 24f, worldBottom + worldH - 96f, 320f, 68f)
        GameUiPrimitives.drawRoundedRectFilled(shapes, hillCard.x, hillCard.y, hillCard.w, hillCard.h, 12f, GameUiPalette.SURFACE_HUD)

        // Roster rows
        val squad = engine.troopers.filter { it.alive }.take(6)
        val rowStartY = panelY + panelH - 134f
        for (i in squad.indices) {
            val ry = rowStartY - i * 38f
            GameUiPrimitives.drawRoundedRectFilled(shapes, panelX + 18f, ry - 16f, panelW - 36f, 32f, 8f, GameUiPalette.SURFACE_ELEVATED)
        }

        GameUiPrimitives.drawButtonFilled(shapes, deployButton, GameUiPalette.ACCENT_PRIMARY, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, menuButton, GameUiPalette.SURFACE_ELEVATED, 12f)
        shapes.end()

        // 3. Text Pass
        batch.begin()
        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout,
            "MEMORIAL HILL",
            hillCard.x + 14f, hillCard.y + 48f, 0.72f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout,
            "FALLEN: ${fallen.size}   RESERVES: ${engine.roster.remainingRecruits()}",
            hillCard.x + 14f, hillCard.y + 22f, 0.56f, GameUiPalette.TEXT_PRIMARY,
        )

        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout,
            "${bp.label} - ${bp.title}",
            panelX + 20f, panelY + panelH - 28f, 0.74f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout,
            "${bp.biome.label}  [${engine.activeRuleset.label}]",
            panelX + 20f, panelY + panelH - 54f, 0.54f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout,
            trimToWidth(bp.briefing, 44),
            panelX + 20f, panelY + panelH - 78f, 0.44f, GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout,
            "ACTIVE SQUAD ROSTER",
            panelX + 20f, panelY + panelH - 104f, 0.52f, GameUiPalette.TEXT_SECONDARY,
        )

        for (i in squad.indices) {
            val t = squad[i]
            val spec = RankTable.specFor(t.rank)
            val ry = rowStartY - i * 38f
            GameUiPrimitives.drawLeftText(
                batch, sprites.font, layout,
                "${spec.abbrev} ${t.name}",
                panelX + 28f, ry, 0.58f, GameUiPalette.TEXT_PRIMARY,
            )
            GameUiPrimitives.drawRightText(
                batch, sprites.font, layout,
                "RNG ${spec.effectiveRange.toInt()}  SPR ${spec.spreadHalfAngleDeg}d",
                panelX + panelW - 28f, ry, 0.48f, GameUiPalette.ACCENT_SUCCESS,
            )
        }

        GameUiPrimitives.drawCenteredText(
            batch, sprites.font, layout,
            "DEPLOY SQUAD",
            deployButton.centerX, deployButton.centerY, 0.68f, Color.valueOf("0B1020"),
        )
        GameUiPrimitives.drawCenteredText(
            batch, sprites.font, layout,
            "MENU",
            menuButton.centerX, menuButton.centerY, 0.62f, GameUiPalette.TEXT_PRIMARY,
        )
        batch.end()
    }

    private fun trimToWidth(s: String, maxChars: Int): String =
        if (s.length <= maxChars) s else s.substring(0, maxChars - 3) + "..."
}
