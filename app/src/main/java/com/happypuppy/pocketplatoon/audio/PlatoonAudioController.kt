package com.happypuppy.pocketplatoon.audio

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.happypuppy.pocketplatoon.sim.BiomeId
import com.happypuppy.pocketplatoon.sim.GamePhase
import com.happypuppy.pocketplatoon.sim.GameSettings
import com.happypuppy.pocketplatoon.sim.MusicMode
import com.happypuppy.pocketplatoon.sim.SimEvent

class PlatoonAudioController {
    private val sounds: MutableMap<String, Sound> = HashMap()
    private val lastPlayMs: MutableMap<String, Long> = HashMap()

    private val loopEngine: Sound = Gdx.audio.newSound(Gdx.files.internal("sfx/loop_vehicle_engine.wav"))
    private val loopRotor: Sound = Gdx.audio.newSound(Gdx.files.internal("sfx/loop_chopper_rotor.wav"))
    private var engineLoopId: Long = -1L
    private var rotorLoopId: Long = -1L

    private val trackMarch: Music = loadMusic("music/memorial_hill_march.wav")
    private val trackPatrol: Music = loadMusic("music/combat_patrol_theme.wav")
    private val trackTimewarp: Music = loadMusic("music/timewarp_xeno_theme.wav")
    private val trackBoss: Music = loadMusic("music/boss_assault_theme.wav")
    private var activeMusic: Music? = null

    private var activeStreamsApprox: Int = 0
    private var lastStreamResetMs: Long = 0L

    init {
        val names = listOf(
            "rifle_shot",
            "rifle_vet_burst",
            "grenade_throw",
            "grenade_bounce",
            "rocket_fire",
            "homing_lock",
            "emp_blast",
            "airstrike_whistle",
            "explosion_small",
            "explosion_building",
            "explosion_chain",
            "metal_ricochet",
            "trooper_hit",
            "trooper_down",
            "water_splash",
            "quicksand_pull",
            "mine_click",
            "teleporter_warp",
            "gate_unlock",
            "vehicle_board",
            "crate_pickup",
            "medkit_heal",
            "rank_promote",
            "hostage_saved",
            "checkpoint_capture",
            "ui_click",
        )
        for (n in names) {
            sounds[n] = Gdx.audio.newSound(Gdx.files.internal("sfx/$n.wav"))
        }
    }

    fun handleEvents(events: List<SimEvent>, settings: GameSettings) {
        for (ev in events) {
            when (ev) {
                is SimEvent.HapticPulse -> if (settings.hapticsEnabled) {
                    Gdx.input.vibrate(if (ev.heavy) 45 else 18)
                }
                is SimEvent.Toast -> {}
                else -> if (settings.soundEnabled) {
                    playSfxForEvent(ev)
                }
            }
        }
    }

    fun updateLoopsAndMusic(
        phase: GamePhase,
        biome: BiomeId,
        hasActiveBoss: Boolean,
        inChopper: Boolean,
        inGroundVehicle: Boolean,
        settings: GameSettings,
    ) {
        val playing = (phase == GamePhase.PLAYING)
        if (!playing || !settings.soundEnabled) {
            stopAllLoops()
        } else {
            if (inChopper) {
                if (rotorLoopId == -1L) {
                    rotorLoopId = loopRotor.loop(0.55f)
                }
                stopEngineLoop()
            } else if (inGroundVehicle) {
                if (engineLoopId == -1L) {
                    engineLoopId = loopEngine.loop(0.50f)
                }
                stopRotorLoop()
            } else {
                stopAllLoops()
            }
        }

        val desiredTrack: Music? = when {
            phase == GamePhase.INTRO -> null
            settings.musicMode == MusicMode.OFF -> null
            phase == GamePhase.PAUSED || phase == GamePhase.PHASE_DEBRIEF ||
                phase == GamePhase.VICTORY || phase == GamePhase.GAME_OVER -> null
            phase == GamePhase.READY || phase == GamePhase.MEMORIAL_HILL -> trackMarch
            settings.musicMode == MusicMode.AMIGA_CLASSIC -> null // Pure 4-channel Paula SFX in combat
            hasActiveBoss -> trackBoss
            biome == BiomeId.TIMEWARP || biome == BiomeId.XENO -> trackTimewarp
            else -> trackPatrol
        }

        if (desiredTrack !== activeMusic) {
            activeMusic?.pause()
            activeMusic = desiredTrack
        }
        if (desiredTrack != null && !desiredTrack.isPlaying) {
            desiredTrack.volume = 0.72f
            desiredTrack.play()
        }
    }

    fun stopAllLoopsAndMusic() {
        stopAllLoops()
        activeMusic?.pause()
    }

    fun stopAllLoops() {
        stopEngineLoop()
        stopRotorLoop()
    }

    private fun stopEngineLoop() {
        if (engineLoopId != -1L) {
            loopEngine.stop(engineLoopId)
            engineLoopId = -1L
        }
    }

    private fun stopRotorLoop() {
        if (rotorLoopId != -1L) {
            loopRotor.stop(rotorLoopId)
            rotorLoopId = -1L
        }
    }

    private fun playSfxForEvent(ev: SimEvent) {
        val key = when (ev) {
            SimEvent.RifleShot -> "rifle_shot"
            SimEvent.VetBurstShot -> "rifle_vet_burst"
            SimEvent.GrenadeThrow -> "grenade_throw"
            SimEvent.GrenadeBounce -> "grenade_bounce"
            SimEvent.RocketFire -> "rocket_fire"
            SimEvent.HomingLock -> "homing_lock"
            SimEvent.EmpBlast -> "emp_blast"
            SimEvent.AirstrikeWhistle -> "airstrike_whistle"
            SimEvent.ExplosionSmall -> "explosion_small"
            SimEvent.ExplosionBuilding -> "explosion_building"
            SimEvent.ExplosionChain -> "explosion_chain"
            SimEvent.MetalRicochet -> "metal_ricochet"
            SimEvent.TrooperHit -> "trooper_hit"
            SimEvent.TrooperDown -> "trooper_down"
            SimEvent.WaterSplash -> "water_splash"
            SimEvent.QuicksandPull -> "quicksand_pull"
            SimEvent.MineClick -> "mine_click"
            SimEvent.TeleporterWarp -> "teleporter_warp"
            SimEvent.GateUnlock -> "gate_unlock"
            SimEvent.VehicleBoard -> "vehicle_board"
            SimEvent.CratePickup -> "crate_pickup"
            SimEvent.MedkitHeal -> "medkit_heal"
            SimEvent.RankPromote -> "rank_promote"
            SimEvent.HostageSaved -> "hostage_saved"
            SimEvent.CheckpointCapture -> "checkpoint_capture"
            SimEvent.UiClick -> "ui_click"
            is SimEvent.Toast, is SimEvent.HapticPulse -> return
        }
        val now = System.currentTimeMillis()
        if (now - lastStreamResetMs > 180L) {
            activeStreamsApprox = 0
            lastStreamResetMs = now
        }
        if (activeStreamsApprox >= MAX_CONCURRENT_STREAMS) return
        val prev = lastPlayMs[key] ?: 0L
        if (now - prev < SFX_COOLDOWN_MS) return
        lastPlayMs[key] = now
        activeStreamsApprox++
        val vol = if (key == "rifle_shot" || key == "rifle_vet_burst") 0.65f else 0.92f
        sounds[key]?.play(vol)
    }

    private fun loadMusic(path: String): Music =
        Gdx.audio.newMusic(Gdx.files.internal(path)).apply {
            isLooping = true
            volume = 0.72f
        }

    fun dispose() {
        stopAllLoops()
        loopEngine.dispose()
        loopRotor.dispose()
        for (s in sounds.values) s.dispose()
        trackMarch.dispose()
        trackPatrol.dispose()
        trackTimewarp.dispose()
        trackBoss.dispose()
    }

    companion object {
        private const val SFX_COOLDOWN_MS = 45L
        private const val MAX_CONCURRENT_STREAMS = 8
    }
}
