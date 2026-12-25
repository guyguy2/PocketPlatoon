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
        reducedMotion: Boolean = engine.settings.reducedMotion,
    ) {
        val bp = engine.currentBlueprint
        val lay = engine.layout
        val safeL = lay.safeLeftInset
        val safeR = lay.safeRightInset
        val safeT = lay.safeTopInset
        val safeB = lay.safeBottomInset
        val safeW = (worldW - safeL - safeR).coerceAtLeast(360f)
        val safeH = (worldH - safeT - safeB).coerceAtLeast(360f)

        // 1. Cover-aspect Memorial Hill backdrop + fallen grave markers + marching replacements
        batch.begin()
        backdropRenderer.drawCoverBackdrop(batch, sprites.bgMemorialHill, worldLeft, worldBottom, worldW, worldH, 0.90f)

        val fallen = engine.roster.fallenLedger
        val visibleStart = (fallen.size - 18).coerceAtLeast(0)
        val visibleCount = fallen.size - visibleStart
        for (i in 0 until visibleCount) {
            val col = i % 6
            val row = i / 6
            val mx = worldLeft + safeL + 72f + col * 64f + (row % 2) * 20f
            val my = worldBottom + safeB + 236f - row * 42f
            batch.draw(sprites.propMemorialMarker, mx - 14f, my - 14f, 28f, 28f)
        }

        // Marching replacements along lower footpath
        val upcoming = engine.roster.peekUpcomingQueue(4)
        for (i in 0 until upcoming.size) {
            val bob = if (reducedMotion) 0f else sin(engine.elapsedTime * 7f + i) * 2.5f
            val rx = worldLeft + safeL + 72f + i * 52f
            val ry = worldBottom + safeB + 86f + i * 16f + bob
            val spr = if (!reducedMotion && ((engine.elapsedTime * 6f).toInt() + i) % 2 == 0) {
                sprites.trooperAllyRun
            } else {
                sprites.trooperAllyIdle
            }
            batch.draw(spr, rx - 16f, ry - 16f, 32f, 32f)
        }
        batch.end()

        // 2. Option A Mission Briefing & Roster Card on right half (inset-safe, >= 64 u controls)
        val panelW = 450f.coerceAtMost(safeW * 0.54f)
        val panelH = 446f.coerceAtMost(safeH - 24f)
        val panelX = worldLeft + worldW - safeR - panelW - 16f
        val panelY = worldBottom + safeB + (safeH - panelH) * 0.5f

        val btnH = PlatoonUiControls.MIN_TOUCH_TARGET
        deployButton = SimRect(panelX + 20f, panelY + 16f, panelW - 148f, btnH)
        menuButton = SimRect(panelX + panelW - 116f, panelY + 16f, 96f, btnH)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawRoundedRectFilled(shapes, panelX - 2f, panelY - 2f, panelW + 4f, panelH + 4f, 18f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawRoundedRectFilled(shapes, panelX, panelY, panelW, panelH, 16f, GameUiPalette.SURFACE_CARD)

        // Fallen banner pill on left hillside (inset-safe)
        val hillCardW = 320f.coerceAtMost((panelX - (worldLeft + safeL + 28f)).coerceAtLeast(220f))
        val hillCard = SimRect(worldLeft + safeL + 16f, worldBottom + worldH - safeT - 84f, hillCardW, 68f)
        GameUiPrimitives.drawRoundedRectFilled(shapes, hillCard.x, hillCard.y, hillCard.w, hillCard.h, 12f, GameUiPalette.SURFACE_HUD)

        // Roster rows (indexed loop, up to 6 alive troopers)
        val troopers = engine.troopers
        var shown = 0
        val rowStartY = panelY + panelH - 134f
        val rowStep = 36f
        for (i in 0 until troopers.size) {
            if (!troopers[i].alive) continue
            val ry = rowStartY - shown * rowStep
            if (ry - 16f >= deployButton.y + deployButton.h + 8f) {
                GameUiPrimitives.drawRoundedRectFilled(shapes, panelX + 18f, ry - 15f, panelW - 36f, 30f, 8f, GameUiPalette.SURFACE_ELEVATED)
            }
            shown++
            if (shown >= 6) break
        }

        GameUiPrimitives.drawButtonFilled(shapes, deployButton, GameUiPalette.ACCENT_PRIMARY, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, menuButton, GameUiPalette.SURFACE_ELEVATED, 12f)
        PlatoonUiIcons.drawHomeIcon(shapes, menuButton.centerX, menuButton.centerY, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, 0.96f)
        shapes.end()

        // 3. Text Pass (fitted inside panel bounds to prevent overflow)
        val panelInnerW = panelW - 40f
        batch.begin()
        GameUiPrimitives.drawFittedLeftText(
            batch, sprites.font, layout,
            "MEMORIAL HILL",
            hillCard.x + 14f, hillCard.y + 48f, hillCard.w - 28f, 0.72f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawFittedLeftText(
            batch, sprites.font, layout,
            "FALLEN: ${fallen.size}   RESERVES: ${engine.roster.remainingRecruits()}",
            hillCard.x + 14f, hillCard.y + 22f, hillCard.w - 28f, 0.56f, GameUiPalette.TEXT_PRIMARY,
        )

        GameUiPrimitives.drawFittedLeftText(
            batch, sprites.font, layout,
            "${bp.label} - ${bp.title}",
            panelX + 20f, panelY + panelH - 28f, panelInnerW, 0.74f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawFittedLeftText(
            batch, sprites.font, layout,
            "${bp.biome.label}  [${engine.activeRuleset.label}]",
            panelX + 20f, panelY + panelH - 54f, panelInnerW, 0.54f, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawFittedLeftText(
            batch, sprites.font, layout,
            bp.briefing,
            panelX + 20f, panelY + panelH - 78f, panelInnerW, 0.44f, GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout,
            "ACTIVE SQUAD ROSTER",
            panelX + 20f, panelY + panelH - 104f, 0.52f, GameUiPalette.TEXT_SECONDARY,
        )

        shown = 0
        for (i in 0 until troopers.size) {
            val t = troopers[i]
            if (!t.alive) continue
            val spec = RankTable.specFor(t.rank)
            val ry = rowStartY - shown * rowStep
            if (ry - 16f >= deployButton.y + deployButton.h + 8f) {
                GameUiPrimitives.drawFittedLeftText(
                    batch, sprites.font, layout,
                    "${spec.abbrev} ${t.name}",
                    panelX + 28f, ry, panelW * 0.45f, 0.56f, GameUiPalette.TEXT_PRIMARY,
                )
                GameUiPrimitives.drawFittedRightText(
                    batch, sprites.font, layout,
                    "RNG ${spec.effectiveRange.toInt()}  SPR ${spec.spreadHalfAngleDeg}d",
                    panelX + panelW - 28f, ry, panelW * 0.45f, 0.46f, GameUiPalette.ACCENT_SUCCESS,
                )
            }
            shown++
            if (shown >= 6) break
        }

        GameUiPrimitives.drawFittedCenteredText(
            batch, sprites.font, layout,
            "DEPLOY SQUAD",
            deployButton.centerX, deployButton.centerY, deployButton.w - 16f, 0.68f, Color.valueOf("0B1020"),
        )
        batch.end()
    }
}
