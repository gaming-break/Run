package com.example.game

import androidx.compose.ui.graphics.Color

enum class BiomeEra(
    val displayName: String,
    val persianTitle: String,
    val landmarkFact: String,
    val skyTop: Color,
    val skyBottom: Color,
    val farMountain: Color,
    val midSilhouette: Color,
    val surfaceTop: Color,
    val surfaceBody: Color,
    val tileTrim: Color,
    val accentGlow: Color
) {
    PERSEPOLIS(
        displayName = "Persepolis",
        persianTitle = "Takht-e Jamshid",
        landmarkFact = "Ceremonial capital of the Achaemenid Empire (515 BCE), famed for its bull-headed Apadana columns and eternal fire altars.",
        skyTop = Color(0xFF1A102E),
        skyBottom = Color(0xFFD9643A),
        farMountain = Color(0xFF3E2142),
        midSilhouette = Color(0xFF2B1733),
        surfaceTop = Color(0xFFE5C185),
        surfaceBody = Color(0xFF8C6B4A),
        tileTrim = Color(0xFF1EA896),
        accentGlow = Color(0xFFFF9F2E)
    ),
    YAZD_DESERT(
        displayName = "Yazd Qanats",
        persianTitle = "City of Windcatchers",
        landmarkFact = "Ancient oasis city of adobe badgirs (wind towers), mudbrick domes, and subterranean qanat aqueducts beneath desert stars.",
        skyTop = Color(0xFF101833),
        skyBottom = Color(0xFF8C3B4A),
        farMountain = Color(0xFF2B2340),
        midSilhouette = Color(0xFF1F182E),
        surfaceTop = Color(0xFFD8A468),
        surfaceBody = Color(0xFF7D5333),
        tileTrim = Color(0xFFF5B731),
        accentGlow = Color(0xFFFFB74D)
    ),
    ISFAHAN_MOONLIGHT(
        displayName = "Isfahan Bridges",
        persianTitle = "Nesf-e Jahan",
        landmarkFact = "Safavid jewel of turquoise-tiled iwans, moonlit Naqsh-e Jahan domes, and the thirty-three stone arches of Si-o-se-pol.",
        skyTop = Color(0xFF0A1628),
        skyBottom = Color(0xFF1A465C),
        farMountain = Color(0xFF122B40),
        midSilhouette = Color(0xFF0C1E30),
        surfaceTop = Color(0xFF56C2B5),
        surfaceBody = Color(0xFF1D4459),
        tileTrim = Color(0xFFF5B731),
        accentGlow = Color(0xFF3CE0CA)
    ),
    DAMAVAND_PEAK(
        displayName = "Mount Damavand",
        persianTitle = "Kuh-e Damavand",
        landmarkFact = "Highest volcanic peak in Iran and mythic prison of the serpent-king Zahhak in Ferdowsi's Shahnameh.",
        skyTop = Color(0xFF140914),
        skyBottom = Color(0xFF6B1D28),
        farMountain = Color(0xFF331424),
        midSilhouette = Color(0xFF210C18),
        surfaceTop = Color(0xFF9C8E9B),
        surfaceBody = Color(0xFF3D2E3B),
        tileTrim = Color(0xFFE03E52),
        accentGlow = Color(0xFFFF5E3A)
    )
}

enum class SurfaceStyle {
    TERRACE,      // Main Persepolis / stone terrace
    AQUEDUCT_TOP, // Elevated secondary rooftop / bridge you can vault onto or run underneath
    MOSAIC_BRIDGE // Ornate turquoise-tiled bridge over chasm
}

data class SurfaceSegment(
    val id: Long,
    var x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val style: SurfaceStyle,
    val hasBrazier: Boolean = false,
    val brazierOffsetX: Float = 20f
)

enum class HazardType {
    LOW_CHANDELIER, // Hanging brass lamp / stone lintel -> Slide under!
    FLOOR_SPIKES    // Ancient obsidian spikes -> Jump over!
}

data class ObstacleHazard(
    val id: Long,
    var x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val type: HazardType
)

enum class EnemyType(
    val title: String,
    val lore: String,
    val scoreReward: Int,
    val width: Float,
    val height: Float,
    val flying: Boolean
) {
    DIV_E_SIAH(
        title = "Div-e Siah",
        lore = "Obsidian-skinned demon of Mazandaran forests that charges relentlessly across palace rooftops.",
        scoreReward = 120,
        width = 20f,
        height = 24f,
        flying = false
    ),
    MANTICORE(
        title = "Shir-e Kord (Manticore)",
        lore = "Persian winged lion-beast with a venomous scorpion tail, leaping across desert aqueducts.",
        scoreReward = 160,
        width = 24f,
        height = 20f,
        flying = false
    ),
    AHRIMAN_IMP(
        title = "Ahriman Winged Imp",
        lore = "Shadow sprite swooping at head height — slide beneath its claws or leap and cleave it mid-air.",
        scoreReward = 140,
        width = 18f,
        height = 16f,
        flying = true
    ),
    FIRE_SENTINEL(
        title = "Bronze Sentinel",
        lore = "Enchanted temple guardian wielding an ever-burning Atashgah brazier blade.",
        scoreReward = 150,
        width = 18f,
        height = 24f,
        flying = false
    )
}

data class EnemyEntity(
    val id: Long,
    val type: EnemyType,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float = 0f,
    var alive: Boolean = true,
    var animTimer: Float = 0f
)

enum class BossType(
    val title: String,
    val persianSubtitle: String,
    val lore: String,
    val maxHp: Int,
    val rewardScore: Int
) {
    AZHDAHA(
        title = "AZHDAHA",
        persianSubtitle = "Three-Headed Dragon of the Third Khan",
        lore = "A colossal fire-breathing dragon slain by Rostam and his steed Rakhsh. Slash back its ember orbs or survive its twin flame sweeps!",
        maxHp = 6,
        rewardScore = 800
    ),
    DIV_E_SEPID(
        title = "DIV-E SEPID",
        persianSubtitle = "White Demon of Mazandaran",
        lore = "Lord of the Seventh Trial who blinded the king with dark sorcery. Deflect his obsidian boulders and strike with Shamshir slashes!",
        maxHp = 8,
        rewardScore = 1100
    ),
    ZAHHAK(
        title = "ZAHHAK",
        persianSubtitle = "Tyrant of the Twin Serpents",
        lore = "Cursed king of Mount Damavand with two ravenous serpents upon his shoulders. Parry his crimson bolts to shatter his crown!",
        maxHp = 10,
        rewardScore = 1500
    )
}

data class BossState(
    val type: BossType,
    var hp: Int,
    var x: Float,
    var y: Float,
    var baseY: Float,
    var phaseTimer: Float = 0f,
    var attackCooldown: Float = 1.6f,
    var hitFlashTimer: Float = 0f,
    var warningLaneY: Float? = null, // Shows flame-breath telegraph lane!
    var warningTimer: Float = 0f
)

data class BossProjectile(
    val id: Long,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var reflected: Boolean = false,
    val isFlameWave: Boolean = false,
    val radius: Float = 6f
)

enum class CollectibleType {
    DARIC_COIN,
    POMEGRANATE_HEART,
    SIMURGH_FEATHER,
    ATASH_EMBER
}

data class Collectible(
    val id: Long,
    val type: CollectibleType,
    var x: Float,
    var y: Float,
    var collected: Boolean = false,
    val phaseOffset: Float = 0f
)

data class PixelParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val size: Float,
    val color: Color
)

data class CodexItem(
    val category: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val accentColor: Color
)

object MythologyCodexData {
    val entries: List<CodexItem> = listOf(
        CodexItem(
            category = "Boss",
            title = "Azhdaha",
            subtitle = "Dragon of the Third Trial",
            description = "Giant serpent-dragon of the Shahnameh capable of breathing rivers of flame. Deflect its ember orbs with your Shamshir slash to wound it.",
            accentColor = Color(0xFFFF7A2F)
        ),
        CodexItem(
            category = "Boss",
            title = "Div-e Sepid",
            subtitle = "White Demon of the Seventh Trial",
            description = "Towering horned colossus dwelling in the dark caverns of Mazandaran. Leap over his shockwave boulders and counter-strike!",
            accentColor = Color(0xFFE5E1EE)
        ),
        CodexItem(
            category = "Boss",
            title = "Zahhak",
            subtitle = "Serpent-Shouldered Tyrant",
            description = "Chained beneath Mount Damavand by Kaveh and Fereydun. Fires dual serpent-bolts across upper and lower surfaces.",
            accentColor = Color(0xFFE03E52)
        ),
        CodexItem(
            category = "Foe",
            title = "Shir-e Kord (Manticore)",
            subtitle = "Mythic Persian Chimera",
            description = "From Old Persian 'martiya-khvara' — a winged lion with crimson mane and scorpion sting prowling desert qanat roofs.",
            accentColor = Color(0xFFF5B731)
        ),
        CodexItem(
            category = "Foe",
            title = "Div-e Siah & Imps",
            subtitle = "Shadow Demons of Ahriman",
            description = "Ground-charging shadow fiends and head-height winged imps. Slide beneath flying imps or cleave them with a timely slash.",
            accentColor = Color(0xFF9E7BFF)
        ),
        CodexItem(
            category = "Landmark",
            title = "Persepolis (Takht-e Jamshid)",
            subtitle = "515 BCE · Fars Province",
            description = "Grand stone terrace of Darius the Great featuring bull-headed columns, winged Faravahar reliefs, and sacred fire braziers.",
            accentColor = Color(0xFFE5C185)
        ),
        CodexItem(
            category = "Landmark",
            title = "Yazd Windcatchers & Isfahan",
            subtitle = "Badgirs & Si-o-se-pol",
            description = "Iconic Persian architecture: desert mudbrick cooling towers of Yazd and turquoise Safavid bridges and domes of Isfahan.",
            accentColor = Color(0xFF1EA896)
        ),
        CodexItem(
            category = "Relic",
            title = "Simurgh's Feather & Farr",
            subtitle = "Divine Benevolence & Sacred Flame",
            description = "The mythic bird Simurgh grants a golden shield and Daric magnet; Atash Embers awaken Farr Surge for unstoppable fiery sprints.",
            accentColor = Color(0xFF3CE0CA)
        )
    )
}
