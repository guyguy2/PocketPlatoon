#!/usr/bin/env python3
"""
16-bit Sprite & Backdrop Processor for Pocket Platoon.
- Backdrops (bg_*): resized to 1024x576, 0.76x brightness attenuation + subtle edge vignette.
- Sprites (42 foreground assets): corner-seeded 4-neighbor BFS #FF00FF flood-fill alpha-cut,
  enclosed interior magenta cutout pass, 2px edge despill, tight-crop + 2px pad + aspect-preserving
  resize, and dark checkerboard (#1C1412 / #2C201C) QA contact sheets.
"""

from __future__ import annotations

import glob
import math
import os
from collections import deque
import numpy as np
from PIL import Image, ImageDraw, ImageEnhance

ART_DIR = "/Users/guy/.gemini/antigravity-cli/brain/928f7623-07e1-4ecf-97e1-aedab780cc53"
REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "sprites")
SCRATCH_DIR = os.path.join(ART_DIR, "scratch")
SPRITE_CONTACT_PATH = os.path.join(SCRATCH_DIR, "sprite_contact_sheet.png")
BACKDROP_CONTACT_PATH = os.path.join(SCRATCH_DIR, "backdrop_contact_sheet.png")

BACKDROPS = [
    "bg_memorial_hill",
    "bg_biome_jungle",
    "bg_biome_arctic",
    "bg_biome_desert",
    "bg_biome_timewarp",
    "bg_biome_xeno",
]

# (prefix, target_size_px) - aspect preserved against max(w, h)
SPRITES: dict[str, int] = {
    # Troopers & NPCs (9)
    "trooper_ally_idle": 32,
    "trooper_ally_run": 32,
    "trooper_ally_swim": 30,
    "enemy_grunt": 32,
    "enemy_knight": 34,
    "enemy_mobster": 32,
    "enemy_xeno": 34,
    "npc_hostage": 30,
    "npc_civilian": 30,
    # Vehicles (5)
    "veh_jeep": 56,
    "veh_skidoo": 48,
    "veh_tank_body": 68,
    "veh_tank_turret": 52,
    "veh_chopper": 76,
    # Structures & Turrets (8)
    "struct_hut_jungle": 64,
    "struct_bunker_concrete": 68,
    "struct_castle_tower": 72,
    "struct_xeno_hive": 68,
    "struct_rubble": 64,
    "turret_gun": 40,
    "turret_rocket": 44,
    "prop_checkpoint_flag": 40,
    # Destructibles, Traps & Pickups (10)
    "prop_sandbags": 36,
    "prop_fuel_barrel": 32,
    "prop_ammo_crate": 32,
    "prop_medkit": 28,
    "prop_rank_star": 28,
    "prop_mine": 24,
    "prop_spikes": 32,
    "prop_teleporter": 40,
    "prop_memorial_marker": 28,
    "prop_tree_cover": 52,
    # Sector Bosses (4)
    "boss_iron_goliath": 128,
    "boss_frostfire_dreadnought": 132,
    "boss_syndicate_train": 144,
    "boss_xeno_overmind": 136,
    # Ordnance & FX (6)
    "fx_grenade": 18,
    "fx_rocket": 24,
    "fx_missile_homing": 26,
    "fx_explosion_1": 48,
    "fx_explosion_2": 64,
    "fx_explosion_3": 76,
}


PINNED_OVERRIDES: dict[str, str] = {
    "boss_iron_goliath": "boss_iron_goliath_1796483173780.jpg",
    "boss_syndicate_train": "boss_syndicate_train_1796483183109.jpg",
    "struct_rubble": "struct_rubble_1796483137369.jpg",
}


def find_latest(name: str) -> str:
    pinned = PINNED_OVERRIDES.get(name)
    if pinned:
        p = os.path.join(ART_DIR, pinned)
        if os.path.exists(p):
            return p
    matches = sorted(glob.glob(os.path.join(ART_DIR, f"{name}_*.jpg")))
    if not matches:
        raise FileNotFoundError(f"Missing generated image for {name} in {ART_DIR}")
    return matches[-1]


def process_backdrop(name: str) -> Image.Image:
    img = Image.open(find_latest(name)).convert("RGB")
    img = img.resize((1024, 576), Image.Resampling.LANCZOS)
    img = ImageEnhance.Brightness(img).enhance(0.76)
    arr = np.array(img, dtype=np.float32)
    h, w, _ = arr.shape
    yy, xx = np.mgrid[0:h, 0:w]
    nx = (xx / w - 0.5) * 2.0
    ny = (yy / h - 0.5) * 2.0
    vig = np.clip(1.0 - 0.28 * (nx * nx * 0.55 + ny * ny * 0.45), 0.58, 1.0)[..., None]
    out = Image.fromarray(np.clip(arr * vig, 0, 255).astype(np.uint8), mode="RGB")
    out.save(os.path.join(OUT_DIR, f"{name}.png"), optimize=True)
    return out


def is_magenta_bg(r: int, g: int, b: int, ref_r: float, ref_g: float, ref_b: float) -> bool:
    dist = math.sqrt((r - ref_r) ** 2 + (g - ref_g) ** 2 + (b - ref_b) ** 2)
    if dist <= 78.0:
        return True
    return r > 150 and b > 150 and g < min(r, b) * 0.65 and abs(r - b) < 90


def process_sprite(name: str, target_max_dim: int) -> Image.Image:
    arr = np.array(Image.open(find_latest(name)).convert("RGBA"), dtype=np.uint8)
    h, w, _ = arr.shape

    corners = [arr[2, 2, :3], arr[2, w - 3, :3], arr[h - 3, 2, :3], arr[h - 3, w - 3, :3]]
    ref_r, ref_g, ref_b = [float(np.median([c[i] for c in corners])) for i in range(3)]

    bg_mask = np.zeros((h, w), dtype=bool)
    visited = np.zeros((h, w), dtype=bool)
    q: deque[tuple[int, int]] = deque()

    # 1. Seed perimeter pixels and run 4-neighbor BFS flood-fill
    for x in range(w):
        for y in (0, h - 1):
            r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
            if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                visited[y, x] = True
                q.append((y, x))
    for y in range(h):
        for x in (0, w - 1):
            if not visited[y, x]:
                r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
                if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                    visited[y, x] = True
                    q.append((y, x))

    while q:
        cy, cx = q.popleft()
        bg_mask[cy, cx] = True
        for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            ny, nx = cy + dy, cx + dx
            if 0 <= ny < h and 0 <= nx < w and not visited[ny, nx]:
                visited[ny, nx] = True
                r, g, b = int(arr[ny, nx, 0]), int(arr[ny, nx, 1]), int(arr[ny, nx, 2])
                if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                    q.append((ny, nx))

    # 2. Enclosed interior pure-magenta pass (rotor frames, rollbars, tank treads, explosion rings)
    r_ch = arr[:, :, 0].astype(np.int16)
    g_ch = arr[:, :, 1].astype(np.int16)
    b_ch = arr[:, :, 2].astype(np.int16)
    min_rb = np.minimum(r_ch, b_ch)
    bg_mask |= (r_ch > 180) & (b_ch > 180) & (g_ch < min_rb * 0.55) & (np.abs(r_ch - b_ch) < 85)

    nbr_bg = (
        np.roll(bg_mask, -1, axis=0)
        | np.roll(bg_mask, 1, axis=0)
        | np.roll(bg_mask, -1, axis=1)
        | np.roll(bg_mask, 1, axis=1)
    )
    bg_mask |= nbr_bg & (r_ch > 165) & (b_ch > 165) & (g_ch < min_rb * 0.68) & (np.abs(r_ch - b_ch) < 95)
    arr[bg_mask, 3] = 0

    # 3. 2-pixel edge despill to strip JPEG magenta anti-aliasing halos
    dilated = bg_mask.copy()
    for _ in range(2):
        dilated = (
            dilated
            | np.roll(dilated, -1, axis=0)
            | np.roll(dilated, 1, axis=0)
            | np.roll(dilated, -1, axis=1)
            | np.roll(dilated, 1, axis=1)
        )
    ys, xs = np.where(dilated & (~bg_mask))
    for y, x in zip(ys, xs):
        r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
        if r > g + 28 and b > g + 28:
            lum = int(0.3 * r + 0.59 * g + 0.11 * b)
            arr[y, x, 0] = min(r, max(g, lum))
            arr[y, x, 2] = min(b, max(g, lum))
            if g < min(r, b) * 0.78 and (r + b) > 260:
                arr[y, x, 3] = 64

    # 4. Tight-crop with 2px pad and resize preserving aspect ratio
    out = Image.fromarray(arr, mode="RGBA")
    bbox = out.getbbox()
    if bbox:
        out = out.crop((max(0, bbox[0] - 2), max(0, bbox[1] - 2), min(w, bbox[2] + 2), min(h, bbox[3] + 2)))
    if out.width > 0 and out.height > 0:
        if out.width >= out.height:
            nw = target_max_dim
            nh = max(1, int(round(out.height * (target_max_dim / float(out.width)))))
        else:
            nh = target_max_dim
            nw = max(1, int(round(out.width * (target_max_dim / float(out.height)))))
        out = out.resize((nw, nh), Image.Resampling.LANCZOS)
    out.save(os.path.join(OUT_DIR, f"{name}.png"), optimize=True)
    return out


def build_checkerboard(width: int, height: int, tile: int = 12) -> Image.Image:
    img = Image.new("RGBA", (width, height), (28, 20, 18, 255))
    draw = ImageDraw.Draw(img)
    for y in range(0, height, tile):
        for x in range(0, width, tile):
            if ((x // tile) + (y // tile)) % 2 == 1:
                draw.rectangle([x, y, x + tile - 1, y + tile - 1], fill=(44, 32, 28, 255))
    return img


def render_sprite_contact_sheet(processed: list[tuple[str, Image.Image]]) -> None:
    cols = 7
    cell_w = 180
    cell_h = 160
    rows = (len(processed) + cols - 1) // cols
    sheet = build_checkerboard(cols * cell_w, rows * cell_h)
    draw = ImageDraw.Draw(sheet)

    for idx, (name, spr) in enumerate(processed):
        r = idx // cols
        c = idx % cols
        ox = c * cell_w
        oy = r * cell_h
        # Draw border
        draw.rectangle([ox, oy, ox + cell_w - 1, oy + cell_h - 1], outline=(70, 60, 56, 255))
        # Scale thumbnail cleanly up to max 110px for inspection
        scale = min(110.0 / max(1, spr.width), 110.0 / max(1, spr.height))
        tw = max(1, int(round(spr.width * scale)))
        th = max(1, int(round(spr.height * scale)))
        thumb = spr.resize((tw, th), Image.Resampling.NEAREST)
        px = ox + (cell_w - tw) // 2
        py = oy + 12 + (116 - th) // 2
        sheet.alpha_composite(thumb, (px, py))
        draw.text((ox + 6, oy + cell_h - 20), f"{name} ({spr.width}x{spr.height})", fill=(248, 250, 252, 255))

    sheet.save(SPRITE_CONTACT_PATH, optimize=True)


def render_backdrop_contact_sheet(backdrops: list[tuple[str, Image.Image]]) -> None:
    cols = 3
    cell_w = 360
    cell_h = 220
    rows = (len(backdrops) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cell_w, rows * cell_h), (11, 16, 32))
    draw = ImageDraw.Draw(sheet)
    for idx, (name, img) in enumerate(backdrops):
        r = idx // cols
        c = idx % cols
        ox = c * cell_w
        oy = r * cell_h
        thumb = img.resize((340, 191), Image.Resampling.LANCZOS)
        sheet.paste(thumb, (ox + 10, oy + 6))
        draw.text((ox + 12, oy + 202), name, fill=(248, 250, 252))
    sheet.save(BACKDROP_CONTACT_PATH, optimize=True)


def main() -> None:
    os.makedirs(OUT_DIR, exist_ok=True)
    os.makedirs(SCRATCH_DIR, exist_ok=True)

    bgs: list[tuple[str, Image.Image]] = []
    for name in BACKDROPS:
        bgs.append((name, process_backdrop(name)))
    render_backdrop_contact_sheet(bgs)

    sprs: list[tuple[str, Image.Image]] = []
    for name, target_dim in SPRITES.items():
        sprs.append((name, process_sprite(name, target_dim)))
    render_sprite_contact_sheet(sprs)

    print(f"Processed {len(bgs)} backdrops and {len(sprs)} sprites -> {OUT_DIR}")
    print(f"Contact sheets: {SPRITE_CONTACT_PATH} and {BACKDROP_CONTACT_PATH}")


if __name__ == "__main__":
    main()
