#!/usr/bin/env python3
"""
Deterministic 22050 Hz 16-bit mono PCM WAV synthesizer for Pocket Platoon.
Generates:
- 26 SFX in app/src/main/assets/sfx/ peak-normalized to -0.7 dB.
- 2 seamless loops in app/src/main/assets/sfx/ peak-normalized to -4.5 dB.
- 4 original 16-bit music tracks in app/src/main/assets/music/ peak-normalized to -6.0 dB.
"""

from __future__ import annotations

import os
import wave
import numpy as np
from scipy import signal

SR = 22050
SFX_PEAK = 10.0 ** (-0.7 / 20.0)   # ~0.9226 (-0.7 dB)
LOOP_PEAK = 10.0 ** (-4.5 / 20.0)  # ~0.5957 (-4.5 dB)
BGM_PEAK = 10.0 ** (-6.0 / 20.0)   # ~0.5012 (-6.0 dB)

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SFX_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "sfx")
MUSIC_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "music")


def t_axis(dur_sec: float) -> np.ndarray:
    return np.arange(int(round(dur_sec * SR)), dtype=np.float64) / SR


def bandpass(x: np.ndarray, lo_hz: float, hi_hz: float, order: int = 3) -> np.ndarray:
    nyq = 0.5 * SR
    lo = max(20.0, min(lo_hz, nyq - 150.0)) / nyq
    hi = max(lo + 0.005, min(hi_hz, nyq - 50.0) / nyq)
    sos = signal.butter(order, [lo, hi], btype="bandpass", output="sos")
    return signal.sosfilt(sos, x)


def lowpass(x: np.ndarray, cutoff_hz: float, order: int = 3) -> np.ndarray:
    nyq = 0.5 * SR
    c = max(20.0, min(cutoff_hz, nyq - 50.0)) / nyq
    sos = signal.butter(order, c, btype="lowpass", output="sos")
    return signal.sosfilt(sos, x)


def highpass(x: np.ndarray, cutoff_hz: float, order: int = 3) -> np.ndarray:
    nyq = 0.5 * SR
    c = max(20.0, min(cutoff_hz, nyq - 50.0)) / nyq
    sos = signal.butter(order, c, btype="highpass", output="sos")
    return signal.sosfilt(sos, x)


def sine_sweep(f_start: float, f_end: float, dur_sec: float, exp_curve: bool = True) -> np.ndarray:
    t = t_axis(dur_sec)
    u = t / max(dur_sec, 1e-6)
    freq = f_start * ((f_end / f_start) ** u) if exp_curve else (f_start + (f_end - f_start) * u)
    phase = 2.0 * np.pi * np.cumsum(freq) / SR
    return np.sin(phase)


def pulse_wave(freq: float, dur_sec: float, duty: float = 0.25) -> np.ndarray:
    t = t_axis(dur_sec)
    return np.where(((t * freq) % 1.0) < duty, 1.0, -1.0)


def saw_wave(freq: float, dur_sec: float) -> np.ndarray:
    t = t_axis(dur_sec)
    return 2.0 * ((t * freq) % 1.0) - 1.0


def triangle_wave(freq: float, dur_sec: float) -> np.ndarray:
    t = t_axis(dur_sec)
    return 2.0 * np.abs(2.0 * ((t * freq) % 1.0) - 1.0) - 1.0


def pulse_sweep(f_start: float, f_end: float, dur_sec: float, duty: float = 0.25, steps: int = 0) -> np.ndarray:
    t = t_axis(dur_sec)
    u = t / max(dur_sec, 1e-6)
    if steps > 1:
        u = np.clip(np.floor(u * steps) / float(steps - 1), 0.0, 1.0)
    freq = f_start * ((f_end / f_start) ** u)
    phase = np.cumsum(freq / SR) % 1.0
    return np.where(phase < duty, 1.0, -1.0)


def exp_decay(dur_sec: float, rate: float) -> np.ndarray:
    t = t_axis(dur_sec)
    return np.exp(-rate * t)


def noise(dur_sec: float, seed: int) -> np.ndarray:
    rng = np.random.default_rng(seed)
    return rng.uniform(-1.0, 1.0, int(round(dur_sec * SR)))


def fade_edges(x: np.ndarray, fade_ms: float = 4.0) -> np.ndarray:
    n = min(int(round(SR * fade_ms / 1000.0)), len(x) // 4)
    if n <= 0:
        return x
    out = x.copy()
    ramp = np.linspace(0.0, 1.0, n)
    out[:n] *= ramp
    out[-n:] *= ramp[::-1]
    return out


def save_wav(path: str, audio: np.ndarray, peak_amp: float) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    max_val = float(np.max(np.abs(audio)))
    if max_val > 1e-9:
        scaled = audio * (peak_amp / max_val)
    else:
        scaled = audio
    pcm = np.clip(scaled * 32767.0, -32768.0, 32767.0).astype(np.int16)
    with wave.open(path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SR)
        wf.writeframes(pcm.tobytes())


def make_sfx() -> dict[str, np.ndarray]:
    out: dict[str, np.ndarray] = {}

    # Combat (8)
    out["rifle_shot.wav"] = fade_edges(
        0.65 * bandpass(noise(0.09, 101), 700, 4200) * exp_decay(0.09, 34.0)
        + 0.45 * sine_sweep(580, 110, 0.09) * exp_decay(0.09, 38.0)
    )
    out["rifle_vet_burst.wav"] = fade_edges(
        0.65 * bandpass(noise(0.11, 102), 900, 5200) * exp_decay(0.11, 28.0)
        + 0.50 * pulse_sweep(740, 190, 0.11, 0.3) * exp_decay(0.11, 30.0)
    )
    out["grenade_throw.wav"] = fade_edges(
        sine_sweep(260, 620, 0.16) * exp_decay(0.16, 12.0)
        + 0.35 * bandpass(noise(0.16, 103), 500, 1800) * exp_decay(0.16, 18.0)
    )
    out["grenade_bounce.wav"] = fade_edges(
        triangle_wave(310, 0.08) * exp_decay(0.08, 36.0)
        + 0.4 * sine_sweep(420, 180, 0.08) * exp_decay(0.08, 40.0)
    )
    out["rocket_fire.wav"] = fade_edges(
        0.7 * bandpass(noise(0.32, 104), 350, 2600) * exp_decay(0.32, 6.5)
        + 0.55 * sine_sweep(220, 85, 0.32) * exp_decay(0.32, 8.0)
    )
    out["homing_lock.wav"] = fade_edges(
        pulse_sweep(520, 1380, 0.24, 0.25, steps=6) * exp_decay(0.24, 5.0)
    )
    out["emp_blast.wav"] = fade_edges(
        0.65 * sine_sweep(1450, 95, 0.42) * exp_decay(0.42, 4.8)
        + 0.45 * bandpass(noise(0.42, 105), 1400, 6200) * exp_decay(0.42, 7.5)
    )
    out["airstrike_whistle.wav"] = fade_edges(
        sine_sweep(1400, 290, 0.72) * np.linspace(0.35, 1.0, int(round(0.72 * SR)))
    )

    # Explosions & Impacts (6)
    out["explosion_small.wav"] = fade_edges(
        0.75 * lowpass(noise(0.38, 201), 1600) * exp_decay(0.38, 7.5)
        + 0.55 * sine_sweep(160, 42, 0.38) * exp_decay(0.38, 9.0)
    )
    out["explosion_building.wav"] = fade_edges(
        0.80 * lowpass(noise(0.72, 202), 1300) * exp_decay(0.72, 4.2)
        + 0.65 * sine_sweep(130, 32, 0.72) * exp_decay(0.72, 4.8)
    )
    out["explosion_chain.wav"] = fade_edges(
        0.75 * lowpass(noise(0.85, 203), 1800) * exp_decay(0.85, 3.6)
        + 0.55 * sine_sweep(210, 38, 0.85) * exp_decay(0.85, 4.2)
    )
    out["metal_ricochet.wav"] = fade_edges(
        sine_sweep(2400, 780, 0.14) * exp_decay(0.14, 19.0)
        + 0.3 * pulse_sweep(1800, 920, 0.14, 0.2) * exp_decay(0.14, 24.0)
    )
    out["trooper_hit.wav"] = fade_edges(
        sine_sweep(340, 120, 0.12) * exp_decay(0.12, 20.0)
        + 0.45 * bandpass(noise(0.12, 204), 400, 1800) * exp_decay(0.12, 24.0)
    )
    out["trooper_down.wav"] = fade_edges(
        pulse_sweep(380, 110, 0.34, 0.35, steps=5) * exp_decay(0.34, 6.0)
        + 0.4 * sine_sweep(220, 72, 0.34) * exp_decay(0.34, 7.0)
    )

    # Hazards & Tactics (6)
    out["water_splash.wav"] = fade_edges(
        bandpass(noise(0.28, 301), 650, 3600) * exp_decay(0.28, 8.5)
        + 0.35 * sine_sweep(420, 190, 0.28) * exp_decay(0.28, 12.0)
    )
    out["quicksand_pull.wav"] = fade_edges(
        lowpass(noise(0.34, 302), 580) * exp_decay(0.34, 5.5)
        + 0.45 * sine_sweep(160, 75, 0.34) * exp_decay(0.34, 6.5)
    )
    out["mine_click.wav"] = fade_edges(
        highpass(noise(0.05, 303), 1800) * exp_decay(0.05, 65.0)
        + 0.6 * pulse_wave(1450, 0.05, 0.2) * exp_decay(0.05, 55.0)
    )
    out["teleporter_warp.wav"] = fade_edges(
        0.65 * sine_sweep(260, 1520, 0.32) * exp_decay(0.32, 4.5)
        + 0.40 * pulse_sweep(520, 1760, 0.32, 0.25, steps=8) * exp_decay(0.32, 5.2)
    )
    out["gate_unlock.wav"] = fade_edges(
        pulse_sweep(260, 780, 0.26, 0.35, steps=4) * exp_decay(0.26, 6.0)
    )
    out["vehicle_board.wav"] = fade_edges(
        0.55 * sine_sweep(140, 290, 0.18) * exp_decay(0.18, 10.0)
        + 0.45 * bandpass(noise(0.18, 304), 500, 2200) * exp_decay(0.18, 18.0)
    )

    # Progression & UI (6)
    out["crate_pickup.wav"] = fade_edges(
        pulse_sweep(440, 880, 0.18, 0.3, steps=4) * exp_decay(0.18, 8.0)
    )
    out["medkit_heal.wav"] = fade_edges(
        triangle_wave(523.25, 0.24) * exp_decay(0.24, 6.5)
        + 0.6 * sine_sweep(523.25, 1046.5, 0.24) * exp_decay(0.24, 5.0)
    )
    out["rank_promote.wav"] = fade_edges(
        np.concatenate([
            pulse_wave(523.25, 0.09, 0.3) * exp_decay(0.09, 7.0),
            pulse_wave(659.25, 0.09, 0.3) * exp_decay(0.09, 7.0),
            pulse_wave(783.99, 0.10, 0.3) * exp_decay(0.10, 6.0),
            pulse_wave(1046.5, 0.24, 0.3) * exp_decay(0.24, 4.5),
        ])
    )
    out["hostage_saved.wav"] = fade_edges(
        np.concatenate([
            triangle_wave(587.33, 0.11) * exp_decay(0.11, 6.0),
            triangle_wave(880.0, 0.22) * exp_decay(0.22, 4.5),
        ])
    )
    out["checkpoint_capture.wav"] = fade_edges(
        np.concatenate([
            pulse_wave(440.0, 0.09, 0.3) * exp_decay(0.09, 6.0),
            pulse_wave(659.25, 0.18, 0.3) * exp_decay(0.18, 5.0),
        ])
    )
    out["ui_click.wav"] = fade_edges(
        pulse_wave(980.0, 0.045, 0.25) * exp_decay(0.045, 48.0)
    )
    return out


def make_loops() -> dict[str, np.ndarray]:
    # Seamless 0.50 s engine & rotor loops (integer cycle frequencies at 22050 Hz -> zero click on loop)
    dur = 0.50
    t = t_axis(dur)
    engine = (
        0.55 * np.sin(2.0 * np.pi * 48.0 * t)
        + 0.35 * np.sin(2.0 * np.pi * 96.0 * t)
        + 0.20 * lowpass(noise(dur, 401), 320.0)
    )
    rotor_pulse = 0.5 + 0.5 * np.sin(2.0 * np.pi * 16.0 * t)
    rotor = (
        0.65 * rotor_pulse * lowpass(noise(dur, 402), 620.0)
        + 0.35 * np.sin(2.0 * np.pi * 64.0 * t)
    )
    return {
        "loop_vehicle_engine.wav": engine,
        "loop_chopper_rotor.wav": rotor,
    }


def note_freq(midi: int) -> float:
    return 440.0 * (2.0 ** ((midi - 69) / 12.0))


def synth_chiptune(
    bpm: float,
    lead_notes: list[int],
    bass_notes: list[int],
    snare_pattern: list[int],
    seed: int,
    lead_duty: float = 0.25,
) -> np.ndarray:
    step_sec = 60.0 / bpm / 2.0  # eighth-note grid
    total_steps = len(lead_notes)
    total_samples = int(round(total_steps * step_sec * SR))
    buf = np.zeros(total_samples, dtype=np.float64)
    rng = np.random.default_rng(seed)

    for i in range(total_steps):
        s0 = int(round(i * step_sec * SR))
        s1 = min(total_samples, int(round((i + 1) * step_sec * SR)))
        n = s1 - s0
        if n <= 0:
            continue
        t = np.arange(n, dtype=np.float64) / SR
        env = np.exp(-5.5 * t)

        ln = lead_notes[i]
        if ln > 0:
            f = note_freq(ln)
            wave_l = np.where(((t * f) % 1.0) < lead_duty, 1.0, -1.0)
            buf[s0:s1] += 0.42 * wave_l * env

        bn = bass_notes[i % len(bass_notes)]
        if bn > 0:
            fb = note_freq(bn)
            wave_b = 2.0 * np.abs(2.0 * ((t * fb) % 1.0) - 1.0) - 1.0
            buf[s0:s1] += 0.45 * wave_b * np.exp(-3.8 * t)

        perc = snare_pattern[i % len(snare_pattern)]
        if perc == 1:
            # Kick
            k_freq = 135.0 * np.exp(-18.0 * t) + 42.0
            buf[s0:s1] += 0.50 * np.sin(2.0 * np.pi * np.cumsum(k_freq) / SR) * np.exp(-16.0 * t)
        elif perc == 2:
            # Military Snare
            sn = rng.uniform(-1.0, 1.0, n)
            buf[s0:s1] += 0.35 * bandpass(sn, 900, 4800) * np.exp(-20.0 * t)

    return fade_edges(buf, 8.0)


def make_music() -> dict[str, np.ndarray]:
    # 1. Satirical Amiga MOD-style march for Title & Memorial Hill
    march_lead = [
        69, 0, 69, 72, 74, 0, 72, 69,
        67, 0, 69, 71, 72, 0, 69, 0,
        74, 0, 74, 76, 77, 0, 76, 74,
        72, 71, 69, 67, 69, 0, 0, 0,
    ]
    march_bass = [
        45, 0, 52, 0, 45, 0, 52, 0,
        43, 0, 50, 0, 45, 0, 52, 0,
        50, 0, 57, 0, 50, 0, 57, 0,
        48, 0, 43, 0, 45, 0, 45, 0,
    ]
    march_perc = [1, 2, 2, 1, 2, 0, 2, 2]

    # 2. Driving 16-bit Combat Patrol Theme
    patrol_lead = [
        64, 67, 69, 72, 71, 69, 67, 64,
        64, 67, 72, 76, 74, 72, 71, 67,
        69, 72, 74, 77, 76, 74, 72, 69,
        67, 71, 74, 71, 69, 0, 64, 0,
    ]
    patrol_bass = [
        40, 40, 52, 40, 43, 43, 55, 43,
        45, 45, 57, 45, 43, 43, 55, 43,
        41, 41, 53, 41, 48, 48, 60, 48,
        43, 43, 55, 43, 40, 40, 52, 40,
    ]
    patrol_perc = [1, 0, 2, 0, 1, 1, 2, 0]

    # 3. Timewarp & Xeno Synth Arpeggio Theme
    xeno_lead = [
        62, 69, 74, 69, 65, 72, 77, 72,
        64, 71, 76, 71, 62, 69, 74, 76,
        67, 74, 79, 74, 65, 72, 77, 72,
        64, 70, 76, 70, 62, 0, 69, 0,
    ]
    xeno_bass = [
        38, 38, 50, 38, 41, 41, 53, 41,
        40, 40, 52, 40, 38, 38, 50, 38,
        43, 43, 55, 43, 41, 41, 53, 41,
        40, 40, 52, 40, 38, 50, 38, 38,
    ]
    xeno_perc = [1, 2, 1, 2, 1, 0, 2, 2]

    # 4. High-Urgency Boss Assault Theme
    boss_lead = [
        64, 64, 76, 64, 75, 64, 74, 72,
        64, 64, 76, 64, 77, 76, 74, 71,
        69, 69, 81, 69, 79, 69, 77, 76,
        74, 72, 71, 69, 67, 65, 64, 0,
    ]
    boss_bass = [
        40, 52, 40, 52, 40, 52, 40, 52,
        40, 52, 40, 52, 41, 53, 43, 55,
        45, 57, 45, 57, 45, 57, 45, 57,
        43, 55, 41, 53, 40, 52, 40, 52,
    ]
    boss_perc = [1, 2, 1, 2, 1, 1, 2, 2]

    return {
        "memorial_hill_march.wav": synth_chiptune(118.0, march_lead, march_bass, march_perc, 501, 0.30),
        "combat_patrol_theme.wav": synth_chiptune(132.0, patrol_lead, patrol_bass, patrol_perc, 502, 0.25),
        "timewarp_xeno_theme.wav": synth_chiptune(138.0, xeno_lead, xeno_bass, xeno_perc, 503, 0.20),
        "boss_assault_theme.wav": synth_chiptune(152.0, boss_lead, boss_bass, boss_perc, 504, 0.35),
    }


def main() -> None:
    sfx = make_sfx()
    for fname, audio in sfx.items():
        save_wav(os.path.join(SFX_DIR, fname), audio, SFX_PEAK)

    loops = make_loops()
    for fname, audio in loops.items():
        save_wav(os.path.join(SFX_DIR, fname), audio, LOOP_PEAK)

    music = make_music()
    for fname, audio in music.items():
        save_wav(os.path.join(MUSIC_DIR, fname), audio, BGM_PEAK)

    print(f"Generated {len(sfx)} SFX (-0.7 dB), {len(loops)} loops (-4.5 dB), {len(music)} music tracks (-6.0 dB).")


if __name__ == "__main__":
    main()
