package com.example.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun PixelWorldCanvas(
    engine: HaftKhanGameEngine,
    frameTick: Long,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        // Read frameTick so Canvas invalidates every animation frame
        val unusedTick = frameTick
        engine.updateViewportSize(size.width, size.height)

        val pxScale = size.height / engine.virtualHeight
        val vw = engine.virtualWidth
        val vh = engine.virtualHeight
        val biome = engine.currentBiome
        val t = engine.worldTime

        val shakeX = if (engine.cameraShakeTimer > 0f) (Random.nextFloat() - 0.5f) * 5f * pxScale else 0f
        val shakeY = if (engine.cameraShakeTimer > 0f) (Random.nextFloat() - 0.5f) * 5f * pxScale else 0f

        translate(left = shakeX, top = shakeY) {
            // 1. Sky Gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(biome.skyTop, biome.skyBottom)
                ),
                size = size
            )

            // 2. Pixel Stars & Crescent Moon
            drawStarsAndMoon(vw, vh, t, pxScale, biome)

            // 3. Far Parallax Mountains
            val dist = engine.distanceFloat
            drawMountainParallax(vw, vh, dist * 0.25f, pxScale, biome)

            // 4. Mid Parallax Iranian Historical Architecture
            drawArchitectureParallax(vw, vh, dist * 0.6f, pxScale, biome)

            // 5. Running Surfaces & Persepolis Braziers
            for (seg in engine.surfaces) {
                drawSurfaceSegment(seg, biome, t, pxScale)
            }

            // 6. Boss Telegraph Warning Lane
            engine.activeBoss?.let { boss ->
                val laneY = boss.warningLaneY
                if (laneY != null && boss.warningTimer > 0f) {
                    val blink = ((boss.warningTimer * 14f).toInt() % 2) == 0
                    val warnColor = if (blink) Color(0x66FF4020) else Color(0x22FFD040)
                    drawRect(
                        color = warnColor,
                        topLeft = Offset(0f, (laneY - 7f) * pxScale),
                        size = Size(vw * pxScale, 14f * pxScale)
                    )
                }
            }

            // 7. Hazards
            for (h in engine.hazards) {
                drawHazard(h, t, pxScale)
            }

            // 8. Collectibles
            for (c in engine.collectibles) {
                if (!c.collected) {
                    val bob = sin(t * 4.5f + c.phaseOffset) * 2.2f
                    PixelSpriteArt.drawCollectible(this, c, bob, pxScale)
                }
            }

            // 9. Enemies
            for (e in engine.enemies) {
                if (e.alive) {
                    PixelSpriteArt.drawEnemy(this, e, pxScale)
                }
            }

            // 10. Boss & Projectiles
            engine.activeBoss?.let { boss ->
                PixelSpriteArt.drawBoss(this, boss, pxScale)
            }
            for (pr in engine.projectiles) {
                drawProjectile(pr, t, pxScale)
            }

            // 11. Hero Character (blink during post-hit invulnerability)
            val heroVisible = engine.invulnTimer <= 0f || ((engine.invulnTimer * 16f).toInt() % 2) == 0
            if (heroVisible) {
                PixelSpriteArt.drawHero(
                    scope = this,
                    heroId = engine.heroCharacter.id,
                    x = engine.playerX,
                    y = engine.playerY,
                    width = engine.playerWidth,
                    height = engine.playerHeight,
                    isSliding = engine.slideTimer > 0f && engine.onGround,
                    isSlashing = engine.slashTimer > 0f,
                    animTime = t,
                    pxScale = pxScale,
                    hasShield = engine.simurghShieldTimer > 0f,
                    farrSurge = engine.farrSurgeTimer > 0f
                )
            }

            // 12. Pixel Particles
            for (p in engine.particles) {
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                drawRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(floor(p.x * pxScale), floor(p.y * pxScale)),
                    size = Size(p.size * pxScale, p.size * pxScale)
                )
            }
        }
    }
}

private fun DrawScope.drawStarsAndMoon(
    vw: Float,
    vh: Float,
    time: Float,
    pxScale: Float,
    biome: BiomeEra
) {
    // Twinkling deterministic starfield
    for (i in 0 until 24) {
        val sx = ((i * 53 + 17) % vw.toInt()).toFloat()
        val sy = ((i * 29 + 11) % (vh * 0.48f).toInt()).toFloat()
        val twinkle = if (((time * 2.5f + i).toInt() % 4) == 0) 0.35f else 0.9f
        drawRect(
            color = Color(0xFFFFF3D6).copy(alpha = twinkle),
            topLeft = Offset(sx * pxScale, sy * pxScale),
            size = Size(2f * pxScale, 2f * pxScale)
        )
    }

    // Crescent Moon or Solar Disk
    val moonX = vw * 0.78f
    val moonY = 38f
    val moonColor = if (biome == BiomeEra.PERSEPOLIS) Color(0xFFFFC966) else Color(0xFFF7EFE2)
    drawRect(moonColor, Offset(moonX * pxScale, moonY * pxScale), Size(16f * pxScale, 16f * pxScale))
    drawRect(moonColor, Offset((moonX + 3f) * pxScale, (moonY - 2f) * pxScale), Size(10f * pxScale, 20f * pxScale))
    if (biome != BiomeEra.PERSEPOLIS) {
        // Carve crescent shadow
        drawRect(biome.skyTop, Offset((moonX + 6f) * pxScale, (moonY + 2f) * pxScale), Size(10f * pxScale, 12f * pxScale))
    }
}

private fun DrawScope.drawMountainParallax(
    vw: Float,
    vh: Float,
    scroll: Float,
    pxScale: Float,
    biome: BiomeEra
) {
    val span = 120f
    val offset = -(scroll % span)
    var x = offset - span
    var idx = 0
    while (x < vw + span) {
        val peakH = 56f + ((idx * 19) % 36)
        val baseY = vh - 30f
        // Pixelated stepped pyramid mountain
        val steps = 8
        for (s in 0 until steps) {
            val frac = (s + 1).toFloat() / steps
            val w = span * frac
            val h = peakH / steps
            val topY = baseY - peakH + s * h
            drawRect(
                color = biome.farMountain,
                topLeft = Offset((x + (span - w) * 0.5f) * pxScale, topY * pxScale),
                size = Size(w * pxScale, h * pxScale + 1f)
            )
        }
        // Damavand volcanic glow on peaks
        if (biome == BiomeEra.DAMAVAND_PEAK && idx % 2 == 0) {
            drawRect(
                color = Color(0xFFFF5E3A),
                topLeft = Offset((x + span * 0.44f) * pxScale, (baseY - peakH) * pxScale),
                size = Size(14f * pxScale, 4f * pxScale)
            )
        }
        x += span
        idx++
    }
}

private fun DrawScope.drawArchitectureParallax(
    vw: Float,
    vh: Float,
    scroll: Float,
    pxScale: Float,
    biome: BiomeEra
) {
    val span = 95f
    val offset = -(scroll % span)
    var x = offset - span
    var idx = 0
    val baseY = vh - 26f
    while (x < vw + span) {
        when (biome) {
            BiomeEra.PERSEPOLIS -> {
                // Tall fluted Apadana columns with bull-headed capitals
                val colH = 62f + ((idx % 2) * 14f)
                drawRect(biome.midSilhouette, Offset((x + 18f) * pxScale, (baseY - colH) * pxScale), Size(10f * pxScale, colH * pxScale))
                drawRect(biome.midSilhouette, Offset((x + 12f) * pxScale, (baseY - colH - 6f) * pxScale), Size(22f * pxScale, 7f * pxScale))
                drawRect(biome.midSilhouette, Offset((x + 56f) * pxScale, (baseY - colH + 10f) * pxScale), Size(10f * pxScale, (colH - 10f) * pxScale))
                drawRect(biome.midSilhouette, Offset((x + 50f) * pxScale, (baseY - colH + 4f) * pxScale), Size(22f * pxScale, 7f * pxScale))
            }
            BiomeEra.YAZD_DESERT -> {
                // Mudbrick domes & iconic Yazd Badgir (Windcatcher towers)
                drawRect(biome.midSilhouette, Offset((x + 12f) * pxScale, (baseY - 46f) * pxScale), Size(32f * pxScale, 46f * pxScale))
                drawRect(biome.midSilhouette, Offset((x + 18f) * pxScale, (baseY - 68f) * pxScale), Size(16f * pxScale, 24f * pxScale))
                // Windcatcher vents
                drawRect(biome.skyBottom, Offset((x + 21f) * pxScale, (baseY - 64f) * pxScale), Size(3f * pxScale, 12f * pxScale))
                drawRect(biome.skyBottom, Offset((x + 28f) * pxScale, (baseY - 64f) * pxScale), Size(3f * pxScale, 12f * pxScale))
                // Dome
                drawRect(biome.midSilhouette, Offset((x + 52f) * pxScale, (baseY - 34f) * pxScale), Size(28f * pxScale, 34f * pxScale))
                drawRect(biome.midSilhouette, Offset((x + 57f) * pxScale, (baseY - 44f) * pxScale), Size(18f * pxScale, 10f * pxScale))
            }
            BiomeEra.ISFAHAN_MOONLIGHT -> {
                // Turquoise-capped Persian iwan & arched Si-o-se-pol bridge silhouettes
                drawRect(biome.midSilhouette, Offset((x + 10f) * pxScale, (baseY - 56f) * pxScale), Size(44f * pxScale, 56f * pxScale))
                // Dome
                drawRect(biome.tileTrim.copy(alpha = 0.35f), Offset((x + 20f) * pxScale, (baseY - 72f) * pxScale), Size(24f * pxScale, 16f * pxScale))
                drawRect(biome.tileTrim.copy(alpha = 0.35f), Offset((x + 26f) * pxScale, (baseY - 78f) * pxScale), Size(12f * pxScale, 6f * pxScale))
                // Glowing window
                drawRect(biome.accentGlow.copy(alpha = 0.55f), Offset((x + 28f) * pxScale, (baseY - 36f) * pxScale), Size(8f * pxScale, 14f * pxScale))
            }
            BiomeEra.DAMAVAND_PEAK -> {
                // Jagged obsidian fortress spires
                drawRect(biome.midSilhouette, Offset((x + 14f) * pxScale, (baseY - 64f) * pxScale), Size(16f * pxScale, 64f * pxScale))
                drawRect(biome.midSilhouette, Offset((x + 18f) * pxScale, (baseY - 78f) * pxScale), Size(8f * pxScale, 14f * pxScale))
                drawRect(biome.midSilhouette, Offset((x + 56f) * pxScale, (baseY - 48f) * pxScale), Size(22f * pxScale, 48f * pxScale))
            }
        }
        x += span
        idx++
    }
}

private fun DrawScope.drawSurfaceSegment(
    seg: SurfaceSegment,
    biome: BiomeEra,
    time: Float,
    pxScale: Float
) {
    val sx = floor(seg.x * pxScale)
    val sy = floor(seg.y * pxScale)
    val sw = seg.width * pxScale
    val sh = seg.height * pxScale

    // Stone body
    drawRect(
        color = biome.surfaceBody,
        topLeft = Offset(sx, sy),
        size = Size(sw, sh)
    )

    // Top walkable slab
    drawRect(
        color = biome.surfaceTop,
        topLeft = Offset(sx, sy),
        size = Size(sw, 5f * pxScale)
    )

    // Persian turquoise/gold mosaic trim stripe
    drawRect(
        color = biome.tileTrim,
        topLeft = Offset(sx, sy + 5f * pxScale),
        size = Size(sw, 3f * pxScale)
    )

    // Stone brick notches / arched aqueduct pillars
    val step = 22f
    var bx = 8f
    while (bx < seg.width - 14f) {
        if (seg.style == SurfaceStyle.AQUEDUCT_TOP) {
            drawRect(
                color = biome.skyTop.copy(alpha = 0.45f),
                topLeft = Offset((seg.x + bx) * pxScale, (seg.y + 8f) * pxScale),
                size = Size(8f * pxScale, 3f * pxScale)
            )
        } else {
            // Carved stone masonry blocks
            drawRect(
                color = biome.skyTop.copy(alpha = 0.28f),
                topLeft = Offset((seg.x + bx) * pxScale, (seg.y + 14f) * pxScale),
                size = Size(12f * pxScale, 6f * pxScale)
            )
        }
        bx += step
    }

    // Flickering Persepolis Fire Brazier (background landmark prop)
    if (seg.hasBrazier && seg.style != SurfaceStyle.AQUEDUCT_TOP) {
        val fx = seg.x + seg.brazierOffsetX
        val fy = seg.y - 14f
        drawRect(Color(0xFF4A3423), Offset((fx + 2f) * pxScale, (fy + 6f) * pxScale), Size(6f * pxScale, 8f * pxScale))
        drawRect(Color(0xFF8C5A2B), Offset(fx * pxScale, (fy + 4f) * pxScale), Size(10f * pxScale, 3f * pxScale))
        val flicker = abs(sin(time * 12f + seg.id)) * 3f
        drawRect(Color(0xFFFF7A2F), Offset((fx + 1f) * pxScale, (fy - flicker) * pxScale), Size(8f * pxScale, (5f + flicker) * pxScale))
        drawRect(Color(0xFFFFE082), Offset((fx + 3f) * pxScale, (fy + 1f - flicker * 0.5f) * pxScale), Size(4f * pxScale, 3f * pxScale))
    }
}

private fun DrawScope.drawHazard(
    h: ObstacleHazard,
    time: Float,
    pxScale: Float
) {
    when (h.type) {
        HazardType.LOW_CHANDELIER -> {
            // Hanging chain from ceiling + ornate brass chandelier (slide under!)
            drawRect(
                color = Color(0xFF4A3423),
                topLeft = Offset((h.x + h.width * 0.45f) * pxScale, 0f),
                size = Size(2.5f * pxScale, h.y * pxScale)
            )
            drawRect(
                color = Color(0xFFF5B731),
                topLeft = Offset(h.x * pxScale, h.y * pxScale),
                size = Size(h.width * pxScale, h.height * pxScale)
            )
            drawRect(
                color = Color(0xFF8C1D2E),
                topLeft = Offset((h.x + 3f) * pxScale, (h.y + 4f) * pxScale),
                size = Size((h.width - 6f) * pxScale, (h.height - 8f) * pxScale)
            )
            val glowH = 3f + abs(sin(time * 10f)) * 2f
            drawRect(
                color = Color(0xFFFF7A2F),
                topLeft = Offset((h.x + 2f) * pxScale, (h.y - glowH) * pxScale),
                size = Size(4f * pxScale, glowH * pxScale)
            )
            drawRect(
                color = Color(0xFFFF7A2F),
                topLeft = Offset((h.x + h.width - 6f) * pxScale, (h.y - glowH) * pxScale),
                size = Size(4f * pxScale, glowH * pxScale)
            )
        }
        HazardType.FLOOR_SPIKES -> {
            val spikeCount = 3
            val sw = h.width / spikeCount
            for (i in 0 until spikeCount) {
                val sx = h.x + i * sw
                drawRect(Color(0xFF2B2240), Offset(sx * pxScale, (h.y + 4f) * pxScale), Size(sw * pxScale, (h.height - 4f) * pxScale))
                drawRect(Color(0xFFE03E52), Offset((sx + 1.5f) * pxScale, h.y * pxScale), Size((sw - 3f) * pxScale, 5f * pxScale))
            }
        }
    }
}

private fun DrawScope.drawProjectile(
    pr: BossProjectile,
    time: Float,
    pxScale: Float
) {
    val outer = when {
        pr.reflected -> Color(0xFF3CE0CA)
        pr.isFlameWave -> Color(0xFFFF5E3A)
        else -> Color(0xFFF5B731)
    }
    val inner = if (pr.reflected) Color.White else Color(0xFFFFE082)
    val r = pr.radius + abs(sin(time * 14f)) * 1.2f
    drawRect(
        color = outer,
        topLeft = Offset((pr.x - r) * pxScale, (pr.y - r) * pxScale),
        size = Size(r * 2f * pxScale, r * 2f * pxScale)
    )
    drawRect(
        color = inner,
        topLeft = Offset((pr.x - r * 0.5f) * pxScale, (pr.y - r * 0.5f) * pxScale),
        size = Size(r * pxScale, r * pxScale)
    )
}
