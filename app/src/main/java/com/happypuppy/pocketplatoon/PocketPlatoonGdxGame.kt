package com.happypuppy.pocketplatoon

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.utils.ScreenUtils
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.happypuppy.pocketplatoon.audio.PlatoonAudioController
import com.happypuppy.pocketplatoon.data.GameRepository
import com.happypuppy.pocketplatoon.input.PlatoonInputController
import com.happypuppy.pocketplatoon.render.PlatoonSprites
import com.happypuppy.pocketplatoon.render.PlatoonWorldRenderer
import com.happypuppy.pocketplatoon.render.TileAndBackdropRenderer
import com.happypuppy.pocketplatoon.sim.AimPreview
import com.happypuppy.pocketplatoon.sim.GamePhase
import com.happypuppy.pocketplatoon.sim.PlatoonEngine
import com.happypuppy.pocketplatoon.sim.PlatoonLayout
import com.happypuppy.pocketplatoon.sim.SimEvent
import com.happypuppy.pocketplatoon.ui.AppBuildInfo
import com.happypuppy.pocketplatoon.ui.GameUiPalette
import com.happypuppy.pocketplatoon.ui.GameUiPrimitives
import com.happypuppy.pocketplatoon.ui.MemorialHillOverlay
import com.happypuppy.pocketplatoon.ui.PlatoonHudAndModals
import com.happypuppy.pocketplatoon.ui.StartupSplashController
import kotlin.math.sin

class PocketPlatoonGdxGame(
    private val buildInfo: AppBuildInfo = AppBuildInfo("1.0.0", 1L),
    private val onRateApp: () -> Unit = {},
    private val onOpenPrivacy: () -> Unit = {},
    private val onFirstFrameRendered: () -> Unit = {},
    private val onExitApp: () -> Unit = { Gdx.app.exit() },
) : ApplicationAdapter() {

    private lateinit var worldCam: OrthographicCamera
    private lateinit var uiCam: OrthographicCamera
    private lateinit var worldViewport: ExtendViewport
    private lateinit var uiViewport: ExtendViewport
    private lateinit var batch: SpriteBatch
    private lateinit var shapes: ShapeRenderer

    private lateinit var sprites: PlatoonSprites
    private lateinit var backdropRenderer: TileAndBackdropRenderer
    private lateinit var worldRenderer: PlatoonWorldRenderer
    private lateinit var audio: PlatoonAudioController
    private lateinit var repository: GameRepository
    private lateinit var engine: PlatoonEngine
    private lateinit var splash: StartupSplashController
    private lateinit var memorialOverlay: MemorialHillOverlay
    private lateinit var hudAndModals: PlatoonHudAndModals
    private lateinit var inputController: PlatoonInputController

    private val splashLayout = GlyphLayout()
    private val splashColor = Color()
    private val frameEvents = ArrayList<SimEvent>(16)
    private val uiClickEventList = listOf<SimEvent>(SimEvent.UiClick)
    private val scratchAimPreview = AimPreview()

    private var lastRawInsetTop = -1
    private var lastRawInsetBottom = -1
    private var lastRawInsetLeft = -1
    private var lastRawInsetRight = -1
    private var firstFrameDispatched = false
    private var toastMessage: String? = null
    private var toastWarning: Boolean = false
    private var toastTimer: Float = 0f

    override fun create() {
        worldCam = OrthographicCamera()
        uiCam = OrthographicCamera()
        worldViewport = ExtendViewport(PlatoonLayout.BASE_WORLD_W, PlatoonLayout.BASE_WORLD_H, worldCam)
        uiViewport = ExtendViewport(PlatoonLayout.BASE_WORLD_W, PlatoonLayout.BASE_WORLD_H, uiCam)

        batch = SpriteBatch()
        shapes = ShapeRenderer()

        sprites = PlatoonSprites()
        backdropRenderer = TileAndBackdropRenderer()
        worldRenderer = PlatoonWorldRenderer(sprites, backdropRenderer)
        audio = PlatoonAudioController()
        repository = GameRepository()

        engine = PlatoonEngine()
        engine.loadSaveData(repository.load())

        splash = StartupSplashController()
        memorialOverlay = MemorialHillOverlay(sprites, backdropRenderer)
        hudAndModals = PlatoonHudAndModals(sprites, backdropRenderer)
        inputController = PlatoonInputController(
            engine = engine,
            uiViewport = uiViewport,
            worldViewport = worldViewport,
            splash = splash,
            memorialOverlay = memorialOverlay,
            hudAndModals = hudAndModals,
            onSaveRequested = { repository.save(engine.exportSaveData()) },
            onResetProgressRequested = {
                val fresh = repository.resetAll()
                engine.resetAllProgress(fresh)
            },
            onOpenPrivacy = onOpenPrivacy,
            onRateApp = onRateApp,
            onUiClick = { audio.handleEvents(uiClickEventList, engine.settings) },
            onSystemBackOnMenu = onExitApp,
            isSystemReducedMotion = buildInfo.systemReducedMotionProvider,
        )

        Gdx.input.inputProcessor = inputController
        Gdx.input.setCatchKey(Input.Keys.BACK, true)
    }

    override fun resize(width: Int, height: Int) {
        worldViewport.update(width, height, false)
        uiViewport.update(width, height, true)
        syncLayoutInsets(width, height, force = true)
    }

    private fun syncLayoutInsets(screenW: Int, screenH: Int, force: Boolean = false) {
        val rawTop = Gdx.graphics.safeInsetTop
        val rawBottom = Gdx.graphics.safeInsetBottom
        val rawLeft = Gdx.graphics.safeInsetLeft
        val rawRight = Gdx.graphics.safeInsetRight
        val insetsChanged = rawTop != lastRawInsetTop ||
            rawBottom != lastRawInsetBottom ||
            rawLeft != lastRawInsetLeft ||
            rawRight != lastRawInsetRight
        if (!force && !insetsChanged && engine.layout.leftHanded == engine.settings.leftHanded) {
            return
        }
        lastRawInsetTop = rawTop
        lastRawInsetBottom = rawBottom
        lastRawInsetLeft = rawLeft
        lastRawInsetRight = rawRight
        val scaleY = uiViewport.worldHeight / screenH.coerceAtLeast(1)
        val scaleX = uiViewport.worldWidth / screenW.coerceAtLeast(1)
        engine.layout.recompute(
            worldW = uiViewport.worldWidth,
            worldH = uiViewport.worldHeight,
            safeTopInset = rawTop.toFloat() * scaleY,
            leftHanded = engine.settings.leftHanded,
            safeBottomInset = rawBottom.toFloat() * scaleY,
            safeLeftInset = rawLeft.toFloat() * scaleX,
            safeRightInset = rawRight.toFloat() * scaleX,
        )
    }

    override fun render() {
        val rawDt = Gdx.graphics.deltaTime
        val systemReducedMotion = buildInfo.systemReducedMotionProvider()
        val effectiveReducedMotion = engine.settings.reducedMotion || systemReducedMotion

        if (splash.isActive) {
            splash.step(rawDt, effectiveReducedMotion)
            if (!splash.isActive) {
                engine.finishIntro()
            }
        }

        if (toastTimer > 0f) {
            toastTimer -= rawDt.coerceIn(0f, 0.05f)
            if (toastTimer <= 0f) toastMessage = null
        }

        // Recompute layout cheaply if left-handed toggled or 180-deg landscape flip swapped cutout insets
        syncLayoutInsets(Gdx.graphics.width, Gdx.graphics.height)

        inputController.syncKeyboardInputs()
        engine.step(rawDt)
        engine.drainEvents(frameEvents)
        for (i in 0 until frameEvents.size) {
            val ev = frameEvents[i]
            if (ev is SimEvent.Toast) {
                toastMessage = ev.message
                toastWarning = ev.isWarning
                toastTimer = 2.2f
            }
        }
        audio.handleEvents(frameEvents, engine.settings)
        audio.updateLoopsAndMusic(
            phase = engine.phase,
            biome = engine.currentBlueprint.biome,
            hasActiveBoss = engine.boss != null && !engine.boss!!.defeated,
            inChopper = engine.isPlayerInChopper(),
            inGroundVehicle = engine.isPlayerInGroundVehicle(),
            settings = engine.settings,
        )

        ScreenUtils.clear(GameUiPalette.BG_CANVAS)

        val showUnderlying = !splash.isActive || splash.isRevealingUnderlying
        if (showUnderlying) {
            renderActiveScreen(effectiveReducedMotion, systemReducedMotion)
        }
        if (splash.isActive) {
            renderIntroSplash()
        }

        if (!firstFrameDispatched) {
            firstFrameDispatched = true
            onFirstFrameRendered()
        }
    }

    private fun renderActiveScreen(reducedMotion: Boolean, systemReducedMotion: Boolean) {
        val uiLeft = uiCam.position.x - uiViewport.worldWidth * 0.5f
        val uiBottom = uiCam.position.y - uiViewport.worldHeight * 0.5f
        val uiW = uiViewport.worldWidth
        val uiH = uiViewport.worldHeight

        when (engine.phase) {
            GamePhase.INTRO, GamePhase.READY -> {
                uiCam.update()
                batch.projectionMatrix = uiCam.combined
                shapes.projectionMatrix = uiCam.combined
                if (hudAndModals.activeModal == com.happypuppy.pocketplatoon.ui.ActiveModal.NONE) {
                    hudAndModals.renderTitleScreen(engine, batch, shapes, uiLeft, uiBottom, uiW, uiH)
                } else {
                    batch.begin()
                    backdropRenderer.drawCoverBackdrop(batch, sprites.bgMemorialHill, uiLeft, uiBottom, uiW, uiH, 0.78f)
                    batch.end()
                    hudAndModals.renderOverlayModals(engine, buildInfo, batch, shapes, uiLeft, uiBottom, uiW, uiH, systemReducedMotion)
                }
            }
            GamePhase.MEMORIAL_HILL -> {
                uiCam.update()
                batch.projectionMatrix = uiCam.combined
                shapes.projectionMatrix = uiCam.combined
                memorialOverlay.render(engine, batch, shapes, uiLeft, uiBottom, uiW, uiH, reducedMotion)
                hudAndModals.renderOverlayModals(engine, buildInfo, batch, shapes, uiLeft, uiBottom, uiW, uiH, systemReducedMotion)
            }
            GamePhase.PLAYING, GamePhase.PAUSED, GamePhase.PHASE_DEBRIEF, GamePhase.VICTORY, GamePhase.GAME_OVER -> {
                val shakeMag = if (reducedMotion) 0f else engine.trauma * engine.trauma * 9f
                val sx = if (shakeMag > 0.05f) sin(engine.elapsedTime * 57f) * shakeMag else 0f
                val sy = if (shakeMag > 0.05f) sin(engine.elapsedTime * 71f) * shakeMag else 0f
                worldCam.position.set(engine.cameraX + sx, engine.cameraY + sy, 0f)
                worldCam.update()
                batch.projectionMatrix = worldCam.combined
                shapes.projectionMatrix = worldCam.combined

                engine.fillAimPreview(scratchAimPreview)
                worldRenderer.renderWorld(
                    engine = engine,
                    batch = batch,
                    shapes = shapes,
                    worldLeft = worldCam.position.x - worldViewport.worldWidth * 0.5f,
                    worldBottom = worldCam.position.y - worldViewport.worldHeight * 0.5f,
                    worldW = worldViewport.worldWidth,
                    worldH = worldViewport.worldHeight,
                    camX = worldCam.position.x,
                    camY = worldCam.position.y,
                    aimPreview = scratchAimPreview,
                    reducedMotion = reducedMotion,
                )

                // Screen-space Option A HUD & Modals
                uiCam.update()
                batch.projectionMatrix = uiCam.combined
                shapes.projectionMatrix = uiCam.combined
                hudAndModals.renderTopHudAndTouchDeck(
                    engine = engine,
                    batch = batch,
                    shapes = shapes,
                    leftX = uiLeft,
                    bottomY = uiBottom,
                    worldW = uiW,
                    worldH = uiH,
                    moveKnobDx = inputController.moveKnobDx,
                    moveKnobDy = inputController.moveKnobDy,
                    aimKnobDx = inputController.aimKnobDx,
                    aimKnobDy = inputController.aimKnobDy,
                    toastMessage = toastMessage,
                    toastWarning = toastWarning,
                )
                hudAndModals.renderOverlayModals(engine, buildInfo, batch, shapes, uiLeft, uiBottom, uiW, uiH, systemReducedMotion)
            }
        }
    }

    private fun renderIntroSplash() {
        uiCam.update()
        batch.projectionMatrix = uiCam.combined
        shapes.projectionMatrix = uiCam.combined

        val leftX = uiCam.position.x - uiViewport.worldWidth * 0.5f
        val bottomY = uiCam.position.y - uiViewport.worldHeight * 0.5f
        val worldW = uiViewport.worldWidth
        val worldH = uiViewport.worldHeight
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.setColor(GameUiPalette.BG_CANVAS.r, GameUiPalette.BG_CANVAS.g, GameUiPalette.BG_CANVAS.b, splash.backdropAlpha)
        shapes.rect(leftX, bottomY, worldW, worldH)
        if (splash.contentAlpha > 0.02f) {
            val barW = 240f
            val barX = cx - barW * 0.5f
            val barY = cy - 138f
            shapes.setColor(0.18f, 0.24f, 0.38f, splash.contentAlpha)
            shapes.rect(barX, barY, barW, 6f)
            shapes.setColor(GameUiPalette.ACCENT_PRIMARY.r, GameUiPalette.ACCENT_PRIMARY.g, GameUiPalette.ACCENT_PRIMARY.b, splash.contentAlpha)
            shapes.rect(barX, barY, barW * splash.progress, 6f)
        }
        shapes.end()

        if (splash.contentAlpha > 0.02f) {
            batch.begin()
            val sc = splash.contentScale
            val logoSize = 112f * sc
            batch.setColor(1f, 1f, 1f, splash.contentAlpha)
            batch.draw(sprites.happyPuppyLogo, cx - logoSize * 0.5f, cy + 16f, logoSize, logoSize)
            batch.setColor(1f, 1f, 1f, 1f)

            splashColor.set(GameUiPalette.TEXT_SECONDARY.r, GameUiPalette.TEXT_SECONDARY.g, GameUiPalette.TEXT_SECONDARY.b, splash.contentAlpha)
            GameUiPrimitives.drawCenteredText(batch, sprites.font, splashLayout, "HAPPY PUPPY APPS PRESENTS", cx, cy - 18f, 0.54f * sc, splashColor)

            splashColor.set(GameUiPalette.ACCENT_PRIMARY.r, GameUiPalette.ACCENT_PRIMARY.g, GameUiPalette.ACCENT_PRIMARY.b, splash.contentAlpha)
            GameUiPrimitives.drawCenteredText(batch, sprites.font, splashLayout, "POCKET PLATOON", cx, cy - 58f, 0.92f * sc, splashColor)

            splashColor.set(GameUiPalette.TEXT_SECONDARY.r, GameUiPalette.TEXT_SECONDARY.g, GameUiPalette.TEXT_SECONDARY.b, splash.contentAlpha * 0.8f)
            GameUiPrimitives.drawCenteredText(batch, sprites.font, splashLayout, "TAP TO SKIP", cx, cy - 166f, 0.44f, splashColor)
            batch.end()
        }
    }

    override fun pause() {
        super.pause()
        if (engine.phase == GamePhase.PLAYING) {
            engine.pauseGame()
        }
        inputController.clearTouchPointers()
        audio.stopAllLoopsAndMusic()
        repository.save(engine.exportSaveData())
    }

    override fun dispose() {
        repository.save(engine.exportSaveData())
        audio.dispose()
        sprites.dispose()
        batch.dispose()
        shapes.dispose()
    }
}
