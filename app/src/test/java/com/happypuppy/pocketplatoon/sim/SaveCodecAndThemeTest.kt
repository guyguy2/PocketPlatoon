package com.happypuppy.pocketplatoon.sim

import com.happypuppy.pocketplatoon.ui.StartupSplashController
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveCodecAndThemeTest {

    @Test
    fun roundTripSaveDataWithCampaignSlotAndMemorialHillLedger() {
        val original = SaveData(
            campaignHighScore = 14850,
            arcadeHighScore = 9200,
            bestTheaterReached = 3,
            settings = GameSettings(
                soundEnabled = false,
                musicMode = MusicMode.AMIGA_CLASSIC,
                hapticsEnabled = false,
                controlScheme = ControlScheme.TAP_COMMAND,
                leftHanded = true,
                autoFireAssist = true,
                reducedMotion = true,
                preferredRuleset = Ruleset.CLASSIC_1993,
            ),
            activeCampaignSlot = CampaignSaveSlot(
                theater = 3,
                mission = 2,
                phase = 1,
                ruleset = Ruleset.CLASSIC_1993,
                score = 8400,
                nextRecruitIndex = 9,
                roster = listOf(
                    TrooperSaveRecord("JULES", 7, 19),
                    TrooperSaveRecord("PIPS", 6, 14),
                ),
                fallenLedger = listOf(
                    FallenTrooper("STUBBS", 3, "T1-M2 P2"),
                    FallenTrooper("ROOK", 4, "T2-M5 P1"),
                ),
                inventory = OrdnanceInventory(grenades = 5, rockets = 3, homing = 2, emp = 1, airstrike = 1),
            ),
        )

        val encoded = PlatoonSaveCodec.encode(original)
        val decoded = PlatoonSaveCodec.decode(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun corruptAndNullInputsFallbackSafelyWithoutThrowing() {
        val empty = PlatoonSaveCodec.decode(null)
        assertEquals(SaveData(), empty)

        val garbage = PlatoonSaveCodec.decode("BAD_HEADER\nchs=not_a_number\nslot=broken")
        assertEquals(SaveData(), garbage)

        val partial = PlatoonSaveCodec.decode("PP_SAVE_V1\nchs=500\nslot=99,bad,1")
        assertEquals(500, partial.campaignHighScore)
        assertNull(partial.activeCampaignSlot)
    }

    @Test
    fun engineContinueCampaignRestoresVeteransAndMemorialHillLedger() {
        val save = SaveData(
            campaignHighScore = 4000,
            activeCampaignSlot = CampaignSaveSlot(
                theater = 2,
                mission = 1,
                phase = 2,
                ruleset = Ruleset.TACTICAL,
                score = 3200,
                nextRecruitIndex = 6,
                roster = listOf(TrooperSaveRecord("JULES", 5, 11)),
                fallenLedger = listOf(FallenTrooper("PIPS", 2, "T1-M3 P2")),
                inventory = OrdnanceInventory(grenades = 9, rockets = 5, homing = 2, emp = 1, airstrike = 0),
            ),
        )
        val engine = PlatoonEngine(seed = 101L)
        engine.loadSaveData(save)
        assertTrue(engine.continueCampaign())
        assertEquals(GamePhase.MEMORIAL_HILL, engine.phase)
        assertEquals(2, engine.activeTheater)
        assertEquals(1, engine.activeMission)
        assertEquals(2, engine.activePhaseNum)
        assertEquals(1, engine.roster.fallenLedger.size)
        assertEquals("JULES", engine.troopers.first().name)
        assertEquals(5, engine.troopers.first().rank)
    }

    @Test
    fun optionAPaletteMeetsWcagContrastFloors() {
        val textOnHud = OptionAPaletteHex.contrastRatio(OptionAPaletteHex.TEXT_PRIMARY, OptionAPaletteHex.SURFACE_HUD)
        val secondaryOnHud = OptionAPaletteHex.contrastRatio(OptionAPaletteHex.TEXT_SECONDARY, OptionAPaletteHex.SURFACE_HUD)
        val textOnElevated = OptionAPaletteHex.contrastRatio(OptionAPaletteHex.TEXT_PRIMARY, OptionAPaletteHex.SURFACE_ELEVATED)

        assertTrue("Primary text contrast $textOnHud < 4.5", textOnHud >= 4.5)
        assertTrue("Secondary text contrast $secondaryOnHud < 4.5", secondaryOnHud >= 4.5)
        assertTrue("Primary text on elevated contrast $textOnElevated < 4.5", textOnElevated >= 4.5)

        val accents = listOf(
            OptionAPaletteHex.ACCENT_PRIMARY,
            OptionAPaletteHex.ACCENT_WARN,
            OptionAPaletteHex.ACCENT_DANGER,
            OptionAPaletteHex.ACCENT_SUCCESS,
        )
        for (accent in accents) {
            val ratio = OptionAPaletteHex.contrastRatio(accent, OptionAPaletteHex.SURFACE_HUD)
            assertTrue("Accent 0x${accent.toString(16)} contrast $ratio < 3.0", ratio >= 3.0)
        }
    }

    @Test
    fun layoutEnforcesMinimum48UnitTouchTargetsInNormalAndLeftHandedModes() {
        val layout = PlatoonLayout()
        for (leftHanded in listOf(false, true)) {
            layout.recompute(1170f, 540f, 24f, leftHanded)
            val rects = listOf(
                layout.pauseButton,
                layout.fireteamAll,
                layout.fireteamAlpha,
                layout.fireteamBravo,
                layout.fireteamCharlie,
                layout.splitButton,
                layout.grenadeButton,
                layout.heavyButton,
                layout.cycleButton,
                layout.boardExitButton,
            )
            for (r in rects) {
                assertTrue("Rect width ${r.w} < 48", r.w >= 48f)
                assertTrue("Rect height ${r.h} < 48", r.h >= 48f)
                assertTrue("Rect x ${r.x} out of viewport", r.x >= 0f && r.x + r.w <= 1170f)
                assertTrue("Rect y ${r.y} out of viewport", r.y >= 0f && r.y + r.h <= 540f)
            }
        }
    }

    @Test
    fun startupSplashControllerClampsSpikesSupportsSkipAndReducedMotion() {
        val splash = StartupSplashController()
        assertTrue(splash.isActive)
        // Cold-start 1.5s frame spike must clamp to 0.05s and NOT skip splash
        splash.step(1.5f, reducedMotion = false)
        assertTrue(splash.isActive)
        assertTrue(splash.skip())
        assertFalse(splash.isActive)

        val reduced = StartupSplashController()
        reduced.step(0.016f, reducedMotion = true)
        assertEquals(1f, reduced.contentAlpha, 0.001f)
        assertEquals(1f, reduced.contentScale, 0.001f)
    }

    @Test
    fun pureKotlinModulesContainZeroAndroidOrGdxImports() {
        val simDir = locateDir("app/src/main/java/com/happypuppy/pocketplatoon/sim")
        assertNotNull("Could not locate sim/ directory", simDir)
        val files = simDir!!.listFiles { f -> f.extension == "kt" }?.toMutableList() ?: mutableListOf()
        val splashFile = File(simDir.parentFile, "ui/StartupSplashController.kt")
        assertTrue("Missing StartupSplashController.kt", splashFile.exists())
        files.add(splashFile)
        assertTrue("Expected >= 10 pure-Kotlin files", files.size >= 11)

        for (file in files) {
            val content = file.readText()
            assertFalse("${file.name} must not import android.*", content.contains("import android."))
            assertFalse("${file.name} must not import com.badlogic.gdx.*", content.contains("import com.badlogic.gdx."))
        }
    }

    @Test
    fun pauseAndResumePreserveStateCleanly() {
        val engine = PlatoonEngine(seed = 55L)
        engine.finishIntro()
        engine.startNewCampaign(Ruleset.TACTICAL)
        engine.deployFromMemorialHill()
        assertEquals(GamePhase.PLAYING, engine.phase)
        engine.pauseGame()
        assertEquals(GamePhase.PAUSED, engine.phase)
        engine.resumeGame()
        assertEquals(GamePhase.PLAYING, engine.phase)
    }

    @Test
    fun rankPromotionOccursOnPhaseClearAndAdvancesToNextPhase() {
        val engine = PlatoonEngine(seed = 66L)
        engine.finishIntro()
        engine.startNewCampaign(Ruleset.TACTICAL)
        engine.deployFromMemorialHill()
        // Clear all mandatory structures, enemies, and hostages to trigger phase clear
        engine.structures.forEach { it.destroyed = true }
        engine.enemies.forEach { it.alive = false }
        engine.hostages.forEach { it.extracted = true }
        engine.step(0.05f)
        assertEquals(GamePhase.PHASE_DEBRIEF, engine.phase)
        assertTrue(engine.troopers.all { it.rank == 2 })
        engine.proceedFromDebrief()
        assertEquals(GamePhase.MEMORIAL_HILL, engine.phase)
        assertEquals(1, engine.activeMission)
        assertEquals(2, engine.activePhaseNum)
    }

    @Test
    fun exportSaveDataCapturesActiveCampaignSlot() {
        val engine = PlatoonEngine(seed = 77L)
        engine.finishIntro()
        engine.startNewCampaign(Ruleset.CLASSIC_1993)
        val saved = engine.exportSaveData()
        assertNotNull(saved.activeCampaignSlot)
        assertEquals(Ruleset.CLASSIC_1993, saved.activeCampaignSlot!!.ruleset)
        assertEquals(4, saved.activeCampaignSlot!!.roster.size)
    }

    private fun locateDir(relPath: String): File? {
        val candidates = listOf(
            File(relPath),
            File("..", relPath),
            File("/Users/guy/dev/android/games/pocket-platoon", relPath),
        )
        return candidates.firstOrNull { it.exists() && it.isDirectory }
    }
}
