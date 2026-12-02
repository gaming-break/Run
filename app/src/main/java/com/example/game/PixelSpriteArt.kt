package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.floor

/**
 * Crisp 16-bit style pixel-matrix sprite renderer.
 * Every pixel in a sprite matrix maps to an authentic Persian palette color and
 * draws snapped to integer pixel blocks so sprites remain razor-sharp at any DPI.
 */
object PixelSpriteArt {

    private val palette = mapOf(
        'K' to Color(0xFF120C18), // Dark outline
        'G' to Color(0xFFF5B731), // Saffron gold
        'Y' to Color(0xFFFFE082), // Bright gold highlight
        'B' to Color(0xFF8C5A2B), // Bronze / leather
        'R' to Color(0xFFD92B3A), // Persian crimson cape
        'r' to Color(0xFF8C1422), // Dark crimson shade
        'S' to Color(0xFFF2C29B), // Warm skin
        'T' to Color(0xFF1EA896), // Isfahan turquoise
        't' to Color(0xFF3CE0CA), // Bright turquoise highlight
        'W' to Color(0xFFF7EFE2), // Ivory / steel white
        'M' to Color(0xFF9EA7B8), // Shamshir steel
        'D' to Color(0xFF2B2240), // Obsidian shadow
        'P' to Color(0xFF7B4BFF), // Demon violet glow
        'O' to Color(0xFFFF7A2F), // Sacred fire orange
        'C' to Color(0xFF472D21), // Dark wood / horn
        'E' to Color(0xFF52E06B)  // Emerald leaf / accent
    )

    // 14x16 Rostam Run Frame 1
    private val rostamRun1 = arrayOf(
        ".....RRRR.....",
        "....KGGGGK....",
        "...KGGYYGGK...",
        "...KSSSSSSK...",
        "...KSKSSKSK...",
        "..rrKBBBBK....",
        ".rrrKGBBGKMM..",
        "rrr.KBGGWKMM..",
        "rr..KBBBBK....",
        "....KRRRRK....",
        "...KBB..BBK...",
        "..KBBK..KBBK..",
        "..KKK....KKK.."
    )

    // 14x16 Rostam Run Frame 2
    private val rostamRun2 = arrayOf(
        ".....RRRR.....",
        "....KGGGGK....",
        "...KGGYYGGK...",
        "...KSSSSSSK...",
        "...KSKSSKSK...",
        ".rrrKBBBBK....",
        "rrr.KGBBGKMM..",
        "rr..KBGGWKMM..",
        "....KBBBBK....",
        "....KRRRRK....",
        "....KBBBBK....",
        "...KBB..BBK...",
        "...KKK..KKK..."
    )

    // Rostam Slide
    private val rostamSlide = arrayOf(
        "................",
        "................",
        "................",
        "................",
        "................",
        ".....KGGGGK.....",
        "....KSSSSSSK....",
        ".rrrKBBBBGGK....",
        "rrrKRRRRBBBBWMM.",
        "KKK.KKKKKKKKKKK."
    )

    // Gordafarid Run Frame 1
    private val gordafaridRun1 = arrayOf(
        "....TTTT......",
        "...KGGGGK.....",
        "..KGTttTGK....",
        "...KSSSSSK....",
        "...KSKSSKK....",
        ".ttKTTTTTK....",
        "tt.KTGGGTKMM..",
        "t..KTYYYTKMM..",
        "....KTTTTK....",
        "....KRRRRK....",
        "...KTT..TTK...",
        "..KTTK..KTTK..",
        "..KKK....KKK.."
    )

    // Gordafarid Run Frame 2
    private val gordafaridRun2 = arrayOf(
        "....TTTT......",
        "...KGGGGK.....",
        "..KGTttTGK....",
        "...KSSSSSK....",
        "...KSKSSKK....",
        "tt.KTTTTTK....",
        "t..KTGGGTKMM..",
        "...KTYYYTKMM..",
        "....KTTTTK....",
        "....KRRRRK....",
        "....KTTTTK....",
        "...KTT..TTK...",
        "...KKK..KKK..."
    )

    private val gordafaridSlide = arrayOf(
        "................",
        "................",
        "................",
        "................",
        "................",
        ".....KGGGGK.....",
        "....KSSSSSK.....",
        ".ttKTTTTTGGK....",
        "tt.KRRRRTTTTWMM.",
        "KKK.KKKKKKKKKKK."
    )

    private val divESiahSprite1 = arrayOf(
        "..K........K..",
        ".KWK......KWK.",
        "..KDDKKKKDDK..",
        "..KDDDDDDDDK..",
        ".KDOKDDDDKODK.",
        ".KDDDDDDDDDDK.",
        "..KDDWWWWDDK..",
        "..KDDDDDDDDK..",
        ".KDDPPDDPPDDK.",
        "KDD.KDDDDK.DDK",
        "KK..KDD.DDK.KK",
        "....KDK.KDK...",
        "...KKK...KKK.."
    )

    private val manticoreSprite = arrayOf(
        "........KKKK....",
        ".......KOOOK....",
        "..KKKKK.KK.K....",
        ".KRRRRRKKKK.....",
        "KRGGGGGGSSSK....",
        "KRGGGBBGSKWSK...",
        ".KGGGGGGGGGGK...",
        ".KBBBBBBBBBBK...",
        "..KBBK..KBBK....",
        "..KKK....KKK...."
    )

    private val impSprite1 = arrayOf(
        "K..........K",
        "KP........PK",
        "KPP.KKKK.PPK",
        ".KPKDDDDKPK.",
        "..KDOKKODK..",
        "..KDDDDDDK..",
        "...KRRRRK...",
        "....K..K...."
    )

    private val impSprite2 = arrayOf(
        "....KKKK....",
        "...KDDDDK...",
        "..KDOKKODK..",
        ".KPKDDDDKPK.",
        "KPP.KRRK.PPK",
        "KP..K..K..PK",
        "K..........K",
        "............"
    )

    private val sentinelSprite = arrayOf(
        "....KYYK....",
        "...KGGGGK...",
        "..KBBBBBBK..",
        "..KBOOOOBK..",
        "..KBBBBBBK..",
        ".KGBBBBBBGK.",
        "OKMBBBBBBMKO",
        ".K.KBBBBK.K.",
        "...KBB.BBK..",
        "..KBB...BBK.",
        "..KKK...KKK."
    )

    // Azhdaha 3-headed Dragon Boss (18x15)
    private val azhdahaSprite = arrayOf(
        "....KKK....KKK....",
        "..KROOK..KROOK....",
        ".KROYYK.KROYYK....",
        "KRRKKKK.KRRKKKK...",
        "..KRRRRRRRRK.KKK..",
        ".KRRRRGGGRRKROOK..",
        "KRRRRGGGGGRKROYYK.",
        "KRRRGGGGGGGRRRRKK.",
        ".KRRRRRRRRRRRRK...",
        "..KrrrrrrrrrrK....",
        ".KrrKRRRRRRKrrK...",
        "KrrK..KrrK..KrrK..",
        "KKK...KKK....KKK.."
    )

    // Div-e Sepid Boss (16x16)
    private val divESepidSprite = arrayOf(
        ".KK..........KK.",
        "KCCK........KCCK",
        ".KCCKWWWWWWKCCK.",
        "..KWWWWWWWWWWK..",
        "..KWWRKWWKRWWK..",
        "..KWWWWWWWWWWK..",
        ".KWWKKKKKKKKWWK.",
        "KWWWWWWWWWWWWWWK",
        "KWWWTWWWWWTWWWWK",
        "KWWWWGGGGGGWWWWK",
        ".KWWWWWWWWWWWWK.",
        "..KWWWRRRRWWWK..",
        "..KWWWK..KWWWK..",
        ".KWWWWK..KWWWWK.",
        ".KKKKK....KKKKK."
    )

    // Zahhak Boss (16x15)
    private val zahhakSprite = arrayOf(
        "..KKK..YY..KKK..",
        ".KGGK.KGGK.KGGK.",
        "KGOK..KKKK..KOGK",
        ".KKK.KRRRRK.KKK.",
        "....KSSSSSSK....",
        "....KSKSSKSK....",
        "...KDDDDDDDDK...",
        "..KDDDRRRRDDD...",
        "..KDDGGGGGGDDK..",
        "..KDDDDDDDDDDK..",
        "...KRRRRRRRRK...",
        "...KDDK..KDDK...",
        "..KDDDK..KDDDK..",
        "..KKKK....KKKK.."
    )

    private val coinSprite = arrayOf(
        ".KKKK.",
        "KYYYYK",
        "KYGGYK",
        "KYGGYK",
        "KGGGGK",
        ".KKKK."
    )

    private val pomegranateSprite = arrayOf(
        "..KEK..",
        ".KRRRK.",
        "KRWRRRK",
        "KRRRRRK",
        "KrrrrrK",
        ".KKKKK."
    )

    private val featherSprite = arrayOf(
        "....KKK",
        "...KYYK",
        "..KYTTK",
        ".KYTGGK",
        "KYTGGK.",
        "KTGGK..",
        "KKK...."
    )

    private val emberSprite = arrayOf(
        "...KO...",
        "..KOYK..",
        ".KOOYYK.",
        "KOOYYOOK",
        "KROOOORK",
        ".KKKKKK."
    )

    fun drawHero(
        scope: DrawScope,
        heroId: String,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        isSliding: Boolean,
        isSlashing: Boolean,
        animTime: Float,
        pxScale: Float,
        hasShield: Boolean,
        farrSurge: Boolean
    ) {
        val frame2 = ((animTime * 10f).toInt() % 2) == 1
        val matrix = when {
            heroId == "gordafarid" && isSliding -> gordafaridSlide
            heroId == "gordafarid" && frame2 -> gordafaridRun2
            heroId == "gordafarid" -> gordafaridRun1
            isSliding -> rostamSlide
            frame2 -> rostamRun2
            else -> rostamRun1
        }

        if (farrSurge) {
            scope.drawRect(
                color = Color(0x55FF7A2F),
                topLeft = Offset((x - 4f) * pxScale, (y - 3f) * pxScale),
                size = Size((width + 8f) * pxScale, (height + 6f) * pxScale)
            )
        } else if (hasShield) {
            scope.drawRect(
                color = Color(0x443CE0CA),
                topLeft = Offset((x - 3f) * pxScale, (y - 2f) * pxScale),
                size = Size((width + 6f) * pxScale, (height + 4f) * pxScale)
            )
        }

        drawMatrix(scope, matrix, x, y, width, height, pxScale)

        // Shamshir crescent slash arc
        if (isSlashing) {
            val sx = (x + width - 2f) * pxScale
            val sy = (y - 2f) * pxScale
            val slashColor = if (farrSurge) Color(0xFFFF7A2F) else Color(0xFFFFE082)
            scope.drawRect(slashColor, Offset(sx, sy + 2f * pxScale), Size(14f * pxScale, 3f * pxScale))
            scope.drawRect(Color.White, Offset(sx + 4f * pxScale, sy + 6f * pxScale), Size(14f * pxScale, 4f * pxScale))
            scope.drawRect(slashColor, Offset(sx, sy + 12f * pxScale), Size(12f * pxScale, 3f * pxScale))
        }
    }

    fun drawEnemy(
        scope: DrawScope,
        enemy: EnemyEntity,
        pxScale: Float
    ) {
        val matrix = when (enemy.type) {
            EnemyType.DIV_E_SIAH -> divESiahSprite1
            EnemyType.MANTICORE -> manticoreSprite
            EnemyType.AHRIMAN_IMP -> if (((enemy.animTimer * 8f).toInt() % 2) == 0) impSprite1 else impSprite2
            EnemyType.FIRE_SENTINEL -> sentinelSprite
        }
        drawMatrix(scope, matrix, enemy.x, enemy.y, enemy.type.width, enemy.type.height, pxScale)
    }

    fun drawBoss(
        scope: DrawScope,
        boss: BossState,
        pxScale: Float
    ) {
        val matrix = when (boss.type) {
            BossType.AZHDAHA -> azhdahaSprite
            BossType.DIV_E_SEPID -> divESepidSprite
            BossType.ZAHHAK -> zahhakSprite
        }
        val tintOverride = if (boss.hitFlashTimer > 0f) Color.White else null
        drawMatrix(scope, matrix, boss.x, boss.y, 44f, 44f, pxScale, tintOverride)
    }

    fun drawCollectible(
        scope: DrawScope,
        item: Collectible,
        bobY: Float,
        pxScale: Float
    ) {
        val matrix = when (item.type) {
            CollectibleType.DARIC_COIN -> coinSprite
            CollectibleType.POMEGRANATE_HEART -> pomegranateSprite
            CollectibleType.SIMURGH_FEATHER -> featherSprite
            CollectibleType.ATASH_EMBER -> emberSprite
        }
        val size = if (item.type == CollectibleType.DARIC_COIN) 9f else 11f
        drawMatrix(scope, matrix, item.x, item.y + bobY, size, size, pxScale)
    }

    private fun drawMatrix(
        scope: DrawScope,
        rows: Array<String>,
        x: Float,
        y: Float,
        targetW: Float,
        targetH: Float,
        pxScale: Float,
        tintOverride: Color? = null
    ) {
        val cols = rows[0].length
        val rowCount = rows.size
        val cellW = (targetW / cols) * pxScale
        val cellH = (targetH / rowCount) * pxScale
        val startX = floor(x * pxScale)
        val startY = floor(y * pxScale)

        for (r in 0 until rowCount) {
            val row = rows[r]
            for (c in 0 until cols) {
                val ch = row[c]
                if (ch == '.') continue
                val color = tintOverride ?: (palette[ch] ?: continue)
                scope.drawRect(
                    color = color,
                    topLeft = Offset(startX + c * cellW, startY + r * cellH),
                    size = Size(cellW + 0.6f, cellH + 0.6f)
                )
            }
        }
    }
}
