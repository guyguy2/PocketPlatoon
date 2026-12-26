package com.happypuppy.pocketplatoon.ui

import com.happypuppy.pocketplatoon.sim.PlatoonLayout
import com.happypuppy.pocketplatoon.sim.SimRect

/**
 * Pure-Kotlin registry of Pocket Platoon icon controls per common_ui/STANDARDS.md Section 2.4.
 * Zero android.* or com.badlogic.gdx.* imports so JVM unit tests verify touch targets, gaps,
 * non-overlap, modal close clearance, and contentDescriptions deterministically.
 */
enum class PlatoonControlTier {
    ICON_ONLY,
    ICON_AND_LABEL,
}

enum class PlatoonControlGroup {
    HUD,
    TITLE,
    MEMORIAL_HILL,
    PAUSE,
    END_MODAL,
    SETTINGS,
    HOW_TO_PLAY,
    ABOUT,
}

data class PlatoonIconControlSpec(
    val id: String,
    val contentDescription: String,
    val tier: PlatoonControlTier,
    val group: PlatoonControlGroup,
    val minWidth: Float = PlatoonUiControls.MIN_TOUCH_TARGET,
    val minHeight: Float = PlatoonUiControls.MIN_TOUCH_TARGET,
)

object PlatoonUiControls {
    const val MIN_TOUCH_TARGET = PlatoonLayout.MIN_TOUCH_TARGET
    const val MIN_GAP = 8f
    const val CLOSE_X_SIZE = PlatoonLayout.MIN_TOUCH_TARGET
    const val ICON_INSET_X = 22f
    const val ICON_TEXT_SHIFT_X = 12f

    val ALL: List<PlatoonIconControlSpec> = listOf(
        PlatoonIconControlSpec("hud_pause", "Pause operation", PlatoonControlTier.ICON_ONLY, PlatoonControlGroup.HUD, MIN_TOUCH_TARGET, MIN_TOUCH_TARGET),
        PlatoonIconControlSpec("gameplay_grenade", "Throw grenade", PlatoonControlTier.ICON_ONLY, PlatoonControlGroup.HUD, MIN_TOUCH_TARGET, MIN_TOUCH_TARGET),
        PlatoonIconControlSpec("gameplay_heavy", "Fire heavy ordnance", PlatoonControlTier.ICON_ONLY, PlatoonControlGroup.HUD, MIN_TOUCH_TARGET, MIN_TOUCH_TARGET),
        PlatoonIconControlSpec("gameplay_cycle", "Cycle heavy ordnance", PlatoonControlTier.ICON_ONLY, PlatoonControlGroup.HUD, MIN_TOUCH_TARGET, MIN_TOUCH_TARGET),
        PlatoonIconControlSpec("gameplay_board_exit", "Board or exit vehicle", PlatoonControlTier.ICON_ONLY, PlatoonControlGroup.HUD, MIN_TOUCH_TARGET, MIN_TOUCH_TARGET),
        PlatoonIconControlSpec("gameplay_split_join", "Split or join squad", PlatoonControlTier.ICON_ONLY, PlatoonControlGroup.HUD, MIN_TOUCH_TARGET, MIN_TOUCH_TARGET),
        PlatoonIconControlSpec("title_how_to", "How to command", PlatoonControlTier.ICON_ONLY, PlatoonControlGroup.TITLE),
        PlatoonIconControlSpec("title_settings", "Open settings", PlatoonControlTier.ICON_ONLY, PlatoonControlGroup.TITLE),
        PlatoonIconControlSpec("title_about", "About Pocket Platoon", PlatoonControlTier.ICON_ONLY, PlatoonControlGroup.TITLE),
        PlatoonIconControlSpec("memorial_menu", "Return to main menu", PlatoonControlTier.ICON_ONLY, PlatoonControlGroup.MEMORIAL_HILL),
        PlatoonIconControlSpec("pause_restart", "Restart phase", PlatoonControlTier.ICON_AND_LABEL, PlatoonControlGroup.PAUSE),
        PlatoonIconControlSpec("pause_settings", "Open settings", PlatoonControlTier.ICON_AND_LABEL, PlatoonControlGroup.PAUSE),
        PlatoonIconControlSpec("pause_main_menu", "Main menu", PlatoonControlTier.ICON_AND_LABEL, PlatoonControlGroup.PAUSE),
        PlatoonIconControlSpec("end_main_menu", "Main menu", PlatoonControlTier.ICON_AND_LABEL, PlatoonControlGroup.END_MODAL),
        PlatoonIconControlSpec("settings_close_x", "Close settings", PlatoonControlTier.ICON_ONLY, PlatoonControlGroup.SETTINGS),
        PlatoonIconControlSpec("settings_sound", "Toggle sound effects", PlatoonControlTier.ICON_AND_LABEL, PlatoonControlGroup.SETTINGS),
        PlatoonIconControlSpec("settings_music", "Cycle music mode", PlatoonControlTier.ICON_AND_LABEL, PlatoonControlGroup.SETTINGS),
        PlatoonIconControlSpec("settings_haptics", "Toggle haptics", PlatoonControlTier.ICON_AND_LABEL, PlatoonControlGroup.SETTINGS),
        PlatoonIconControlSpec("settings_reduced_motion", "Toggle reduced motion", PlatoonControlTier.ICON_AND_LABEL, PlatoonControlGroup.SETTINGS),
        PlatoonIconControlSpec("settings_about", "About Pocket Platoon", PlatoonControlTier.ICON_AND_LABEL, PlatoonControlGroup.SETTINGS),
        PlatoonIconControlSpec("how_to_close_x", "Close how to command", PlatoonControlTier.ICON_ONLY, PlatoonControlGroup.HOW_TO_PLAY),
        PlatoonIconControlSpec("how_to_back", "Back", PlatoonControlTier.ICON_AND_LABEL, PlatoonControlGroup.HOW_TO_PLAY),
        PlatoonIconControlSpec("about_close_x", "Close about", PlatoonControlTier.ICON_ONLY, PlatoonControlGroup.ABOUT),
    )

    fun modalCloseXRect(card: SimRect): SimRect = SimRect(
        x = card.x + card.w - 14f - CLOSE_X_SIZE,
        y = card.y + card.h - 12f - CLOSE_X_SIZE,
        w = CLOSE_X_SIZE,
        h = CLOSE_X_SIZE,
    )

    fun computeTitleCard(
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        safeLeft: Float = 0f,
        safeRight: Float = 0f,
        safeTop: Float = 0f,
        safeBottom: Float = 0f,
    ): SimRect = centeredCard(leftX, bottomY, worldW, worldH, 460f, 426f, safeLeft, safeRight, safeTop, safeBottom)

    fun computeTitleUtilityRects(
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        safeLeft: Float = 0f,
        safeRight: Float = 0f,
        safeTop: Float = 0f,
        safeBottom: Float = 0f,
    ): Triple<SimRect, SimRect, SimRect> {
        val card = computeTitleCard(leftX, bottomY, worldW, worldH, safeLeft, safeRight, safeTop, safeBottom)
        val subW = (card.w - 64f) / 3f
        val howTo = SimRect(card.x + 24f, card.y + 16f, subW, MIN_TOUCH_TARGET)
        val settings = SimRect(card.x + 32f + subW, card.y + 16f, subW, MIN_TOUCH_TARGET)
        val about = SimRect(card.x + 40f + subW * 2f, card.y + 16f, subW, MIN_TOUCH_TARGET)
        return Triple(howTo, settings, about)
    }

    fun computeSettingsCard(
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        safeLeft: Float = 0f,
        safeRight: Float = 0f,
        safeTop: Float = 0f,
        safeBottom: Float = 0f,
    ): SimRect = centeredCard(leftX, bottomY, worldW, worldH, 680f, 452f, safeLeft, safeRight, safeTop, safeBottom)

    fun computeHowToCard(
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        safeLeft: Float = 0f,
        safeRight: Float = 0f,
        safeTop: Float = 0f,
        safeBottom: Float = 0f,
    ): SimRect = centeredCard(leftX, bottomY, worldW, worldH, 680f, 436f, safeLeft, safeRight, safeTop, safeBottom)

    fun computeAboutCard(
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        safeLeft: Float = 0f,
        safeRight: Float = 0f,
        safeTop: Float = 0f,
        safeBottom: Float = 0f,
    ): SimRect = centeredCard(leftX, bottomY, worldW, worldH, 480f, 426f, safeLeft, safeRight, safeTop, safeBottom)

    fun centeredCard(
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        desiredW: Float,
        desiredH: Float,
        safeLeft: Float = 0f,
        safeRight: Float = 0f,
        safeTop: Float = 0f,
        safeBottom: Float = 0f,
    ): SimRect {
        val availW = (worldW - safeLeft - safeRight - 16f).coerceAtLeast(360f)
        val availH = (worldH - safeTop - safeBottom - 16f).coerceAtLeast(240f)
        val w = desiredW.coerceAtMost(availW)
        val h = desiredH.coerceAtMost(availH)
        val cx = leftX + safeLeft + (worldW - safeLeft - safeRight) * 0.5f
        val cy = bottomY + safeBottom + (worldH - safeTop - safeBottom) * 0.5f
        return SimRect(cx - w * 0.5f, cy - h * 0.5f, w, h)
    }

    fun hudPauseRect(
        worldW: Float,
        worldH: Float,
        safeTopInset: Float = 0f,
        leftHanded: Boolean = false,
        safeBottomInset: Float = 0f,
        safeLeftInset: Float = 0f,
        safeRightInset: Float = 0f,
    ): SimRect {
        val layout = PlatoonLayout()
        layout.recompute(worldW, worldH, safeTopInset, leftHanded, safeBottomInset, safeLeftInset, safeRightInset)
        return layout.pauseButton
    }

    fun gameplayActionRects(
        worldW: Float,
        worldH: Float,
        safeTopInset: Float = 0f,
        leftHanded: Boolean = false,
        safeBottomInset: Float = 0f,
        safeLeftInset: Float = 0f,
        safeRightInset: Float = 0f,
    ): Map<String, SimRect> {
        val layout = PlatoonLayout()
        layout.recompute(worldW, worldH, safeTopInset, leftHanded, safeBottomInset, safeLeftInset, safeRightInset)
        return linkedMapOf(
            "gameplay_grenade" to layout.grenadeButton,
            "gameplay_heavy" to layout.heavyButton,
            "gameplay_cycle" to layout.cycleButton,
            "gameplay_board_exit" to layout.boardExitButton,
            "gameplay_split_join" to layout.splitButton,
        )
    }
}
