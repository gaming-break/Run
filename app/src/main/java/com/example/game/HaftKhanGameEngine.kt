package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.audio.PersianAudioEngine
import com.example.data.HeroCharacter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

data class HudSnapshot(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false,
    val score: Int = 0,
    val distanceMeters: Int = 0,
    val darics: Int = 0,
    val hearts: Int = 3,
    val maxHearts: Int = 3,
    val farrMeter: Float = 0f,
    val farrSurgeActive: Boolean = false,
    val hasSimurghShield: Boolean = false,
    val biome: BiomeEra = BiomeEra.PERSEPOLIS,
    val activeBoss: BossState? = null,
    val bossesDefeatedThisRun: Int = 0,
    val announcementBanner: String? = null
)

class HaftKhanGameEngine(
    private val audioEngine: PersianAudioEngine
) {
    val virtualHeight = 250f
    var virtualWidth = 360f
        private set

    var heroCharacter: HeroCharacter = HeroCharacter.ROSTAM

    // Player physics state
    var playerX = 54f
    var playerY = 172f
    var playerVy = 0f
    val playerWidth = 18f
    val standingHeight = 24f
    val slidingHeight = 13f
    val playerHeight: Float
        get() = if (slideTimer > 0f && onGround) slidingHeight else standingHeight

    var onGround = false
    var jumpsRemaining = 2
    var coyoteTimer = 0f
    var jumpBufferTimer = 0f
    var slideTimer = 0f
    var slashTimer = 0f
    var slashCooldown = 0f
    var invulnTimer = 0f
    var simurghShieldTimer = 0f
    var farrMeter = 0f
    var farrSurgeTimer = 0f

    var hearts = 3
    val maxHearts = 3
    var score = 0
    private var scoreFraction = 0f
    var distanceFloat = 0f
    var daricsThisRun = 0
    var bossesDefeatedThisRun = 0

    var scrollSpeed = 128f
    var worldTime = 0f
    var cameraShakeTimer = 0f

    var currentBiomeIndex = 0
    val currentBiome: BiomeEra
        get() = BiomeEra.entries[currentBiomeIndex % BiomeEra.entries.size]

    var nextBossDistance = 420
    var bossCycleIndex = 0
    var bossWarningTimer = 0f
    var activeBoss: BossState? = null

    var announcementText: String? = null
    var announcementTimer = 0f

    var isRunning = false
    var isPaused = false
    var isGameOver = false

    val surfaces = mutableListOf<SurfaceSegment>()
    val hazards = mutableListOf<ObstacleHazard>()
    val enemies = mutableListOf<EnemyEntity>()
    val collectibles = mutableListOf<Collectible>()
    val projectiles = mutableListOf<BossProjectile>()
    val particles = mutableListOf<PixelParticle>()

    private var nextEntityId = 1L
    private var lastGeneratedEndX = 0f
    private var lastSurfaceY = 198f

    private var onRunFinishedCallback: ((score: Int, distance: Int, darics: Int, bosses: Int) -> Unit)? = null

    fun setOnRunFinished(callback: (score: Int, distance: Int, darics: Int, bosses: Int) -> Unit) {
        onRunFinishedCallback = callback
    }

    fun updateViewportSize(widthPx: Float, heightPx: Float) {
        if (widthPx > 0f && heightPx > 0f) {
            virtualWidth = (virtualHeight * (widthPx / heightPx)).coerceIn(180f, 520f)
            playerX = (virtualWidth * 0.19f).coerceIn(32f, 88f)
        }
    }

    fun startNewRun(hero: HeroCharacter) {
        heroCharacter = hero
        surfaces.clear()
        hazards.clear()
        enemies.clear()
        collectibles.clear()
        projectiles.clear()
        particles.clear()

        hearts = maxHearts
        score = 0
        scoreFraction = 0f
        distanceFloat = 0f
        daricsThisRun = 0
        bossesDefeatedThisRun = 0
        scrollSpeed = if (hero == HeroCharacter.GORDAFARID) 136f else 128f
        worldTime = 0f
        cameraShakeTimer = 0f

        currentBiomeIndex = 0
        nextBossDistance = 420
        bossCycleIndex = 0
        bossWarningTimer = 0f
        activeBoss = null

        onGround = true
        jumpsRemaining = 2
        coyoteTimer = 0f
        jumpBufferTimer = 0f
        slideTimer = 0f
        slashTimer = 0f
        slashCooldown = 0f
        invulnTimer = 0f
        simurghShieldTimer = 0f
        farrMeter = 0f
        farrSurgeTimer = 0f

        lastSurfaceY = 198f
        playerY = lastSurfaceY - standingHeight
        playerVy = 0f

        // Initial starting terrace
        surfaces.add(
            SurfaceSegment(
                id = nextEntityId++,
                x = -20f,
                y = lastSurfaceY,
                width = 460f,
                height = virtualHeight - lastSurfaceY + 20f,
                style = SurfaceStyle.TERRACE,
                hasBrazier = true,
                brazierOffsetX = 140f
            )
        )
        lastGeneratedEndX = 440f
        fillWorldAhead()

        isRunning = true
        isPaused = false
        isGameOver = false

        showBanner("${currentBiome.displayName.uppercase()} · ${currentBiome.persianTitle.uppercase()}")
        audioEngine.setMood(PersianAudioEngine.MusicMood.RUN)
        audioEngine.setTempoMultiplier(1.0f)
    }

    fun togglePause(paused: Boolean) {
        if (!isRunning || isGameOver) return
        isPaused = paused
        audioEngine.setMood(
            when {
                paused -> PersianAudioEngine.MusicMood.PAUSED
                activeBoss != null -> PersianAudioEngine.MusicMood.BOSS
                else -> PersianAudioEngine.MusicMood.RUN
            }
        )
    }

    fun triggerJump() {
        if (!isRunning || isPaused || isGameOver) return
        jumpBufferTimer = 0.14f
        tryExecuteJump()
    }

    private fun tryExecuteJump() {
        if (jumpBufferTimer <= 0f) return
        if (onGround || coyoteTimer > 0f) {
            playerVy = -265f
            onGround = false
            coyoteTimer = 0f
            jumpBufferTimer = 0f
            slideTimer = 0f
            jumpsRemaining = 1
            spawnDust(playerX + playerWidth * 0.5f, playerY + standingHeight, Color(0xFFE5C185), 5)
            audioEngine.playSfx(PersianAudioEngine.SfxType.JUMP)
        } else if (jumpsRemaining > 0) {
            playerVy = -242f
            jumpsRemaining--
            jumpBufferTimer = 0f
            slideTimer = 0f
            spawnDust(playerX + playerWidth * 0.5f, playerY + standingHeight, Color(0xFF3CE0CA), 7)
            audioEngine.playSfx(PersianAudioEngine.SfxType.DOUBLE_JUMP)
        }
    }

    fun triggerSlideOrSlam() {
        if (!isRunning || isPaused || isGameOver) return
        if (onGround) {
            slideTimer = 0.58f
            audioEngine.playSfx(PersianAudioEngine.SfxType.SLIDE)
        } else {
            // Fast-fall slam in mid-air
            playerVy = max(playerVy, 340f)
            slideTimer = 0.40f
            audioEngine.playSfx(PersianAudioEngine.SfxType.SLIDE)
        }
    }

    fun triggerSlash() {
        if (!isRunning || isPaused || isGameOver) return
        if (slashCooldown > 0f) return
        slashTimer = 0.24f
        slashCooldown = if (heroCharacter == HeroCharacter.GORDAFARID) 0.26f else 0.30f
        audioEngine.playSfx(PersianAudioEngine.SfxType.SLASH)
    }

    fun step(rawDt: Float) {
        if (!isRunning || isPaused || isGameOver) return
        val dt = rawDt.coerceIn(0f, 0.045f)
        worldTime += dt

        if (cameraShakeTimer > 0f) cameraShakeTimer = max(0f, cameraShakeTimer - dt)
        if (invulnTimer > 0f) invulnTimer = max(0f, invulnTimer - dt)
        if (simurghShieldTimer > 0f) simurghShieldTimer = max(0f, simurghShieldTimer - dt)
        if (slideTimer > 0f) slideTimer = max(0f, slideTimer - dt)
        if (slashTimer > 0f) slashTimer = max(0f, slashTimer - dt)
        if (slashCooldown > 0f) slashCooldown = max(0f, slashCooldown - dt)
        if (jumpBufferTimer > 0f) jumpBufferTimer = max(0f, jumpBufferTimer - dt)
        if (announcementTimer > 0f) {
            announcementTimer = max(0f, announcementTimer - dt)
            if (announcementTimer == 0f) announcementText = null
        }

        if (farrSurgeTimer > 0f) {
            farrSurgeTimer = max(0f, farrSurgeTimer - dt)
            if (Random.nextFloat() < 0.45f) {
                particles.add(
                    PixelParticle(
                        x = playerX + Random.nextFloat() * 8f,
                        y = playerY + Random.nextFloat() * playerHeight,
                        vx = -50f - Random.nextFloat() * 40f,
                        vy = -10f + Random.nextFloat() * 20f,
                        life = 0.28f,
                        maxLife = 0.28f,
                        size = 3f,
                        color = if (Random.nextBoolean()) Color(0xFFFF7A2F) else Color(0xFFF5B731)
                    )
                )
            }
        }

        val effectiveSpeed = if (farrSurgeTimer > 0f) scrollSpeed * 1.32f else scrollSpeed
        // Smooth speed progression
        val targetBaseSpeed = min(235f, 128f + distanceFloat * 0.032f)
        scrollSpeed += (targetBaseSpeed - scrollSpeed) * dt * 0.5f
        audioEngine.setTempoMultiplier(1.0f + ((scrollSpeed - 128f) / 240f).coerceIn(0f, 0.35f))

        val moveDx = effectiveSpeed * dt
        distanceFloat += moveDx * 0.11f
        scoreFraction += moveDx * 0.22f
        if (scoreFraction >= 1f) {
            val pts = scoreFraction.toInt()
            score += pts
            scoreFraction -= pts
        }

        // Scroll surfaces, hazards, enemies, collectibles
        scrollWorldEntities(moveDx, dt)
        fillWorldAhead()

        // Player vertical physics & surface collision
        updatePlayerPhysics(dt)

        // Combat & collisions
        checkSlashAndEnemyCollisions(dt)
        checkHazardCollisions()
        checkCollectiblePickups(dt)

        // Boss lifecycle
        updateBossSystem(dt)

        // Update particles
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 120f * dt
            p.life -= dt
            if (p.life <= 0f) pIter.remove()
        }
    }

    private fun scrollWorldEntities(moveDx: Float, dt: Float) {
        val sIter = surfaces.iterator()
        while (sIter.hasNext()) {
            val s = sIter.next()
            s.x -= moveDx
            if (s.x + s.width < -60f) sIter.remove()
        }
        lastGeneratedEndX -= moveDx

        val hIter = hazards.iterator()
        while (hIter.hasNext()) {
            val h = hIter.next()
            h.x -= moveDx
            if (h.x + h.width < -50f) hIter.remove()
        }

        val eIter = enemies.iterator()
        while (eIter.hasNext()) {
            val e = eIter.next()
            e.x -= moveDx + e.vx * dt
            e.y += e.vy * dt
            e.animTimer += dt
            if (e.type == EnemyType.MANTICORE && e.vy != 0f) {
                e.vy += 400f * dt
            }
            if (!e.alive || e.x + e.type.width < -50f || e.y > virtualHeight + 40f) {
                eIter.remove()
            }
        }

        val cIter = collectibles.iterator()
        while (cIter.hasNext()) {
            val c = cIter.next()
            c.x -= moveDx
            // Magnet pull during Simurgh Feather or Farr Surge
            if (!c.collected && (simurghShieldTimer > 0f || farrSurgeTimer > 0f)) {
                val dx = (playerX + playerWidth * 0.5f) - c.x
                val dy = (playerY + playerHeight * 0.5f) - c.y
                val distSq = dx * dx + dy * dy
                if (distSq < 90f * 90f && distSq > 4f) {
                    c.x += dx * dt * 6.5f
                    c.y += dy * dt * 6.5f
                }
            }
            if (c.collected || c.x < -40f) cIter.remove()
        }
    }

    private fun updatePlayerPhysics(dt: Float) {
        val prevBottom = playerY + playerHeight
        if (!onGround) {
            playerVy += 690f * dt
            coyoteTimer = max(0f, coyoteTimer - dt)
        } else {
            coyoteTimer = 0.10f
        }

        playerY += playerVy * dt
        val curHeight = playerHeight
        val newBottom = playerY + curHeight

        var landedSurface: SurfaceSegment? = null
        if (playerVy >= 0f) {
            for (s in surfaces) {
                val horizOverlap = (playerX + playerWidth - 3f) > s.x && (playerX + 3f) < (s.x + s.width)
                if (horizOverlap && prevBottom <= s.y + 6f && newBottom >= s.y) {
                    if (landedSurface == null || s.y < landedSurface.y) {
                        landedSurface = s
                    }
                }
            }
        }

        if (landedSurface != null) {
            if (!onGround && playerVy > 150f) {
                spawnDust(playerX + playerWidth * 0.5f, landedSurface.y, currentBiome.surfaceTop, 4)
            }
            playerY = landedSurface.y - curHeight
            playerVy = 0f
            onGround = true
            jumpsRemaining = 2
            tryExecuteJump()
        } else {
            onGround = false
        }

        // Fall into chasm recovery or damage
        if (playerY > virtualHeight + 18f) {
            if (farrSurgeTimer > 0f || simurghShieldTimer > 0f) {
                // Simurgh rescues hero upward onto nearest surface
                playerY = 120f
                playerVy = -180f
                jumpsRemaining = 1
                simurghShieldTimer = 0f
                audioEngine.playSfx(PersianAudioEngine.SfxType.DOUBLE_JUMP)
            } else {
                damagePlayer(1)
                if (!isGameOver) {
                    // Respawn above nearest safe surface
                    val safe = surfaces.firstOrNull { it.x + it.width > playerX + 20f }
                    playerY = (safe?.y ?: 175f) - 48f
                    playerVy = -120f
                    jumpsRemaining = 1
                }
            }
        }
    }

    private fun checkSlashAndEnemyCollisions(dt: Float) {
        val slashReach = if (heroCharacter == HeroCharacter.ROSTAM) 34f else 28f
        val slashBoxX = playerX + playerWidth - 4f
        val slashBoxY = playerY - 4f
        val slashBoxW = slashReach
        val slashBoxH = playerHeight + 8f

        // Check reflected/slashed boss projectiles
        for (proj in projectiles) {
            if (!proj.reflected && !proj.isFlameWave && slashTimer > 0f) {
                if (rectOverlap(
                        slashBoxX, slashBoxY, slashBoxW, slashBoxH,
                        proj.x - proj.radius, proj.y - proj.radius, proj.radius * 2f, proj.radius * 2f
                    )
                ) {
                    proj.reflected = true
                    proj.vx = 240f
                    proj.vy = -12f
                    score += 80
                    spawnDust(proj.x, proj.y, Color(0xFFFFE082), 8)
                    audioEngine.playSfx(PersianAudioEngine.SfxType.HIT_ENEMY)
                }
            }
        }

        // Check enemies
        for (e in enemies) {
            if (!e.alive) continue
            val ew = e.type.width
            val eh = e.type.height

            // Direct slash defeat or Farr Surge ramming
            val hitBySlash = slashTimer > 0f && rectOverlap(
                slashBoxX, slashBoxY, slashBoxW, slashBoxH,
                e.x, e.y, ew, eh
            )
            val hitBySurge = farrSurgeTimer > 0f && rectOverlap(
                playerX - 4f, playerY - 4f, playerWidth + 8f, playerHeight + 8f,
                e.x, e.y, ew, eh
            )
            // Stomp from above!
            val stomped = playerVy > 40f && rectOverlap(
                playerX + 2f, playerY + playerHeight - 8f, playerWidth - 4f, 10f,
                e.x, e.y, ew, 10f
            )

            if (hitBySlash || hitBySurge || stomped) {
                e.alive = false
                score += e.type.scoreReward
                addFarrCharge(if (heroCharacter == HeroCharacter.GORDAFARID) 0.18f else 0.14f)
                spawnDust(e.x + ew * 0.5f, e.y + eh * 0.5f, Color(0xFFFF7A2F), 10)
                audioEngine.playSfx(PersianAudioEngine.SfxType.HIT_ENEMY)
                if (stomped) {
                    playerVy = -195f
                    jumpsRemaining = 1
                }
                continue
            }

            // Player body hurtbox
            if (rectOverlap(
                    playerX + 3f, playerY + 3f, playerWidth - 6f, playerHeight - 5f,
                    e.x + 2f, e.y + 2f, ew - 4f, eh - 4f
                )
            ) {
                e.alive = false
                damagePlayer(1)
            }
        }

        // Direct close-range Shamshir slash against Boss if player leaps up near boss
        activeBoss?.let { boss ->
            if (slashTimer > 0f && rectOverlap(
                    slashBoxX, slashBoxY, slashBoxW, slashBoxH,
                    boss.x, boss.y, 44f, 44f
                )
            ) {
                // Prevent multi-frame hit from same swing by ending active slash hitbox
                slashTimer = 0f
                damageBoss(boss, 1)
            }
        }
    }

    private fun checkHazardCollisions() {
        for (h in hazards) {
            if (rectOverlap(
                    playerX + 3f, playerY + 2f, playerWidth - 6f, playerHeight - 4f,
                    h.x + 2f, h.y + 2f, h.width - 4f, h.height - 4f
                )
            ) {
                if (farrSurgeTimer > 0f) {
                    spawnDust(h.x + h.width * 0.5f, h.y + h.height * 0.5f, Color(0xFFFF7A2F), 6)
                } else {
                    damagePlayer(1)
                }
            }
        }
    }

    private fun checkCollectiblePickups(dt: Float) {
        for (c in collectibles) {
            if (c.collected) continue
            val size = if (c.type == CollectibleType.DARIC_COIN) 10f else 12f
            if (rectOverlap(
                    playerX - 2f, playerY - 2f, playerWidth + 4f, playerHeight + 4f,
                    c.x - 1f, c.y - 1f, size + 2f, size + 2f
                )
            ) {
                c.collected = true
                when (c.type) {
                    CollectibleType.DARIC_COIN -> {
                        daricsThisRun++
                        score += 25
                        addFarrCharge(0.03f)
                        spawnDust(c.x + 4f, c.y + 4f, Color(0xFFF5B731), 4)
                        audioEngine.playSfx(PersianAudioEngine.SfxType.COIN)
                    }
                    CollectibleType.POMEGRANATE_HEART -> {
                        hearts = min(maxHearts, hearts + 1)
                        score += 100
                        spawnDust(c.x + 5f, c.y + 5f, Color(0xFFE03E52), 8)
                        audioEngine.playSfx(PersianAudioEngine.SfxType.HEART)
                    }
                    CollectibleType.SIMURGH_FEATHER -> {
                        simurghShieldTimer = 8.0f
                        score += 150
                        showBanner("SIMURGH'S FEATHER · MAGNET & SHIELD")
                        spawnDust(c.x + 5f, c.y + 5f, Color(0xFF3CE0CA), 10)
                        audioEngine.playSfx(PersianAudioEngine.SfxType.HEART)
                    }
                    CollectibleType.ATASH_EMBER -> {
                        addFarrCharge(0.35f)
                        score += 90
                        spawnDust(c.x + 5f, c.y + 5f, Color(0xFFFF7A2F), 8)
                        audioEngine.playSfx(PersianAudioEngine.SfxType.COIN)
                    }
                }
            }
        }
    }

    private fun updateBossSystem(dt: Float) {
        val distInt = distanceFloat.toInt()
        if (activeBoss == null && bossWarningTimer <= 0f && distInt >= nextBossDistance) {
            bossWarningTimer = 2.0f
            val upcomingType = BossType.entries[bossCycleIndex % BossType.entries.size]
            showBanner("${upcomingType.title} APPROACHES!")
            audioEngine.playSfx(PersianAudioEngine.SfxType.BOSS_ROAR)
            audioEngine.setMood(PersianAudioEngine.MusicMood.BOSS)
        }

        if (bossWarningTimer > 0f) {
            bossWarningTimer = max(0f, bossWarningTimer - dt)
            if (bossWarningTimer == 0f && activeBoss == null) {
                val type = BossType.entries[bossCycleIndex % BossType.entries.size]
                activeBoss = BossState(
                    type = type,
                    hp = type.maxHp,
                    x = virtualWidth - 60f,
                    y = 128f,
                    baseY = 124f,
                    attackCooldown = 1.3f
                )
            }
        }

        val boss = activeBoss ?: return
        boss.phaseTimer += dt
        if (boss.hitFlashTimer > 0f) boss.hitFlashTimer = max(0f, boss.hitFlashTimer - dt)

        // Hover smoothly on right side of arena
        val targetX = (virtualWidth - 58f).coerceAtLeast(130f)
        boss.x += (targetX - boss.x) * dt * 3f
        boss.y = boss.baseY + sin(boss.phaseTimer * 2.4f) * 26f

        // Handle flame-wave warning telegraph
        if (boss.warningTimer > 0f) {
            boss.warningTimer = max(0f, boss.warningTimer - dt)
            if (boss.warningTimer == 0f) {
                val laneY = boss.warningLaneY ?: 176f
                boss.warningLaneY = null
                projectiles.add(
                    BossProjectile(
                        id = nextEntityId++,
                        x = boss.x - 6f,
                        y = laneY,
                        vx = -230f,
                        vy = 0f,
                        isFlameWave = true,
                        radius = 8f
                    )
                )
                audioEngine.playSfx(PersianAudioEngine.SfxType.BOSS_ROAR)
            }
        }

        boss.attackCooldown -= dt
        if (boss.attackCooldown <= 0f) {
            boss.attackCooldown = when (boss.type) {
                BossType.AZHDAHA -> 1.75f
                BossType.DIV_E_SEPID -> 1.55f
                BossType.ZAHHAK -> 1.35f
            }
            if (Random.nextFloat() < 0.62f) {
                // Shoot reflectable orb at runner height or jump height!
                val orbY = if (Random.nextBoolean()) 182f else 148f
                projectiles.add(
                    BossProjectile(
                        id = nextEntityId++,
                        x = boss.x - 4f,
                        y = orbY,
                        vx = -155f,
                        vy = 0f,
                        isFlameWave = false,
                        radius = 7f
                    )
                )
            } else {
                // Telegraph a fast flame/shockwave lane
                boss.warningLaneY = if (Random.nextBoolean()) 184f else 156f
                boss.warningTimer = 0.85f
            }
        }

        // Update projectiles
        val pIter = projectiles.iterator()
        while (pIter.hasNext()) {
            val pr = pIter.next()
            pr.x += pr.vx * dt
            pr.y += pr.vy * dt

            if (pr.reflected) {
                if (rectOverlap(
                        pr.x - pr.radius, pr.y - pr.radius, pr.radius * 2f, pr.radius * 2f,
                        boss.x, boss.y, 44f, 44f
                    )
                ) {
                    pIter.remove()
                    damageBoss(boss, 1)
                    continue
                }
            } else {
                if (rectOverlap(
                        playerX + 3f, playerY + 3f, playerWidth - 6f, playerHeight - 6f,
                        pr.x - pr.radius + 1f, pr.y - pr.radius + 1f, pr.radius * 2f - 2f, pr.radius * 2f - 2f
                    )
                ) {
                    pIter.remove()
                    if (farrSurgeTimer <= 0f) {
                        damagePlayer(1)
                    }
                    continue
                }
            }

            if (pr.x < -30f || pr.x > virtualWidth + 40f) {
                pIter.remove()
            }
        }
    }

    private fun damageBoss(boss: BossState, amount: Int) {
        boss.hp -= amount
        boss.hitFlashTimer = 0.16f
        cameraShakeTimer = 0.16f
        spawnDust(boss.x + 22f, boss.y + 22f, Color(0xFFFFE082), 14)
        audioEngine.playSfx(PersianAudioEngine.SfxType.HIT_ENEMY)

        if (boss.hp <= 0) {
            score += boss.type.rewardScore
            bossesDefeatedThisRun++
            hearts = min(maxHearts, hearts + 1)
            spawnDust(boss.x + 22f, boss.y + 22f, Color(0xFFFF7A2F), 28)
            projectiles.clear()
            activeBoss = null

            // Advance to next historical Iranian Biome!
            currentBiomeIndex++
            bossCycleIndex++
            nextBossDistance = distanceFloat.toInt() + 480

            showBanner("${boss.type.title} VANQUISHED! · ENTERING ${currentBiome.displayName.uppercase()}")
            audioEngine.playSfx(PersianAudioEngine.SfxType.BOSS_DEFEATED)
            audioEngine.setMood(PersianAudioEngine.MusicMood.RUN)
        }
    }

    private fun addFarrCharge(delta: Float) {
        if (farrSurgeTimer > 0f) return
        farrMeter = (farrMeter + delta).coerceIn(0f, 1f)
        if (farrMeter >= 1f) {
            farrMeter = 0f
            farrSurgeTimer = 6.0f
            showBanner("FARR SURGE · SACRED FLAME AWAKENED!")
            audioEngine.playSfx(PersianAudioEngine.SfxType.FARR_SURGE)
        }
    }

    private fun damagePlayer(amount: Int) {
        if (invulnTimer > 0f || farrSurgeTimer > 0f) return
        if (simurghShieldTimer > 0f) {
            simurghShieldTimer = 0f
            invulnTimer = 1.0f
            spawnDust(playerX + 8f, playerY + 12f, Color(0xFF3CE0CA), 14)
            audioEngine.playSfx(PersianAudioEngine.SfxType.HIT_ENEMY)
            return
        }
        hearts -= amount
        invulnTimer = 1.35f
        cameraShakeTimer = 0.25f
        spawnDust(playerX + 8f, playerY + 12f, Color(0xFFE03E52), 14)
        audioEngine.playSfx(PersianAudioEngine.SfxType.PLAYER_DAMAGE)

        if (hearts <= 0) {
            hearts = 0
            isGameOver = true
            isRunning = false
            audioEngine.setMood(PersianAudioEngine.MusicMood.SANCTUARY)
            onRunFinishedCallback?.invoke(score, distanceFloat.toInt(), daricsThisRun, bossesDefeatedThisRun)
        }
    }

    private fun fillWorldAhead() {
        val horizon = virtualWidth + 240f
        while (lastGeneratedEndX < horizon) {
            val isBossArena = activeBoss != null || bossWarningTimer > 0f
            if (isBossArena) {
                // Continuous sturdy arena bridge during Boss battles
                val w = 180f
                surfaces.add(
                    SurfaceSegment(
                        id = nextEntityId++,
                        x = lastGeneratedEndX,
                        y = 198f,
                        width = w,
                        height = virtualHeight - 198f + 20f,
                        style = SurfaceStyle.MOSAIC_BRIDGE,
                        hasBrazier = true,
                        brazierOffsetX = 90f
                    )
                )
                // Also spawn occasional high aqueduct terrace for vertical jumping during boss fights
                if (Random.nextFloat() < 0.55f) {
                    surfaces.add(
                        SurfaceSegment(
                            id = nextEntityId++,
                            x = lastGeneratedEndX + 36f,
                            y = 148f,
                            width = 96f,
                            height = 10f,
                            style = SurfaceStyle.AQUEDUCT_TOP
                        )
                    )
                    collectibles.add(
                        Collectible(
                            id = nextEntityId++,
                            type = CollectibleType.DARIC_COIN,
                            x = lastGeneratedEndX + 80f,
                            y = 132f
                        )
                    )
                }
                lastGeneratedEndX += w
                continue
            }

            // Standard multi-tier endless surface generation
            val hasGap = Random.nextFloat() < 0.34f
            val gapWidth = if (hasGap) Random.nextInt(42, 72).toFloat() else 0f
            val startX = lastGeneratedEndX + gapWidth
            val segWidth = Random.nextInt(135, 240).toFloat()
            val tierRoll = Random.nextFloat()
            val segY = when {
                tierRoll < 0.52f -> 198f
                tierRoll < 0.82f -> 178f
                else -> 158f
            }
            val style = when {
                hasGap -> SurfaceStyle.MOSAIC_BRIDGE
                else -> SurfaceStyle.TERRACE
            }

            surfaces.add(
                SurfaceSegment(
                    id = nextEntityId++,
                    x = startX,
                    y = segY,
                    width = segWidth,
                    height = virtualHeight - segY + 24f,
                    style = style,
                    hasBrazier = Random.nextFloat() < 0.65f,
                    brazierOffsetX = 24f
                )
            )
            lastSurfaceY = segY

            // Upper Aqueduct rooftop above main terrace (true dual-surface running!)
            if (segWidth >= 165f && segY >= 178f && Random.nextFloat() < 0.55f) {
                val upperY = segY - 48f
                val upperW = Random.nextInt(75, 115).toFloat()
                val upperX = startX + 34f
                surfaces.add(
                    SurfaceSegment(
                        id = nextEntityId++,
                        x = upperX,
                        y = upperY,
                        width = upperW,
                        height = 11f,
                        style = SurfaceStyle.AQUEDUCT_TOP
                    )
                )
                // Arc of Daric coins across upper aqueduct!
                val count = 4
                for (i in 0 until count) {
                    collectibles.add(
                        Collectible(
                            id = nextEntityId++,
                            type = CollectibleType.DARIC_COIN,
                            x = upperX + 12f + i * 20f,
                            y = upperY - 16f,
                            phaseOffset = i * 0.6f
                        )
                    )
                }
            } else {
                // Ground coin trail or jump arc
                val coinCount = Random.nextInt(3, 6)
                for (i in 0 until coinCount) {
                    val arcOffset = if (hasGap) -abs(i - coinCount / 2f) * 4f + 16f else 0f
                    collectibles.add(
                        Collectible(
                            id = nextEntityId++,
                            type = CollectibleType.DARIC_COIN,
                            x = startX + 24f + i * 20f,
                            y = segY - 16f - arcOffset,
                            phaseOffset = i * 0.5f
                        )
                    )
                }
            }

            // Spawn rare Pomegranate Heart / Simurgh Feather / Atash Ember
            val powerRoll = Random.nextFloat()
            if (powerRoll < 0.08f && hearts < maxHearts) {
                collectibles.add(
                    Collectible(nextEntityId++, CollectibleType.POMEGRANATE_HEART, startX + segWidth * 0.6f, segY - 42f)
                )
            } else if (powerRoll in 0.08f..0.15f) {
                collectibles.add(
                    Collectible(nextEntityId++, CollectibleType.SIMURGH_FEATHER, startX + segWidth * 0.65f, segY - 46f)
                )
            } else if (powerRoll in 0.15f..0.28f) {
                collectibles.add(
                    Collectible(nextEntityId++, CollectibleType.ATASH_EMBER, startX + segWidth * 0.5f, segY - 22f)
                )
            }

            // Spawn Obstacles or Persian Myth Enemies
            if (segWidth >= 145f) {
                val encRoll = Random.nextFloat()
                val spawnX = startX + segWidth * 0.58f
                when {
                    encRoll < 0.24f -> {
                        // Low Hanging Chandelier -> Slide under!
                        hazards.add(
                            ObstacleHazard(
                                id = nextEntityId++,
                                x = spawnX,
                                y = segY - 34f,
                                width = 22f,
                                height = 18f,
                                type = HazardType.LOW_CHANDELIER
                            )
                        )
                    }
                    encRoll < 0.40f -> {
                        // Floor spikes -> Jump over!
                        hazards.add(
                            ObstacleHazard(
                                id = nextEntityId++,
                                x = spawnX,
                                y = segY - 11f,
                                width = 18f,
                                height = 11f,
                                type = HazardType.FLOOR_SPIKES
                            )
                        )
                    }
                    encRoll < 0.60f -> {
                        val enemyType = when (currentBiome) {
                            BiomeEra.PERSEPOLIS -> if (Random.nextBoolean()) EnemyType.FIRE_SENTINEL else EnemyType.DIV_E_SIAH
                            BiomeEra.YAZD_DESERT -> if (Random.nextBoolean()) EnemyType.MANTICORE else EnemyType.AHRIMAN_IMP
                            BiomeEra.ISFAHAN_MOONLIGHT -> if (Random.nextBoolean()) EnemyType.AHRIMAN_IMP else EnemyType.DIV_E_SIAH
                            BiomeEra.DAMAVAND_PEAK -> EnemyType.MANTICORE
                        }
                        val ey = if (enemyType.flying) segY - 32f else segY - enemyType.height
                        val evx = if (enemyType == EnemyType.MANTICORE) 32f else 18f
                        enemies.add(
                            EnemyEntity(
                                id = nextEntityId++,
                                type = enemyType,
                                x = spawnX,
                                y = ey,
                                vx = evx
                            )
                        )
                    }
                }
            }

            lastGeneratedEndX = startX + segWidth
        }
    }

    private fun showBanner(text: String) {
        announcementText = text
        announcementTimer = 2.6f
    }

    private fun spawnDust(x: Float, y: Float, color: Color, count: Int) {
        repeat(count) {
            particles.add(
                PixelParticle(
                    x = x,
                    y = y,
                    vx = -65f + Random.nextFloat() * 130f,
                    vy = -90f + Random.nextFloat() * 60f,
                    life = 0.25f + Random.nextFloat() * 0.25f,
                    maxLife = 0.5f,
                    size = 2.5f + Random.nextFloat() * 2f,
                    color = color
                )
            )
        }
    }

    private fun rectOverlap(
        ax: Float, ay: Float, aw: Float, ah: Float,
        bx: Float, by: Float, bw: Float, bh: Float
    ): Boolean {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by
    }

    fun snapshotHud(): HudSnapshot {
        return HudSnapshot(
            isPlaying = isRunning,
            isPaused = isPaused,
            isGameOver = isGameOver,
            score = score,
            distanceMeters = distanceFloat.toInt(),
            darics = daricsThisRun,
            hearts = hearts,
            maxHearts = maxHearts,
            farrMeter = if (farrSurgeTimer > 0f) farrSurgeTimer / 6.0f else farrMeter,
            farrSurgeActive = farrSurgeTimer > 0f,
            hasSimurghShield = simurghShieldTimer > 0f,
            biome = currentBiome,
            activeBoss = activeBoss?.copy(),
            bossesDefeatedThisRun = bossesDefeatedThisRun,
            announcementBanner = announcementText
        )
    }
}
