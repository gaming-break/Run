package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlayerProfile
import com.example.game.HaftKhanGameEngine
import com.example.game.HudSnapshot
import com.example.game.PixelWorldCanvas
import com.example.ui.theme.IvoryParchment
import com.example.ui.theme.LapisBorder
import com.example.ui.theme.LapisCard
import com.example.ui.theme.LapisNight
import com.example.ui.theme.LapisSurface
import com.example.ui.theme.PomegranateRed
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SandstoneMuted
import com.example.ui.theme.TorchAmber
import com.example.ui.theme.TurquoiseBright
import kotlin.math.abs

@Composable
fun GameplayScreen(
    engine: HaftKhanGameEngine,
    hud: HudSnapshot,
    frameTick: Long,
    profile: PlayerProfile,
    isNewRecord: Boolean,
    onStepFrame: (Float) -> Unit,
    onTogglePause: () -> Unit,
    onToggleMusic: () -> Unit,
    onRestart: () -> Unit,
    onReturnToSanctuary: () -> Unit
) {
    BackHandler {
        if (hud.isGameOver) {
            onReturnToSanctuary()
        } else {
            onTogglePause()
        }
    }

    // Smooth 60fps Compose Choreographer frame loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    onStepFrame(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LapisNight)
            // Full-screen swipe + tap gestures for intuitive surface-running
            .pointerInput(Unit) {
                var totalDragX = 0f
                var totalDragY = 0f
                var swipeHandled = false
                detectDragGestures(
                    onDragStart = {
                        totalDragX = 0f
                        totalDragY = 0f
                        swipeHandled = false
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        totalDragX += dragAmount.x
                        totalDragY += dragAmount.y
                        if (!swipeHandled) {
                            when {
                                totalDragY < -28f -> {
                                    engine.triggerJump()
                                    swipeHandled = true
                                }
                                totalDragY > 28f -> {
                                    engine.triggerSlideOrSlam()
                                    swipeHandled = true
                                }
                                totalDragX > 28f && abs(totalDragX) > abs(totalDragY) -> {
                                    engine.triggerSlash()
                                    swipeHandled = true
                                }
                            }
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { engine.triggerJump() }
                )
            }
    ) {
        // 1. Live Pixel Art Game Canvas
        PixelWorldCanvas(engine = engine, frameTick = frameTick)

        // 2. Top Safe-Area HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Left HUD: Hearts + Farr Flame Bar + Score / Distance
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (i in 0 until hud.maxHearts) {
                            Icon(
                                imageVector = if (i < hud.hearts) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = null,
                                tint = if (i < hud.hearts) PomegranateRed else SandstoneMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (hud.hasSimurghShield) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = stringResource(R.string.cd_simurgh_shield),
                                tint = TurquoiseBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Farr Sacred Flame Surge Meter
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.width(140.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FlashOn,
                            contentDescription = null,
                            tint = if (hud.farrSurgeActive) TorchAmber else SaffronGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        LinearProgressIndicator(
                            progress = { hud.farrMeter.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(MaterialTheme.shapes.extraSmall),
                            color = if (hud.farrSurgeActive) TorchAmber else SaffronGold,
                            trackColor = LapisCard
                        )
                    }

                    // Score & Distance pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .background(Color(0xAA120D1A))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${hud.score} PTS",
                            style = MaterialTheme.typography.labelLarge,
                            color = SaffronGold
                        )
                        Text(
                            text = "${hud.distanceMeters}m",
                            style = MaterialTheme.typography.labelLarge,
                            color = IvoryParchment
                        )
                        Text(
                            text = "${hud.darics} D",
                            style = MaterialTheme.typography.labelLarge,
                            color = TorchAmber
                        )
                    }
                }

                // Right HUD: Biome Chip + Music Toggle + Pause
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onToggleMusic,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(Color(0x99120D1A))
                                .testTag("hud_music_button")
                        ) {
                            Icon(
                                imageVector = if (profile.musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                                contentDescription = stringResource(R.string.cd_toggle_music),
                                tint = if (profile.musicEnabled) SaffronGold else SandstoneMuted
                            )
                        }
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(Color(0x99120D1A))
                                .testTag("pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pause,
                                contentDescription = stringResource(R.string.cd_pause),
                                tint = IvoryParchment
                            )
                        }
                    }

                    Text(
                        text = hud.biome.displayName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = TurquoiseBright,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(Color(0xAA120D1A))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            // Active Boss Health Bar
            hud.activeBoss?.let { boss ->
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(Color(0xCC1B1528))
                        .border(1.5.dp, PomegranateRed, MaterialTheme.shapes.small)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = boss.type.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = PomegranateRed
                        )
                        Text(
                            text = "${boss.hp}/${boss.type.maxHp}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryParchment
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (boss.hp.toFloat() / boss.type.maxHp).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(MaterialTheme.shapes.extraSmall),
                        color = PomegranateRed,
                        trackColor = LapisNight
                    )
                }
            }

            // Announcement Banner (Biome transitions, Boss Warnings, Farr Surge)
            AnimatedVisibility(
                visible = hud.announcementBanner != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                hud.announcementBanner?.let { banner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelLarge,
                            color = SaffronGold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .background(Color(0xDD120D1A))
                                .border(1.dp, SaffronGold.copy(alpha = 0.7f), MaterialTheme.shapes.small)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 3. Bottom Ergonomic Arcade Touch Controls (Slide / Jump / Shamshir Slash)
        if (profile.showTouchControls && !hud.isPaused && !hud.isGameOver) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Left thumb: Slide / Fast-Fall Slam
                ArcadeActionPad(
                    label = stringResource(R.string.action_slide),
                    icon = Icons.Default.ArrowDownward,
                    accent = TurquoiseBright,
                    tag = "slide_button",
                    onClick = { engine.triggerSlideOrSlam() }
                )

                // Right thumb: Shamshir Slash + Jump
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ArcadeActionPad(
                        label = stringResource(R.string.action_slash),
                        icon = Icons.Default.FlashOn,
                        accent = TorchAmber,
                        tag = "slash_button",
                        onClick = { engine.triggerSlash() }
                    )
                    ArcadeActionPad(
                        label = stringResource(R.string.action_jump),
                        icon = Icons.Default.ArrowUpward,
                        accent = SaffronGold,
                        tag = "jump_button",
                        onClick = { engine.triggerJump() }
                    )
                }
            }
        }

        // 4. Pause Overlay
        if (hud.isPaused && !hud.isGameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBB0D0814)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 380.dp)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = LapisSurface),
                    border = BorderStroke(2.dp, SaffronGold)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.paused_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = SaffronGold
                        )
                        Text(
                            text = stringResource(
                                R.string.paused_subtitle,
                                hud.biome.displayName,
                                hud.distanceMeters
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SandstoneMuted,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onTogglePause,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("resume_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SaffronGold,
                                contentColor = LapisNight
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onRestart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_restart_button"),
                            border = BorderStroke(1.dp, TurquoiseBright)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = TurquoiseBright)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.action_restart),
                                style = MaterialTheme.typography.labelLarge,
                                color = TurquoiseBright
                            )
                        }
                        OutlinedButton(
                            onClick = onReturnToSanctuary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_sanctuary_button"),
                            border = BorderStroke(1.dp, LapisBorder)
                        ) {
                            Icon(Icons.Default.Home, contentDescription = null, tint = IvoryParchment)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.action_sanctuary),
                                style = MaterialTheme.typography.labelLarge,
                                color = IvoryParchment
                            )
                        }
                    }
                }
            }
        }

        // 5. Game Over Chronicle Overlay
        if (hud.isGameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC0D0814)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 400.dp)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = LapisSurface),
                    border = BorderStroke(2.dp, PomegranateRed)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.gameover_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = PomegranateRed
                        )
                        if (isNewRecord) {
                            Text(
                                text = stringResource(R.string.new_record_badge),
                                style = MaterialTheme.typography.labelLarge,
                                color = SaffronGold,
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.small)
                                    .background(LapisCard)
                                    .border(1.dp, SaffronGold, MaterialTheme.shapes.small)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        ResultRow(stringResource(R.string.result_score), hud.score.toString(), SaffronGold)
                        ResultRow(stringResource(R.string.result_distance), "${hud.distanceMeters}m", TurquoiseBright)
                        ResultRow(stringResource(R.string.result_biome), hud.biome.displayName, IvoryParchment)
                        ResultRow(stringResource(R.string.result_bosses), hud.bossesDefeatedThisRun.toString(), TorchAmber)
                        ResultRow(stringResource(R.string.result_darics), "+${hud.darics}", SaffronGold)

                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onRestart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("restart_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SaffronGold,
                                contentColor = LapisNight
                            )
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.action_run_again),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        OutlinedButton(
                            onClick = onReturnToSanctuary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("return_sanctuary_button"),
                            border = BorderStroke(1.dp, LapisBorder)
                        ) {
                            Icon(Icons.Default.Home, contentDescription = null, tint = IvoryParchment)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.action_sanctuary),
                                style = MaterialTheme.typography.labelLarge,
                                color = IvoryParchment
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArcadeActionPad(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = Color(0xAA1B1528),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
        modifier = Modifier
            .size(width = 76.dp, height = 62.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = IvoryParchment
            )
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = SandstoneMuted)
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = valueColor)
    }
}
