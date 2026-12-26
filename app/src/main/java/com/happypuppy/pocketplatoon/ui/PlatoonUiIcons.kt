package com.happypuppy.pocketplatoon.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Zero-allocation ShapeRenderer vector iconography for Pocket Platoon HUD,
 * title utility controls, modal close buttons, settings toggles, and menu actions.
 *
 * Caller must have an active ShapeRenderer.begin(ShapeType.Filled) pass.
 */
object PlatoonUiIcons {
    private const val DEG_TO_RAD = (PI / 180.0).toFloat()
    private const val ARC_STEPS = 72
    private const val INV_SQRT2 = 0.70710677f
    private const val SPLIT_UX = 0.6562f
    private const val SPLIT_UY = 0.7546f

    // Precomputed trig lookup tables (zero per-frame allocations)
    private val GEAR_COS = FloatArray(8) { i -> cos(i * 45.0 * PI / 180.0).toFloat() }
    private val GEAR_SIN = FloatArray(8) { i -> sin(i * 45.0 * PI / 180.0).toFloat() }
    private val UNIT_COS = FloatArray(ARC_STEPS + 1) { i -> cos(i * (360.0 / ARC_STEPS) * PI / 180.0).toFloat() }
    private val UNIT_SIN = FloatArray(ARC_STEPS + 1) { i -> sin(i * (360.0 / ARC_STEPS) * PI / 180.0).toFloat() }

    fun drawPauseIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        val barW = 5.4f * scale
        val barH = 19.0f * scale
        val gap = 6.0f * scale
        val corner = 1.8f * scale
        val bottomY = cy - barH * 0.5f
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - gap * 0.5f - barW, bottomY, barW, barH, corner, color)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx + gap * 0.5f, bottomY, barW, barH, corner, color)
    }

    fun drawCloseIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        shapes.color = color
        val d = 7.6f * scale
        val thick = 3.0f * scale
        drawThickLine(shapes, cx - d, cy - d, cx + d, cy + d, thick)
        drawThickLine(shapes, cx - d, cy + d, cx + d, cy - d, thick)
        shapes.circle(cx - d, cy - d, thick * 0.5f, 8)
        shapes.circle(cx + d, cy + d, thick * 0.5f, 8)
        shapes.circle(cx - d, cy + d, thick * 0.5f, 8)
        shapes.circle(cx + d, cy - d, thick * 0.5f, 8)
    }

    fun drawBackArrowIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        shapes.color = color
        val thick = 3.0f * scale
        val leftX = cx - 8.8f * scale
        val rightX = cx + 9.2f * scale
        drawThickLine(shapes, leftX + 1.8f * scale, cy, rightX, cy, thick)
        drawThickLine(shapes, leftX, cy, cx - 1.0f * scale, cy + 7.2f * scale, thick)
        drawThickLine(shapes, leftX, cy, cx - 1.0f * scale, cy - 7.2f * scale, thick)
        shapes.circle(leftX, cy, thick * 0.5f, 8)
        shapes.circle(rightX, cy, thick * 0.5f, 8)
        shapes.circle(cx - 1.0f * scale, cy + 7.2f * scale, thick * 0.5f, 8)
        shapes.circle(cx - 1.0f * scale, cy - 7.2f * scale, thick * 0.5f, 8)
    }

    fun drawHelpIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.circle(cx, cy, 12.2f * scale, 24)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 9.8f * scale, 22)

        shapes.color = color
        drawArcStrokeLut(shapes, cx, cy + 2.8f * scale, 2.3f * scale, 4.9f * scale, startDeg = -45f, sweepDeg = 220f, steps = 14)
        drawThickLine(shapes, cx + 2.5f * scale, cy + 0.3f * scale, cx, cy - 1.7f * scale, 2.5f * scale)
        shapes.rect(cx - 1.35f * scale, cy - 4.4f * scale, 2.7f * scale, 3.0f * scale)
        shapes.circle(cx, cy - 6.8f * scale, 1.55f * scale, 12)
    }

    fun drawSettingsGearIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val innerR = 7.4f * scale
        val outerR = 12.6f * scale
        val halfW = 2.4f * scale
        for (i in 0 until 8) {
            val ux = GEAR_COS[i]
            val uy = GEAR_SIN[i]
            val px = -uy * halfW
            val py = ux * halfW
            val x1 = cx + ux * innerR
            val y1 = cy + uy * innerR
            val x2 = cx + ux * outerR
            val y2 = cy + uy * outerR
            drawQuad(
                shapes,
                x1 - px, y1 - py,
                x1 + px, y1 + py,
                x2 + px * 0.82f, y2 + py * 0.82f,
                x2 - px * 0.82f, y2 - py * 0.82f,
            )
        }
        shapes.circle(cx, cy, 9.2f * scale, 22)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 4.3f * scale, 16)
    }

    fun drawInfoIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.circle(cx, cy, 12.2f * scale, 24)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 9.8f * scale, 22)

        shapes.color = color
        shapes.circle(cx, cy + 5.2f * scale, 1.85f * scale, 12)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 1.65f * scale,
            cy - 6.6f * scale,
            3.3f * scale,
            8.8f * scale,
            1.4f * scale,
            color,
        )
    }

    fun drawRestartIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        val rMid = 9.8f * scale
        val halfThick = 2.0f * scale
        shapes.color = color
        drawArcStrokeLut(shapes, cx, cy, rMid - halfThick, rMid + halfThick, startDeg = 50f, sweepDeg = 290f, steps = 22)
        drawClockwiseArrowhead(shapes, cx, cy, rMid, angleDeg = 50f, tipLen = 6.8f * scale, backLen = 1.6f * scale, barbHalfW = 5.6f * scale)
    }

    fun drawHomeIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.triangle(
            cx - 13.0f * scale, cy + 0.5f * scale,
            cx + 13.0f * scale, cy + 0.5f * scale,
            cx, cy + 11.8f * scale,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 9.2f * scale,
            cy - 10.8f * scale,
            18.4f * scale,
            12.4f * scale,
            2.0f * scale,
            color,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 3.0f * scale,
            cy - 11.0f * scale,
            6.0f * scale,
            7.6f * scale,
            1.4f * scale,
            bgCutout,
        )
    }

    fun drawSpeakerIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, muted: Boolean, scale: Float = 1f) {
        shapes.color = color
        shapes.rect(cx - 8.5f * scale, cy - 3.6f * scale, 4.2f * scale, 7.2f * scale)
        drawQuad(
            shapes,
            cx - 4.6f * scale, cy - 3.6f * scale,
            cx + 1.0f * scale, cy - 8.2f * scale,
            cx + 1.0f * scale, cy + 8.2f * scale,
            cx - 4.6f * scale, cy + 3.6f * scale,
        )
        if (!muted) {
            drawArcStrokeLut(shapes, cx + 1.6f * scale, cy, 3.2f * scale, 5.0f * scale, startDeg = -48f, sweepDeg = 96f, steps = 8)
            drawArcStrokeLut(shapes, cx + 1.6f * scale, cy, 6.8f * scale, 8.6f * scale, startDeg = -52f, sweepDeg = 104f, steps = 10)
        } else {
            drawThickLine(shapes, cx + 3.4f * scale, cy - 4.2f * scale, cx + 9.6f * scale, cy + 4.2f * scale, 2.3f * scale)
            drawThickLine(shapes, cx + 3.4f * scale, cy + 4.2f * scale, cx + 9.6f * scale, cy - 4.2f * scale, 2.3f * scale)
        }
    }

    fun drawMusicIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, muted: Boolean, scale: Float = 1f) {
        shapes.color = color
        shapes.circle(cx - 5.2f * scale, cy - 5.2f * scale, 3.0f * scale, 12)
        shapes.circle(cx + 4.4f * scale, cy - 3.8f * scale, 3.0f * scale, 12)
        shapes.rect(cx - 3.2f * scale, cy - 5.2f * scale, 2.2f * scale, 12.2f * scale)
        shapes.rect(cx + 6.4f * scale, cy - 3.8f * scale, 2.2f * scale, 12.6f * scale)
        drawQuad(
            shapes,
            cx - 3.2f * scale, cy + 7.0f * scale,
            cx + 8.6f * scale, cy + 9.2f * scale,
            cx + 8.6f * scale, cy + 6.4f * scale,
            cx - 3.2f * scale, cy + 4.2f * scale,
        )
        if (muted) {
            drawThickLine(shapes, cx - 9.0f * scale, cy - 8.0f * scale, cx + 9.0f * scale, cy + 8.5f * scale, 2.5f * scale)
        }
    }

    fun drawHapticsIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        muted: Boolean,
        scale: Float = 1f,
    ) {
        shapes.color = color
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - 4.6f * scale, cy - 8.2f * scale, 9.2f * scale, 16.4f * scale, 2.0f * scale, color)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - 3.0f * scale, cy - 5.4f * scale, 6.0f * scale, 10.8f * scale, 1.0f * scale, bgCutout)
        shapes.color = color
        if (!muted) {
            shapes.rect(cx - 7.8f * scale, cy - 5.2f * scale, 1.8f * scale, 10.4f * scale)
            shapes.rect(cx + 6.0f * scale, cy - 5.2f * scale, 1.8f * scale, 10.4f * scale)
            shapes.rect(cx - 10.6f * scale, cy - 2.8f * scale, 1.6f * scale, 5.6f * scale)
            shapes.rect(cx + 9.0f * scale, cy - 2.8f * scale, 1.6f * scale, 5.6f * scale)
        } else {
            drawThickLine(shapes, cx - 9.0f * scale, cy - 8.0f * scale, cx + 9.0f * scale, cy + 8.0f * scale, 2.5f * scale)
        }
    }

    fun drawMotionIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, reduced: Boolean, scale: Float = 1f) {
        shapes.color = color
        val r = 5.4f * scale
        shapes.triangle(cx + 3.0f * scale, cy + r, cx + 3.0f * scale + r, cy, cx + 3.0f * scale, cy - r)
        shapes.triangle(cx + 3.0f * scale, cy + r, cx + 3.0f * scale - r, cy, cx + 3.0f * scale, cy - r)
        if (!reduced) {
            shapes.rect(cx - 9.4f * scale, cy + 3.2f * scale, 6.6f * scale, 2.0f * scale)
            shapes.rect(cx - 10.8f * scale, cy - 1.0f * scale, 7.6f * scale, 2.0f * scale)
            shapes.rect(cx - 8.4f * scale, cy - 5.2f * scale, 5.6f * scale, 2.0f * scale)
        } else {
            shapes.rect(cx - 9.2f * scale, cy - 1.0f * scale, 5.8f * scale, 2.0f * scale)
        }
    }

    fun drawGrenadeIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        val s = scale
        // Main pineapple body
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 7.8f * s,
            cy - 10.6f * s,
            15.6f * s,
            16.2f * s,
            6.2f * s,
            color,
        )
        // Subtle frag segmentation grooves
        shapes.color = bgCutout
        shapes.rect(cx - 7.6f * s, cy - 5.4f * s, 15.2f * s, 1.5f * s)
        shapes.rect(cx - 7.6f * s, cy - 0.6f * s, 15.2f * s, 1.5f * s)
        shapes.rect(cx - 0.75f * s, cy - 10.0f * s, 1.5f * s, 15.0f * s)

        // Neck collar and fuze cap
        shapes.color = color
        shapes.rect(cx - 3.6f * s, cy + 5.2f * s, 7.2f * s, 3.6f * s)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 4.8f * s,
            cy + 8.4f * s,
            9.6f * s,
            3.0f * s,
            1.2f * s,
            color,
        )
        // Side safety lever (spoon)
        shapes.color = color
        drawThickLine(shapes, cx + 4.2f * s, cy + 9.8f * s, cx + 8.8f * s, cy + 6.4f * s, 2.2f * s)
        drawThickLine(shapes, cx + 8.8f * s, cy + 6.4f * s, cx + 10.0f * s, cy - 2.2f * s, 2.2f * s)
        shapes.circle(cx + 8.8f * s, cy + 6.4f * s, 1.1f * s, 8)
        shapes.circle(cx + 10.0f * s, cy - 2.2f * s, 1.1f * s, 8)

        // Pull ring on upper left
        shapes.circle(cx - 7.8f * s, cy + 7.8f * s, 3.3f * s, 14)
        shapes.color = bgCutout
        shapes.circle(cx - 7.8f * s, cy + 7.8f * s, 1.6f * s, 10)
    }

    fun drawRocketIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        drawOrientedRocketBody(shapes, cx, cy, color, bgCutout, scale)
    }

    fun drawHomingMissileIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        val s = scale
        drawOrientedRocketBody(shapes, cx, cy, color, bgCutout, s * 0.72f)
        // Four corner lock-on reticle brackets distinguishing guided homing missiles
        shapes.color = color
        val edge = 12.2f * s
        val arm = 4.8f * s
        val thick = 2.0f * s
        val half = thick * 0.5f
        // Top-left
        shapes.rect(cx - edge, cy + edge - thick, arm, thick)
        shapes.rect(cx - edge, cy + edge - arm, thick, arm)
        // Top-right
        shapes.rect(cx + edge - arm, cy + edge - thick, arm, thick)
        shapes.rect(cx + edge - thick, cy + edge - arm, thick, arm)
        // Bottom-left
        shapes.rect(cx - edge, cy - edge, arm, thick)
        shapes.rect(cx - edge, cy - edge, thick, arm)
        // Bottom-right
        shapes.rect(cx + edge - arm, cy - edge, arm, thick)
        shapes.rect(cx + edge - thick, cy - edge, thick, arm)
        // Subtle nose lock pip above-right corner center
        shapes.circle(cx + edge - half, cy + edge - half, 0.9f * s, 8)
    }

    fun drawEmpPulseIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        val s = scale
        shapes.color = color
        // Central lightning bolt
        shapes.triangle(
            cx + 2.2f * s, cy + 11.4f * s,
            cx - 4.8f * s, cy + 0.2f * s,
            cx + 0.8f * s, cy + 0.2f * s,
        )
        shapes.triangle(
            cx - 2.2f * s, cy - 11.4f * s,
            cx + 4.8f * s, cy - 0.2f * s,
            cx - 0.8f * s, cy - 0.2f * s,
        )
        shapes.rect(cx - 1.2f * s, cy - 1.0f * s, 2.4f * s, 2.0f * s)

        // Concentric left & right EMP shockwave arcs via precomputed LUT
        drawArcStrokeLut(shapes, cx, cy, 6.4f * s, 8.3f * s, startDeg = 135f, sweepDeg = 90f, steps = 10)
        drawArcStrokeLut(shapes, cx, cy, 10.4f * s, 12.3f * s, startDeg = 140f, sweepDeg = 80f, steps = 10)
        drawArcStrokeLut(shapes, cx, cy, 6.4f * s, 8.3f * s, startDeg = -45f, sweepDeg = 90f, steps = 10)
        drawArcStrokeLut(shapes, cx, cy, 10.4f * s, 12.3f * s, startDeg = -40f, sweepDeg = 80f, steps = 10)
    }

    fun drawAirstrikeIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        val s = scale
        shapes.color = color
        // Jet fuselage pointing up
        shapes.triangle(
            cx, cy + 13.0f * s,
            cx - 2.4f * s, cy + 6.4f * s,
            cx + 2.4f * s, cy + 6.4f * s,
        )
        shapes.rect(cx - 2.4f * s, cy - 5.2f * s, 4.8f * s, 11.8f * s)
        // Swept delta wings
        shapes.triangle(
            cx - 2.0f * s, cy + 5.6f * s,
            cx - 12.6f * s, cy - 2.0f * s,
            cx - 2.0f * s, cy - 1.4f * s,
        )
        shapes.triangle(
            cx + 2.0f * s, cy + 5.6f * s,
            cx + 12.6f * s, cy - 2.0f * s,
            cx + 2.0f * s, cy - 1.4f * s,
        )
        // Tail stabilizers
        shapes.triangle(
            cx - 1.6f * s, cy - 2.8f * s,
            cx - 6.2f * s, cy - 6.4f * s,
            cx - 1.6f * s, cy - 5.8f * s,
        )
        shapes.triangle(
            cx + 1.6f * s, cy - 2.8f * s,
            cx + 6.2f * s, cy - 6.4f * s,
            cx + 1.6f * s, cy - 5.8f * s,
        )
        // Three falling ordnance pods below the jet
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - 7.6f * s, cy - 11.6f * s, 3.0f * s, 4.6f * s, 1.4f * s, color)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - 1.5f * s, cy - 12.6f * s, 3.0f * s, 4.8f * s, 1.4f * s, color)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx + 4.6f * s, cy - 11.6f * s, 3.0f * s, 4.6f * s, 1.4f * s, color)
    }

    fun drawSwapArrowsIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        val s = scale
        shapes.color = color
        val shaftThick = 3.0f * s
        val topY = cy + 5.0f * s
        val botY = cy - 5.0f * s
        // Top arrow pointing right
        drawThickLine(shapes, cx - 10.2f * s, topY, cx + 5.2f * s, topY, shaftThick)
        shapes.circle(cx - 10.2f * s, topY, shaftThick * 0.5f, 8)
        drawArrowhead(shapes, cx + 11.4f * s, topY, 1f, 0f, 6.8f * s, 5.2f * s)
        // Bottom arrow pointing left
        drawThickLine(shapes, cx + 10.2f * s, botY, cx - 5.2f * s, botY, shaftThick)
        shapes.circle(cx + 10.2f * s, botY, shaftThick * 0.5f, 8)
        drawArrowhead(shapes, cx - 11.4f * s, botY, -1f, 0f, 6.8f * s, 5.2f * s)
    }

    fun drawBoardVehicleIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        val s = scale
        // Tactical jeep silhouette on the right
        drawVehicleGlyph(shapes, cx + 5.4f * s, cy, color, bgCutout, s)
        // Inward arrow entering from the left
        shapes.color = color
        val arrowY = cy - 0.6f * s
        drawThickLine(shapes, cx - 12.6f * s, arrowY, cx - 6.6f * s, arrowY, 2.8f * s)
        shapes.circle(cx - 12.6f * s, arrowY, 1.4f * s, 8)
        drawArrowhead(shapes, cx - 2.0f * s, arrowY, 1f, 0f, 5.4f * s, 4.4f * s)
    }

    fun drawExitVehicleIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        val s = scale
        // Tactical jeep silhouette on the left
        drawVehicleGlyph(shapes, cx - 5.4f * s, cy, color, bgCutout, s)
        // Outward arrow exiting to the right
        shapes.color = color
        val arrowY = cy - 0.6f * s
        drawThickLine(shapes, cx + 2.4f * s, arrowY, cx + 8.0f * s, arrowY, 2.8f * s)
        shapes.circle(cx + 2.4f * s, arrowY, 1.4f * s, 8)
        drawArrowhead(shapes, cx + 12.8f * s, arrowY, 1f, 0f, 5.4f * s, 4.4f * s)
    }

    fun drawSplitSquadIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        val s = scale
        shapes.color = color
        val thick = 3.0f * s
        val jx = cx
        val jy = cy - 1.6f * s
        // Single stem rising from bottom
        drawThickLine(shapes, jx, cy - 10.6f * s, jx, jy, thick)
        shapes.circle(jx, cy - 10.6f * s, thick * 0.5f, 8)
        shapes.circle(jx, jy, thick * 0.55f, 10)
        // Diverging upper branches
        val leftEndX = jx - SPLIT_UX * 8.4f * s
        val leftEndY = jy + SPLIT_UY * 8.4f * s
        val rightEndX = jx + SPLIT_UX * 8.4f * s
        val rightEndY = jy + SPLIT_UY * 8.4f * s
        drawThickLine(shapes, jx, jy, leftEndX, leftEndY, thick)
        drawThickLine(shapes, jx, jy, rightEndX, rightEndY, thick)
        drawArrowhead(shapes, jx - SPLIT_UX * 13.0f * s, jy + SPLIT_UY * 13.0f * s, -SPLIT_UX, SPLIT_UY, 5.8f * s, 4.6f * s)
        drawArrowhead(shapes, jx + SPLIT_UX * 13.0f * s, jy + SPLIT_UY * 13.0f * s, SPLIT_UX, SPLIT_UY, 5.8f * s, 4.6f * s)
    }

    fun drawJoinSquadIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        val s = scale
        shapes.color = color
        val thick = 3.0f * s
        val jx = cx
        val jy = cy - 0.8f * s
        // Converging upper branches
        val leftStartX = jx - SPLIT_UX * 12.6f * s
        val leftStartY = jy + SPLIT_UY * 12.6f * s
        val rightStartX = jx + SPLIT_UX * 12.6f * s
        val rightStartY = jy + SPLIT_UY * 12.6f * s
        drawThickLine(shapes, leftStartX, leftStartY, jx, jy, thick)
        drawThickLine(shapes, rightStartX, rightStartY, jx, jy, thick)
        shapes.circle(leftStartX, leftStartY, thick * 0.5f, 8)
        shapes.circle(rightStartX, rightStartY, thick * 0.5f, 8)
        shapes.circle(jx, jy, thick * 0.55f, 10)
        // Merged downward stem and arrowhead
        drawThickLine(shapes, jx, jy, jx, cy - 6.0f * s, thick)
        drawArrowhead(shapes, jx, cy - 11.4f * s, 0f, -1f, 6.2f * s, 5.0f * s)
    }

    private fun drawOrientedRocketBody(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        s: Float,
    ) {
        shapes.color = color
        // Nosecone pointing up-right
        shapes.triangle(
            cx + 13.2f * s * INV_SQRT2, cy + 13.2f * s * INV_SQRT2,
            cx + (4.2f - 4.4f) * s * INV_SQRT2, cy + (4.2f + 4.4f) * s * INV_SQRT2,
            cx + (4.2f + 4.4f) * s * INV_SQRT2, cy + (4.2f - 4.4f) * s * INV_SQRT2,
        )
        // Cylindrical body
        drawQuad(
            shapes,
            cx + (4.6f - 3.8f) * s * INV_SQRT2, cy + (4.6f + 3.8f) * s * INV_SQRT2,
            cx + (4.6f + 3.8f) * s * INV_SQRT2, cy + (4.6f - 3.8f) * s * INV_SQRT2,
            cx + (-7.8f + 3.8f) * s * INV_SQRT2, cy + (-7.8f - 3.8f) * s * INV_SQRT2,
            cx + (-7.8f - 3.8f) * s * INV_SQRT2, cy + (-7.8f + 3.8f) * s * INV_SQRT2,
        )
        // Warhead collar groove cutout
        shapes.color = bgCutout
        drawQuad(
            shapes,
            cx + (3.1f - 3.9f) * s * INV_SQRT2, cy + (3.1f + 3.9f) * s * INV_SQRT2,
            cx + (3.1f + 3.9f) * s * INV_SQRT2, cy + (3.1f - 3.9f) * s * INV_SQRT2,
            cx + (1.4f + 3.9f) * s * INV_SQRT2, cy + (1.4f - 3.9f) * s * INV_SQRT2,
            cx + (1.4f - 3.9f) * s * INV_SQRT2, cy + (1.4f + 3.9f) * s * INV_SQRT2,
        )
        // Stabilizer fins & rear plume flare
        shapes.color = color
        shapes.triangle(
            cx + (-2.8f - 3.6f) * s * INV_SQRT2, cy + (-2.8f + 3.6f) * s * INV_SQRT2,
            cx + (-9.4f - 8.2f) * s * INV_SQRT2, cy + (-9.4f + 8.2f) * s * INV_SQRT2,
            cx + (-8.2f - 2.4f) * s * INV_SQRT2, cy + (-8.2f + 2.4f) * s * INV_SQRT2,
        )
        shapes.triangle(
            cx + (-2.8f + 3.6f) * s * INV_SQRT2, cy + (-2.8f - 3.6f) * s * INV_SQRT2,
            cx + (-9.4f + 8.2f) * s * INV_SQRT2, cy + (-9.4f - 8.2f) * s * INV_SQRT2,
            cx + (-8.2f + 2.4f) * s * INV_SQRT2, cy + (-8.2f - 2.4f) * s * INV_SQRT2,
        )
        shapes.triangle(
            cx + (-8.6f - 2.6f) * s * INV_SQRT2, cy + (-8.6f + 2.6f) * s * INV_SQRT2,
            cx + (-8.6f + 2.6f) * s * INV_SQRT2, cy + (-8.6f - 2.6f) * s * INV_SQRT2,
            cx - 13.8f * s * INV_SQRT2, cy - 13.8f * s * INV_SQRT2,
        )
    }

    private fun drawVehicleGlyph(
        shapes: ShapeRenderer,
        vx: Float,
        vy: Float,
        color: Color,
        bgCutout: Color,
        s: Float,
    ) {
        // Lower chassis body
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            vx - 6.8f * s,
            vy - 5.2f * s,
            13.6f * s,
            8.0f * s,
            2.0f * s,
            color,
        )
        // Cab roof
        shapes.color = color
        drawQuad(
            shapes,
            vx - 4.4f * s, vy + 2.6f * s,
            vx + 4.8f * s, vy + 2.6f * s,
            vx + 3.6f * s, vy + 8.2f * s,
            vx - 3.2f * s, vy + 8.2f * s,
        )
        // Windshield cutout
        shapes.color = bgCutout
        drawQuad(
            shapes,
            vx - 2.8f * s, vy + 3.4f * s,
            vx + 3.1f * s, vy + 3.4f * s,
            vx + 2.2f * s, vy + 6.8f * s,
            vx - 1.9f * s, vy + 6.8f * s,
        )
        // Wheels with hub cutouts
        shapes.color = color
        shapes.circle(vx - 3.6f * s, vy - 6.2f * s, 3.0f * s, 12)
        shapes.circle(vx + 3.6f * s, vy - 6.2f * s, 3.0f * s, 12)
        shapes.color = bgCutout
        shapes.circle(vx - 3.6f * s, vy - 6.2f * s, 1.3f * s, 8)
        shapes.circle(vx + 3.6f * s, vy - 6.2f * s, 1.3f * s, 8)
    }

    private fun drawArrowhead(
        shapes: ShapeRenderer,
        tipX: Float,
        tipY: Float,
        dirX: Float,
        dirY: Float,
        length: Float,
        halfWidth: Float,
    ) {
        val bx = tipX - dirX * length
        val by = tipY - dirY * length
        val px = -dirY * halfWidth
        val py = dirX * halfWidth
        shapes.triangle(tipX, tipY, bx + px, by + py, bx - px, by - py)
    }

    private fun sampleLutCos(deg: Float): Float {
        var wrapped = deg % 360f
        if (wrapped < 0f) wrapped += 360f
        val idx = ((wrapped / 360f) * ARC_STEPS).toInt().coerceIn(0, ARC_STEPS)
        return UNIT_COS[idx]
    }

    private fun sampleLutSin(deg: Float): Float {
        var wrapped = deg % 360f
        if (wrapped < 0f) wrapped += 360f
        val idx = ((wrapped / 360f) * ARC_STEPS).toInt().coerceIn(0, ARC_STEPS)
        return UNIT_SIN[idx]
    }

    private fun drawArcStrokeLut(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        rIn: Float,
        rOut: Float,
        startDeg: Float,
        sweepDeg: Float,
        steps: Int,
    ) {
        val step = sweepDeg / steps
        var prevCos = sampleLutCos(startDeg)
        var prevSin = sampleLutSin(startDeg)
        for (i in 1..steps) {
            val deg = startDeg + step * i
            val nextCos = sampleLutCos(deg)
            val nextSin = sampleLutSin(deg)
            drawQuad(
                shapes,
                cx + prevCos * rIn, cy + prevSin * rIn,
                cx + prevCos * rOut, cy + prevSin * rOut,
                cx + nextCos * rOut, cy + nextSin * rOut,
                cx + nextCos * rIn, cy + nextSin * rIn,
            )
            prevCos = nextCos
            prevSin = nextSin
        }
    }

    private fun drawClockwiseArrowhead(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        rMid: Float,
        angleDeg: Float,
        tipLen: Float,
        backLen: Float,
        barbHalfW: Float,
    ) {
        val rad = angleDeg * DEG_TO_RAD
        val ux = cos(rad)
        val uy = sin(rad)
        val tx = uy
        val ty = -ux
        val ax = cx + ux * rMid
        val ay = cy + uy * rMid
        shapes.triangle(
            ax + tx * tipLen, ay + ty * tipLen,
            ax - tx * backLen + ux * barbHalfW, ay - ty * backLen + uy * barbHalfW,
            ax - tx * backLen - ux * barbHalfW, ay - ty * backLen - uy * barbHalfW,
        )
    }

    private fun drawThickLine(shapes: ShapeRenderer, x1: Float, y1: Float, x2: Float, y2: Float, thickness: Float) {
        val dx = x2 - x1
        val dy = y2 - y1
        val len = sqrt(dx * dx + dy * dy)
        if (len < 1e-4f) return
        val nx = -dy / len * (thickness * 0.5f)
        val ny = dx / len * (thickness * 0.5f)
        drawQuad(
            shapes,
            x1 - nx, y1 - ny,
            x1 + nx, y1 + ny,
            x2 + nx, y2 + ny,
            x2 - nx, y2 - ny,
        )
    }

    private fun drawQuad(
        shapes: ShapeRenderer,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        x4: Float, y4: Float,
    ) {
        shapes.triangle(x1, y1, x2, y2, x3, y3)
        shapes.triangle(x1, y1, x3, y3, x4, y4)
    }
}
