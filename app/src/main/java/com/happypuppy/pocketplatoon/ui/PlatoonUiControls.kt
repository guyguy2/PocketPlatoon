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
    const val MIN_TOUCH_TARGET = 48f
    const val MIN_GAP = 8f
    const val CLOSE_X_SIZE = 48f
    const val ICON_INSET_X = 22f
    const val ICON_TEXT_SHIFT_X = 12f

    val ALL: List<PlatoonIconControlSpec> = listOf(
        PlatoonIconControlSpec("hud_pause", "Pause operation", PlatoonControlTier.ICON_ONLY, PlatoonControlGroup.HUD, 52f, 48f),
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

    fun computeTitleUtilityRects(leftX: Float, bottomY: Float, worldW: Float, worldH: Float): Triple<SimRect, SimRect, SimRect> {
        val cardW = 420f
        val cardH = 376f
        val cardX = leftX + (worldW - cardW) * 0.5f
        val cardY = bottomY + (worldH - cardH) * 0.5f
        val subW = (cardW - 64f) / 3f
        val howTo = SimRect(cardX + 24f, cardY + 20f, subW, 48f)
        val settings = SimRect(cardX + 32f + subW, cardY + 20f, subW, 48f)
        val about = SimRect(cardX + 40f + subW * 2f, cardY + 20f, subW, 48f)
        return Triple(howTo, settings, about)
    }

    fun computeSettingsCard(leftX: Float, bottomY: Float, worldW: Float, worldH: Float): SimRect =
        SimRect(leftX + (worldW - 640f) * 0.5f, bottomY + (worldH - 440f) * 0.5f, 640f, 440f)

    fun computeHowToCard(leftX: Float, bottomY: Float, worldW: Float, worldH: Float): SimRect =
        SimRect(leftX + (worldW - 560f) * 0.5f, bottomY + (worldH - 380f) * 0.5f, 560f, 380f)

    fun computeAboutCard(leftX: Float, bottomY: Float, worldW: Float, worldH: Float): SimRect =
        SimRect(leftX + (worldW - 420f) * 0.5f, bottomY + (worldH - 380f) * 0.5f, 420f, 380f)

    fun hudPauseRect(worldW: Float, worldH: Float, safeTopInset: Float = 0f, leftHanded: Boolean = false): SimRect {
        val layout = PlatoonLayout()
        layout.recompute(worldW, worldH, safeTopInset, leftHanded)
        return layout.pauseButton
    }
}
