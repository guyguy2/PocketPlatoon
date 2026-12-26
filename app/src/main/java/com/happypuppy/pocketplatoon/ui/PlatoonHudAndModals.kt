package com.happypuppy.pocketplatoon.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.pocketplatoon.render.PlatoonSprites
import com.happypuppy.pocketplatoon.render.TileAndBackdropRenderer
import com.happypuppy.pocketplatoon.sim.FireteamId
import com.happypuppy.pocketplatoon.sim.GameMode
import com.happypuppy.pocketplatoon.sim.GamePhase
import com.happypuppy.pocketplatoon.sim.OrdnanceType
import com.happypuppy.pocketplatoon.sim.PlatoonEngine
import com.happypuppy.pocketplatoon.sim.RankTable
import com.happypuppy.pocketplatoon.sim.Ruleset
import com.happypuppy.pocketplatoon.sim.SimRect

enum class ActiveModal {
    NONE,
    SETTINGS,
    HOW_TO_PLAY,
    ABOUT,
    RESET_CONFIRM,
    NEW_CAMPAIGN_CONFIRM,
}

class PlatoonHudAndModals(
    private val sprites: PlatoonSprites,
    private val backdropRenderer: TileAndBackdropRenderer,
) {
    private val layout = GlyphLayout()
    private val tmpColor = Color()

    var activeModal: ActiveModal = ActiveModal.NONE

    // Title buttons
    var titleCampaignBtn = SimRect()
    var titleNewCampaignBtn = SimRect()
    var titleArcadeBtn = SimRect()
    var titleRulesetBtn = SimRect()
    var titleHowToBtn = SimRect()
    var titleSettingsBtn = SimRect()
    var titleAboutBtn = SimRect()

    // Pause / Debrief / Victory / GameOver buttons
    var primaryModalBtn = SimRect()
    var secondaryModalBtn = SimRect()
    var tertiaryModalBtn = SimRect()
    var quaternaryModalBtn = SimRect()

    // Settings rows
    var settingSoundBtn = SimRect()
    var settingMusicBtn = SimRect()
    var settingHapticsBtn = SimRect()
    var settingControlsBtn = SimRect()
    var settingLeftHandedBtn = SimRect()
    var settingAutoFireBtn = SimRect()
    var settingRulesetBtn = SimRect()
    var settingReducedMotionBtn = SimRect()
    var settingResetBtn = SimRect()
    var settingAboutBtn = SimRect()
    var settingCloseBtn = SimRect()

    // About / Reset confirm / New campaign confirm / HowToPlay buttons
    var aboutPrivacyBtn = SimRect()
    var aboutRateBtn = SimRect()
    var modalCloseBtn = SimRect()
    var modalCloseXBtn = SimRect()
    var resetConfirmYesBtn = SimRect()
    var resetConfirmCancelBtn = SimRect()
    var newCampaignConfirmYesBtn = SimRect()
    var newCampaignConfirmCancelBtn = SimRect()

    // Dirty-key caches for zero-allocation steady-state HUD rendering
    private var cachedObjKey: Int = Int.MIN_VALUE
    private var cachedObjBossOrdinal: Int = -2
    private var cachedObjLabel: String = ""
    private var cachedSquadCount: Int = -1
    private var cachedLeadRank: Int = -1
    private var cachedSquadLabel: String = ""
    private var cachedOrdOrdinal: Int = -1
    private var cachedOrdCount: Int = -1
    private var cachedOrdHudLabel: String = ""
    private var cachedOverflowCount: Int = -1
    private var cachedOverflowLabel: String = ""
    private var cachedScore: Int = -1
    private var cachedHighScore: Int = -1
    private var cachedScoreLabel: String = ""

    fun renderTopHudAndTouchDeck(
        engine: PlatoonEngine,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        moveKnobDx: Float,
        moveKnobDy: Float,
        aimKnobDx: Float,
        aimKnobDy: Float,
        toastMessage: String?,
        toastWarning: Boolean,
    ) {
        val lay = engine.layout
        val bar = lay.hudBar

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Top HUD Bar (full bleed across top; controls/text stay inside safe insets)
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, bottomY + bar.y, worldW, bar.h + lay.safeTopInset)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, bottomY + bar.y, worldW, 2f)

        // Pause Button (>= 64 u, Tier 1 vector pause bars)
        GameUiPrimitives.drawButtonFilledOffset(shapes, lay.pauseButton, leftX, bottomY, GameUiPalette.SURFACE_ELEVATED, 10f)
        PlatoonUiIcons.drawPauseIcon(shapes, leftX + lay.pauseButton.centerX, bottomY + lay.pauseButton.centerY, GameUiPalette.TEXT_PRIMARY)

        // Fireteam Rail (zero-alloc offset draws)
        drawRailButtonOffset(shapes, lay.fireteamAll, leftX, bottomY, engine.activeFireteam == FireteamId.ALL, GameUiPalette.ACCENT_PRIMARY)
        drawRailButtonOffset(shapes, lay.fireteamAlpha, leftX, bottomY, engine.activeFireteam == FireteamId.ALPHA, GameUiPalette.ACCENT_PRIMARY)
        drawRailButtonOffset(shapes, lay.fireteamBravo, leftX, bottomY, engine.activeFireteam == FireteamId.BRAVO, GameUiPalette.ACCENT_WARN)
        drawRailButtonOffset(shapes, lay.fireteamCharlie, leftX, bottomY, engine.activeFireteam == FireteamId.CHARLIE, GameUiPalette.ACCENT_SUCCESS)
        drawRailButtonOffset(shapes, lay.splitButton, leftX, bottomY, engine.isSquadSplit, GameUiPalette.ACCENT_WARN)
        if (engine.isSquadSplit) {
            PlatoonUiIcons.drawJoinSquadIcon(shapes, leftX + lay.splitButton.centerX, bottomY + lay.splitButton.centerY, GameUiPalette.ACCENT_WARN, 1.08f)
        } else {
            PlatoonUiIcons.drawSplitSquadIcon(shapes, leftX + lay.splitButton.centerX, bottomY + lay.splitButton.centerY, GameUiPalette.TEXT_PRIMARY, 1.08f)
        }

        // Touch Controls (TWIN_STICK or TAP_COMMAND)
        if (engine.settings.controlScheme == com.happypuppy.pocketplatoon.sim.ControlScheme.TWIN_STICK) {
            val ms = lay.moveStick
            val am = lay.aimStick
            shapes.setColor(0.07f, 0.10f, 0.18f, 0.45f)
            shapes.circle(leftX + ms.centerX, bottomY + ms.centerY, ms.radius, 28)
            shapes.circle(leftX + am.centerX, bottomY + am.centerY, am.radius, 28)
            shapes.setColor(0.13f, 0.83f, 0.93f, 0.58f)
            shapes.circle(leftX + ms.centerX + moveKnobDx * ms.radius * 0.72f, bottomY + ms.centerY + moveKnobDy * ms.radius * 0.72f, 22f, 20)
            shapes.setColor(0.96f, 0.62f, 0.04f, 0.58f)
            shapes.circle(leftX + am.centerX + aimKnobDx * am.radius * 0.72f, bottomY + am.centerY + aimKnobDy * am.radius * 0.72f, 22f, 20)
        }

        val selOrd = engine.selectedOrdnance
        val ordCount = engine.inventory.count(selOrd)
        val grenCount = engine.inventory.grenades

        // Action buttons (zero-alloc offset draws with Tier 1 vector icons + count badge pills)
        val grenActive = grenCount > 0
        val grenIconCol = if (grenActive) GameUiPalette.ACCENT_WARN else GameUiPalette.TEXT_SECONDARY
        val grenBadgeBg = if (grenActive) GameUiPalette.ACCENT_WARN else GameUiPalette.SURFACE_ELEVATED
        GameUiPrimitives.drawButtonFilledOffset(shapes, lay.grenadeButton, leftX, bottomY, GameUiPalette.SURFACE_HUD, 12f)
        PlatoonUiIcons.drawGrenadeIcon(
            shapes,
            leftX + lay.grenadeButton.centerX - ACTION_ICON_OFFSET_X,
            bottomY + lay.grenadeButton.centerY + ACTION_ICON_OFFSET_Y,
            grenIconCol,
            GameUiPalette.SURFACE_CARD,
            1.02f,
        )
        drawCountBadgePill(shapes, lay.grenadeButton, leftX, bottomY, grenCount, grenBadgeBg)

        val ordActive = ordCount > 0
        val ordIconCol = if (ordActive) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY
        val ordBadgeBg = if (ordActive) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED
        GameUiPrimitives.drawButtonFilledOffset(shapes, lay.heavyButton, leftX, bottomY, GameUiPalette.SURFACE_HUD, 12f)
        drawOrdnanceIcon(
            shapes,
            selOrd,
            leftX + lay.heavyButton.centerX - ACTION_ICON_OFFSET_X,
            bottomY + lay.heavyButton.centerY + ACTION_ICON_OFFSET_Y,
            ordIconCol,
            GameUiPalette.SURFACE_CARD,
        )
        drawCountBadgePill(shapes, lay.heavyButton, leftX, bottomY, ordCount, ordBadgeBg)

        GameUiPrimitives.drawButtonFilledOffset(shapes, lay.cycleButton, leftX, bottomY, GameUiPalette.SURFACE_ELEVATED, 10f)
        PlatoonUiIcons.drawSwapArrowsIcon(shapes, leftX + lay.cycleButton.centerX, bottomY + lay.cycleButton.centerY, GameUiPalette.TEXT_PRIMARY, 1.08f)

        val boardState = engine.canBoardVehicleState()
        val canBoard = boardState != 0
        val isMounted = boardState == 2
        if (canBoard) {
            val boardBg = if (isMounted) GameUiPalette.ACCENT_WARN else GameUiPalette.ACCENT_SUCCESS
            GameUiPrimitives.drawButtonFilledOffset(shapes, lay.boardExitButton, leftX, bottomY, boardBg, 12f)
            if (isMounted) {
                PlatoonUiIcons.drawExitVehicleIcon(shapes, leftX + lay.boardExitButton.centerX, bottomY + lay.boardExitButton.centerY, GameUiPalette.BG_CANVAS, boardBg, 1.12f)
            } else {
                PlatoonUiIcons.drawBoardVehicleIcon(shapes, leftX + lay.boardExitButton.centerX, bottomY + lay.boardExitButton.centerY, GameUiPalette.BG_CANVAS, boardBg, 1.12f)
            }
        }
        shapes.end()

        // Zero-allocation HUD counts via indexed loops
        val hudCenterY = bottomY + bar.centerY
        val bp = engine.currentBlueprint
        var structsLeft = 0
        val structures = engine.structures
        for (i in 0 until structures.size) {
            val s = structures[i]
            if (s.mandatory && !s.destroyed) structsLeft++
        }
        var hostagesLeft = 0
        val hostages = engine.hostages
        for (i in 0 until hostages.size) {
            val h = hostages[i]
            if (h.alive && !h.extracted) hostagesLeft++
        }
        var aliveEnemies = 0
        if (engine.mode == GameMode.ARCADE_BLITZ) {
            val enemies = engine.enemies
            for (i in 0 until enemies.size) {
                if (enemies[i].alive) aliveEnemies++
            }
        }

        val activeBoss = engine.boss
        val bossOrdinal = if (activeBoss != null && !activeBoss.defeated) activeBoss.type.ordinal else -1
        val objKey = when {
            engine.mode == GameMode.ARCADE_BLITZ -> (1 shl 24) or (engine.arcadeWave shl 12) or aliveEnemies
            bossOrdinal >= 0 -> (2 shl 24) or bossOrdinal
            hostagesLeft > 0 -> (3 shl 24) or (structsLeft shl 12) or hostagesLeft
            else -> (4 shl 24) or structsLeft
        }
        if (objKey != cachedObjKey || bossOrdinal != cachedObjBossOrdinal) {
            cachedObjKey = objKey
            cachedObjBossOrdinal = bossOrdinal
            cachedObjLabel = when {
                engine.mode == GameMode.ARCADE_BLITZ -> "WAVE ${engine.arcadeWave}  FOES $aliveEnemies"
                activeBoss != null && !activeBoss.defeated -> "BOSS: ${activeBoss.type.title}"
                hostagesLeft > 0 -> "HUTS $structsLeft  POW $hostagesLeft"
                else -> "TARGETS $structsLeft"
            }
        }

        var aliveTrooperCount = 0
        var leadRank = 0
        val troopers = engine.troopers
        for (i in 0 until troopers.size) {
            val t = troopers[i]
            if (t.alive) {
                if (aliveTrooperCount == 0) leadRank = t.rank
                aliveTrooperCount++
            }
        }
        if (aliveTrooperCount != cachedSquadCount || leadRank != cachedLeadRank) {
            cachedSquadCount = aliveTrooperCount
            cachedLeadRank = leadRank
            val rankAbbr = if (leadRank > 0) RankTable.specFor(leadRank).abbrev else "PVT"
            cachedSquadLabel = "SQD $aliveTrooperCount ($rankAbbr)"
        }

        if (selOrd.ordinal != cachedOrdOrdinal || ordCount != cachedOrdCount) {
            cachedOrdOrdinal = selOrd.ordinal
            cachedOrdCount = ordCount
            cachedOrdHudLabel = "${selOrd.shortLabel}:$ordCount"
        }

        val hi = (if (engine.mode == GameMode.ARCADE_BLITZ) engine.saveData.arcadeHighScore else engine.saveData.campaignHighScore)
            .coerceAtLeast(engine.score)
        if (engine.score != cachedScore || hi != cachedHighScore) {
            cachedScore = engine.score
            cachedHighScore = hi
            cachedScoreLabel = "SCR ${engine.score.toString().padStart(6, '0')}  HI ${hi.toString().padStart(6, '0')}"
        }

        // Inset-safe dynamic HUD columns (non-overlapping across all aspect ratios & boss names)
        val contentLeft = leftX + lay.safeLeftInset + 12f
        val contentRight = leftX + lay.pauseButton.x - 10f
        val usableW = (contentRight - contentLeft).coerceAtLeast(480f)

        batch.begin()
        GameUiPrimitives.drawFittedLeftText(batch, sprites.font, layout, bp.label, contentLeft, hudCenterY, usableW * 0.13f, 0.56f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawFittedLeftText(batch, sprites.font, layout, cachedObjLabel, contentLeft + usableW * 0.14f, hudCenterY, usableW * 0.30f, 0.54f, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawFittedLeftText(batch, sprites.font, layout, cachedSquadLabel, contentLeft + usableW * 0.46f, hudCenterY, usableW * 0.16f, 0.52f, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.drawFittedLeftText(batch, sprites.font, layout, cachedOrdHudLabel, contentLeft + usableW * 0.63f, hudCenterY, usableW * 0.13f, 0.52f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawFittedRightText(batch, sprites.font, layout, cachedScoreLabel, contentRight, hudCenterY, usableW * 0.22f, 0.52f, GameUiPalette.TEXT_PRIMARY)

        // Rail labels (Pause uses Tier 1 vector icon)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "ALL", leftX + lay.fireteamAll.centerX, bottomY + lay.fireteamAll.centerY, 0.50f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "A", leftX + lay.fireteamAlpha.centerX, bottomY + lay.fireteamAlpha.centerY, 0.54f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "B", leftX + lay.fireteamBravo.centerX, bottomY + lay.fireteamBravo.centerY, 0.54f, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "C", leftX + lay.fireteamCharlie.centerX, bottomY + lay.fireteamCharlie.centerY, 0.54f, GameUiPalette.ACCENT_SUCCESS)

        // Compact numeric count badges for grenade & heavy ordnance (no text labels)
        drawCountBadgeText(
            batch, lay.grenadeButton, leftX, bottomY, grenCount,
            if (grenActive) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
        )
        drawCountBadgeText(
            batch, lay.heavyButton, leftX, bottomY, ordCount,
            if (ordActive) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
        )

        if (!toastMessage.isNullOrBlank()) {
            val col = if (toastWarning) GameUiPalette.ACCENT_DANGER else GameUiPalette.ACCENT_SUCCESS
            GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, toastMessage, leftX + worldW * 0.5f, bottomY + bar.y - 26f, usableW, 0.62f, col)
        }
        batch.end()
    }

    fun renderTitleScreen(
        engine: PlatoonEngine,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        batch.begin()
        backdropRenderer.drawCoverBackdrop(batch, sprites.bgMemorialHill, leftX, bottomY, worldW, worldH, 0.78f)
        batch.end()

        val lay = engine.layout
        val card = PlatoonUiControls.computeTitleCard(
            leftX, bottomY, worldW, worldH,
            lay.safeLeftInset, lay.safeRightInset, lay.safeTopInset, lay.safeBottomInset,
        )
        val hasSave = engine.saveData.activeCampaignSlot != null
        val btnH = PlatoonUiControls.MIN_TOUCH_TARGET
        val halfW = (card.w - 56f) * 0.5f

        titleCampaignBtn = SimRect(card.x + 24f, card.y + 232f, card.w - 48f, btnH)
        titleNewCampaignBtn = SimRect(card.x + 24f, card.y + 160f, halfW, btnH)
        titleArcadeBtn = SimRect(card.x + 32f + halfW, card.y + 160f, halfW, btnH)
        titleRulesetBtn = SimRect(card.x + 24f, card.y + 88f, card.w - 48f, btnH)
        val (howTo, settings, about) = PlatoonUiControls.computeTitleUtilityRects(
            leftX, bottomY, worldW, worldH,
            lay.safeLeftInset, lay.safeRightInset, lay.safeTopInset, lay.safeBottomInset,
        )
        titleHowToBtn = howTo
        titleSettingsBtn = settings
        titleAboutBtn = about

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, GameUiPalette.ACCENT_PRIMARY)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, titleCampaignBtn, GameUiPalette.ACCENT_PRIMARY, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, titleNewCampaignBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, titleArcadeBtn, GameUiPalette.ACCENT_WARN, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, titleRulesetBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, titleHowToBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        PlatoonUiIcons.drawHelpIcon(shapes, titleHowToBtn.centerX, titleHowToBtn.centerY, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, 0.92f)
        GameUiPrimitives.drawButtonFilled(shapes, titleSettingsBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        PlatoonUiIcons.drawSettingsGearIcon(shapes, titleSettingsBtn.centerX, titleSettingsBtn.centerY, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, 0.92f)
        GameUiPrimitives.drawButtonFilled(shapes, titleAboutBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        PlatoonUiIcons.drawInfoIcon(shapes, titleAboutBtn.centerX, titleAboutBtn.centerY, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, 0.92f)
        shapes.end()

        batch.begin()
        val cx = card.centerX
        val innerW = card.w - 48f
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "POCKET PLATOON", cx, card.y + card.h - 32f, innerW, 0.92f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "16-BIT TACTICAL SQUAD COMMAND", cx, card.y + card.h - 62f, innerW, 0.48f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(
            batch, sprites.font, layout,
            "CAMPAIGN HI ${engine.saveData.campaignHighScore}   ARCADE HI ${engine.saveData.arcadeHighScore}",
            cx, card.y + card.h - 90f, innerW, 0.48f, GameUiPalette.TEXT_SECONDARY,
        )

        val primaryLabel = if (hasSave) {
            val sl = engine.saveData.activeCampaignSlot!!
            "CONTINUE CAMPAIGN (T${sl.theater}-M${sl.mission})"
        } else {
            "START CAMPAIGN"
        }
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, primaryLabel, titleCampaignBtn.centerX, titleCampaignBtn.centerY, titleCampaignBtn.w - 16f, 0.58f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, if (hasSave) "NEW CAMPAIGN" else "BRIEFING", titleNewCampaignBtn.centerX, titleNewCampaignBtn.centerY, titleNewCampaignBtn.w - 14f, 0.50f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "ARCADE BLITZ", titleArcadeBtn.centerX, titleArcadeBtn.centerY, titleArcadeBtn.w - 14f, 0.52f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "RULESET: ${engine.settings.preferredRuleset.label}", titleRulesetBtn.centerX, titleRulesetBtn.centerY, titleRulesetBtn.w - 16f, 0.52f, GameUiPalette.ACCENT_SUCCESS)
        batch.end()
    }

    fun renderOverlayModals(
        engine: PlatoonEngine,
        buildInfo: AppBuildInfo,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        systemReducedMotion: Boolean = false,
    ) {
        when (activeModal) {
            ActiveModal.SETTINGS -> renderSettingsModal(engine, systemReducedMotion, batch, shapes, leftX, bottomY, worldW, worldH)
            ActiveModal.HOW_TO_PLAY -> renderHowToPlayModal(engine, batch, shapes, leftX, bottomY, worldW, worldH)
            ActiveModal.ABOUT -> renderAboutModal(engine, buildInfo, batch, shapes, leftX, bottomY, worldW, worldH)
            ActiveModal.RESET_CONFIRM -> renderResetConfirmModal(engine, batch, shapes, leftX, bottomY, worldW, worldH)
            ActiveModal.NEW_CAMPAIGN_CONFIRM -> renderNewCampaignConfirmModal(engine, batch, shapes, leftX, bottomY, worldW, worldH)
            ActiveModal.NONE -> when (engine.phase) {
                GamePhase.PAUSED -> renderPauseModal(engine, batch, shapes, leftX, bottomY, worldW, worldH)
                GamePhase.PHASE_DEBRIEF -> renderDebriefModal(engine, batch, shapes, leftX, bottomY, worldW, worldH)
                GamePhase.VICTORY, GamePhase.GAME_OVER -> renderEndModal(engine, batch, shapes, leftX, bottomY, worldW, worldH)
                else -> {}
            }
        }
    }

    private fun renderPauseModal(
        engine: PlatoonEngine,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val lay = engine.layout
        val card = PlatoonUiControls.centeredCard(
            leftX, bottomY, worldW, worldH, 400f, 380f,
            lay.safeLeftInset, lay.safeRightInset, lay.safeTopInset, lay.safeBottomInset,
        )
        val btnH = PlatoonUiControls.MIN_TOUCH_TARGET
        val gap = PlatoonUiControls.MIN_GAP
        quaternaryModalBtn = SimRect(card.x + 24f, card.y + 18f, card.w - 48f, btnH)
        tertiaryModalBtn = SimRect(card.x + 24f, quaternaryModalBtn.y + btnH + gap, card.w - 48f, btnH)
        secondaryModalBtn = SimRect(card.x + 24f, tertiaryModalBtn.y + btnH + gap, card.w - 48f, btnH)
        primaryModalBtn = SimRect(card.x + 24f, secondaryModalBtn.y + btnH + gap, card.w - 48f, btnH)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryModalBtn, GameUiPalette.ACCENT_PRIMARY, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        PlatoonUiIcons.drawRestartIcon(shapes, secondaryModalBtn.x + PlatoonUiControls.ICON_INSET_X, secondaryModalBtn.centerY, GameUiPalette.ACCENT_PRIMARY, 0.82f)
        GameUiPrimitives.drawButtonFilled(shapes, tertiaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        PlatoonUiIcons.drawSettingsGearIcon(shapes, tertiaryModalBtn.x + PlatoonUiControls.ICON_INSET_X, tertiaryModalBtn.centerY, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, 0.82f)
        GameUiPrimitives.drawButtonFilled(shapes, quaternaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        PlatoonUiIcons.drawHomeIcon(shapes, quaternaryModalBtn.x + PlatoonUiControls.ICON_INSET_X, quaternaryModalBtn.centerY, GameUiPalette.ACCENT_WARN, GameUiPalette.SURFACE_ELEVATED, 0.82f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "OPERATION PAUSED", card.centerX, card.y + card.h - 36f, card.w - 40f, 0.80f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "RESUME", primaryModalBtn.centerX, primaryModalBtn.centerY, primaryModalBtn.w - 16f, 0.62f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "RESTART PHASE", secondaryModalBtn.centerX + PlatoonUiControls.ICON_TEXT_SHIFT_X, secondaryModalBtn.centerY, secondaryModalBtn.w - 56f, 0.56f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "SETTINGS", tertiaryModalBtn.centerX + PlatoonUiControls.ICON_TEXT_SHIFT_X, tertiaryModalBtn.centerY, tertiaryModalBtn.w - 56f, 0.56f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "MAIN MENU", quaternaryModalBtn.centerX + PlatoonUiControls.ICON_TEXT_SHIFT_X, quaternaryModalBtn.centerY, quaternaryModalBtn.w - 56f, 0.56f, GameUiPalette.ACCENT_WARN)
        batch.end()
    }

    private fun renderDebriefModal(
        engine: PlatoonEngine,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val deb = engine.lastDebrief ?: return
        val lay = engine.layout
        val card = PlatoonUiControls.centeredCard(
            leftX, bottomY, worldW, worldH, 500f, 410f,
            lay.safeLeftInset, lay.safeRightInset, lay.safeTopInset, lay.safeBottomInset,
        )
        primaryModalBtn = SimRect(card.x + 24f, card.y + 18f, card.w - 48f, PlatoonUiControls.MIN_TOUCH_TARGET)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryModalBtn, GameUiPalette.ACCENT_SUCCESS, 12f)
        shapes.end()

        val innerW = card.w - 48f
        batch.begin()
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "PHASE CLEAR! ${deb.missionLabel}", card.centerX, card.y + card.h - 34f, innerW, 0.78f, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.drawFittedCenteredText(
            batch, sprites.font, layout,
            "SCORE +${deb.phaseScore}  POW SAVED ${deb.hostagesSaved}  CIV BONUS +${deb.cleanCivilianBonus}",
            card.centerX, card.y + card.h - 68f, innerW, 0.46f, GameUiPalette.TEXT_SECONDARY,
        )
        var ry = card.y + card.h - 110f
        val promoCount = deb.promotions.size.coerceAtMost(5)
        for (i in 0 until promoCount) {
            val p = deb.promotions[i]
            val oldAbbr = RankTable.specFor(p.oldRank).abbrev
            val newAbbr = RankTable.specFor(p.newRank).abbrev
            GameUiPrimitives.drawFittedLeftText(batch, sprites.font, layout, "${p.name}: $oldAbbr -> $newAbbr (KILLS ${p.kills})", card.x + 24f, ry, innerW, 0.52f, GameUiPalette.TEXT_PRIMARY)
            ry -= 30f
        }
        if (deb.fallenInPhase.isNotEmpty()) {
            GameUiPrimitives.drawFittedLeftText(batch, sprites.font, layout, "FALLEN THIS PHASE: ${deb.fallenInPhase.joinToString { it.name }}", card.x + 24f, card.y + 102f, innerW, 0.46f, GameUiPalette.ACCENT_DANGER)
        }
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "NEXT BRIEFING", primaryModalBtn.centerX, primaryModalBtn.centerY, primaryModalBtn.w - 16f, 0.64f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderEndModal(
        engine: PlatoonEngine,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val isWin = engine.phase == GamePhase.VICTORY
        val lay = engine.layout
        val card = PlatoonUiControls.centeredCard(
            leftX, bottomY, worldW, worldH, 460f, 340f,
            lay.safeLeftInset, lay.safeRightInset, lay.safeTopInset, lay.safeBottomInset,
        )
        val btnH = PlatoonUiControls.MIN_TOUCH_TARGET
        secondaryModalBtn = SimRect(card.x + 24f, card.y + 18f, card.w - 48f, btnH)
        primaryModalBtn = SimRect(card.x + 24f, secondaryModalBtn.y + btnH + 10f, card.w - 48f, btnH)

        val borderCol = if (isWin) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_DANGER
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, borderCol)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryModalBtn, borderCol, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        PlatoonUiIcons.drawHomeIcon(shapes, secondaryModalBtn.x + PlatoonUiControls.ICON_INSET_X, secondaryModalBtn.centerY, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, 0.82f)
        shapes.end()

        val innerW = card.w - 48f
        batch.begin()
        val title = if (isWin) "MISSION ACCOMPLISHED!" else "PLATOON LOST"
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, title, card.centerX, card.y + card.h - 40f, innerW, 0.80f, borderCol)
        val hi = if (engine.mode == GameMode.ARCADE_BLITZ) engine.saveData.arcadeHighScore else engine.saveData.campaignHighScore
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "FINAL SCORE: ${engine.score}   BEST: $hi", card.centerX, card.y + card.h - 88f, innerW, 0.56f, GameUiPalette.TEXT_PRIMARY)
        if (engine.newHighScoreAchieved) {
            GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "NEW BEST!", card.centerX, card.y + card.h - 122f, innerW, 0.62f, GameUiPalette.ACCENT_WARN)
        }
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "PLAY AGAIN", primaryModalBtn.centerX, primaryModalBtn.centerY, primaryModalBtn.w - 16f, 0.62f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "MAIN MENU", secondaryModalBtn.centerX + PlatoonUiControls.ICON_TEXT_SHIFT_X, secondaryModalBtn.centerY, secondaryModalBtn.w - 56f, 0.56f, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderSettingsModal(
        engine: PlatoonEngine,
        systemReducedMotion: Boolean,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val lay = engine.layout
        val card = PlatoonUiControls.computeSettingsCard(
            leftX, bottomY, worldW, worldH,
            lay.safeLeftInset, lay.safeRightInset, lay.safeTopInset, lay.safeBottomInset,
        )
        val btnH = PlatoonUiControls.MIN_TOUCH_TARGET
        val gap = PlatoonUiControls.MIN_GAP
        val colW = (card.w - 56f) * 0.5f
        val leftColX = card.x + 24f
        val rightColX = card.x + card.w - colW - 24f

        val row0Y = card.y + 14f
        val row1Y = row0Y + btnH + gap
        val row2Y = row1Y + btnH + gap
        val row3Y = row2Y + btnH + gap
        val row4Y = row3Y + btnH + gap

        settingSoundBtn = SimRect(leftColX, row4Y, colW, btnH)
        settingMusicBtn = SimRect(leftColX, row3Y, colW, btnH)
        settingHapticsBtn = SimRect(leftColX, row2Y, colW, btnH)
        settingControlsBtn = SimRect(leftColX, row1Y, colW, btnH)
        settingLeftHandedBtn = SimRect(rightColX, row4Y, colW, btnH)
        settingAutoFireBtn = SimRect(rightColX, row3Y, colW, btnH)
        settingRulesetBtn = SimRect(rightColX, row2Y, colW, btnH)
        settingReducedMotionBtn = SimRect(rightColX, row1Y, colW, btnH)

        val bottomBtnW = (card.w - 64f) / 3f
        settingAboutBtn = SimRect(card.x + 24f, row0Y, bottomBtnW, btnH)
        settingResetBtn = SimRect(card.x + 32f + bottomBtnW, row0Y, bottomBtnW, btnH)
        settingCloseBtn = SimRect(card.x + 40f + bottomBtnW * 2f, row0Y, bottomBtnW, btnH)
        modalCloseXBtn = PlatoonUiControls.modalCloseXRect(card)

        val st = engine.settings
        val musicOn = st.musicMode != com.happypuppy.pocketplatoon.sim.MusicMode.OFF
        val effectiveRm = st.reducedMotion || systemReducedMotion

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, modalCloseXBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        PlatoonUiIcons.drawCloseIcon(shapes, modalCloseXBtn.centerX, modalCloseXBtn.centerY, GameUiPalette.TEXT_PRIMARY, 0.86f)
        GameUiPrimitives.drawButtonFilled(shapes, settingSoundBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, settingMusicBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, settingHapticsBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, settingControlsBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, settingLeftHandedBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, settingAutoFireBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, settingRulesetBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, settingReducedMotionBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, settingAboutBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        PlatoonUiIcons.drawSpeakerIcon(
            shapes, settingSoundBtn.x + PlatoonUiControls.ICON_INSET_X, settingSoundBtn.centerY,
            if (st.soundEnabled) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
            muted = !st.soundEnabled, scale = 0.80f,
        )
        PlatoonUiIcons.drawMusicIcon(
            shapes, settingMusicBtn.x + PlatoonUiControls.ICON_INSET_X, settingMusicBtn.centerY,
            if (musicOn) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            muted = !musicOn, scale = 0.80f,
        )
        PlatoonUiIcons.drawHapticsIcon(
            shapes, settingHapticsBtn.x + PlatoonUiControls.ICON_INSET_X, settingHapticsBtn.centerY,
            if (st.hapticsEnabled) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.TEXT_SECONDARY,
            GameUiPalette.SURFACE_ELEVATED, muted = !st.hapticsEnabled, scale = 0.80f,
        )
        PlatoonUiIcons.drawMotionIcon(
            shapes, settingReducedMotionBtn.x + PlatoonUiControls.ICON_INSET_X, settingReducedMotionBtn.centerY,
            if (effectiveRm) GameUiPalette.ACCENT_WARN else GameUiPalette.TEXT_SECONDARY,
            reduced = effectiveRm, scale = 0.80f,
        )
        PlatoonUiIcons.drawInfoIcon(
            shapes, settingAboutBtn.x + PlatoonUiControls.ICON_INSET_X, settingAboutBtn.centerY,
            GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.78f,
        )
        GameUiPrimitives.drawButtonFilled(shapes, settingResetBtn, Color.valueOf("3B1626"), 10f)
        GameUiPrimitives.drawButtonFilled(shapes, settingCloseBtn, GameUiPalette.ACCENT_PRIMARY, 12f)
        shapes.end()

        val rmLabel = if (systemReducedMotion) {
            "REDUCED MOTION: ON (SYS)"
        } else {
            "REDUCED MOTION: ${if (st.reducedMotion) "ON" else "OFF"}"
        }
        batch.begin()
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "SETTINGS", card.centerX, card.y + card.h - 42f, card.w - 180f, 0.80f, GameUiPalette.TEXT_PRIMARY)
        drawSettingText(batch, settingSoundBtn, "SFX: ${if (st.soundEnabled) "ON" else "OFF"}", st.soundEnabled, shiftX = PlatoonUiControls.ICON_TEXT_SHIFT_X)
        drawSettingText(batch, settingMusicBtn, "MUSIC: ${st.musicMode.label}", musicOn, shiftX = PlatoonUiControls.ICON_TEXT_SHIFT_X)
        drawSettingText(batch, settingHapticsBtn, "HAPTICS: ${if (st.hapticsEnabled) "ON" else "OFF"}", st.hapticsEnabled, shiftX = PlatoonUiControls.ICON_TEXT_SHIFT_X)
        drawSettingText(batch, settingControlsBtn, "INPUT: ${st.controlScheme.label}", true)
        drawSettingText(batch, settingLeftHandedBtn, "LEFT-HANDED: ${if (st.leftHanded) "ON" else "OFF"}", st.leftHanded)
        drawSettingText(batch, settingAutoFireBtn, "AUTO-FIRE: ${if (st.autoFireAssist) "ON" else "OFF"}", st.autoFireAssist)
        drawSettingText(batch, settingRulesetBtn, "RULES: ${st.preferredRuleset.label}", st.preferredRuleset == Ruleset.TACTICAL)
        drawSettingText(batch, settingReducedMotionBtn, rmLabel, effectiveRm, shiftX = PlatoonUiControls.ICON_TEXT_SHIFT_X, scale = 0.44f)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "ABOUT", settingAboutBtn.centerX + PlatoonUiControls.ICON_TEXT_SHIFT_X, settingAboutBtn.centerY, settingAboutBtn.w - 50f, 0.48f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "RESET PROGRESS", settingResetBtn.centerX, settingResetBtn.centerY, settingResetBtn.w - 14f, 0.46f, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "DONE", settingCloseBtn.centerX, settingCloseBtn.centerY, settingCloseBtn.w - 16f, 0.62f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderResetConfirmModal(
        engine: PlatoonEngine,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val lay = engine.layout
        val card = PlatoonUiControls.centeredCard(
            leftX, bottomY, worldW, worldH, 480f, 260f,
            lay.safeLeftInset, lay.safeRightInset, lay.safeTopInset, lay.safeBottomInset,
        )
        val btnW = (card.w - 60f) * 0.5f
        val btnH = PlatoonUiControls.MIN_TOUCH_TARGET
        resetConfirmCancelBtn = SimRect(card.x + 24f, card.y + 20f, btnW, btnH)
        resetConfirmYesBtn = SimRect(card.x + card.w - 24f - btnW, card.y + 20f, btnW, btnH)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, resetConfirmCancelBtn, GameUiPalette.ACCENT_PRIMARY, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, resetConfirmYesBtn, GameUiPalette.ACCENT_DANGER, 12f)
        shapes.end()

        val innerW = card.w - 48f
        batch.begin()
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "RESET ALL PROGRESS?", card.centerX, card.y + card.h - 46f, innerW, 0.72f, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, RESET_CONFIRM_BODY, card.centerX, card.y + card.h - 98f, innerW, 0.44f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "CANCEL", resetConfirmCancelBtn.centerX, resetConfirmCancelBtn.centerY, btnW - 16f, 0.58f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "RESET", resetConfirmYesBtn.centerX, resetConfirmYesBtn.centerY, btnW - 16f, 0.58f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderNewCampaignConfirmModal(
        engine: PlatoonEngine,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val lay = engine.layout
        val card = PlatoonUiControls.centeredCard(
            leftX, bottomY, worldW, worldH, 480f, 260f,
            lay.safeLeftInset, lay.safeRightInset, lay.safeTopInset, lay.safeBottomInset,
        )
        val btnW = (card.w - 60f) * 0.5f
        val btnH = PlatoonUiControls.MIN_TOUCH_TARGET
        newCampaignConfirmCancelBtn = SimRect(card.x + 24f, card.y + 20f, btnW, btnH)
        newCampaignConfirmYesBtn = SimRect(card.x + card.w - 24f - btnW, card.y + 20f, btnW, btnH)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, newCampaignConfirmCancelBtn, GameUiPalette.ACCENT_PRIMARY, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, newCampaignConfirmYesBtn, GameUiPalette.ACCENT_DANGER, 12f)
        shapes.end()

        val innerW = card.w - 48f
        batch.begin()
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "OVERWRITE CAMPAIGN?", card.centerX, card.y + card.h - 46f, innerW, 0.72f, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, NEW_CAMPAIGN_CONFIRM_BODY, card.centerX, card.y + card.h - 98f, innerW, 0.44f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "CANCEL", newCampaignConfirmCancelBtn.centerX, newCampaignConfirmCancelBtn.centerY, btnW - 16f, 0.58f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "OVERWRITE", newCampaignConfirmYesBtn.centerX, newCampaignConfirmYesBtn.centerY, btnW - 16f, 0.58f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderHowToPlayModal(
        engine: PlatoonEngine,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val lay = engine.layout
        val card = PlatoonUiControls.computeHowToCard(
            leftX, bottomY, worldW, worldH,
            lay.safeLeftInset, lay.safeRightInset, lay.safeTopInset, lay.safeBottomInset,
        )
        modalCloseBtn = SimRect(card.x + 24f, card.y + 18f, card.w - 48f, PlatoonUiControls.MIN_TOUCH_TARGET)
        modalCloseXBtn = PlatoonUiControls.modalCloseXRect(card)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, modalCloseXBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        PlatoonUiIcons.drawCloseIcon(shapes, modalCloseXBtn.centerX, modalCloseXBtn.centerY, GameUiPalette.TEXT_PRIMARY, 0.86f)
        GameUiPrimitives.drawButtonFilled(shapes, modalCloseBtn, GameUiPalette.ACCENT_PRIMARY, 12f)
        PlatoonUiIcons.drawBackArrowIcon(shapes, modalCloseBtn.centerX - 46f, modalCloseBtn.centerY, GameUiPalette.BG_CANVAS, 0.86f)
        shapes.end()

        val maxLineW = card.w - 52f
        batch.begin()
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "HOW TO COMMAND", card.centerX, card.y + card.h - 42f, card.w - 180f, 0.78f, GameUiPalette.ACCENT_PRIMARY)
        var y = card.y + card.h - 102f
        for (i in 0 until HOW_TO_PLAY_LINES.size) {
            GameUiPrimitives.drawFittedLeftText(batch, sprites.font, layout, HOW_TO_PLAY_LINES[i], card.x + 26f, y, maxLineW, 0.45f, GameUiPalette.TEXT_PRIMARY)
            y -= 36f
        }
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "BACK", modalCloseBtn.centerX + 12f, modalCloseBtn.centerY, modalCloseBtn.w - 60f, 0.62f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderAboutModal(
        engine: PlatoonEngine,
        buildInfo: AppBuildInfo,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val lay = engine.layout
        val card = PlatoonUiControls.computeAboutCard(
            leftX, bottomY, worldW, worldH,
            lay.safeLeftInset, lay.safeRightInset, lay.safeTopInset, lay.safeBottomInset,
        )
        val btnH = PlatoonUiControls.MIN_TOUCH_TARGET
        val halfW = (card.w - 56f) * 0.5f
        modalCloseBtn = SimRect(card.x + 24f, card.y + 18f, card.w - 48f, btnH)
        aboutPrivacyBtn = SimRect(card.x + 24f, modalCloseBtn.y + btnH + 10f, halfW, btnH)
        aboutRateBtn = SimRect(card.x + 32f + halfW, modalCloseBtn.y + btnH + 10f, halfW, btnH)
        modalCloseXBtn = PlatoonUiControls.modalCloseXRect(card)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, GameUiPalette.ACCENT_PRIMARY)
        val trustPillW = (card.w - 64f).coerceAtMost(380f)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, modalCloseXBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        PlatoonUiIcons.drawCloseIcon(shapes, modalCloseXBtn.centerX, modalCloseXBtn.centerY, GameUiPalette.TEXT_PRIMARY, 0.86f)
        GameUiPrimitives.drawRoundedRectFilled(shapes, card.centerX - trustPillW * 0.5f, card.y + card.h - 200f, trustPillW, 30f, 15f, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, aboutPrivacyBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, aboutRateBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, modalCloseBtn, GameUiPalette.ACCENT_PRIMARY, 12f)
        shapes.end()

        val innerW = card.w - 48f
        batch.begin()
        batch.draw(sprites.happyPuppyLogo, card.centerX - 38f, card.y + card.h - 94f, 76f, 76f)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "POCKET PLATOON", card.centerX, card.y + card.h - 114f, innerW, 0.74f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(
            batch, sprites.font, layout,
            "v${buildInfo.versionName} (${buildInfo.versionCode}) - Happy Puppy Apps",
            card.centerX, card.y + card.h - 142f, innerW, 0.44f, GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawFittedCenteredText(
            batch, sprites.font, layout,
            "Offline - Ad-free - No data collected",
            card.centerX, card.y + card.h - 185f, trustPillW - 22f, 0.43f, GameUiPalette.ACCENT_SUCCESS,
        )
        GameUiPrimitives.drawFittedCenteredText(
            batch, sprites.font, layout,
            ABOUT_TAGLINE,
            card.centerX, card.y + card.h - 224f, innerW, 0.44f, GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "PRIVACY", aboutPrivacyBtn.centerX, aboutPrivacyBtn.centerY, aboutPrivacyBtn.w - 14f, 0.50f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "RATE APP", aboutRateBtn.centerX, aboutRateBtn.centerY, aboutRateBtn.w - 14f, 0.50f, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawFittedCenteredText(batch, sprites.font, layout, "CLOSE", modalCloseBtn.centerX, modalCloseBtn.centerY, modalCloseBtn.w - 16f, 0.60f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun drawSettingText(
        batch: SpriteBatch,
        rect: SimRect,
        text: String,
        enabled: Boolean,
        shiftX: Float = 0f,
        scale: Float = 0.48f,
    ) {
        val availW = if (shiftX > 0f) rect.w - 50f else rect.w - 20f
        GameUiPrimitives.drawFittedCenteredText(
            batch, sprites.font, layout, text, rect.centerX + shiftX, rect.centerY, availW, scale,
            if (enabled) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
        )
    }

    private fun drawRailButtonOffset(shapes: ShapeRenderer, rect: SimRect, leftX: Float, bottomY: Float, active: Boolean, accent: Color) {
        tmpColor.set(
            if (active) accent.r * 0.28f else GameUiPalette.SURFACE_HUD.r,
            if (active) accent.g * 0.28f else GameUiPalette.SURFACE_HUD.g,
            if (active) accent.b * 0.28f else GameUiPalette.SURFACE_HUD.b,
            0.92f,
        )
        GameUiPrimitives.drawButtonFilledOffset(shapes, rect, leftX, bottomY, tmpColor, 10f)
    }

    private fun drawOrdnanceIcon(
        shapes: ShapeRenderer,
        type: OrdnanceType,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
    ) {
        when (type) {
            OrdnanceType.GRENADE -> PlatoonUiIcons.drawGrenadeIcon(shapes, cx, cy, color, bgCutout, 1.02f)
            OrdnanceType.ROCKET -> PlatoonUiIcons.drawRocketIcon(shapes, cx, cy, color, bgCutout, 1.04f)
            OrdnanceType.HOMING -> PlatoonUiIcons.drawHomingMissileIcon(shapes, cx, cy, color, bgCutout, 1.04f)
            OrdnanceType.EMP -> PlatoonUiIcons.drawEmpPulseIcon(shapes, cx, cy, color, 1.02f)
            OrdnanceType.AIRSTRIKE -> PlatoonUiIcons.drawAirstrikeIcon(shapes, cx, cy, color, 1.04f)
        }
    }

    private fun countBadgeWidth(count: Int): Float = when {
        count >= 100 -> BADGE_WIDTH_3
        count >= 10 -> BADGE_WIDTH_2
        else -> BADGE_WIDTH_1
    }

    private fun countString(count: Int): String {
        val clamped = count.coerceAtLeast(0)
        if (clamped < COUNT_STRINGS.size) return COUNT_STRINGS[clamped]
        if (clamped != cachedOverflowCount) {
            cachedOverflowCount = clamped
            cachedOverflowLabel = clamped.toString()
        }
        return cachedOverflowLabel
    }

    private fun drawCountBadgePill(
        shapes: ShapeRenderer,
        rect: SimRect,
        leftX: Float,
        bottomY: Float,
        count: Int,
        bg: Color,
    ) {
        val bw = countBadgeWidth(count)
        val bx = leftX + rect.x + rect.w - bw - BADGE_MARGIN
        val by = bottomY + rect.y + BADGE_MARGIN
        GameUiPrimitives.drawRoundedRectFilled(shapes, bx, by, bw, BADGE_HEIGHT, BADGE_RADIUS, bg)
    }

    private fun drawCountBadgeText(
        batch: SpriteBatch,
        rect: SimRect,
        leftX: Float,
        bottomY: Float,
        count: Int,
        textColor: Color,
    ) {
        val bw = countBadgeWidth(count)
        val bcx = leftX + rect.x + rect.w - BADGE_MARGIN - bw * 0.5f
        val bcy = bottomY + rect.y + BADGE_MARGIN + BADGE_HEIGHT * 0.5f
        GameUiPrimitives.drawFittedCenteredText(
            batch,
            sprites.font,
            layout,
            countString(count),
            bcx,
            bcy,
            bw - 6f,
            BADGE_TEXT_SCALE,
            textColor,
        )
    }

    companion object {
        private const val ACTION_ICON_OFFSET_X = 4f
        private const val ACTION_ICON_OFFSET_Y = 6f
        private const val BADGE_HEIGHT = 19f
        private const val BADGE_RADIUS = 7f
        private const val BADGE_MARGIN = 3f
        private const val BADGE_WIDTH_1 = 22f
        private const val BADGE_WIDTH_2 = 28f
        private const val BADGE_WIDTH_3 = 34f
        private const val BADGE_TEXT_SCALE = 0.40f
        private val COUNT_STRINGS: Array<String> = Array(100) { it.toString() }

        val HOW_TO_PLAY_LINES: List<String> = listOf(
            "1. LEFT STICK moves squad / vehicles; RIGHT STICK aims & fires rifles.",
            "2. RIFLES never hit allies, but cannot break huts, turrets, or tanks.",
            "3. GRENADES, ROCKETS, HOMING & AIRSTRIKES demolish structures.",
            "4. EMP GRENADES stun turrets, laser gates & boss shields for 4.5s.",
            "5. LEFT RAIL splits fireteams (A/B/C); idle teams hold overwatch.",
            "6. RIDE JEEPS, SKIDOOS, TANKS & CHOPPERS; escort POWs to green LZ.",
        )
        const val RESET_CONFIRM_BODY = "Clears campaign save, Memorial Hill & high scores."
        const val NEW_CAMPAIGN_CONFIRM_BODY = "Replaces active campaign progress & Memorial Hill."
        const val ABOUT_TAGLINE = "16-bit tactical squad action inspired by Amiga classics."
    }
}
