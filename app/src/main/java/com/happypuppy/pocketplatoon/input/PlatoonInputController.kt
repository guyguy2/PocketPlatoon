package com.happypuppy.pocketplatoon.input

import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.Viewport
import com.happypuppy.pocketplatoon.sim.ControlScheme
import com.happypuppy.pocketplatoon.sim.FireteamId
import com.happypuppy.pocketplatoon.sim.GamePhase
import com.happypuppy.pocketplatoon.sim.MusicMode
import com.happypuppy.pocketplatoon.sim.PlatoonEngine
import com.happypuppy.pocketplatoon.sim.Ruleset
import com.happypuppy.pocketplatoon.ui.ActiveModal
import com.happypuppy.pocketplatoon.ui.MemorialHillOverlay
import com.happypuppy.pocketplatoon.ui.PlatoonHudAndModals
import com.happypuppy.pocketplatoon.ui.StartupSplashController
import kotlin.math.sqrt

class PlatoonInputController(
    private val engine: PlatoonEngine,
    private val uiViewport: Viewport,
    private val worldViewport: Viewport,
    private val splash: StartupSplashController,
    private val memorialOverlay: MemorialHillOverlay,
    private val hudAndModals: PlatoonHudAndModals,
    private val onSaveRequested: () -> Unit,
    private val onResetProgressRequested: () -> Unit,
    private val onOpenPrivacy: () -> Unit,
    private val onRateApp: () -> Unit,
    private val onUiClick: () -> Unit,
    private val onSystemBackOnMenu: () -> Unit,
    private val isSystemReducedMotion: () -> Boolean = { false },
) : InputAdapter() {

    private val scratchVec = Vector2()
    private val scratchWorldVec = Vector2()

    var movePointerId: Int = -1
        private set
    var aimPointerId: Int = -1
        private set
    var tapCommandPointerId: Int = -1
        private set
    var moveKnobDx: Float = 0f
        private set
    var moveKnobDy: Float = 0f
        private set
    var aimKnobDx: Float = 0f
        private set
    var aimKnobDy: Float = 0f
        private set

    private var tapDragStartX: Float = 0f
    private var tapDragStartY: Float = 0f
    private var tapPendingOrdnance: com.happypuppy.pocketplatoon.sim.OrdnanceType? = null

    private var keyUp = false
    private var keyDown = false
    private var keyLeft = false
    private var keyRight = false
    private var keyAimUp = false
    private var keyAimDown = false
    private var keyAimLeft = false
    private var keyAimRight = false
    private var keyFire = false

    fun syncKeyboardInputs() {
        if (engine.phase != GamePhase.PLAYING || hudAndModals.activeModal != ActiveModal.NONE) return
        if (movePointerId == -1) {
            var mx = 0f
            var my = 0f
            if (keyLeft) mx -= 1f
            if (keyRight) mx += 1f
            if (keyDown) my -= 1f
            if (keyUp) my += 1f
            val mLen = sqrt(mx * mx + my * my)
            if (mLen > 1f) {
                mx /= mLen
                my /= mLen
            }
            if (mLen > 0.01f) {
                engine.input.moveX = mx
                engine.input.moveY = my
                engine.input.tapMoveTargetX = null
                engine.input.tapMoveTargetY = null
            } else if (engine.input.tapMoveTargetX == null) {
                engine.input.moveX = 0f
                engine.input.moveY = 0f
            }
        }
        if (aimPointerId == -1) {
            var ax = 0f
            var ay = 0f
            if (keyAimLeft) ax -= 1f
            if (keyAimRight) ax += 1f
            if (keyAimDown) ay -= 1f
            if (keyAimUp) ay += 1f
            val aLen = sqrt(ax * ax + ay * ay)
            if (aLen > 0.01f) {
                engine.input.aimX = ax / aLen
                engine.input.aimY = ay / aLen
                engine.input.firingRifle = true
            } else if (!keyFire && tapCommandPointerId == -1) {
                engine.input.firingRifle = engine.settings.autoFireAssist && hasNearbyHostile()
            } else if (keyFire) {
                engine.input.firingRifle = true
            }
        }
    }

    private fun hasNearbyHostile(): Boolean {
        val (cx, cy) = engine.getControlledCentroid()
        return engine.enemies.any { it.alive && ((it.x - cx) * (it.x - cx) + (it.y - cy) * (it.y - cy)) <= 270f * 270f }
    }

    override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        uiViewport.unproject(scratchVec.set(screenX.toFloat(), screenY.toFloat()))
        worldViewport.unproject(scratchWorldVec.set(screenX.toFloat(), screenY.toFloat()))
        val ux = scratchVec.x
        val uy = scratchVec.y
        val wx = scratchWorldVec.x
        val wy = scratchWorldVec.y

        if (splash.isActive) {
            if (splash.skip()) {
                engine.finishIntro()
            }
            return true
        }

        // Convert UI viewport coords to HUD local coords (relative to UI camera bottom-left)
        val leftX = uiViewport.camera.position.x - uiViewport.worldWidth * 0.5f
        val bottomY = uiViewport.camera.position.y - uiViewport.worldHeight * 0.5f
        val lx = ux - leftX
        val ly = uy - bottomY

        // 1. Sub-modals consume all pointer input (strict overlay input isolation)
        if (hudAndModals.activeModal != ActiveModal.NONE) {
            handleSubModalTap(ux, uy)
            return true
        }

        // 2. Non-playing GamePhases consume all pointer input
        when (engine.phase) {
            GamePhase.INTRO -> {
                engine.finishIntro()
                return true
            }
            GamePhase.READY -> {
                handleTitleTap(ux, uy)
                return true
            }
            GamePhase.MEMORIAL_HILL -> {
                handleMemorialTap(ux, uy)
                return true
            }
            GamePhase.PAUSED -> {
                handlePauseModalTap(ux, uy)
                return true
            }
            GamePhase.PHASE_DEBRIEF -> {
                if (hudAndModals.primaryModalBtn.contains(ux, uy)) {
                    onUiClick()
                    engine.proceedFromDebrief()
                    onSaveRequested()
                }
                return true
            }
            GamePhase.VICTORY, GamePhase.GAME_OVER -> {
                if (hudAndModals.primaryModalBtn.contains(ux, uy)) {
                    onUiClick()
                    if (engine.mode == com.happypuppy.pocketplatoon.sim.GameMode.ARCADE_BLITZ) {
                        engine.startArcadeBlitz(engine.activeRuleset)
                    } else {
                        engine.startNewCampaign(engine.activeRuleset)
                    }
                    onSaveRequested()
                } else if (hudAndModals.secondaryModalBtn.contains(ux, uy)) {
                    onUiClick()
                    engine.returnToMainMenu()
                    onSaveRequested()
                }
                return true
            }
            GamePhase.PLAYING -> {}
        }

        // 3. Active Gameplay HUD + Touch Controls (pointer-isolated)
        val lay = engine.layout
        if (lay.pauseButton.contains(lx, ly)) {
            onUiClick()
            clearTouchPointers()
            engine.pauseGame()
            return true
        }

        // Fireteam Rail
        when {
            lay.fireteamAll.contains(lx, ly) -> {
                engine.selectFireteam(FireteamId.ALL)
                return true
            }
            lay.fireteamAlpha.contains(lx, ly) -> {
                engine.selectFireteam(FireteamId.ALPHA)
                return true
            }
            lay.fireteamBravo.contains(lx, ly) -> {
                engine.selectFireteam(FireteamId.BRAVO)
                return true
            }
            lay.fireteamCharlie.contains(lx, ly) -> {
                engine.selectFireteam(FireteamId.CHARLIE)
                return true
            }
            lay.splitButton.contains(lx, ly) -> {
                engine.toggleSplitOrRegroup()
                return true
            }
        }

        // Ordnance & Vehicle Action Buttons
        if (lay.grenadeButton.contains(lx, ly)) {
            if (engine.settings.controlScheme == ControlScheme.TAP_COMMAND) {
                tapPendingOrdnance = com.happypuppy.pocketplatoon.sim.OrdnanceType.GRENADE
                onUiClick()
            } else {
                engine.fireSelectedGrenade()
            }
            return true
        }
        if (lay.heavyButton.contains(lx, ly)) {
            if (engine.settings.controlScheme == ControlScheme.TAP_COMMAND) {
                tapPendingOrdnance = engine.selectedOrdnance
                onUiClick()
            } else {
                engine.fireSelectedHeavyOrdnance()
            }
            return true
        }
        if (lay.cycleButton.contains(lx, ly)) {
            engine.cycleOrdnance()
            return true
        }
        if (engine.canBoardVehicleState() != 0 && lay.boardExitButton.contains(lx, ly)) {
            engine.toggleBoardOrExitVehicle()
            return true
        }

        if (engine.settings.controlScheme == ControlScheme.TWIN_STICK) {
            if (lay.moveStick.contains(lx, ly) && movePointerId == -1) {
                movePointerId = pointer
                updateMoveStick(lx, ly)
                return true
            }
            if (lay.aimStick.contains(lx, ly) && aimPointerId == -1) {
                aimPointerId = pointer
                updateAimStick(lx, ly)
                return true
            }
            // Fallback half-screen touch for comfortable twin-stick thumb placement
            val halfW = lay.worldW * 0.5f
            val isLeftSide = lx < halfW
            val wantsMove = if (engine.settings.leftHanded) !isLeftSide else isLeftSide
            if (wantsMove && movePointerId == -1) {
                movePointerId = pointer
                updateMoveStick(lx, ly)
                return true
            } else if (!wantsMove && aimPointerId == -1) {
                aimPointerId = pointer
                updateAimStick(lx, ly)
                return true
            }
        } else {
            // TAP_COMMAND mode
            if (button == Input.Buttons.RIGHT) {
                val (cx, cy) = engine.getControlledCentroid()
                val dx = wx - cx
                val dy = wy - cy
                val d = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                engine.input.aimX = dx / d
                engine.input.aimY = dy / d
                engine.fireSelectedGrenade()
                return true
            }
            tapCommandPointerId = pointer
            tapDragStartX = wx
            tapDragStartY = wy
            return true
        }

        return false
    }

    override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
        if (engine.phase != GamePhase.PLAYING || hudAndModals.activeModal != ActiveModal.NONE) return true
        uiViewport.unproject(scratchVec.set(screenX.toFloat(), screenY.toFloat()))
        worldViewport.unproject(scratchWorldVec.set(screenX.toFloat(), screenY.toFloat()))
        val ux = scratchVec.x
        val uy = scratchVec.y
        val wx = scratchWorldVec.x
        val wy = scratchWorldVec.y
        val leftX = uiViewport.camera.position.x - uiViewport.worldWidth * 0.5f
        val bottomY = uiViewport.camera.position.y - uiViewport.worldHeight * 0.5f
        val lx = ux - leftX
        val ly = uy - bottomY

        if (pointer == movePointerId) {
            updateMoveStick(lx, ly)
            return true
        }
        if (pointer == aimPointerId) {
            updateAimStick(lx, ly)
            return true
        }
        if (pointer == tapCommandPointerId) {
            val dx = wx - tapDragStartX
            // Apply +32 u upward offset so thumb does not occlude target on Tap Command drag-aim
            val dy = (wy + 32f) - tapDragStartY
            val d = sqrt(dx * dx + dy * dy)
            if (d > 14f) {
                engine.input.aimX = dx / d
                engine.input.aimY = dy / d
                engine.input.firingRifle = tapPendingOrdnance == null
            }
            return true
        }
        return false
    }

    override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        worldViewport.unproject(scratchWorldVec.set(screenX.toFloat(), screenY.toFloat()))
        val wx = scratchWorldVec.x
        val wy = scratchWorldVec.y

        if (pointer == movePointerId) {
            movePointerId = -1
            moveKnobDx = 0f
            moveKnobDy = 0f
            engine.input.moveX = 0f
            engine.input.moveY = 0f
            return true
        }
        if (pointer == aimPointerId) {
            aimPointerId = -1
            aimKnobDx = 0f
            aimKnobDy = 0f
            engine.input.aimX = 0f
            engine.input.aimY = 0f
            engine.input.firingRifle = false
            return true
        }
        if (pointer == tapCommandPointerId) {
            tapCommandPointerId = -1
            val dragDist = sqrt((wx - tapDragStartX) * (wx - tapDragStartX) + (wy - tapDragStartY) * (wy - tapDragStartY))
            val pendingOrd = tapPendingOrdnance
            if (pendingOrd != null) {
                val (cx, cy) = engine.getControlledCentroid()
                val aimDx = wx - cx
                val aimDy = (wy + 32f) - cy
                val d = sqrt(aimDx * aimDx + aimDy * aimDy).coerceAtLeast(1f)
                engine.input.aimX = aimDx / d
                engine.input.aimY = aimDy / d
                engine.fireSpecificOrdnance(pendingOrd)
                tapPendingOrdnance = null
            } else if (dragDist <= 14f) {
                // Tap terrain to march active squad there
                engine.input.tapMoveTargetX = wx
                engine.input.tapMoveTargetY = wy
            }
            engine.input.firingRifle = false
            return true
        }
        return false
    }

    override fun keyDown(keycode: Int): Boolean {
        if (splash.isActive) {
            splash.skip()
            engine.finishIntro()
            return true
        }
        if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE || keycode == Input.Keys.P) {
            if (hudAndModals.activeModal != ActiveModal.NONE) {
                hudAndModals.activeModal = ActiveModal.NONE
                onSaveRequested()
                return true
            }
            when (engine.phase) {
                GamePhase.PLAYING -> {
                    clearTouchPointers()
                    engine.pauseGame()
                    return true
                }
                GamePhase.PAUSED -> {
                    engine.resumeGame()
                    return true
                }
                GamePhase.READY -> {
                    onSystemBackOnMenu()
                    return true
                }
                GamePhase.MEMORIAL_HILL -> {
                    engine.returnToMainMenu()
                    return true
                }
                else -> return true
            }
        }

        if (engine.phase != GamePhase.PLAYING || hudAndModals.activeModal != ActiveModal.NONE) return false
        when (keycode) {
            Input.Keys.W, Input.Keys.UP -> keyUp = true
            Input.Keys.S, Input.Keys.DOWN -> keyDown = true
            Input.Keys.A, Input.Keys.LEFT -> keyLeft = true
            Input.Keys.D, Input.Keys.RIGHT -> keyRight = true
            Input.Keys.I -> keyAimUp = true
            Input.Keys.K -> keyAimDown = true
            Input.Keys.J -> keyAimLeft = true
            Input.Keys.L -> keyAimRight = true
            Input.Keys.SPACE -> engine.fireSelectedGrenade()
            Input.Keys.E -> engine.fireSelectedHeavyOrdnance()
            Input.Keys.TAB -> engine.cycleOrdnance()
            Input.Keys.F -> engine.toggleBoardOrExitVehicle()
            Input.Keys.NUM_1 -> engine.selectFireteam(FireteamId.ALPHA)
            Input.Keys.NUM_2 -> engine.selectFireteam(FireteamId.BRAVO)
            Input.Keys.NUM_3 -> engine.selectFireteam(FireteamId.CHARLIE)
            Input.Keys.NUM_0 -> engine.selectFireteam(FireteamId.ALL)
            Input.Keys.Q -> engine.toggleSplitOrRegroup()
        }
        return true
    }

    override fun keyUp(keycode: Int): Boolean {
        when (keycode) {
            Input.Keys.W, Input.Keys.UP -> keyUp = false
            Input.Keys.S, Input.Keys.DOWN -> keyDown = false
            Input.Keys.A, Input.Keys.LEFT -> keyLeft = false
            Input.Keys.D, Input.Keys.RIGHT -> keyRight = false
            Input.Keys.I -> keyAimUp = false
            Input.Keys.K -> keyAimDown = false
            Input.Keys.J -> keyAimLeft = false
            Input.Keys.L -> keyAimRight = false
        }
        return false
    }

    private fun updateMoveStick(lx: Float, ly: Float) {
        val ms = engine.layout.moveStick
        val dx = lx - ms.centerX
        val dy = ly - ms.centerY
        val dist = sqrt(dx * dx + dy * dy)
        val norm = (dist / ms.radius).coerceIn(0f, 1f)
        if (norm < ms.deadzoneRatio || dist < 0.001f) {
            moveKnobDx = 0f
            moveKnobDy = 0f
            engine.input.moveX = 0f
            engine.input.moveY = 0f
        } else {
            val ux = dx / dist
            val uy = dy / dist
            moveKnobDx = ux * norm
            moveKnobDy = uy * norm
            engine.input.moveX = ux * norm
            engine.input.moveY = uy * norm
            engine.input.tapMoveTargetX = null
            engine.input.tapMoveTargetY = null
        }
    }

    private fun updateAimStick(lx: Float, ly: Float) {
        val am = engine.layout.aimStick
        val dx = lx - am.centerX
        val dy = ly - am.centerY
        val dist = sqrt(dx * dx + dy * dy)
        val norm = (dist / am.radius).coerceIn(0f, 1f)
        if (norm < am.deadzoneRatio || dist < 0.001f) {
            aimKnobDx = 0f
            aimKnobDy = 0f
            engine.input.aimX = 0f
            engine.input.aimY = 0f
            engine.input.firingRifle = false
        } else {
            val ux = dx / dist
            val uy = dy / dist
            aimKnobDx = ux * norm
            aimKnobDy = uy * norm
            engine.input.aimX = ux * norm
            engine.input.aimY = uy * norm
            engine.input.firingRifle = norm >= 0.25f || engine.settings.autoFireAssist
        }
    }

    private fun handleTitleTap(wx: Float, wy: Float) {
        val m = hudAndModals
        when {
            m.titleCampaignBtn.contains(wx, wy) -> {
                onUiClick()
                if (engine.saveData.activeCampaignSlot != null) {
                    engine.continueCampaign()
                } else {
                    engine.startNewCampaign(engine.settings.preferredRuleset)
                }
                onSaveRequested()
            }
            m.titleNewCampaignBtn.contains(wx, wy) -> {
                onUiClick()
                if (engine.saveData.activeCampaignSlot != null) {
                    m.activeModal = ActiveModal.NEW_CAMPAIGN_CONFIRM
                } else {
                    engine.startNewCampaign(engine.settings.preferredRuleset)
                    onSaveRequested()
                }
            }
            m.titleArcadeBtn.contains(wx, wy) -> {
                onUiClick()
                engine.startArcadeBlitz(engine.settings.preferredRuleset)
                onSaveRequested()
            }
            m.titleRulesetBtn.contains(wx, wy) -> {
                onUiClick()
                engine.settings.preferredRuleset = if (engine.settings.preferredRuleset == Ruleset.TACTICAL) {
                    Ruleset.CLASSIC_1993
                } else {
                    Ruleset.TACTICAL
                }
                onSaveRequested()
            }
            m.titleHowToBtn.contains(wx, wy) -> {
                onUiClick()
                m.activeModal = ActiveModal.HOW_TO_PLAY
            }
            m.titleSettingsBtn.contains(wx, wy) -> {
                onUiClick()
                m.activeModal = ActiveModal.SETTINGS
            }
            m.titleAboutBtn.contains(wx, wy) -> {
                onUiClick()
                m.activeModal = ActiveModal.ABOUT
            }
        }
    }

    private fun handleMemorialTap(wx: Float, wy: Float) {
        when {
            memorialOverlay.deployButton.contains(wx, wy) -> {
                onUiClick()
                engine.deployFromMemorialHill()
                onSaveRequested()
            }
            memorialOverlay.menuButton.contains(wx, wy) -> {
                onUiClick()
                engine.returnToMainMenu()
                onSaveRequested()
            }
        }
    }

    private fun handlePauseModalTap(wx: Float, wy: Float) {
        val m = hudAndModals
        when {
            m.primaryModalBtn.contains(wx, wy) -> {
                onUiClick()
                engine.resumeGame()
            }
            m.secondaryModalBtn.contains(wx, wy) -> {
                onUiClick()
                engine.restartCurrentPhase()
            }
            m.tertiaryModalBtn.contains(wx, wy) -> {
                onUiClick()
                m.activeModal = ActiveModal.SETTINGS
            }
            m.quaternaryModalBtn.contains(wx, wy) -> {
                onUiClick()
                engine.returnToMainMenu()
                onSaveRequested()
            }
        }
    }

    private fun handleSubModalTap(wx: Float, wy: Float) {
        val m = hudAndModals
        when (m.activeModal) {
            ActiveModal.SETTINGS -> {
                val st = engine.settings
                when {
                    m.settingSoundBtn.contains(wx, wy) -> {
                        st.soundEnabled = !st.soundEnabled
                        onUiClick()
                        onSaveRequested()
                    }
                    m.settingMusicBtn.contains(wx, wy) -> {
                        val modes = MusicMode.entries
                        st.musicMode = modes[(st.musicMode.ordinal + 1) % modes.size]
                        onUiClick()
                        onSaveRequested()
                    }
                    m.settingHapticsBtn.contains(wx, wy) -> {
                        st.hapticsEnabled = !st.hapticsEnabled
                        onUiClick()
                        onSaveRequested()
                    }
                    m.settingControlsBtn.contains(wx, wy) -> {
                        st.controlScheme = if (st.controlScheme == ControlScheme.TWIN_STICK) {
                            ControlScheme.TAP_COMMAND
                        } else {
                            ControlScheme.TWIN_STICK
                        }
                        onUiClick()
                        onSaveRequested()
                    }
                    m.settingLeftHandedBtn.contains(wx, wy) -> {
                        st.leftHanded = !st.leftHanded
                        onUiClick()
                        onSaveRequested()
                    }
                    m.settingAutoFireBtn.contains(wx, wy) -> {
                        st.autoFireAssist = !st.autoFireAssist
                        onUiClick()
                        onSaveRequested()
                    }
                    m.settingRulesetBtn.contains(wx, wy) -> {
                        st.preferredRuleset = if (st.preferredRuleset == Ruleset.TACTICAL) {
                            Ruleset.CLASSIC_1993
                        } else {
                            Ruleset.TACTICAL
                        }
                        onUiClick()
                        onSaveRequested()
                    }
                    m.settingReducedMotionBtn.contains(wx, wy) -> {
                        if (!isSystemReducedMotion()) {
                            st.reducedMotion = !st.reducedMotion
                            onUiClick()
                            onSaveRequested()
                        }
                    }
                    m.settingAboutBtn.contains(wx, wy) -> {
                        onUiClick()
                        m.activeModal = ActiveModal.ABOUT
                    }
                    m.settingResetBtn.contains(wx, wy) -> {
                        onUiClick()
                        m.activeModal = ActiveModal.RESET_CONFIRM
                    }
                    m.settingCloseBtn.contains(wx, wy) || m.modalCloseXBtn.contains(wx, wy) -> {
                        onUiClick()
                        m.activeModal = ActiveModal.NONE
                        onSaveRequested()
                    }
                }
            }
            ActiveModal.RESET_CONFIRM -> when {
                m.resetConfirmCancelBtn.contains(wx, wy) -> {
                    onUiClick()
                    m.activeModal = ActiveModal.SETTINGS
                }
                m.resetConfirmYesBtn.contains(wx, wy) -> {
                    onUiClick()
                    onResetProgressRequested()
                    m.activeModal = ActiveModal.NONE
                }
            }
            ActiveModal.NEW_CAMPAIGN_CONFIRM -> when {
                m.newCampaignConfirmCancelBtn.contains(wx, wy) -> {
                    onUiClick()
                    m.activeModal = ActiveModal.NONE
                }
                m.newCampaignConfirmYesBtn.contains(wx, wy) -> {
                    onUiClick()
                    m.activeModal = ActiveModal.NONE
                    engine.startNewCampaign(engine.settings.preferredRuleset)
                    onSaveRequested()
                }
            }
            ActiveModal.HOW_TO_PLAY -> if (m.modalCloseBtn.contains(wx, wy) || m.modalCloseXBtn.contains(wx, wy)) {
                onUiClick()
                m.activeModal = ActiveModal.NONE
            }
            ActiveModal.ABOUT -> when {
                m.aboutPrivacyBtn.contains(wx, wy) -> {
                    onUiClick()
                    onOpenPrivacy()
                }
                m.aboutRateBtn.contains(wx, wy) -> {
                    onUiClick()
                    onRateApp()
                }
                m.modalCloseBtn.contains(wx, wy) || m.modalCloseXBtn.contains(wx, wy) -> {
                    onUiClick()
                    m.activeModal = ActiveModal.NONE
                }
            }
            ActiveModal.NONE -> {}
        }
    }

    fun clearTouchPointers() {
        movePointerId = -1
        aimPointerId = -1
        tapCommandPointerId = -1
        moveKnobDx = 0f
        moveKnobDy = 0f
        aimKnobDx = 0f
        aimKnobDy = 0f
        engine.input.moveX = 0f
        engine.input.moveY = 0f
        engine.input.aimX = 0f
        engine.input.aimY = 0f
        engine.input.firingRifle = false
    }
}
