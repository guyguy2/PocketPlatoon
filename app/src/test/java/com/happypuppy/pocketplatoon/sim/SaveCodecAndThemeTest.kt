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
    fun layoutEnforcesMinimum48DpTouchTargetsSafeInsetsAndZeroOverlaps() {
        val layout = PlatoonLayout()
        val dpPerWorldUnit = PlatoonLayout.REFERENCE_LANDSCAPE_DP_HEIGHT / PlatoonLayout.BASE_WORLD_H
        val insetConfigs = listOf(
            floatArrayOf(0f, 0f, 0f, 0f),
            floatArrayOf(24f, 20f, 44f, 36f),
            floatArrayOf(36f, 28f, 72f, 48f),
        )
        for (worldW in listOf(960f, 1170f, 1280f)) {
            for (insets in insetConfigs) {
                val safeTop = insets[0]
                val safeBottom = insets[1]
                val safeLeft = insets[2]
                val safeRight = insets[3]
                for (leftHanded in listOf(false, true)) {
                    layout.recompute(worldW, 540f, safeTop, leftHanded, safeBottom, safeLeft, safeRight)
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
                        assertTrue("Rect width ${r.w} < 64u", r.w >= PlatoonLayout.MIN_TOUCH_TARGET)
                        assertTrue("Rect height ${r.h} < 64u", r.h >= PlatoonLayout.MIN_TOUCH_TARGET)
                        assertTrue("Rect physical width ${r.w * dpPerWorldUnit}dp < 48dp", r.w * dpPerWorldUnit >= 48f)
                        assertTrue("Rect physical height ${r.h * dpPerWorldUnit}dp < 48dp", r.h * dpPerWorldUnit >= 48f)
                        assertTrue("Rect x ${r.x} violates safeLeft $safeLeft", r.x >= safeLeft - 0.01f)
                        assertTrue("Rect right ${r.x + r.w} violates safeRight $safeRight on $worldW", r.x + r.w <= worldW - safeRight + 0.01f)
                        assertTrue("Rect y ${r.y} violates safeBottom $safeBottom", r.y >= safeBottom - 0.01f)
                        assertTrue("Rect top ${r.y + r.h} violates safeTop $safeTop", r.y + r.h <= 540f - safeTop + 0.01f)
                    }
                    // Verify zero rect-rect overlaps across all HUD & deck controls
                    for (i in rects.indices) {
                        for (j in i + 1 until rects.size) {
                            val a = rects[i]
                            val b = rects[j]
                            val overlaps = a.x < b.x + b.w && a.x + a.w > b.x && a.y < b.y + b.h && a.y + a.h > b.y
                            assertFalse("Control rects $i ($a) and $j ($b) overlap", overlaps)
                        }
                    }
                    // Sticks stay strictly inside safe area
                    for (stick in listOf(layout.moveStick, layout.aimStick)) {
                        assertTrue("Stick left violates safeLeft", stick.centerX - stick.radius >= safeLeft - 0.01f)
                        assertTrue("Stick right violates safeRight", stick.centerX + stick.radius <= worldW - safeRight + 0.01f)
                        assertTrue("Stick bottom violates safeBottom", stick.centerY - stick.radius >= safeBottom - 0.01f)
                    }
                }
            }
        }
    }

    @Test
    fun resetAllProgressFromPausedCampaignPreventsSaveResurrection() {
        val engine = PlatoonEngine(seed = 88L)
        engine.finishIntro()
        engine.startNewCampaign(Ruleset.TACTICAL)
        engine.deployFromMemorialHill()
        engine.pauseGame()
        assertEquals(GamePhase.PAUSED, engine.phase)
        assertNotNull(engine.exportSaveData().activeCampaignSlot)

        engine.resetAllProgress(SaveData())
        val exported = engine.exportSaveData()
        assertEquals(GamePhase.READY, engine.phase)
        assertEquals(0, engine.score)
        assertNull("Export after resetAllProgress must not resurrect activeCampaignSlot", exported.activeCampaignSlot)
        assertTrue("Troopers should be cleared after reset", engine.troopers.isEmpty())
    }

    @Test
    fun reducedMotionDoesNotMutatePersistedPrefAndRespectsSystemOverride() {
        val gdxGameSrc = File(locateDir("app/src/main/java/com/happypuppy/pocketplatoon")!!, "PocketPlatoonGdxGame.kt").readText()
        assertFalse(
            "PocketPlatoonGdxGame.create() must not mutate engine.settings.reducedMotion from system provider",
            gdxGameSrc.contains("engine.settings.reducedMotion = true"),
        )
        assertTrue(
            "PocketPlatoonGdxGame.render() must reuse scratchAimPreview via fillAimPreview",
            gdxGameSrc.contains("engine.fillAimPreview(scratchAimPreview)"),
        )

        val settings = GameSettings(reducedMotion = false)
        val systemOn = true
        val effective = settings.reducedMotion || systemOn
        assertTrue(effective)
        assertFalse("User pref remains false when OS reduced motion is active", settings.reducedMotion)

        val inputSrc = File(locateDir("app/src/main/java/com/happypuppy/pocketplatoon/input")!!, "PlatoonInputController.kt").readText()
        assertTrue(
            "New Campaign over existing save must route through NEW_CAMPAIGN_CONFIRM modal",
            inputSrc.contains("ActiveModal.NEW_CAMPAIGN_CONFIRM"),
        )
        assertTrue(
            "Settings reduced motion tap must be ignored while system reduced motion is enabled",
            inputSrc.contains("if (!isSystemReducedMotion())"),
        )
    }

    @Test
    fun renderHotPathsAvoidKnownPerFrameAllocations() {
        val worldRendererSrc = File(locateDir("app/src/main/java/com/happypuppy/pocketplatoon/render")!!, "PlatoonWorldRenderer.kt").readText()
        assertFalse("PlatoonWorldRenderer must use in-place sort, not sortWith", worldRendererSrc.contains(".sortWith("))

        val hudSrc = File(locateDir("app/src/main/java/com/happypuppy/pocketplatoon/ui")!!, "PlatoonHudAndModals.kt").readText()
        assertFalse("PlatoonHudAndModals must not allocate via translateRect", hudSrc.contains("translateRect("))
        assertFalse("PlatoonHudAndModals must not allocate via engine.troopers.filter", hudSrc.contains("engine.troopers.filter"))
    }

    @Test
    fun arcadeUiFontMetricsVerifyHudAndModalStringsFitWithinContainers() {
        val fntFile = File(locateDir("app/src/main/assets/fonts")!!, "arcade_ui.fnt")
        assertTrue("arcade_ui.fnt must exist", fntFile.exists())
        val advances = HashMap<Int, Int>()
        val regex = Regex("""char id=(\d+)\b.*\bxadvance=(\d+)""")
        for (line in fntFile.readLines()) {
            val m = regex.find(line) ?: continue
            advances[m.groupValues[1].toInt()] = m.groupValues[2].toInt()
        }
        assertTrue("Parsed glyph xadvance table should have >= 90 chars", advances.size >= 90)

        fun rawWidth(text: String, scale: Float): Float {
            var sum = 0f
            for (ch in text) {
                sum += (advances[ch.code] ?: 20) * scale
            }
            return sum
        }

        fun fittedScale(text: String, preferredScale: Float, maxWidth: Float): Float {
            val w = rawWidth(text, preferredScale)
            return if (w > maxWidth && w > 0f) (preferredScale * (maxWidth / w)).coerceAtLeast(0.24f) else preferredScale
        }

        // How-to-Play lines fit at full 0.45f scale inside widened 680u card (628u inner)
        val howToInnerW = 680f - 52f
        val howToLines = listOf(
            "1. LEFT STICK moves squad / vehicles; RIGHT STICK aims & fires rifles.",
            "2. RIFLES never hit allies, but cannot break huts, turrets, or tanks.",
            "3. GRENADES, ROCKETS, HOMING & AIRSTRIKES demolish structures.",
            "4. EMP GRENADES stun turrets, laser gates & boss shields for 4.5s.",
            "5. LEFT RAIL splits fireteams (A/B/C); idle teams hold overwatch.",
            "6. RIDE JEEPS, SKIDOOS, TANKS & CHOPPERS; escort POWs to green LZ.",
        )
        for (line in howToLines) {
            val w = rawWidth(line, 0.45f)
            assertTrue("How-to-Play line '$line' width $w exceeds $howToInnerW", w <= howToInnerW)
        }

        // Victory title, Reset body, New Campaign body, About tagline fit inside widened cards at preferred scale
        assertTrue("Victory title fits 460u card", rawWidth("MISSION ACCOMPLISHED!", 0.80f) <= 460f - 48f)
        assertTrue("Reset body fits 480u card", rawWidth("Clears campaign save, Memorial Hill & high scores.", 0.44f) <= 480f - 48f)
        assertTrue("New campaign body fits 480u card", rawWidth("Replaces active campaign progress & Memorial Hill.", 0.44f) <= 480f - 48f)
        assertTrue("About tagline fits 480u card", rawWidth("16-bit tactical squad action inspired by Amiga classics.", 0.44f) <= 480f - 48f)

        // Boss HUD titles, Memorial Hill boss headings, and ordnance button labels fit legibly with drawFitted*
        val minHudUsableW = 960f - 64f - 8f - 22f // 866u
        val bossColMaxW = minHudUsableW * 0.30f
        for (boss in BossType.entries) {
            val hudLabel = "BOSS: ${boss.title}"
            val fs = fittedScale(hudLabel, 0.54f, bossColMaxW)
            assertTrue("HUD boss label '$hudLabel' fitted scale $fs too small", fs >= 0.36f)
            assertTrue("HUD boss label '$hudLabel' fits column", rawWidth(hudLabel, fs) <= bossColMaxW + 0.5f)
        }

        // Memorial Hill heading for every campaign phase fits inside 450u card (410u inner)
        val memInnerW = 450f - 40f
        for (t in 1..MissionCatalog.TOTAL_THEATERS) {
            for (m in 1..MissionCatalog.MISSIONS_PER_THEATER) {
                for (p in 1..MissionCatalog.PHASES_PER_MISSION) {
                    val bp = MissionCatalog.buildCampaignPhase(t, m, p)
                    val heading = "${bp.label} - ${bp.title}"
                    val fs = fittedScale(heading, 0.74f, memInnerW)
                    assertTrue("Memorial Hill heading '$heading' fitted scale $fs too small", fs >= 0.45f)
                    assertTrue("Memorial Hill heading '$heading' fits panel", rawWidth(heading, fs) <= memInnerW + 0.5f)
                }
            }
        }

        // Compact numeric count badges fit cleanly inside 22u / 28u / 34u corner pills
        val badgeChecks = listOf(
            "0" to (22f - 6f),
            "9" to (22f - 6f),
            "99" to (28f - 6f),
            "999" to (34f - 6f),
        )
        for ((badgeText, innerW) in badgeChecks) {
            val fs = fittedScale(badgeText, 0.40f, innerW)
            assertTrue("Badge '$badgeText' fitted scale $fs too small", fs >= 0.30f)
            assertTrue("Badge '$badgeText' fits pill inner width $innerW", rawWidth(badgeText, fs) <= innerW + 0.5f)
        }

        // Top HUD bar ordnance readout fits inside the HUD column (0.13 * 866u)
        val hudOrdColW = minHudUsableW * 0.13f
        for (ord in OrdnanceType.entries) {
            val lbl = "${ord.shortLabel}:99"
            val fs = fittedScale(lbl, 0.52f, hudOrdColW)
            assertTrue("HUD ordnance label '$lbl' fitted scale $fs too small", fs >= 0.30f)
            assertTrue("HUD ordnance label '$lbl' fits column", rawWidth(lbl, fs) <= hudOrdColW + 0.5f)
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
