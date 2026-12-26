package com.happypuppy.pocketplatoon.ui

import com.happypuppy.pocketplatoon.sim.SimRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.max

class UiIconControlsTest {

    private val viewports = listOf(
        960f to 540f,
        1080f to 540f,
        1200f to 540f,
        1280f to 720f,
    )

    private fun resolveAppDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "src/main/java").exists()) cwd else File(cwd, "app")
    }

    private fun overlaps(a: SimRect, b: SimRect): Boolean =
        a.x < b.x + b.w && a.x + a.w > b.x && a.y < b.y + b.h && a.y + a.h > b.y

    private fun gap(a: SimRect, b: SimRect): Float {
        val dx = max(0f, max(a.x - (b.x + b.w), b.x - (a.x + a.w)))
        val dy = max(0f, max(a.y - (b.y + b.h), b.y - (a.y + a.h)))
        return max(dx, dy)
    }

    @Test
    fun registryIsPureKotlinWithNoAndroidOrGdxImports() {
        val src = File(
            resolveAppDir(),
            "src/main/java/com/happypuppy/pocketplatoon/ui/PlatoonUiControls.kt",
        ).readText()
        assertFalse("PlatoonUiControls.kt must not import android.*", src.contains("import android."))
        assertFalse("PlatoonUiControls.kt must not import com.badlogic.gdx.*", src.contains("import com.badlogic.gdx."))
    }

    @Test
    fun allControlsHaveUniqueIdsDescriptionsAndTouchTargetFloor() {
        val ids = PlatoonUiControls.ALL.map { it.id }
        assertEquals("Control IDs must be unique", ids.size, ids.toSet().size)
        assertTrue("Registry must cover all icon controls", PlatoonUiControls.ALL.size >= 23)
        val requiredGameplayIds = listOf(
            "gameplay_grenade",
            "gameplay_heavy",
            "gameplay_cycle",
            "gameplay_board_exit",
            "gameplay_split_join",
        )
        for (reqId in requiredGameplayIds) {
            assertTrue("Missing registered gameplay control '$reqId'", ids.contains(reqId))
        }

        for (spec in PlatoonUiControls.ALL) {
            assertTrue("${spec.id} contentDescription must be non-blank", spec.contentDescription.isNotBlank())
            assertTrue("${spec.id} minWidth >= 48", spec.minWidth >= PlatoonUiControls.MIN_TOUCH_TARGET)
            assertTrue("${spec.id} minHeight >= 48", spec.minHeight >= PlatoonUiControls.MIN_TOUCH_TARGET)
        }
    }

    @Test
    fun hudPauseAndTitleUtilityIconsMeetTouchTargetsAndGaps() {
        for ((w, h) in viewports) {
            val pause = PlatoonUiControls.hudPauseRect(w, h)
            assertTrue("HUD pause width >= 48", pause.w >= PlatoonUiControls.MIN_TOUCH_TARGET)
            assertTrue("HUD pause height >= 48", pause.h >= PlatoonUiControls.MIN_TOUCH_TARGET)
            assertTrue("HUD pause inside right edge", pause.x + pause.w <= w)

            val (howTo, settings, about) = PlatoonUiControls.computeTitleUtilityRects(0f, 0f, w, h)
            val row = listOf(howTo, settings, about)
            for (r in row) {
                assertTrue("Title utility width >= 48", r.w >= PlatoonUiControls.MIN_TOUCH_TARGET)
                assertTrue("Title utility height >= 48", r.h >= PlatoonUiControls.MIN_TOUCH_TARGET)
            }
            assertFalse("HowTo and Settings must not overlap", overlaps(howTo, settings))
            assertFalse("Settings and About must not overlap", overlaps(settings, about))
            assertTrue("HowTo-Settings gap >= 8", gap(howTo, settings) >= PlatoonUiControls.MIN_GAP - 0.01f)
            assertTrue("Settings-About gap >= 8", gap(settings, about) >= PlatoonUiControls.MIN_GAP - 0.01f)
        }
    }

    @Test
    fun gameplayIconControlsMeetTouchTargetsGapsAndNonOverlap() {
        val expectedIds = setOf(
            "gameplay_grenade",
            "gameplay_heavy",
            "gameplay_cycle",
            "gameplay_board_exit",
            "gameplay_split_join",
        )
        for ((w, h) in viewports) {
            for (leftHanded in listOf(false, true)) {
                val rectsMap = PlatoonUiControls.gameplayActionRects(w, h, leftHanded = leftHanded)
                assertEquals("Gameplay action rects match registry IDs", expectedIds, rectsMap.keys)
                val entries = rectsMap.entries.toList()
                val pause = PlatoonUiControls.hudPauseRect(w, h, leftHanded = leftHanded)
                for ((id, r) in entries) {
                    assertTrue("$id width >= 48 (lh=$leftHanded, ${w}x${h})", r.w >= PlatoonUiControls.MIN_TOUCH_TARGET)
                    assertTrue("$id height >= 48 (lh=$leftHanded, ${w}x${h})", r.h >= PlatoonUiControls.MIN_TOUCH_TARGET)
                    assertTrue("$id inside viewport bounds", r.x >= 0f && r.y >= 0f && r.x + r.w <= w && r.y + r.h <= h)
                    assertFalse("$id must not overlap pause button", overlaps(r, pause))
                    assertTrue("$id gap to pause >= 8", gap(r, pause) >= PlatoonUiControls.MIN_GAP - 0.01f)
                }
                for (i in entries.indices) {
                    for (j in i + 1 until entries.size) {
                        val (idA, a) = entries[i]
                        val (idB, b) = entries[j]
                        assertFalse("$idA and $idB must not overlap (lh=$leftHanded, ${w}x${h})", overlaps(a, b))
                        assertTrue("$idA-$idB gap >= 8 (lh=$leftHanded, ${w}x${h})", gap(a, b) >= PlatoonUiControls.MIN_GAP - 0.01f)
                    }
                }
            }
        }
    }

    @Test
    fun modalCloseXButtonsStayInsideCardsAndClearContent() {
        for ((w, h) in viewports) {
            val settingsCard = PlatoonUiControls.computeSettingsCard(0f, 0f, w, h)
            val settingsCloseX = PlatoonUiControls.modalCloseXRect(settingsCard)
            assertTrue("Settings X width >= MIN_TOUCH_TARGET", settingsCloseX.w >= PlatoonUiControls.MIN_TOUCH_TARGET)
            assertTrue("Settings X height >= MIN_TOUCH_TARGET", settingsCloseX.h >= PlatoonUiControls.MIN_TOUCH_TARGET)
            assertTrue("Settings X inside card", settingsCloseX.x + settingsCloseX.w <= settingsCard.x + settingsCard.w - 8f)
            assertTrue("Settings X clears title", settingsCloseX.x - settingsCard.centerX >= 200f)
            val btnH = PlatoonUiControls.MIN_TOUCH_TARGET
            val rowGap = PlatoonUiControls.MIN_GAP
            val colW = (settingsCard.w - 56f) * 0.5f
            val topRightRowY = settingsCard.y + 14f + (btnH + rowGap) * 4f
            val topRightRow = SimRect(settingsCard.x + settingsCard.w - colW - 24f, topRightRowY, colW, btnH)
            assertFalse("Settings X does not overlap top-right setting row", overlaps(settingsCloseX, topRightRow))
            assertTrue("Settings X has >= 8u gap above top-right setting row", gap(settingsCloseX, topRightRow) >= PlatoonUiControls.MIN_GAP)

            val howToCard = PlatoonUiControls.computeHowToCard(0f, 0f, w, h)
            val howToCloseX = PlatoonUiControls.modalCloseXRect(howToCard)
            assertTrue("HowTo X inside card", howToCloseX.x + howToCloseX.w <= howToCard.x + howToCard.w - 8f)
            assertTrue("HowTo X clears centered title", howToCloseX.x - howToCard.centerX >= 180f)

            val aboutCard = PlatoonUiControls.computeAboutCard(0f, 0f, w, h)
            val aboutCloseX = PlatoonUiControls.modalCloseXRect(aboutCard)
            assertTrue("About X inside card", aboutCloseX.x + aboutCloseX.w <= aboutCard.x + aboutCard.w - 8f)
            assertTrue("About X clears centered mascot", aboutCloseX.x - aboutCard.centerX >= 120f)
        }
    }
}
