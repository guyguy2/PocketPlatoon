package com.happypuppy.pocketplatoon.sim

data class SimRect(
    val x: Float = 0f,
    val y: Float = 0f,
    val w: Float = 0f,
    val h: Float = 0f,
) {
    fun contains(px: Float, py: Float): Boolean =
        px >= x && px <= x + w && py >= y && py <= y + h

    val centerX: Float get() = x + w * 0.5f
    val centerY: Float get() = y + h * 0.5f
}

data class StickZone(
    val centerX: Float,
    val centerY: Float,
    val radius: Float,
    val deadzoneRatio: Float = 0.12f,
) {
    fun contains(px: Float, py: Float): Boolean =
        distSq(px, py, centerX, centerY) <= (radius + 16f) * (radius + 16f)
}

/**
 * Pure-Kotlin layout calculator for 960x540 Y-up virtual coordinates under ExtendViewport.
 * All interactive buttons enforce >= 64 u touch targets (>= 48 dp on 411 dp landscape height)
 * and respect all four display cutout / gesture safe-area insets.
 */
class PlatoonLayout {
    var worldW: Float = BASE_WORLD_W
        private set
    var worldH: Float = BASE_WORLD_H
        private set
    var safeTopInset: Float = 0f
        private set
    var safeBottomInset: Float = 0f
        private set
    var safeLeftInset: Float = 0f
        private set
    var safeRightInset: Float = 0f
        private set
    var leftHanded: Boolean = false
        private set

    var hudBar: SimRect = SimRect()
        private set
    var pauseButton: SimRect = SimRect()
        private set

    var fireteamAll: SimRect = SimRect()
        private set
    var fireteamAlpha: SimRect = SimRect()
        private set
    var fireteamBravo: SimRect = SimRect()
        private set
    var fireteamCharlie: SimRect = SimRect()
        private set
    var splitButton: SimRect = SimRect()
        private set

    var moveStick: StickZone = StickZone(92f, 88f, STICK_RADIUS)
        private set
    var aimStick: StickZone = StickZone(868f, 88f, STICK_RADIUS)
        private set

    var grenadeButton: SimRect = SimRect()
        private set
    var heavyButton: SimRect = SimRect()
        private set
    var cycleButton: SimRect = SimRect()
        private set
    var boardExitButton: SimRect = SimRect()
        private set

    init {
        recompute(BASE_WORLD_W, BASE_WORLD_H, 0f, false)
    }

    fun recompute(
        worldW: Float,
        worldH: Float,
        safeTopInset: Float,
        leftHanded: Boolean,
        safeBottomInset: Float = 0f,
        safeLeftInset: Float = 0f,
        safeRightInset: Float = 0f,
    ) {
        this.worldW = worldW
        this.worldH = worldH
        this.safeTopInset = safeTopInset.coerceIn(0f, MAX_SAFE_INSET)
        this.safeBottomInset = safeBottomInset.coerceIn(0f, MAX_SAFE_INSET)
        this.safeLeftInset = safeLeftInset.coerceIn(0f, MAX_SIDE_INSET)
        this.safeRightInset = safeRightInset.coerceIn(0f, MAX_SIDE_INSET)
        this.leftHanded = leftHanded

        val safeL = this.safeLeftInset
        val safeR = this.safeRightInset
        val safeT = this.safeTopInset
        val safeB = this.safeBottomInset

        val hudY = worldH - safeT - HUD_HEIGHT
        hudBar = SimRect(0f, hudY, worldW, HUD_HEIGHT)
        pauseButton = SimRect(
            x = worldW - safeR - MIN_TOUCH_TARGET - EDGE_GAP,
            y = hudY,
            w = MIN_TOUCH_TARGET,
            h = MIN_TOUCH_TARGET,
        )

        // Two-column tactical fireteam deck (>= 64 u targets, fits cleanly above stick with all safe insets)
        val btn = MIN_TOUCH_TARGET
        val gap = BUTTON_GAP
        val railCol0X = if (leftHanded) worldW - safeR - EDGE_GAP - btn * 2f - gap else safeL + EDGE_GAP
        val railCol1X = railCol0X + btn + gap
        val stickY = safeB + STICK_EDGE_MARGIN + STICK_RADIUS
        val stickTopHit = stickY + STICK_RADIUS + 18f
        val railTopY = (hudY - gap - btn).coerceAtLeast(stickTopHit + (btn + gap) * 2f)

        fireteamAll = SimRect(railCol0X, railTopY, btn, btn)
        splitButton = SimRect(railCol1X, railTopY, btn, btn)
        fireteamAlpha = SimRect(railCol0X, railTopY - (btn + gap), btn, btn)
        fireteamBravo = SimRect(railCol1X, railTopY - (btn + gap), btn, btn)
        fireteamCharlie = SimRect(railCol0X, railTopY - (btn + gap) * 2f, btn, btn)

        val leftStickX = safeL + STICK_EDGE_MARGIN + STICK_RADIUS
        val rightStickX = worldW - safeR - STICK_EDGE_MARGIN - STICK_RADIUS
        val deckBottomY = safeB + EDGE_GAP

        if (leftHanded) {
            aimStick = StickZone(leftStickX, stickY, STICK_RADIUS, 0.12f)
            moveStick = StickZone(rightStickX, stickY, STICK_RADIUS, 0.12f)
            val deckX0 = leftStickX + STICK_RADIUS + 20f
            val deckX1 = deckX0 + btn + gap
            grenadeButton = SimRect(deckX0, deckBottomY, btn, btn)
            heavyButton = SimRect(deckX1, deckBottomY, btn, btn)
            boardExitButton = SimRect(deckX0, deckBottomY + btn + gap, btn, btn)
            cycleButton = SimRect(deckX1, deckBottomY + btn + gap, btn, btn)
        } else {
            moveStick = StickZone(leftStickX, stickY, STICK_RADIUS, 0.12f)
            aimStick = StickZone(rightStickX, stickY, STICK_RADIUS, 0.12f)
            val deckX1 = rightStickX - STICK_RADIUS - 20f - btn
            val deckX0 = deckX1 - btn - gap
            heavyButton = SimRect(deckX0, deckBottomY, btn, btn)
            grenadeButton = SimRect(deckX1, deckBottomY, btn, btn)
            cycleButton = SimRect(deckX0, deckBottomY + btn + gap, btn, btn)
            boardExitButton = SimRect(deckX1, deckBottomY + btn + gap, btn, btn)
        }
    }

    fun gameplayAreaBottom(): Float = safeBottomInset
    fun gameplayAreaTop(): Float = hudBar.y

    companion object {
        const val BASE_WORLD_W = 960f
        const val BASE_WORLD_H = 540f
        const val HUD_HEIGHT = 64f
        const val STICK_RADIUS = 56f
        const val SAFE_MARGIN = 18f
        const val STICK_EDGE_MARGIN = 18f
        const val EDGE_GAP = 8f
        const val BUTTON_GAP = 8f
        const val MAX_SAFE_INSET = 48f
        const val MAX_SIDE_INSET = 96f
        const val MIN_TOUCH_TARGET = 64f
        const val REFERENCE_LANDSCAPE_DP_HEIGHT = 411f
    }
}
