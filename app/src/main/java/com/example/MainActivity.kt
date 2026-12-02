package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.CodexScreen
import com.example.ui.GameplayScreen
import com.example.ui.HaftKhanDestination
import com.example.ui.HaftKhanViewModel
import com.example.ui.SanctuaryScreen
import com.example.ui.theme.HaftKhanTheme

class MainActivity : ComponentActivity() {

    private val viewModel: HaftKhanViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            HaftKhanTheme {
                val profile by viewModel.profile.collectAsStateWithLifecycle()
                val destination by viewModel.destination.collectAsStateWithLifecycle()
                val hud by viewModel.hudState.collectAsStateWithLifecycle()
                val frameTick by viewModel.frameTick.collectAsStateWithLifecycle()
                val isNewRecord by viewModel.isNewRecord.collectAsStateWithLifecycle()

                when (destination) {
                    HaftKhanDestination.Sanctuary -> {
                        SanctuaryScreen(
                            profile = profile,
                            onPlayClick = { viewModel.startGame() },
                            onCodexClick = { viewModel.openCodex() },
                            onSelectHero = { viewModel.selectHero(it) },
                            onToggleMusic = { viewModel.toggleMusic() },
                            onToggleSfx = { viewModel.toggleSfx() },
                            onToggleTouchControls = { viewModel.toggleTouchControls() }
                        )
                    }
                    HaftKhanDestination.Codex -> {
                        CodexScreen(
                            profile = profile,
                            onBack = { viewModel.returnToSanctuary() }
                        )
                    }
                    HaftKhanDestination.Playing -> {
                        GameplayScreen(
                            engine = viewModel.gameEngine,
                            hud = hud,
                            frameTick = frameTick,
                            profile = profile,
                            isNewRecord = isNewRecord,
                            onStepFrame = { dt -> viewModel.stepFrame(dt) },
                            onTogglePause = { viewModel.togglePause() },
                            onToggleMusic = { viewModel.toggleMusic() },
                            onRestart = { viewModel.startGame() },
                            onReturnToSanctuary = { viewModel.returnToSanctuary() }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.startAudio()
    }

    override fun onPause() {
        viewModel.stopAudio()
        super.onPause()
    }
}
