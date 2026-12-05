package com.happypuppy.pocketplatoon.sim

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

object OptionAPaletteHex {
    const val BG_CANVAS = 0x0B1020
    const val SURFACE_HUD = 0x11182C
    const val SURFACE_ELEVATED = 0x18223D
    const val BORDER_SUBTLE = 0x2B3A5C
    const val TEXT_PRIMARY = 0xF8FAFC
    const val TEXT_SECONDARY = 0x94A3B8
    const val ACCENT_PRIMARY = 0x22D3EE
    const val ACCENT_WARN = 0xF59E0B
    const val ACCENT_DANGER = 0xFB7185
    const val ACCENT_SUCCESS = 0x34D399

    fun relativeLuminance(rgb: Int): Double {
        fun linear(c: Int): Double {
            val s = (c and 0xFF) / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = linear(rgb ushr 16)
        val g = linear(rgb ushr 8)
        val b = linear(rgb)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun contrastRatio(fgRgb: Int, bgRgb: Int): Double {
        val l1 = relativeLuminance(fgRgb)
        val l2 = relativeLuminance(bgRgb)
        val hi = max(l1, l2)
        val lo = min(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }
}

/**
 * Corruption-safe pure-Kotlin serialization codec for campaign slot, Memorial Hill ledger, and settings.
 */
object PlatoonSaveCodec {
    private const val HEADER = "PP_SAVE_V1"

    fun encode(data: SaveData): String {
        val sb = StringBuilder(512)
        sb.append(HEADER).append('\n')
        sb.append("chs=").append(data.campaignHighScore).append('\n')
        sb.append("ahs=").append(data.arcadeHighScore).append('\n')
        sb.append("bth=").append(data.bestTheaterReached).append('\n')
        val st = data.settings
        sb.append("snd=").append(st.soundEnabled).append('\n')
        sb.append("mus=").append(st.musicMode.name).append('\n')
        sb.append("hap=").append(st.hapticsEnabled).append('\n')
        sb.append("ctl=").append(st.controlScheme.name).append('\n')
        sb.append("lhd=").append(st.leftHanded).append('\n')
        sb.append("afa=").append(st.autoFireAssist).append('\n')
        sb.append("rmt=").append(st.reducedMotion).append('\n')
        sb.append("rul=").append(st.preferredRuleset.name).append('\n')

        val slot = data.activeCampaignSlot
        if (slot != null) {
            sb.append("slot=").append(slot.theater).append(',')
                .append(slot.mission).append(',')
                .append(slot.phase).append(',')
                .append(slot.ruleset.name).append(',')
                .append(slot.score).append(',')
                .append(slot.nextRecruitIndex).append(',')
                .append(slot.inventory.grenades).append(',')
                .append(slot.inventory.rockets).append(',')
                .append(slot.inventory.homing).append(',')
                .append(slot.inventory.emp).append(',')
                .append(slot.inventory.airstrike).append('\n')

            val rosterJoined = slot.roster.joinToString(";") { "${sanitize(it.name)}:${it.rank}:${it.kills}" }
            sb.append("ros=").append(rosterJoined).append('\n')

            val fallenJoined = slot.fallenLedger.joinToString(";") {
                "${sanitize(it.name)}:${it.rankReached}:${sanitize(it.missionLabel)}"
            }
            sb.append("fal=").append(fallenJoined).append('\n')
        }
        return sb.toString()
    }

    fun decode(raw: String?): SaveData {
        if (raw.isNullOrBlank()) return SaveData()
        return try {
            val lines = raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
            if (lines.isEmpty() || lines[0] != HEADER) return SaveData()
            val map = HashMap<String, String>()
            for (i in 1 until lines.size) {
                val eq = lines[i].indexOf('=')
                if (eq > 0) {
                    map[lines[i].substring(0, eq)] = lines[i].substring(eq + 1)
                }
            }
            val settings = GameSettings(
                soundEnabled = map["snd"]?.toBooleanStrictOrNull() ?: true,
                musicMode = enumOrDefault(map["mus"], MusicMode.FULL_16BIT),
                hapticsEnabled = map["hap"]?.toBooleanStrictOrNull() ?: true,
                controlScheme = enumOrDefault(map["ctl"], ControlScheme.TWIN_STICK),
                leftHanded = map["lhd"]?.toBooleanStrictOrNull() ?: false,
                autoFireAssist = map["afa"]?.toBooleanStrictOrNull() ?: false,
                reducedMotion = map["rmt"]?.toBooleanStrictOrNull() ?: false,
                preferredRuleset = enumOrDefault(map["rul"], Ruleset.TACTICAL),
            )
            val slot = parseSlot(map["slot"], map["ros"], map["fal"])
            SaveData(
                campaignHighScore = (map["chs"]?.toIntOrNull() ?: 0).coerceAtLeast(0),
                arcadeHighScore = (map["ahs"]?.toIntOrNull() ?: 0).coerceAtLeast(0),
                bestTheaterReached = (map["bth"]?.toIntOrNull() ?: 1).coerceIn(1, MissionCatalog.TOTAL_THEATERS),
                settings = settings,
                activeCampaignSlot = slot,
            )
        } catch (_: Exception) {
            SaveData()
        }
    }

    private fun parseSlot(slotLine: String?, rosterLine: String?, fallenLine: String?): CampaignSaveSlot? {
        if (slotLine.isNullOrBlank()) return null
        val parts = slotLine.split(',')
        if (parts.size < 11) return null
        val theater = parts[0].toIntOrNull()?.coerceIn(1, MissionCatalog.TOTAL_THEATERS) ?: return null
        val mission = parts[1].toIntOrNull()?.coerceIn(1, MissionCatalog.MISSIONS_PER_THEATER) ?: return null
        val phase = parts[2].toIntOrNull()?.coerceIn(1, MissionCatalog.PHASES_PER_MISSION) ?: return null
        val ruleset = enumOrDefault(parts[3], Ruleset.TACTICAL)
        val score = (parts[4].toIntOrNull() ?: 0).coerceAtLeast(0)
        val nextIdx = (parts[5].toIntOrNull() ?: 0).coerceIn(0, RecruitNames.POOL.size)
        val inv = OrdnanceInventory(
            grenades = (parts[6].toIntOrNull() ?: 0).coerceAtLeast(0),
            rockets = (parts[7].toIntOrNull() ?: 0).coerceAtLeast(0),
            homing = (parts[8].toIntOrNull() ?: 0).coerceAtLeast(0),
            emp = (parts[9].toIntOrNull() ?: 0).coerceAtLeast(0),
            airstrike = (parts[10].toIntOrNull() ?: 0).coerceAtLeast(0),
        )

        val roster = mutableListOf<TrooperSaveRecord>()
        if (!rosterLine.isNullOrBlank()) {
            for (token in rosterLine.split(';')) {
                val p = token.split(':')
                if (p.size == 3 && p[0].isNotBlank()) {
                    roster.add(
                        TrooperSaveRecord(
                            name = p[0],
                            rank = (p[1].toIntOrNull() ?: 1).coerceIn(1, RankTable.MAX_RANK),
                            kills = (p[2].toIntOrNull() ?: 0).coerceAtLeast(0),
                        ),
                    )
                }
            }
        }

        val fallen = mutableListOf<FallenTrooper>()
        if (!fallenLine.isNullOrBlank()) {
            for (token in fallenLine.split(';')) {
                val p = token.split(':')
                if (p.size == 3 && p[0].isNotBlank()) {
                    fallen.add(
                        FallenTrooper(
                            name = p[0],
                            rankReached = (p[1].toIntOrNull() ?: 1).coerceIn(1, RankTable.MAX_RANK),
                            missionLabel = p[2],
                        ),
                    )
                }
            }
        }

        return CampaignSaveSlot(
            theater = theater,
            mission = mission,
            phase = phase,
            ruleset = ruleset,
            score = score,
            nextRecruitIndex = nextIdx,
            roster = roster,
            fallenLedger = fallen,
            inventory = inv,
        )
    }

    private fun sanitize(s: String): String =
        s.replace(';', '_').replace(':', '_').replace('\n', ' ').trim()

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return try {
            enumValueOf<T>(raw)
        } catch (_: IllegalArgumentException) {
            fallback
        }
    }
}
