package com.happypuppy.pocketplatoon.sim

data class RankSpec(
    val tier: Int,
    val title: String,
    val abbrev: String,
    val rifleIntervalSec: Float,
    val spreadHalfAngleDeg: Float,
    val effectiveRange: Float,
    val grenadeSpeedMult: Float,
)

object RankTable {
    val RANKS: List<RankSpec> = listOf(
        RankSpec(1, "Private", "PVT", 0.260f, 7.5f, 220f, 1.00f),
        RankSpec(2, "Corporal", "CPL", 0.250f, 7.0f, 228f, 1.02f),
        RankSpec(3, "Sergeant", "SGT", 0.240f, 6.5f, 235f, 1.03f),
        RankSpec(4, "Staff Sergeant", "SSG", 0.230f, 6.0f, 242f, 1.05f),
        RankSpec(5, "Sergeant First Class", "SFC", 0.220f, 5.6f, 250f, 1.06f),
        RankSpec(6, "Master Sergeant", "MSG", 0.210f, 5.1f, 258f, 1.08f),
        RankSpec(7, "Sergeant Major", "SGM", 0.200f, 4.7f, 265f, 1.09f),
        RankSpec(8, "Specialist 4", "SP4", 0.192f, 4.2f, 272f, 1.11f),
        RankSpec(9, "Specialist 6", "SP6", 0.184f, 3.8f, 280f, 1.12f),
        RankSpec(10, "Warrant Officer", "WO1", 0.176f, 3.4f, 288f, 1.14f),
        RankSpec(11, "Chief Warrant Officer", "CWO", 0.168f, 3.0f, 295f, 1.15f),
        RankSpec(12, "Captain", "CPT", 0.160f, 2.6f, 302f, 1.17f),
        RankSpec(13, "Major", "MAJ", 0.150f, 2.2f, 310f, 1.18f),
        RankSpec(14, "Colonel", "COL", 0.140f, 1.8f, 318f, 1.20f),
        RankSpec(15, "Brigadier General", "BG", 0.130f, 1.5f, 324f, 1.21f),
        RankSpec(16, "General", "GEN", 0.120f, 1.2f, 330f, 1.22f),
    )

    const val MAX_RANK = 16

    fun specFor(rank: Int): RankSpec = RANKS[(rank - 1).coerceIn(0, RANKS.lastIndex)]
}

object RecruitNames {
    val POOL: List<String> = listOf(
        "JULES", "PIPS", "STUBBS", "ROOK", "MACK", "BRIGGS", "CHIPS", "SPIKE", "DUKE", "TANK",
        "BLINK", "SCOUT", "FIZZ", "BUBS", "REX", "FLASH", "GRIT", "TUBS", "SNIP", "KIP",
        "WEDGE", "BUCK", "DOZER", "RUSTY", "TINY", "PATCH", "ACE", "JOCK", "BINGO", "SLICK",
        "MOOSE", "BOLT", "CRUNCH", "SMUDGE", "PICKLE", "BLITZ", "SKIP", "HOUND", "BARNABY", "CHALK",
        "DART", "ELMO", "FANG", "GIZMO", "HAMMER", "IGGY", "JAZZ", "KNUCKLES", "LUCKY", "MUGSY",
        "NOODLE", "OTIS", "PEBBLE", "QUARK", "RASPBERRY", "SCOOTER", "TOAST", "UMBRA", "VEX", "WAFFLE",
        "XAVIER", "YOGI", "ZIGGY", "ANVIL", "BANJO", "COBALT", "DINK", "EARL", "FLINT", "GARLIC",
        "HOBO", "INKY", "JESTER", "KEG", "LUG", "MARBLE", "NUGGET", "ONION", "PISTON", "QUIVER",
        "RIVET", "SPROCKET", "THUMP", "URCHIN", "VALVE", "WIDGET", "XENON", "YANK", "ZIPPER", "ARCHIE",
        "BEETLE", "CRAB", "DODGER", "EAGLE", "FERRET", "GUMBO", "HATCHET", "IVAN", "JUNIOR", "KAZOO",
        "LARK", "MAVERICK", "NIBBLE", "OSCAR", "PANDA", "QUINN", "RADISH", "SARDINE", "TURNIP", "ULYSSES",
        "VICTOR", "WALRUS", "XERXES", "YODEL", "ZAP", "BARKER", "CLOVER", "DOMINO", "EMMETT", "FRITZ",
    )
}

class RecruitRosterState(
    var nextRecruitIndex: Int = 0,
    val fallenLedger: MutableList<FallenTrooper> = mutableListOf(),
) {
    fun totalPoolSize(): Int = RecruitNames.POOL.size

    fun remainingRecruits(): Int = (RecruitNames.POOL.size - nextRecruitIndex).coerceAtLeast(0)

    fun hasReplacements(): Boolean = nextRecruitIndex < RecruitNames.POOL.size

    fun draftNextRecruit(): String? {
        if (!hasReplacements()) return null
        val name = RecruitNames.POOL[nextRecruitIndex]
        nextRecruitIndex++
        return name
    }

    fun peekUpcomingQueue(count: Int = 6): List<String> {
        val end = (nextRecruitIndex + count).coerceAtMost(RecruitNames.POOL.size)
        return if (nextRecruitIndex >= end) emptyList() else RecruitNames.POOL.subList(nextRecruitIndex, end)
    }

    fun promote(trooper: Trooper, delta: Int): Boolean {
        val oldRank = trooper.rank
        trooper.rank = (trooper.rank + delta).coerceIn(1, RankTable.MAX_RANK)
        return trooper.rank > oldRank
    }

    fun promoteToMax(trooper: Trooper): Boolean {
        val oldRank = trooper.rank
        trooper.rank = RankTable.MAX_RANK
        return trooper.rank > oldRank
    }

    fun recordFallen(trooper: Trooper, missionLabel: String): FallenTrooper {
        val entry = FallenTrooper(
            name = trooper.name,
            rankReached = trooper.rank,
            missionLabel = missionLabel,
        )
        fallenLedger.add(entry)
        return entry
    }

    fun resetForNewCampaign() {
        nextRecruitIndex = 0
        fallenLedger.clear()
    }
}
