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

    // About / Reset confirm / HowToPlay buttons
    var aboutPrivacyBtn = SimRect()
    var aboutRateBtn = SimRect()
    var modalCloseBtn = SimRect()
    var modalCloseXBtn = SimRect()
    var resetConfirmYesBtn = SimRect()
    var resetConfirmCancelBtn = SimRect()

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

        // Top HUD Bar
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, bottomY + bar.y, worldW, bar.h)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, bottomY + bar.y, worldW, 2f)

        // Pause Button (>= 48 u, Tier 1 vector pause bars)
        val pauseR = translateRect(lay.pauseButton, leftX, bottomY)
        GameUiPrimitives.drawButtonFilled(shapes, pauseR, GameUiPalette.SURFACE_ELEVATED, 10f)
        PlatoonUiIcons.drawPauseIcon(shapes, pauseR.centerX, pauseR.centerY, GameUiPalette.TEXT_PRIMARY)

        // Left Fireteam Rail
        drawRailButton(shapes, translateRect(lay.fireteamAll, leftX, bottomY), engine.activeFireteam == FireteamId.ALL, GameUiPalette.ACCENT_PRIMARY)
        drawRailButton(shapes, translateRect(lay.fireteamAlpha, leftX, bottomY), engine.activeFireteam == FireteamId.ALPHA, GameUiPalette.ACCENT_PRIMARY)
        drawRailButton(shapes, translateRect(lay.fireteamBravo, leftX, bottomY), engine.activeFireteam == FireteamId.BRAVO, GameUiPalette.ACCENT_WARN)
        drawRailButton(shapes, translateRect(lay.fireteamCharlie, leftX, bottomY), engine.activeFireteam == FireteamId.CHARLIE, GameUiPalette.ACCENT_SUCCESS)
        drawRailButton(shapes, translateRect(lay.splitButton, leftX, bottomY), engine.isSquadSplit, GameUiPalette.ACCENT_WARN)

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

        // Action buttons
        val grenR = translateRect(lay.grenadeButton, leftX, bottomY)
        val heavyR = translateRect(lay.heavyButton, leftX, bottomY)
        val cycleR = translateRect(lay.cycleButton, leftX, bottomY)
        GameUiPrimitives.drawButtonFilled(shapes, grenR, GameUiPalette.SURFACE_HUD, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, heavyR, GameUiPalette.SURFACE_HUD, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, cycleR, GameUiPalette.SURFACE_ELEVATED, 10f)

        val (canBoard, isMounted) = engine.canBoardOrExitVehicle()
        val boardR = translateRect(lay.boardExitButton, leftX, bottomY)
        if (canBoard) {
            GameUiPrimitives.drawButtonFilled(
                shapes,
                boardR,
                if (isMounted) GameUiPalette.ACCENT_WARN else GameUiPalette.ACCENT_SUCCESS,
                12f,
            )
        }
        shapes.end()

        // HUD & Control Text
        batch.begin()
        val hudCenterY = bottomY + bar.centerY
        val bp = engine.currentBlueprint
        val structsLeft = engine.structures.count { it.mandatory && !it.destroyed }
        val hostagesLeft = engine.hostages.count { it.alive && !it.extracted }
        val objLabel = when {
            engine.mode == GameMode.ARCADE_BLITZ -> "WAVE ${engine.arcadeWave}  FOES ${engine.enemies.count { it.alive }}"
            engine.boss != null && !engine.boss!!.defeated -> "BOSS: ${engine.boss!!.type.title}"
            hostagesLeft > 0 -> "HUTS $structsLeft  POW $hostagesLeft"
            else -> "TARGETS $structsLeft"
        }

        val aliveTroopers = engine.troopers.filter { it.alive }
        val leadRank = aliveTroopers.firstOrNull()?.let { RankTable.specFor(it.rank).abbrev } ?: "PVT"
        val ordCount = engine.inventory.count(engine.selectedOrdnance)
        val hi = if (engine.mode == GameMode.ARCADE_BLITZ) engine.saveData.arcadeHighScore else engine.saveData.campaignHighScore

        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, bp.label, leftX + 16f, hudCenterY, 0.56f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, sprites.font, layout, objLabel, leftX + 135f, hudCenterY, 0.54f, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout,
            "SQD ${aliveTroopers.size} ($leadRank)",
            leftX + 380f, hudCenterY, 0.52f, GameUiPalette.ACCENT_SUCCESS,
        )
        GameUiPrimitives.drawLeftText(
            batch, sprites.font, layout,
            "${engine.selectedOrdnance.shortLabel}:$ordCount",
            leftX + 540f, hudCenterY, 0.52f, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawRightText(
            batch, sprites.font, layout,
            "SCR ${engine.score.toString().padStart(6, '0')}  HI ${hi.coerceAtLeast(engine.score).toString().padStart(6, '0')}",
            leftX + worldW - 76f, hudCenterY, 0.52f, GameUiPalette.TEXT_PRIMARY,
        )

        // Rail labels (Pause uses Tier 1 vector icon)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "ALL", leftX + lay.fireteamAll.centerX, bottomY + lay.fireteamAll.centerY, 0.50f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "A", leftX + lay.fireteamAlpha.centerX, bottomY + lay.fireteamAlpha.centerY, 0.54f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "B", leftX + lay.fireteamBravo.centerX, bottomY + lay.fireteamBravo.centerY, 0.54f, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "C", leftX + lay.fireteamCharlie.centerX, bottomY + lay.fireteamCharlie.centerY, 0.54f, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, if (engine.isSquadSplit) "JOIN" else "SPLT", leftX + lay.splitButton.centerX, bottomY + lay.splitButton.centerY, 0.44f, GameUiPalette.TEXT_PRIMARY)

        // Action button labels
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "GRN ${engine.inventory.grenades}", grenR.centerX, grenR.centerY, 0.46f, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "${engine.selectedOrdnance.shortLabel} $ordCount", heavyR.centerX, heavyR.centerY, 0.44f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "SWAP", cycleR.centerX, cycleR.centerY, 0.44f, GameUiPalette.TEXT_SECONDARY)
        if (canBoard) {
            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, if (isMounted) "EXIT" else "RIDE", boardR.centerX, boardR.centerY, 0.48f, GameUiPalette.BG_CANVAS)
        }

        if (!toastMessage.isNullOrBlank()) {
            val col = if (toastWarning) GameUiPalette.ACCENT_DANGER else GameUiPalette.ACCENT_SUCCESS
            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, toastMessage, leftX + worldW * 0.5f, bottomY + bar.y - 26f, 0.62f, col)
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

        val cardW = 420f
        val cardH = 376f
        val cardX = leftX + (worldW - cardW) * 0.5f
        val cardY = bottomY + (worldH - cardH) * 0.5f
        val hasSave = engine.saveData.activeCampaignSlot != null

        titleCampaignBtn = SimRect(cardX + 24f, cardY + cardH - 172f, cardW - 48f, 52f)
        titleNewCampaignBtn = SimRect(cardX + 24f, cardY + cardH - 232f, (cardW - 56f) * 0.5f, 48f)
        titleArcadeBtn = SimRect(cardX + 32f + (cardW - 56f) * 0.5f, cardY + cardH - 232f, (cardW - 56f) * 0.5f, 48f)
        titleRulesetBtn = SimRect(cardX + 24f, cardY + cardH - 292f, cardW - 48f, 48f)
        val subW = (cardW - 64f) / 3f
        titleHowToBtn = SimRect(cardX + 24f, cardY + 20f, subW, 48f)
        titleSettingsBtn = SimRect(cardX + 32f + subW, cardY + 20f, subW, 48f)
        titleAboutBtn = SimRect(cardX + 40f + subW * 2f, cardY + 20f, subW, 48f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, worldW, worldH, SimRect(cardX, cardY, cardW, cardH), GameUiPalette.ACCENT_PRIMARY)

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
        val cx = cardX + cardW * 0.5f
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "POCKET PLATOON", cx, cardY + cardH - 36f, 0.96f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "16-BIT TACTICAL SQUAD COMMAND", cx, cardY + cardH - 66f, 0.48f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(
            batch, sprites.font, layout,
            "CAMPAIGN HI ${engine.saveData.campaignHighScore}   ARCADE HI ${engine.saveData.arcadeHighScore}",
            cx, cardY + cardH - 96f, 0.48f, GameUiPalette.TEXT_SECONDARY,
        )

        val primaryLabel = if (hasSave) {
            val sl = engine.saveData.activeCampaignSlot!!
            "CONTINUE CAMPAIGN (T${sl.theater}-M${sl.mission})"
        } else {
            "START CAMPAIGN"
        }
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, primaryLabel, titleCampaignBtn.centerX, titleCampaignBtn.centerY, 0.58f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, if (hasSave) "NEW CAMPAIGN" else "BRIEFING", titleNewCampaignBtn.centerX, titleNewCampaignBtn.centerY, 0.50f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "ARCADE BLITZ", titleArcadeBtn.centerX, titleArcadeBtn.centerY, 0.52f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RULESET: ${engine.settings.preferredRuleset.label}", titleRulesetBtn.centerX, titleRulesetBtn.centerY, 0.52f, GameUiPalette.ACCENT_SUCCESS)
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
    ) {
        when (activeModal) {
            ActiveModal.SETTINGS -> renderSettingsModal(engine, batch, shapes, leftX, bottomY, worldW, worldH)
            ActiveModal.HOW_TO_PLAY -> renderHowToPlayModal(batch, shapes, leftX, bottomY, worldW, worldH)
            ActiveModal.ABOUT -> renderAboutModal(buildInfo, batch, shapes, leftX, bottomY, worldW, worldH)
            ActiveModal.RESET_CONFIRM -> renderResetConfirmModal(batch, shapes, leftX, bottomY, worldW, worldH)
            ActiveModal.NONE -> when (engine.phase) {
                GamePhase.PAUSED -> renderPauseModal(batch, shapes, leftX, bottomY, worldW, worldH)
                GamePhase.PHASE_DEBRIEF -> renderDebriefModal(engine, batch, shapes, leftX, bottomY, worldW, worldH)
                GamePhase.VICTORY, GamePhase.GAME_OVER -> renderEndModal(engine, batch, shapes, leftX, bottomY, worldW, worldH)
                else -> {}
            }
        }
    }

    private fun renderPauseModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val card = SimRect(leftX + (worldW - 380f) * 0.5f, bottomY + (worldH - 320f) * 0.5f, 380f, 320f)
        primaryModalBtn = SimRect(card.x + 24f, card.y + 196f, card.w - 48f, 50f)
        secondaryModalBtn = SimRect(card.x + 24f, card.y + 136f, card.w - 48f, 48f)
        tertiaryModalBtn = SimRect(card.x + 24f, card.y + 78f, card.w - 48f, 48f)
        quaternaryModalBtn = SimRect(card.x + 24f, card.y + 20f, card.w - 48f, 48f)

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
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "OPERATION PAUSED", card.centerX, card.y + card.h - 36f, 0.80f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RESUME", primaryModalBtn.centerX, primaryModalBtn.centerY, 0.62f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RESTART PHASE", secondaryModalBtn.centerX + PlatoonUiControls.ICON_TEXT_SHIFT_X, secondaryModalBtn.centerY, 0.56f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "SETTINGS", tertiaryModalBtn.centerX + PlatoonUiControls.ICON_TEXT_SHIFT_X, tertiaryModalBtn.centerY, 0.56f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "MAIN MENU", quaternaryModalBtn.centerX + PlatoonUiControls.ICON_TEXT_SHIFT_X, quaternaryModalBtn.centerY, 0.56f, GameUiPalette.ACCENT_WARN)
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
        val card = SimRect(leftX + (worldW - 420f) * 0.5f, bottomY + (worldH - 380f) * 0.5f, 420f, 380f)
        primaryModalBtn = SimRect(card.x + 24f, card.y + 20f, card.w - 48f, 52f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryModalBtn, GameUiPalette.ACCENT_SUCCESS, 12f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "PHASE CLEAR! ${deb.missionLabel}", card.centerX, card.y + card.h - 34f, 0.78f, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.drawCenteredText(
            batch, sprites.font, layout,
            "SCORE +${deb.phaseScore}  POW SAVED ${deb.hostagesSaved}  CIV BONUS +${deb.cleanCivilianBonus}",
            card.centerX, card.y + card.h - 68f, 0.46f, GameUiPalette.TEXT_SECONDARY,
        )
        var ry = card.y + card.h - 110f
        for (p in deb.promotions.take(5)) {
            val oldAbbr = RankTable.specFor(p.oldRank).abbrev
            val newAbbr = RankTable.specFor(p.newRank).abbrev
            GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "${p.name}: $oldAbbr -> $newAbbr (KILLS ${p.kills})", card.x + 28f, ry, 0.52f, GameUiPalette.TEXT_PRIMARY)
            ry -= 30f
        }
        if (deb.fallenInPhase.isNotEmpty()) {
            GameUiPrimitives.drawLeftText(batch, sprites.font, layout, "FALLEN THIS PHASE: ${deb.fallenInPhase.joinToString { it.name }}", card.x + 28f, card.y + 94f, 0.46f, GameUiPalette.ACCENT_DANGER)
        }
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "NEXT BRIEFING", primaryModalBtn.centerX, primaryModalBtn.centerY, 0.64f, GameUiPalette.BG_CANVAS)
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
        val card = SimRect(leftX + (worldW - 400f) * 0.5f, bottomY + (worldH - 300f) * 0.5f, 400f, 300f)
        primaryModalBtn = SimRect(card.x + 24f, card.y + 84f, card.w - 48f, 52f)
        secondaryModalBtn = SimRect(card.x + 24f, card.y + 22f, card.w - 48f, 48f)

        val borderCol = if (isWin) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_DANGER
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, borderCol)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryModalBtn, borderCol, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        PlatoonUiIcons.drawHomeIcon(shapes, secondaryModalBtn.x + PlatoonUiControls.ICON_INSET_X, secondaryModalBtn.centerY, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, 0.82f)
        shapes.end()

        batch.begin()
        val title = if (isWin) "MISSION ACCOMPLISHED!" else "PLATOON LOST"
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, title, card.centerX, card.y + card.h - 40f, 0.80f, borderCol)
        val hi = if (engine.mode == GameMode.ARCADE_BLITZ) engine.saveData.arcadeHighScore else engine.saveData.campaignHighScore
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "FINAL SCORE: ${engine.score}   BEST: $hi", card.centerX, card.y + card.h - 90f, 0.56f, GameUiPalette.TEXT_PRIMARY)
        if (engine.newHighScoreAchieved) {
            GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "NEW BEST!", card.centerX, card.y + card.h - 122f, 0.62f, GameUiPalette.ACCENT_WARN)
        }
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "PLAY AGAIN", primaryModalBtn.centerX, primaryModalBtn.centerY, 0.62f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "MAIN MENU", secondaryModalBtn.centerX + PlatoonUiControls.ICON_TEXT_SHIFT_X, secondaryModalBtn.centerY, 0.56f, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderSettingsModal(
        engine: PlatoonEngine,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val card = PlatoonUiControls.computeSettingsCard(leftX, bottomY, worldW, worldH)
        val colW = 286f
        val leftColX = card.x + 24f
        val rightColX = card.x + card.w - colW - 24f

        settingSoundBtn = SimRect(leftColX, card.y + 320f, colW, 48f)
        settingMusicBtn = SimRect(leftColX, card.y + 264f, colW, 48f)
        settingHapticsBtn = SimRect(leftColX, card.y + 208f, colW, 48f)
        settingControlsBtn = SimRect(leftColX, card.y + 152f, colW, 48f)
        settingLeftHandedBtn = SimRect(rightColX, card.y + 320f, colW, 48f)
        settingAutoFireBtn = SimRect(rightColX, card.y + 264f, colW, 48f)
        settingRulesetBtn = SimRect(rightColX, card.y + 208f, colW, 48f)
        settingReducedMotionBtn = SimRect(rightColX, card.y + 152f, colW, 48f)

        settingAboutBtn = SimRect(leftColX, card.y + 84f, colW, 48f)
        settingResetBtn = SimRect(rightColX, card.y + 84f, colW, 48f)
        settingCloseBtn = SimRect(card.x + 24f, card.y + 20f, card.w - 48f, 50f)
        modalCloseXBtn = PlatoonUiControls.modalCloseXRect(card)

        val st = engine.settings
        val musicOn = st.musicMode != com.happypuppy.pocketplatoon.sim.MusicMode.OFF
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, modalCloseXBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        PlatoonUiIcons.drawCloseIcon(shapes, modalCloseXBtn.centerX, modalCloseXBtn.centerY, GameUiPalette.TEXT_PRIMARY, 0.86f)
        for (btn in listOf(
            settingSoundBtn, settingMusicBtn, settingHapticsBtn, settingControlsBtn,
            settingLeftHandedBtn, settingAutoFireBtn, settingRulesetBtn, settingReducedMotionBtn,
            settingAboutBtn,
        )) {
            GameUiPrimitives.drawButtonFilled(shapes, btn, GameUiPalette.SURFACE_ELEVATED, 10f)
        }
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
            if (st.reducedMotion) GameUiPalette.ACCENT_WARN else GameUiPalette.TEXT_SECONDARY,
            reduced = st.reducedMotion, scale = 0.80f,
        )
        PlatoonUiIcons.drawInfoIcon(
            shapes, settingAboutBtn.x + PlatoonUiControls.ICON_INSET_X, settingAboutBtn.centerY,
            GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.78f,
        )
        GameUiPrimitives.drawButtonFilled(shapes, settingResetBtn, Color.valueOf("3B1626"), 10f)
        GameUiPrimitives.drawButtonFilled(shapes, settingCloseBtn, GameUiPalette.ACCENT_PRIMARY, 12f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "SETTINGS", card.centerX, card.y + card.h - 32f, 0.80f, GameUiPalette.TEXT_PRIMARY)
        drawSettingText(batch, settingSoundBtn, "SFX: ${if (st.soundEnabled) "ON" else "OFF"}", st.soundEnabled, shiftX = PlatoonUiControls.ICON_TEXT_SHIFT_X)
        drawSettingText(batch, settingMusicBtn, "MUSIC: ${st.musicMode.label}", musicOn, shiftX = PlatoonUiControls.ICON_TEXT_SHIFT_X)
        drawSettingText(batch, settingHapticsBtn, "HAPTICS: ${if (st.hapticsEnabled) "ON" else "OFF"}", st.hapticsEnabled, shiftX = PlatoonUiControls.ICON_TEXT_SHIFT_X)
        drawSettingText(batch, settingControlsBtn, "INPUT: ${st.controlScheme.label}", true)
        drawSettingText(batch, settingLeftHandedBtn, "LEFT-HANDED: ${if (st.leftHanded) "ON" else "OFF"}", st.leftHanded)
        drawSettingText(batch, settingAutoFireBtn, "AUTO-FIRE: ${if (st.autoFireAssist) "ON" else "OFF"}", st.autoFireAssist)
        drawSettingText(batch, settingRulesetBtn, "RULES: ${st.preferredRuleset.label}", st.preferredRuleset == Ruleset.TACTICAL)
        drawSettingText(batch, settingReducedMotionBtn, "REDUCED MOTION: ${if (st.reducedMotion) "ON" else "OFF"}", st.reducedMotion, shiftX = PlatoonUiControls.ICON_TEXT_SHIFT_X, scale = 0.44f)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "ABOUT POCKET PLATOON", settingAboutBtn.centerX + PlatoonUiControls.ICON_TEXT_SHIFT_X, settingAboutBtn.centerY, 0.44f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RESET PROGRESS", settingResetBtn.centerX, settingResetBtn.centerY, 0.48f, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "DONE", settingCloseBtn.centerX, settingCloseBtn.centerY, 0.64f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderResetConfirmModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val card = SimRect(leftX + (worldW - 400f) * 0.5f, bottomY + (worldH - 240f) * 0.5f, 400f, 240f)
        resetConfirmCancelBtn = SimRect(card.x + 24f, card.y + 24f, 168f, 50f)
        resetConfirmYesBtn = SimRect(card.x + card.w - 192f, card.y + 24f, 168f, 50f)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, resetConfirmCancelBtn, GameUiPalette.ACCENT_PRIMARY, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, resetConfirmYesBtn, GameUiPalette.ACCENT_DANGER, 12f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RESET ALL PROGRESS?", card.centerX, card.y + card.h - 46f, 0.72f, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "Clears campaign save, Memorial Hill & high scores.", card.centerX, card.y + card.h - 94f, 0.44f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "CANCEL", resetConfirmCancelBtn.centerX, resetConfirmCancelBtn.centerY, 0.58f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RESET", resetConfirmYesBtn.centerX, resetConfirmYesBtn.centerY, 0.58f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderHowToPlayModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val card = PlatoonUiControls.computeHowToCard(leftX, bottomY, worldW, worldH)
        modalCloseBtn = SimRect(card.x + 24f, card.y + 20f, card.w - 48f, 50f)
        modalCloseXBtn = PlatoonUiControls.modalCloseXRect(card)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, modalCloseXBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        PlatoonUiIcons.drawCloseIcon(shapes, modalCloseXBtn.centerX, modalCloseXBtn.centerY, GameUiPalette.TEXT_PRIMARY, 0.86f)
        GameUiPrimitives.drawButtonFilled(shapes, modalCloseBtn, GameUiPalette.ACCENT_PRIMARY, 12f)
        PlatoonUiIcons.drawBackArrowIcon(shapes, modalCloseBtn.centerX - 46f, modalCloseBtn.centerY, GameUiPalette.BG_CANVAS, 0.86f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HOW TO COMMAND", card.centerX, card.y + card.h - 36f, 0.78f, GameUiPalette.ACCENT_PRIMARY)
        val lines = listOf(
            "1. LEFT STICK moves squad / vehicles; RIGHT STICK aims & fires rifles.",
            "2. RIFLES never hit allies, but cannot break huts, turrets, or tanks.",
            "3. GRENADES, ROCKETS, HOMING & AIRSTRIKES demolish structures.",
            "4. EMP GRENADES stun turrets, laser gates & boss shields for 4.5s.",
            "5. LEFT RAIL splits fireteams (A/B/C); idle teams hold overwatch.",
            "6. RIDE JEEPS, SKIDOOS, TANKS & CHOPPERS; escort POWs to green LZ.",
        )
        var y = card.y + card.h - 86f
        for (line in lines) {
            GameUiPrimitives.drawLeftText(batch, sprites.font, layout, line, card.x + 26f, y, 0.45f, GameUiPalette.TEXT_PRIMARY)
            y -= 36f
        }
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "BACK", modalCloseBtn.centerX + 12f, modalCloseBtn.centerY, 0.62f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderAboutModal(
        buildInfo: AppBuildInfo,
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val card = PlatoonUiControls.computeAboutCard(leftX, bottomY, worldW, worldH)
        aboutPrivacyBtn = SimRect(card.x + 24f, card.y + 84f, (card.w - 56f) * 0.5f, 48f)
        aboutRateBtn = SimRect(card.x + 32f + (card.w - 56f) * 0.5f, card.y + 84f, (card.w - 56f) * 0.5f, 48f)
        modalCloseBtn = SimRect(card.x + 24f, card.y + 22f, card.w - 48f, 48f)
        modalCloseXBtn = PlatoonUiControls.modalCloseXRect(card)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX + worldW, bottomY + worldH, card, GameUiPalette.ACCENT_PRIMARY)
        val trustPillW = 348f
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, modalCloseXBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        PlatoonUiIcons.drawCloseIcon(shapes, modalCloseXBtn.centerX, modalCloseXBtn.centerY, GameUiPalette.TEXT_PRIMARY, 0.86f)
        GameUiPrimitives.drawRoundedRectFilled(shapes, card.centerX - trustPillW * 0.5f, card.y + card.h - 196f, trustPillW, 30f, 15f, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, aboutPrivacyBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, aboutRateBtn, GameUiPalette.SURFACE_ELEVATED, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, modalCloseBtn, GameUiPalette.ACCENT_PRIMARY, 12f)
        shapes.end()

        batch.begin()
        batch.draw(sprites.happyPuppyLogo, card.centerX - 42f, card.y + card.h - 102f, 84f, 84f)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "POCKET PLATOON", card.centerX, card.y + card.h - 118f, 0.74f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(
            batch, sprites.font, layout,
            "v${buildInfo.versionName} (${buildInfo.versionCode}) - Happy Puppy Apps",
            card.centerX, card.y + card.h - 144f, 0.44f, GameUiPalette.TEXT_SECONDARY,
        )
        val trustText = "Offline - Ad-free - No data collected"
        val trustMaxW = trustPillW - 22f
        sprites.font.data.setScale(0.43f)
        layout.setText(sprites.font, trustText)
        val trustScale = if (layout.width > trustMaxW && layout.width > 0f) 0.43f * (trustMaxW / layout.width) else 0.43f
        GameUiPrimitives.drawCenteredText(
            batch, sprites.font, layout,
            trustText,
            card.centerX, card.y + card.h - 181f, trustScale, GameUiPalette.ACCENT_SUCCESS,
        )
        GameUiPrimitives.drawCenteredText(
            batch, sprites.font, layout,
            "16-bit tactical squad action inspired by Amiga classics.",
            card.centerX, card.y + card.h - 218f, 0.44f, GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "PRIVACY", aboutPrivacyBtn.centerX, aboutPrivacyBtn.centerY, 0.50f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "RATE APP", aboutRateBtn.centerX, aboutRateBtn.centerY, 0.50f, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "CLOSE", modalCloseBtn.centerX, modalCloseBtn.centerY, 0.60f, GameUiPalette.BG_CANVAS)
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
        GameUiPrimitives.drawCenteredText(
            batch, sprites.font, layout, text, rect.centerX + shiftX, rect.centerY, scale,
            if (enabled) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
        )
    }

    private fun drawRailButton(shapes: ShapeRenderer, rect: SimRect, active: Boolean, accent: Color) {
        tmpColor.set(
            if (active) accent.r * 0.28f else GameUiPalette.SURFACE_HUD.r,
            if (active) accent.g * 0.28f else GameUiPalette.SURFACE_HUD.g,
            if (active) accent.b * 0.28f else GameUiPalette.SURFACE_HUD.b,
            0.92f,
        )
        GameUiPrimitives.drawButtonFilled(shapes, rect, tmpColor, 10f)
    }

    private fun translateRect(r: SimRect, leftX: Float, bottomY: Float): SimRect =
        SimRect(leftX + r.x, bottomY + r.y, r.w, r.h)
}
