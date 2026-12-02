package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HeroCharacter
import com.example.data.PlayerProfile
import com.example.ui.theme.IvoryParchment
import com.example.ui.theme.LapisBorder
import com.example.ui.theme.LapisCard
import com.example.ui.theme.LapisNight
import com.example.ui.theme.LapisSurface
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SandstoneMuted
import com.example.ui.theme.TorchAmber
import com.example.ui.theme.TurquoiseBright
import com.example.ui.theme.TurquoiseTile

@Composable
fun SanctuaryScreen(
    profile: PlayerProfile,
    onPlayClick: () -> Unit,
    onCodexClick: () -> Unit,
    onSelectHero: (HeroCharacter) -> Unit,
    onToggleMusic: () -> Unit,
    onToggleSfx: () -> Unit,
    onToggleTouchControls: () -> Unit
) {
    var showSettingsDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(LapisNight, Color(0xFF1E132E), Color(0xFF28152C))
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Utility Row: Title tag + Quick Audio & Settings buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .background(LapisCard)
                        .border(1.dp, LapisBorder, MaterialTheme.shapes.small)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = TurquoiseBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.soundtrack_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = TurquoiseBright
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onToggleMusic,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("toggle_music_button")
                    ) {
                        Icon(
                            imageVector = if (profile.musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                            contentDescription = stringResource(R.string.cd_toggle_music),
                            tint = if (profile.musicEnabled) SaffronGold else SandstoneMuted
                        )
                    }
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.cd_open_settings),
                            tint = IvoryParchment
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Heroic Persepolis Pixel Art Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .clip(MaterialTheme.shapes.large)
                    .border(2.dp, SaffronGold.copy(alpha = 0.7f), MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_persepolis_title_art_1796234660647),
                    contentDescription = stringResource(R.string.cd_title_art),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xCC120D1A))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.displayLarge,
                        color = SaffronGold
                    )
                    Text(
                        text = stringResource(R.string.title_subtitle),
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryParchment
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Player Chronicle Record Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatPillCard(
                    label = stringResource(R.string.stat_best_score),
                    value = profile.highScore.toString(),
                    accent = SaffronGold,
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = stringResource(R.string.stat_best_dist),
                    value = "${profile.bestDistanceMeters}m",
                    accent = TurquoiseBright,
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = stringResource(R.string.stat_darics),
                    value = profile.totalDarics.toString(),
                    accent = TorchAmber,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Champion Selection Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = SaffronGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.choose_champion),
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryParchment
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroCharacter.entries.forEach { hero ->
                    val selected = profile.selectedHero == hero
                    val tag = if (hero == HeroCharacter.ROSTAM) "hero_rostam_card" else "hero_gordafarid_card"
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onSelectHero(hero) }
                            .testTag(tag),
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) LapisCard else LapisSurface
                        ),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) SaffronGold else LapisBorder
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = hero.title.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) SaffronGold else IvoryParchment
                            )
                            Text(
                                text = hero.epithet,
                                style = MaterialTheme.typography.labelSmall,
                                color = TurquoiseBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = hero.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SandstoneMuted,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Primary Action: Begin Surface Run
            Button(
                onClick = onPlayClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("play_run_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SaffronGold,
                    contentColor = LapisNight
                ),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.cta_begin_run),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Secondary Action: Shahnameh Mythology Codex
            OutlinedButton(
                onClick = onCodexClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("codex_button"),
                border = BorderStroke(1.5.dp, TurquoiseTile),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TurquoiseBright),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.cta_mythology_codex),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Controls Hint Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = LapisSurface.copy(alpha = 0.9f)),
                border = BorderStroke(1.dp, LapisBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = stringResource(R.string.controls_guide_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = SaffronGold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.controls_guide_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SandstoneMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = LapisSurface,
            titleContentColor = SaffronGold,
            textContentColor = IvoryParchment,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = SaffronGold)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsToggleRow(
                        label = stringResource(R.string.setting_music),
                        icon = if (profile.musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                        checked = profile.musicEnabled,
                        onCheckedChange = { onToggleMusic() },
                        tag = "settings_music_switch"
                    )
                    SettingsToggleRow(
                        label = stringResource(R.string.setting_sfx),
                        icon = if (profile.sfxEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        checked = profile.sfxEnabled,
                        onCheckedChange = { onToggleSfx() },
                        tag = "settings_sfx_switch"
                    )
                    SettingsToggleRow(
                        label = stringResource(R.string.setting_touch_buttons),
                        icon = Icons.Default.EmojiEvents,
                        checked = profile.showTouchControls,
                        onCheckedChange = { onToggleTouchControls() },
                        tag = "settings_touch_switch"
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showSettingsDialog = false },
                    modifier = Modifier.testTag("settings_close_button")
                ) {
                    Text(stringResource(R.string.action_done), color = SaffronGold)
                }
            }
        )
    }
}

@Composable
private fun StatPillCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = LapisCard),
        border = BorderStroke(1.dp, LapisBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SandstoneMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange() }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = TurquoiseBright, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = IvoryParchment)
        }
        Switch(
            checked = checked,
            onCheckedChange = { onCheckedChange() },
            modifier = Modifier.testTag(tag)
        )
    }
}
