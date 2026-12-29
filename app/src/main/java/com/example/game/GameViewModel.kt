package com.example.game

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SacredScalesRepository
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppTab {
    JOURNEY,
    CHRONICLE,
    SANCTUM,
}

enum class ScreenMode {
    TAB_ROOT,
    PANTHEON_SELECT,
    STORY,
    BATTLE,
    ENDING,
}

data class GameSessionUiState(
    val selectedTab: AppTab = AppTab.JOURNEY,
    val screenMode: ScreenMode = ScreenMode.TAB_ROOT,
    val selectedPantheonId: PantheonId = PantheonId.NATIVE_SKY,
    val selectedAlignmentId: String = "native_harmony",
    val hasAutoRoutedNewPlayer: Boolean = false,
    val currentRun: GameRun? = null,
    val battleLog: List<BattleLogLine> = emptyList(),
    val showDilemmaModal: Boolean = false,
    val pendingBannerMessage: String? = null,
    val pendingStoryAdvanceEnemyId: String? = null,
    val pendingStoryNodeId: String? = null,
    val pendingNextRun: GameRun? = null,
    val battleVictoryEnemyId: String? = null,
    val battleDefeatEnemyId: String? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
)

class GameViewModel(
    private val repository: SacredScalesRepository,
    private val currentUserId: String,
) : ViewModel() {

    private var logCounter = 1L
    private fun nextLogId(): Long = logCounter++

    val runsState: StateFlow<UiState<List<GameRun>>> = repository.observeRuns(currentUserId)
        .map<List<GameRun>, UiState<List<GameRun>>> { runs ->
            val sorted = runs.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            UiState.Success(sorted)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing runs", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to sync saved journeys."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val chronicleState: StateFlow<UiState<List<ChronicleEntry>>> = repository.observeChronicle(currentUserId)
        .map<List<ChronicleEntry>, UiState<List<ChronicleEntry>>> { entries ->
            val sorted = entries.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            UiState.Success(sorted)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing chronicle", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load your chronicle."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    private val _session = MutableStateFlow(GameSessionUiState())
    val session: StateFlow<GameSessionUiState> = _session.asStateFlow()

    fun selectTab(tab: AppTab) {
        _session.update { it.copy(selectedTab = tab, screenMode = ScreenMode.TAB_ROOT) }
    }

    fun maybeAutoOpenPantheonForNewPlayer(runs: List<GameRun>) {
        val state = _session.value
        if (!state.hasAutoRoutedNewPlayer && runs.isEmpty() && state.screenMode == ScreenMode.TAB_ROOT) {
            _session.update {
                it.copy(
                    hasAutoRoutedNewPlayer = true,
                    screenMode = ScreenMode.PANTHEON_SELECT,
                )
            }
        } else if (!state.hasAutoRoutedNewPlayer) {
            _session.update { it.copy(hasAutoRoutedNewPlayer = true) }
        }
    }

    fun openPantheonSelect() {
        _session.update { it.copy(screenMode = ScreenMode.PANTHEON_SELECT, errorMessage = null) }
    }

    fun previewPantheon(pantheonId: PantheonId) {
        val pantheon = GameContent.pantheons.first { it.id == pantheonId }
        _session.update {
            it.copy(
                selectedPantheonId = pantheonId,
                selectedAlignmentId = pantheon.alignmentOptions.first().id,
            )
        }
    }

    fun selectAlignment(alignmentId: String) {
        _session.update { it.copy(selectedAlignmentId = alignmentId) }
    }

    fun navigateBackToRoot() {
        _session.update {
            it.copy(
                screenMode = ScreenMode.TAB_ROOT,
                showDilemmaModal = false,
                pendingStoryAdvanceEnemyId = null,
                pendingBannerMessage = null,
                battleVictoryEnemyId = null,
                battleDefeatEnemyId = null,
            )
        }
    }

    fun dismissError() {
        _session.update { it.copy(errorMessage = null) }
    }

    fun resumeRun(run: GameRun) {
        val phase = RunPhase.fromRaw(run.phase)
        val enemy = if (phase == RunPhase.BATTLE) GameContent.enemyById(run.enemyId) else null
        val introLog = if (enemy != null) {
            listOf(
                BattleLogLine(
                    id = nextLogId(),
                    speaker = enemy.name,
                    text = enemy.introLine,
                    tone = PathTag.SHADOW,
                )
            )
        } else {
            emptyList()
        }
        _session.update {
            it.copy(
                currentRun = run,
                screenMode = when (phase) {
                    RunPhase.STORY -> ScreenMode.STORY
                    RunPhase.BATTLE -> ScreenMode.BATTLE
                    RunPhase.ENDING -> ScreenMode.ENDING
                },
                battleLog = introLog,
                showDilemmaModal = false,
                pendingStoryAdvanceEnemyId = null,
                pendingBannerMessage = null,
                battleVictoryEnemyId = null,
                battleDefeatEnemyId = null,
                errorMessage = null,
            )
        }
    }

    fun startNewJourney(pantheonId: PantheonId, alignmentId: String = _session.value.selectedAlignmentId) {
        val pantheon = GameContent.pantheons.first { it.id == pantheonId }
        val alignment = pantheon.alignmentOptions.firstOrNull { it.id == alignmentId }
            ?: pantheon.alignmentOptions.first()
        val maxHp = (pantheon.startingHp + alignment.hpDelta).coerceIn(50, 300)
        val maxFaith = (pantheon.startingFaith + alignment.faithDelta).coerceIn(20, 200)
        val maxMana = (pantheon.startingMana + alignment.manaDelta).coerceIn(20, 200)
        val startFate = alignment.fateValue.coerceIn(-100, 100)
        val newRun = GameRun(
            userId = currentUserId,
            pantheonId = pantheon.id.name,
            chapterIndex = 0L,
            nodeId = "ch1_intro",
            phase = RunPhase.STORY.name,
            worldFate = startFate.toLong(),
            hp = maxHp.toLong(),
            maxHp = maxHp.toLong(),
            faith = maxFaith.toLong(),
            maxFaith = maxFaith.toLong(),
            mana = maxMana.toLong(),
            maxMana = maxMana.toLong(),
            scriptureBonus = (pantheon.scriptureBonus + alignment.scriptureBonusDelta).coerceIn(0, 99).toLong(),
            magicBonus = (pantheon.magicBonus + alignment.magicBonusDelta).coerceIn(0, 99).toLong(),
            status = RunStatus.ACTIVE.name,
            lastChoiceSummary = "${alignment.title} · ${pantheon.blessingName}",
        )

        _session.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.createRun(newRun)
            result.fold(
                onSuccess = { docId ->
                    val created = newRun.copy(id = docId)
                    _session.update {
                        it.copy(
                            currentRun = created,
                            screenMode = ScreenMode.STORY,
                            selectedPantheonId = pantheonId,
                            selectedAlignmentId = alignment.id,
                            battleLog = emptyList(),
                            pendingBannerMessage = null,
                            pendingStoryAdvanceEnemyId = null,
                            pendingStoryNodeId = null,
                            pendingNextRun = null,
                            battleVictoryEnemyId = null,
                            battleDefeatEnemyId = null,
                            showDilemmaModal = false,
                            isSaving = false,
                        )
                    }
                    repository.appendChronicle(
                        ChronicleEntry(
                            userId = currentUserId,
                            runId = docId,
                            pantheonId = pantheon.id.name,
                            entryType = ChronicleEntryType.CHOICE.name,
                            chapterLabel = "Oath",
                            title = "${pantheon.title} · ${alignment.title}",
                            detail = "Swore under ${pantheon.subtitle} with ${pantheon.scriptureSpellName}, ${pantheon.magicSpellName}, and ${pantheon.riteName}.",
                            fateDelta = startFate.toLong(),
                            pathTag = alignment.pathTag.name,
                        )
                    )
                },
                onFailure = { error ->
                    _session.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.localizedMessage ?: "Failed to start new journey.",
                        )
                    }
                },
            )
        }
    }

    fun makeStoryChoice(choice: StoryChoice) {
        val run = _session.value.currentRun ?: return
        val node = StoryNodes.nodeById(run.nodeId)
        val newFate = (run.worldFate.toInt() + choice.fateDelta).coerceIn(-100, 100)
        val newHp = (run.hp.toInt() + choice.hpDelta).coerceIn(1, run.maxHp.toInt())
        val newFaith = (run.faith.toInt() + choice.faithDelta).coerceIn(0, run.maxFaith.toInt())
        val newMana = (run.mana.toInt() + choice.manaDelta).coerceIn(0, run.maxMana.toInt())
        val goodInc = if (choice.fateDelta > 0) 1L else 0L
        val darkInc = if (choice.fateDelta < 0) 1L else 0L

        val updated = run.copy(
            worldFate = newFate.toLong(),
            hp = newHp.toLong(),
            faith = newFaith.toLong(),
            mana = newMana.toLong(),
            scriptureBonus = (run.scriptureBonus + choice.scriptureBonusDelta.toLong()).coerceAtMost(99L),
            magicBonus = (run.magicBonus + choice.magicBonusDelta.toLong()).coerceAtMost(99L),
            goodChoices = run.goodChoices + goodInc,
            darkChoices = run.darkChoices + darkInc,
            lastChoiceSummary = choice.label,
        )

        val enemyId = choice.nextEnemyId
        val nextRun = if (enemyId != null) {
            BattleEngine.startBattleRun(updated, enemyId)
        } else {
            updated.copy(nodeId = choice.nextNodeId ?: "ch1_intro", phase = RunPhase.STORY.name)
        }

        _session.update {
            it.copy(
                currentRun = updated,
                pendingBannerMessage = choice.outcomeText,
                pendingStoryAdvanceEnemyId = enemyId,
                pendingStoryNodeId = node.id,
                pendingNextRun = nextRun,
            )
        }

        viewModelScope.launch {
            if (run.id.isNotBlank()) {
                repository.updateRun(nextRun).onFailure { error ->
                    _session.update { it.copy(errorMessage = error.localizedMessage ?: "Cloud save failed.") }
                }
                repository.appendChronicle(
                    ChronicleEntry(
                        userId = currentUserId,
                        runId = run.id,
                        pantheonId = run.pantheonId,
                        entryType = ChronicleEntryType.CHOICE.name,
                        chapterLabel = node.chapterLabel,
                        title = choice.label,
                        detail = choice.outcomeText,
                        fateDelta = choice.fateDelta.toLong(),
                        pathTag = choice.pathTag.name,
                    )
                )
            }
        }
    }

    fun proceedFromStoryOutcome() {
        val state = _session.value
        val nextRun = state.pendingNextRun ?: state.currentRun ?: return
        val enemyId = state.pendingStoryAdvanceEnemyId
        if (enemyId != null) {
            val enemy = GameContent.enemyById(enemyId)
            _session.update {
                it.copy(
                    currentRun = nextRun,
                    screenMode = ScreenMode.BATTLE,
                    pendingBannerMessage = null,
                    pendingStoryAdvanceEnemyId = null,
                    pendingStoryNodeId = null,
                    pendingNextRun = null,
                    battleVictoryEnemyId = null,
                    battleDefeatEnemyId = null,
                    showDilemmaModal = false,
                    battleLog = listOf(
                        BattleLogLine(
                            id = nextLogId(),
                            speaker = enemy.name,
                            text = enemy.introLine,
                            tone = PathTag.SHADOW,
                        )
                    ),
                )
            }
        } else {
            _session.update {
                it.copy(
                    currentRun = nextRun,
                    screenMode = ScreenMode.STORY,
                    pendingBannerMessage = null,
                    pendingStoryNodeId = null,
                    pendingNextRun = null,
                )
            }
        }
    }

    fun performBattleAction(action: BattleActionType) {
        val state = _session.value
        val run = state.currentRun ?: return
        if (state.battleVictoryEnemyId != null || state.battleDefeatEnemyId != null || state.showDilemmaModal) {
            return
        }
        val enemy = GameContent.enemyById(run.enemyId)
        val result = BattleEngine.resolvePlayerAction(run, action, ::nextLogId)
        val newLog = (result.logLines + state.battleLog).take(14)

        if (result.wonBattle) {
            val persisted = result.updatedRun
            _session.update {
                it.copy(
                    currentRun = persisted,
                    battleLog = newLog,
                    battleVictoryEnemyId = enemy.id,
                    showDilemmaModal = false,
                )
            }
            recordBattleOutcome(persisted, enemy, won = true)
            return
        }

        if (result.lostBattle) {
            val ending = GameContent.endingForOutcome(won = false, worldFate = result.updatedRun.worldFate.toInt())
            val defeatedRun = result.updatedRun.copy(
                phase = RunPhase.ENDING.name,
                status = RunStatus.DEFEAT.name,
                endingId = ending.id.name,
            )
            _session.update {
                it.copy(
                    currentRun = defeatedRun,
                    battleLog = newLog,
                    battleDefeatEnemyId = enemy.id,
                    showDilemmaModal = false,
                )
            }
            recordBattleOutcome(defeatedRun, enemy, won = false, ending = ending)
            return
        }

        _session.update {
            it.copy(
                currentRun = result.updatedRun,
                battleLog = newLog,
                showDilemmaModal = result.triggeredDilemma,
            )
        }

        if (run.id.isNotBlank()) {
            viewModelScope.launch {
                repository.updateRun(result.updatedRun).onFailure { error ->
                    _session.update { it.copy(errorMessage = error.localizedMessage ?: "Failed to save battle turn.") }
                }
            }
        }
    }

    fun resolveBattleDilemma(option: BattleDilemmaOption) {
        val state = _session.value
        val run = state.currentRun ?: return
        val enemy = GameContent.enemyById(run.enemyId)
        val result = BattleEngine.resolveDilemmaOption(run, option, ::nextLogId)
        val newLog = (result.logLines + state.battleLog).take(14)

        _session.update {
            it.copy(
                currentRun = result.updatedRun,
                battleLog = newLog,
                showDilemmaModal = false,
                battleVictoryEnemyId = if (result.wonBattle) enemy.id else null,
            )
        }

        if (run.id.isNotBlank()) {
            viewModelScope.launch {
                repository.appendChronicle(
                    ChronicleEntry(
                        userId = currentUserId,
                        runId = run.id,
                        pantheonId = run.pantheonId,
                        entryType = ChronicleEntryType.CHOICE.name,
                        chapterLabel = enemy.chapterLabel,
                        title = option.label,
                        detail = option.outcomeText,
                        fateDelta = option.fateDelta.toLong(),
                        pathTag = option.pathTag.name,
                    )
                )
                if (result.wonBattle) {
                    recordBattleOutcome(result.updatedRun, enemy, won = true)
                } else {
                    repository.updateRun(result.updatedRun)
                }
            }
        }
    }

    fun advanceAfterBattleVictory() {
        val state = _session.value
        val run = state.currentRun ?: return
        val enemy = GameContent.enemyById(state.battleVictoryEnemyId ?: run.enemyId)
        val nextStoryId = enemy.nextStoryNodeId

        if (nextStoryId != null) {
            val nextNode = StoryNodes.nodeById(nextStoryId)
            val refreshed = run.copy(
                chapterIndex = nextNode.chapterIndex.toLong(),
                nodeId = nextNode.id,
                phase = RunPhase.STORY.name,
                hp = (run.hp + 20L).coerceAtMost(run.maxHp),
                faith = (run.faith + 18L).coerceAtMost(run.maxFaith),
                mana = (run.mana + 18L).coerceAtMost(run.maxMana),
                enemyId = null,
                enemyHp = 0L,
                enemyShield = 0L,
                turnNumber = 0L,
                dilemmaUsed = false,
                signatureCooldown = 0L,
            )
            _session.update {
                it.copy(
                    currentRun = refreshed,
                    screenMode = ScreenMode.STORY,
                    battleVictoryEnemyId = null,
                    pendingBannerMessage = null,
                    pendingStoryAdvanceEnemyId = null,
                    battleLog = emptyList(),
                )
            }
            if (refreshed.id.isNotBlank()) {
                viewModelScope.launch { repository.updateRun(refreshed) }
            }
        } else {
            val ending = GameContent.endingForOutcome(won = true, worldFate = run.worldFate.toInt())
            val finalRun = run.copy(
                phase = RunPhase.ENDING.name,
                status = RunStatus.VICTORY.name,
                endingId = ending.id.name,
            )
            _session.update {
                it.copy(
                    currentRun = finalRun,
                    screenMode = ScreenMode.ENDING,
                    battleVictoryEnemyId = null,
                )
            }
            if (finalRun.id.isNotBlank()) {
                viewModelScope.launch {
                    repository.updateRun(finalRun)
                    repository.appendChronicle(
                        ChronicleEntry(
                            userId = currentUserId,
                            runId = finalRun.id,
                            pantheonId = finalRun.pantheonId,
                            entryType = ChronicleEntryType.ENDING.name,
                            chapterLabel = "Verdict",
                            title = ending.title,
                            detail = ending.worldStateSummary,
                            fateDelta = finalRun.worldFate,
                            pathTag = if (finalRun.worldFate >= 0) PathTag.LIGHT.name else PathTag.SHADOW.name,
                        )
                    )
                }
            }
        }
    }

    fun openDefeatEnding() {
        _session.update {
            it.copy(
                screenMode = ScreenMode.ENDING,
                battleDefeatEnemyId = null,
            )
        }
    }

    fun deleteRun(runId: String) {
        viewModelScope.launch {
            repository.deleteRun(runId).onFailure { error ->
                _session.update { it.copy(errorMessage = error.localizedMessage ?: "Failed to remove journey.") }
            }
        }
    }

    private fun recordBattleOutcome(
        run: GameRun,
        enemy: EnemyDef,
        won: Boolean,
        ending: EndingDef? = null,
    ) {
        if (run.id.isBlank()) return
        viewModelScope.launch {
            repository.updateRun(run)
            repository.appendChronicle(
                ChronicleEntry(
                    userId = currentUserId,
                    runId = run.id,
                    pantheonId = run.pantheonId,
                    entryType = if (won) ChronicleEntryType.BATTLE_WIN.name else ChronicleEntryType.BATTLE_LOSS.name,
                    chapterLabel = enemy.chapterLabel,
                    title = if (won) "Overcame ${enemy.name}" else "Fallen to ${enemy.name}",
                    detail = if (won) enemy.victoryLine else enemy.defeatLine,
                    fateDelta = if (won) 5L else -10L,
                    pathTag = if (won) PathTag.LIGHT.name else PathTag.SHADOW.name,
                )
            )
            if (ending != null) {
                repository.appendChronicle(
                    ChronicleEntry(
                        userId = currentUserId,
                        runId = run.id,
                        pantheonId = run.pantheonId,
                        entryType = ChronicleEntryType.ENDING.name,
                        chapterLabel = "Verdict",
                        title = ending.title,
                        detail = ending.worldStateSummary,
                        fateDelta = run.worldFate,
                        pathTag = PathTag.SHADOW.name,
                    )
                )
            }
        }
    }

    private companion object {
        const val TAG = "GameViewModel"
    }
}
