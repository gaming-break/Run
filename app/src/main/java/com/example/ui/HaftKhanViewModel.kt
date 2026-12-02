package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.PersianAudioEngine
import com.example.data.GamePreferencesRepository
import com.example.data.HeroCharacter
import com.example.data.PlayerProfile
import com.example.game.HaftKhanGameEngine
import com.example.game.HudSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HaftKhanDestination {
    data object Sanctuary : HaftKhanDestination
    data object Playing : HaftKhanDestination
    data object Codex : HaftKhanDestination
}

class HaftKhanViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GamePreferencesRepository(application)
    val audioEngine = PersianAudioEngine()
    val gameEngine = HaftKhanGameEngine(audioEngine)

    val profile: StateFlow<PlayerProfile> = repo.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfile())

    private val _destination = MutableStateFlow<HaftKhanDestination>(HaftKhanDestination.Sanctuary)
    val destination: StateFlow<HaftKhanDestination> = _destination.asStateFlow()

    private val _hudState = MutableStateFlow(HudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    private val _frameTick = MutableStateFlow(0L)
    val frameTick: StateFlow<Long> = _frameTick.asStateFlow()

    private val _isNewRecord = MutableStateFlow(false)
    val isNewRecord: StateFlow<Boolean> = _isNewRecord.asStateFlow()

    init {
        viewModelScope.launch {
            profile.collect { p ->
                audioEngine.setMusicEnabled(p.musicEnabled)
                audioEngine.setSfxEnabled(p.sfxEnabled)
            }
        }
        gameEngine.setOnRunFinished { finalScore, finalDist, darics, bosses ->
            val prevHigh = profile.value.highScore
            _isNewRecord.value = finalScore > prevHigh && finalScore > 0
            viewModelScope.launch {
                repo.recordRunResult(finalScore, finalDist, darics, bosses)
            }
            _hudState.value = gameEngine.snapshotHud()
        }
    }

    fun startAudio() {
        audioEngine.start()
        val p = profile.value
        audioEngine.setMusicEnabled(p.musicEnabled)
        audioEngine.setSfxEnabled(p.sfxEnabled)
        syncAudioMood()
    }

    fun stopAudio() {
        if (_destination.value == HaftKhanDestination.Playing && gameEngine.isRunning && !gameEngine.isGameOver) {
            gameEngine.togglePause(true)
            _hudState.value = gameEngine.snapshotHud()
        }
        audioEngine.stop()
    }

    fun startGame() {
        _isNewRecord.value = false
        gameEngine.startNewRun(profile.value.selectedHero)
        _hudState.value = gameEngine.snapshotHud()
        _destination.value = HaftKhanDestination.Playing
    }

    fun openCodex() {
        _destination.value = HaftKhanDestination.Codex
        audioEngine.setMood(PersianAudioEngine.MusicMood.SANCTUARY)
    }

    fun returnToSanctuary() {
        gameEngine.isRunning = false
        gameEngine.isPaused = false
        _destination.value = HaftKhanDestination.Sanctuary
        audioEngine.setMood(PersianAudioEngine.MusicMood.SANCTUARY)
    }

    fun togglePause() {
        gameEngine.togglePause(!gameEngine.isPaused)
        _hudState.value = gameEngine.snapshotHud()
    }

    fun stepFrame(dtSeconds: Float) {
        gameEngine.step(dtSeconds)
        _frameTick.value = _frameTick.value + 1L
        _hudState.value = gameEngine.snapshotHud()
    }

    fun selectHero(hero: HeroCharacter) {
        viewModelScope.launch { repo.selectHero(hero) }
    }

    fun toggleMusic() {
        viewModelScope.launch { repo.setMusicEnabled(!profile.value.musicEnabled) }
    }

    fun toggleSfx() {
        viewModelScope.launch { repo.setSfxEnabled(!profile.value.sfxEnabled) }
    }

    fun toggleTouchControls() {
        viewModelScope.launch { repo.setShowTouchControls(!profile.value.showTouchControls) }
    }

    private fun syncAudioMood() {
        val mood = when {
            _destination.value != HaftKhanDestination.Playing -> PersianAudioEngine.MusicMood.SANCTUARY
            gameEngine.isPaused || gameEngine.isGameOver -> PersianAudioEngine.MusicMood.PAUSED
            gameEngine.activeBoss != null -> PersianAudioEngine.MusicMood.BOSS
            else -> PersianAudioEngine.MusicMood.RUN
        }
        audioEngine.setMood(mood)
    }

    override fun onCleared() {
        audioEngine.stop()
        super.onCleared()
    }
}
