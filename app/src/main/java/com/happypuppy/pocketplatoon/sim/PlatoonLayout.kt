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
 * All interactive buttons enforce >= 48 u touch targets and safe bezel margins.
 */
class PlatoonLayout {
    var worldW: Float = BASE_WORLD_W
        private set
    var worldH: Float = BASE_WORLD_H
        private set
    var safeTopInset: Float = 0f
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

    fun recompute(worldW: Float, worldH: Float, safeTopInset: Float, leftHanded: Boolean) {
        this.worldW = worldW
        this.worldH = worldH
        this.safeTopInset = safeTopInset.coerceIn(0f, 36f)
        this.leftHanded = leftHanded

        val hudY = worldH - this.safeTopInset - HUD_HEIGHT
        hudBar = SimRect(0f, hudY, worldW, HUD_HEIGHT)
        pauseButton = SimRect(worldW - 60f, hudY + 3f, 52f, 48f)

        val railX = if (leftHanded) worldW - 68f else 12f
        val topRailY = (hudY - 60f).coerceAtLeast(220f)
        fireteamAll = SimRect(railX, topRailY, 56f, 48f)
        fireteamAlpha = SimRect(railX, topRailY - 56f, 56f, 48f)
        fireteamBravo = SimRect(railX, topRailY - 112f, 56f, 48f)
        fireteamCharlie = SimRect(railX, topRailY - 168f, 56f, 48f)
        splitButton = SimRect(railX, topRailY - 224f, 56f, 48f)

        val stickY = SAFE_MARGIN + STICK_RADIUS + 4f
        val leftStickX = SAFE_MARGIN + STICK_RADIUS + 14f
        val rightStickX = worldW - SAFE_MARGIN - STICK_RADIUS - 14f

        if (leftHanded) {
            aimStick = StickZone(leftStickX, stickY, STICK_RADIUS, 0.12f)
            moveStick = StickZone(rightStickX, stickY, STICK_RADIUS, 0.12f)
            grenadeButton = SimRect(leftStickX + STICK_RADIUS + 18f, SAFE_MARGIN + 6f, 56f, 56f)
            heavyButton = SimRect(leftStickX + STICK_RADIUS + 82f, SAFE_MARGIN + 6f, 56f, 56f)
            cycleButton = SimRect(leftStickX + STICK_RADIUS + 82f, SAFE_MARGIN + 70f, 56f, 48f)
            boardExitButton = SimRect(leftStickX + STICK_RADIUS + 18f, SAFE_MARGIN + 70f, 56f, 56f)
        } else {
            moveStick = StickZone(leftStickX, stickY, STICK_RADIUS, 0.12f)
            aimStick = StickZone(rightStickX, stickY, STICK_RADIUS, 0.12f)
            grenadeButton = SimRect(rightStickX - STICK_RADIUS - 74f, SAFE_MARGIN + 6f, 56f, 56f)
            heavyButton = SimRect(rightStickX - STICK_RADIUS - 138f, SAFE_MARGIN + 6f, 56f, 56f)
            cycleButton = SimRect(rightStickX - STICK_RADIUS - 138f, SAFE_MARGIN + 70f, 56f, 48f)
            boardExitButton = SimRect(rightStickX - STICK_RADIUS - 74f, SAFE_MARGIN + 70f, 56f, 56f)
        }
    }

    fun gameplayAreaBottom(): Float = 0f
    fun gameplayAreaTop(): Float = hudBar.y

    companion object {
        const val BASE_WORLD_W = 960f
        const val BASE_WORLD_H = 540f
        const val HUD_HEIGHT = 54f
        const val STICK_RADIUS = 58f
        const val SAFE_MARGIN = 18f
        const val MIN_TOUCH_TARGET = 48f
    }
}
