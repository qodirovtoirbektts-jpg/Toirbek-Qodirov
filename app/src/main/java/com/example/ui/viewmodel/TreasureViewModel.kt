package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiExplanationState
import com.example.data.ai.TreasureGuardianAi
import com.example.data.firebase.QuestProgress
import com.example.data.firebase.SavedTree
import com.example.data.firebase.TreasureRepository
import com.example.data.firebase.UserProfile
import com.example.data.local.CachedQuestEntity
import com.example.data.local.QuestDao
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.domain.bst.BstEngine
import com.example.domain.bst.BstLayout
import com.example.domain.bst.BstNode
import com.example.domain.bst.BstStep
import com.example.domain.bst.PositionedNode
import com.example.domain.bst.TraversalOrder
import com.example.domain.quest.QuestCatalog
import com.example.domain.quest.QuestDefinition
import com.example.domain.quest.QuestMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

enum class TreePreset(val labelUz: String, val values: List<Int>) {
    BALANCED("Muvozanatli", listOf(50, 28, 72, 16, 42, 64, 90)),
    DEEP("Chuqur Orol", listOf(55, 25, 80, 10, 40, 70, 95, 32, 47, 62)),
    LEFT_HEAVY("Chap Shox", listOf(80, 65, 50, 35, 20, 10)),
    RIGHT_HEAVY("O‘ng Shox", listOf(15, 30, 45, 60, 75, 90))
}

data class SandboxUiState(
    val root: BstNode? = BstEngine.buildFromValues(BstEngine.defaultSampleValues),
    val layout: BstLayout = BstEngine.computeLayout(BstEngine.buildFromValues(BstEngine.defaultSampleValues)),
    val inputText: String = "",
    val inputError: String? = null,
    val activeSteps: List<BstStep> = emptyList(),
    val currentStepIndex: Int = -1,
    val activeTraversalOrder: TraversalOrder? = null,
    val visitedSequence: List<Int> = emptyList(),
    val highlightedNode: Int? = null,
    val visitedNodes: Set<Int> = emptySet(),
    val activeEdge: Pair<Int, Int>? = null,
    val foundNode: Int? = null,
    val errorFlashNode: Int? = null,
    val isPlaying: Boolean = false,
    val statusMessage: String = "Orollar xaritasi tayyor! Son kiriting yoki marshrutni bosing.",
    val selectedNode: PositionedNode? = null,
    val traceHistory: List<String> = emptyList(),
    val saveFeedback: String? = null
)

data class ActiveQuestState(
    val quest: QuestDefinition,
    val root: BstNode?,
    val layout: BstLayout,
    val expectedSequence: List<Int>,
    val progressIndex: Int = 0,
    val heartsRemaining: Int = 3,
    val mistakesMade: Int = 0,
    val stepsTaken: Int = 0,
    val completedNodes: List<Int> = emptyList(),
    val highlightedNode: Int? = null,
    val wrongTapNode: Int? = null,
    val feedbackMessage: String,
    val showHint: Boolean = false,
    val isCompleted: Boolean = false,
    val isFailed: Boolean = false,
    val earnedStars: Int = 0
)

class TreasureViewModel(
    private val repository: TreasureRepository,
    private val aiGuardian: TreasureGuardianAi,
    private val questDao: QuestDao,
    private val prefsRepo: UserPreferencesRepository,
    private val currentUserId: String,
    displayName: String?
) : ViewModel() {

    private val _sandboxState = MutableStateFlow(SandboxUiState())
    val sandboxState: StateFlow<SandboxUiState> = _sandboxState.asStateFlow()

    private val _activeQuest = MutableStateFlow<ActiveQuestState?>(null)
    val activeQuest: StateFlow<ActiveQuestState?> = _activeQuest.asStateFlow()

    private val _aiState = MutableStateFlow<AiExplanationState>(AiExplanationState.Idle)
    val aiState: StateFlow<AiExplanationState> = _aiState.asStateFlow()

    private val _isGeneratingQuest = MutableStateFlow(false)
    val isGeneratingQuest: StateFlow<Boolean> = _isGeneratingQuest.asStateFlow()

    private val _questGenError = MutableStateFlow<String?>(null)
    val questGenError: StateFlow<String?> = _questGenError.asStateFlow()

    val userSettings: StateFlow<UserSettings> = prefsRepo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserSettings())

    val questsCatalog: StateFlow<List<QuestDefinition>> = questDao.observeAllQuests()
        .map { entities ->
            if (entities.isEmpty()) QuestCatalog.builtInQuests
            else entities.map { it.toDomain() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), QuestCatalog.builtInQuests)

    val userProfileState: StateFlow<DataState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, DataState<UserProfile?>> { DataState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", rootError)
            emit(DataState.Error(rootError.message ?: "Profilni yuklab bo‘lmadi"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataState.Loading)

    val savedTreesState: StateFlow<DataState<List<SavedTree>>> = repository.observeSavedTrees(currentUserId)
        .map<List<SavedTree>, DataState<List<SavedTree>>> { DataState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing saved trees", rootError)
            emit(DataState.Error(rootError.message ?: "Saqlangan xaritalarni yuklab bo‘lmadi"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataState.Loading)

    val questProgressState: StateFlow<DataState<List<QuestProgress>>> = repository.observeQuestProgress(currentUserId)
        .map<List<QuestProgress>, DataState<List<QuestProgress>>> { DataState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing quest progress", rootError)
            emit(DataState.Error(rootError.message ?: "Kvest natijalarini yuklab bo‘lmadi"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataState.Loading)

    private var playbackJob: Job? = null
    private var aiJob: Job? = null
    private var currentSessionStreak = 0

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, displayName)
        }
        viewModelScope.launch {
            questDao.insertAll(QuestCatalog.builtInQuests.map { CachedQuestEntity.fromDomain(it) })
        }
    }

    fun onInputChanged(newValue: String) {
        val digitsOnly = newValue.filter { it.isDigit() }.take(3)
        _sandboxState.update { it.copy(inputText = digitsOnly, inputError = null, saveFeedback = null) }
    }

    fun insertFromInput() {
        val value = _sandboxState.value.inputText.toIntOrNull()
        if (value == null || value !in 1..999) {
            _sandboxState.update { it.copy(inputError = "1 dan 999 gacha son kiriting") }
            return
        }
        playbackJob?.cancel()
        val currentRoot = _sandboxState.value.root
        val result = BstEngine.insert(currentRoot, value)
        val newLayout = BstEngine.computeLayout(result.root)

        _sandboxState.update { state ->
            state.copy(
                root = result.root,
                layout = newLayout,
                inputText = "",
                inputError = null,
                activeSteps = result.steps,
                currentStepIndex = -1,
                activeTraversalOrder = null,
                visitedSequence = emptyList(),
                highlightedNode = null,
                visitedNodes = emptySet(),
                activeEdge = null,
                foundNode = null,
                errorFlashNode = null,
                isPlaying = result.steps.isNotEmpty(),
                selectedNode = null,
                traceHistory = (state.traceHistory + result.steps.map { it.descriptionUz }).takeLast(12)
            )
        }
        if (result.steps.isNotEmpty()) {
            startPlayback()
        }
    }

    fun searchFromInput() {
        val value = _sandboxState.value.inputText.toIntOrNull()
        if (value == null || value !in 1..999) {
            _sandboxState.update { it.copy(inputError = "Qidirish uchun 1–999 son kiriting") }
            return
        }
        playbackJob?.cancel()
        val result = BstEngine.search(_sandboxState.value.root, value)
        _sandboxState.update { state ->
            state.copy(
                inputError = null,
                activeSteps = result.steps,
                currentStepIndex = -1,
                activeTraversalOrder = null,
                visitedSequence = emptyList(),
                highlightedNode = null,
                visitedNodes = emptySet(),
                activeEdge = null,
                foundNode = null,
                errorFlashNode = null,
                isPlaying = result.steps.isNotEmpty(),
                selectedNode = null,
                traceHistory = (state.traceHistory + result.steps.map { it.descriptionUz }).takeLast(12)
            )
        }
        if (result.steps.isNotEmpty()) {
            startPlayback()
        }
    }

    fun startTraversal(order: TraversalOrder) {
        val currentRoot = _sandboxState.value.root
        if (currentRoot == null) {
            _sandboxState.update { it.copy(statusMessage = "Avval xaritaga orollar qo‘shing!") }
            return
        }
        playbackJob?.cancel()
        val result = BstEngine.traverse(currentRoot, order)
        _sandboxState.update { state ->
            state.copy(
                activeSteps = result.steps,
                currentStepIndex = -1,
                activeTraversalOrder = order,
                visitedSequence = emptyList(),
                highlightedNode = null,
                visitedNodes = emptySet(),
                activeEdge = null,
                foundNode = null,
                errorFlashNode = null,
                isPlaying = true,
                statusMessage = "${order.labelUz} — ${order.adventureTitleUz} boshlandi...",
                selectedNode = null,
                traceHistory = (state.traceHistory + listOf("${order.labelUz}: ${result.visitedOrder.joinToString(" → ")}")).takeLast(12)
            )
        }
        startPlayback()
    }

    fun togglePlayPause() {
        val state = _sandboxState.value
        if (state.activeSteps.isEmpty()) return
        if (state.isPlaying) {
            playbackJob?.cancel()
            _sandboxState.update { it.copy(isPlaying = false) }
        } else {
            if (state.currentStepIndex >= state.activeSteps.lastIndex) {
                _sandboxState.update {
                    it.copy(
                        currentStepIndex = -1,
                        visitedSequence = emptyList(),
                        visitedNodes = emptySet(),
                        highlightedNode = null,
                        foundNode = null,
                        errorFlashNode = null,
                        activeEdge = null
                    )
                }
            }
            _sandboxState.update { it.copy(isPlaying = true) }
            startPlayback()
        }
    }

    fun stepForward() {
        playbackJob?.cancel()
        val state = _sandboxState.value
        if (state.currentStepIndex < state.activeSteps.lastIndex) {
            applyStepAtIndex(state.currentStepIndex + 1, keepPlaying = false)
        }
    }

    fun stepBackward() {
        playbackJob?.cancel()
        val state = _sandboxState.value
        val prevIndex = (state.currentStepIndex - 1).coerceAtLeast(-1)
        rebuildStateToStep(prevIndex)
    }

    private fun startPlayback() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (true) {
                val state = _sandboxState.value
                if (!state.isPlaying) break
                val nextIndex = state.currentStepIndex + 1
                if (nextIndex > state.activeSteps.lastIndex) {
                    _sandboxState.update { it.copy(isPlaying = false) }
                    break
                }
                applyStepAtIndex(nextIndex, keepPlaying = true)
                val speed = userSettings.value.animationSpeed.coerceIn(0.5f, 2.0f)
                delay((850L / speed).toLong())
            }
        }
    }

    private fun rebuildStateToStep(targetIndex: Int) {
        val steps = _sandboxState.value.activeSteps
        if (targetIndex < 0 || steps.isEmpty()) {
            _sandboxState.update {
                it.copy(
                    currentStepIndex = -1,
                    highlightedNode = null,
                    visitedNodes = emptySet(),
                    visitedSequence = emptyList(),
                    activeEdge = null,
                    foundNode = null,
                    errorFlashNode = null,
                    isPlaying = false,
                    statusMessage = "Boshlang‘ich holat"
                )
            }
            return
        }
        val visited = linkedSetOf<Int>()
        val sequence = mutableListOf<Int>()
        var highlighted: Int? = null
        var edge: Pair<Int, Int>? = null
        var found: Int? = null
        var errNode: Int? = null
        var msg = ""

        for (i in 0..targetIndex.coerceAtMost(steps.lastIndex)) {
            when (val step = steps[i]) {
                is BstStep.Compare -> {
                    if (highlighted != null && highlighted != step.nodeValue) {
                        edge = highlighted to step.nodeValue
                    }
                    highlighted = step.nodeValue
                    visited.add(step.nodeValue)
                    msg = step.descriptionUz
                }
                is BstStep.Inserted -> {
                    if (step.parentValue != null) {
                        edge = step.parentValue to step.value
                    }
                    highlighted = step.value
                    found = step.value
                    visited.add(step.value)
                    msg = step.descriptionUz
                }
                is BstStep.AlreadyExists -> {
                    errNode = step.value
                    msg = step.descriptionUz
                }
                is BstStep.LimitReached -> {
                    msg = step.descriptionUz
                }
                is BstStep.Found -> {
                    found = step.value
                    highlighted = step.value
                    msg = step.descriptionUz
                }
                is BstStep.NotFound -> {
                    errNode = highlighted
                    msg = step.descriptionUz
                }
                is BstStep.Visit -> {
                    highlighted = step.value
                    visited.add(step.value)
                    sequence.add(step.value)
                    msg = step.descriptionUz
                }
            }
        }

        _sandboxState.update {
            it.copy(
                currentStepIndex = targetIndex,
                highlightedNode = highlighted,
                visitedNodes = visited,
                visitedSequence = sequence,
                activeEdge = edge,
                foundNode = found,
                errorFlashNode = errNode,
                isPlaying = false,
                statusMessage = msg
            )
        }
    }

    private fun applyStepAtIndex(index: Int, keepPlaying: Boolean) {
        val state = _sandboxState.value
        val step = state.activeSteps.getOrNull(index) ?: return
        _sandboxState.update { current ->
            val newVisited = current.visitedNodes.toMutableSet()
            val newSequence = current.visitedSequence.toMutableList()
            var newHighlight = current.highlightedNode
            var newEdge = current.activeEdge
            var newFound = current.foundNode
            var newError = current.errorFlashNode

            when (step) {
                is BstStep.Compare -> {
                    if (current.highlightedNode != null && current.highlightedNode != step.nodeValue) {
                        newEdge = current.highlightedNode to step.nodeValue
                    }
                    newHighlight = step.nodeValue
                    newVisited.add(step.nodeValue)
                }
                is BstStep.Inserted -> {
                    if (step.parentValue != null) {
                        newEdge = step.parentValue to step.value
                    }
                    newHighlight = step.value
                    newFound = step.value
                    newVisited.add(step.value)
                }
                is BstStep.AlreadyExists -> {
                    newError = step.value
                }
                is BstStep.LimitReached -> Unit
                is BstStep.Found -> {
                    newFound = step.value
                    newHighlight = step.value
                }
                is BstStep.NotFound -> {
                    newError = current.highlightedNode
                }
                is BstStep.Visit -> {
                    newHighlight = step.value
                    newVisited.add(step.value)
                    newSequence.add(step.value)
                }
            }

            current.copy(
                currentStepIndex = index,
                highlightedNode = newHighlight,
                visitedNodes = newVisited,
                visitedSequence = newSequence,
                activeEdge = newEdge,
                foundNode = newFound,
                errorFlashNode = newError,
                isPlaying = keepPlaying && index < current.activeSteps.lastIndex,
                statusMessage = step.descriptionUz
            )
        }
    }

    fun onSandboxIslandTapped(value: Int) {
        val node = _sandboxState.value.layout.findNode(value) ?: return
        _sandboxState.update {
            it.copy(
                selectedNode = node,
                highlightedNode = value
            )
        }
    }

    fun dismissNodeInspector() {
        _sandboxState.update { it.copy(selectedNode = null) }
    }

    fun loadPreset(preset: TreePreset) {
        playbackJob?.cancel()
        val newRoot = BstEngine.buildFromValues(preset.values)
        _sandboxState.update {
            SandboxUiState(
                root = newRoot,
                layout = BstEngine.computeLayout(newRoot),
                statusMessage = "${preset.labelUz} xaritasi yuklandi (${preset.values.size} ta orol)."
            )
        }
    }

    fun generateRandomTree() {
        playbackJob?.cancel()
        val randomValues = (10..95).shuffled().take(7)
        val newRoot = BstEngine.buildFromValues(randomValues)
        _sandboxState.update {
            SandboxUiState(
                root = newRoot,
                layout = BstEngine.computeLayout(newRoot),
                statusMessage = "Tasodifiy 7 ta oroldan iborat yangi labirint yaratildi!"
            )
        }
    }

    fun clearTree() {
        playbackJob?.cancel()
        _sandboxState.update {
            SandboxUiState(
                root = null,
                layout = BstEngine.computeLayout(null),
                statusMessage = "Xarita tozalandi. Birinchi orolni qo‘shing!"
            )
        }
    }

    fun loadSavedTree(values: List<Int>, title: String) {
        playbackJob?.cancel()
        val newRoot = BstEngine.buildFromValues(values)
        _sandboxState.update {
            SandboxUiState(
                root = newRoot,
                layout = BstEngine.computeLayout(newRoot),
                statusMessage = "«$title» xaritasi yuklandi!"
            )
        }
    }

    fun saveCurrentTree(title: String) {
        val currentRoot = _sandboxState.value.root
        if (currentRoot == null) {
            _sandboxState.update { it.copy(saveFeedback = "Bo‘sh xaritani saqlab bo‘lmaydi.") }
            return
        }
        val preorderValues = BstEngine.toPreorderValues(currentRoot)
        val height = BstEngine.height(currentRoot)
        viewModelScope.launch {
            val res = repository.saveTree(
                userId = currentUserId,
                title = title,
                values = preorderValues,
                treeHeight = height
            )
            _sandboxState.update { state ->
                state.copy(
                    saveFeedback = res.fold(
                        onSuccess = { "Xarita bulutga saqlandi!" },
                        onFailure = { err -> err.localizedMessage ?: "Saqlashda xatolik yuz berdi" }
                    )
                )
            }
        }
    }

    fun clearSaveFeedback() {
        _sandboxState.update { it.copy(saveFeedback = null) }
    }

    fun deleteSavedTree(treeId: String) {
        viewModelScope.launch {
            repository.deleteTree(currentUserId, treeId)
        }
    }

    // --- Interactive Quests ---

    fun startQuest(quest: QuestDefinition) {
        val root = BstEngine.buildFromValues(quest.initialValues)
        val layout = BstEngine.computeLayout(root)
        val expected = when (quest.mode) {
            QuestMode.SEARCH -> QuestCatalog.expectedSearchPath(quest.initialValues, quest.targetValue)
            QuestMode.INSERT -> emptyList()
            QuestMode.INORDER -> BstEngine.traverse(root, TraversalOrder.INORDER).visitedOrder
            QuestMode.PREORDER -> BstEngine.traverse(root, TraversalOrder.PREORDER).visitedOrder
            QuestMode.POSTORDER -> BstEngine.traverse(root, TraversalOrder.POSTORDER).visitedOrder
        }
        val initialMsg = when (quest.mode) {
            QuestMode.SEARCH -> "Ildiz (${root?.value}) dan boshlab ${quest.targetValue}-xazinagacha orollarni ketma-ket bosing!"
            QuestMode.INSERT -> "${quest.targetValue} soni tushadigan to‘g‘ri bo‘sh katakni (+) bosing!"
            QuestMode.INORDER -> "Orollarni Inorder (Chap → Ildiz → O‘ng) tartibida ketma-ket bosing!"
            QuestMode.PREORDER -> "Orollarni Preorder (Ildiz → Chap → O‘ng) tartibida ketma-ket bosing!"
            QuestMode.POSTORDER -> "Orollarni Postorder (Chap → O‘ng → Ildiz) tartibida ketma-ket bosing!"
        }
        _activeQuest.value = ActiveQuestState(
            quest = quest,
            root = root,
            layout = layout,
            expectedSequence = expected,
            feedbackMessage = initialMsg
        )
    }

    fun exitQuest() {
        _activeQuest.value = null
    }

    fun toggleQuestHint() {
        _activeQuest.update { it?.copy(showHint = !it.showHint) }
    }

    fun onQuestIslandTapped(value: Int) {
        val state = _activeQuest.value ?: return
        if (state.isCompleted || state.isFailed) return
        if (state.quest.mode == QuestMode.INSERT) {
            _activeQuest.update {
                it?.copy(feedbackMessage = "Yangi orol qo‘shish uchun mavjud orolni emas, bo‘sh (+) katakni bosing!")
            }
            return
        }

        val expectedNext = state.expectedSequence.getOrNull(state.progressIndex) ?: return
        if (value == expectedNext) {
            val nextIndex = state.progressIndex + 1
            val updatedCompleted = state.completedNodes + value
            val finished = nextIndex >= state.expectedSequence.size
            val stars = when (state.mistakesMade) {
                0 -> 3
                1 -> 2
                else -> 1
            }
            val nextSteps = state.stepsTaken + 1
            val msg = if (finished) {
                "Tabriklaymiz! Kvest $stars yulduz bilan yakunlandi (+${state.quest.xpReward} XP)!"
            } else {
                "To‘g‘ri! $value-orol qabul qilindi (${nextIndex}/${state.expectedSequence.size})."
            }

            _activeQuest.update {
                it?.copy(
                    progressIndex = nextIndex,
                    stepsTaken = nextSteps,
                    completedNodes = updatedCompleted,
                    highlightedNode = value,
                    wrongTapNode = null,
                    feedbackMessage = msg,
                    isCompleted = finished,
                    earnedStars = if (finished) stars else 0
                )
            }

            if (finished) {
                onQuestSucceeded(state.quest, stars, nextSteps)
            }
        } else {
            val nextHearts = state.heartsRemaining - 1
            val failed = nextHearts <= 0
            val hintMsg = if (state.quest.mode == QuestMode.SEARCH && state.progressIndex > 0) {
                val prev = state.completedNodes.lastOrNull()
                if (prev != null && state.quest.targetValue < prev) {
                    "Xato! ${state.quest.targetValue} < $prev bo‘lgani uchun chap ko‘prikdan yuring!"
                } else if (prev != null) {
                    "Xato! ${state.quest.targetValue} > $prev bo‘lgani uchun o‘ng ko‘prikdan yuring!"
                } else {
                    "Avval ildiz orol ($expectedNext) dan boshlang!"
                }
            } else {
                if (failed) "Jonlar tugadi! Qayta urinib ko‘ring." else "Xato orol ($value)! Navbatdagi qadamni o‘ylab ko‘ring."
            }

            _activeQuest.update {
                it?.copy(
                    heartsRemaining = nextHearts.coerceAtLeast(0),
                    mistakesMade = it.mistakesMade + 1,
                    stepsTaken = it.stepsTaken + 1,
                    wrongTapNode = value,
                    feedbackMessage = hintMsg,
                    isFailed = failed
                )
            }
            if (failed) currentSessionStreak = 0
        }
    }

    fun onQuestGhostSlotTapped(parentValue: Int, isLeft: Boolean) {
        val state = _activeQuest.value ?: return
        if (state.isCompleted || state.isFailed || state.quest.mode != QuestMode.INSERT) return

        val expectedTarget = BstEngine.expectedInsertTarget(state.root, state.quest.targetValue) ?: return
        if (expectedTarget.first == parentValue && expectedTarget.second == isLeft) {
            val newRoot = BstEngine.insert(state.root, state.quest.targetValue).root
            val newLayout = BstEngine.computeLayout(newRoot)
            val stars = when (state.mistakesMade) {
                0 -> 3
                1 -> 2
                else -> 1
            }
            val nextSteps = state.stepsTaken + 1
            _activeQuest.update {
                it?.copy(
                    root = newRoot,
                    layout = newLayout,
                    stepsTaken = nextSteps,
                    completedNodes = listOf(state.quest.targetValue),
                    highlightedNode = state.quest.targetValue,
                    wrongTapNode = null,
                    feedbackMessage = "Ajoyib! ${state.quest.targetValue}-orol to‘g‘ri ko‘prikka qurildi (+${state.quest.xpReward} XP)!",
                    isCompleted = true,
                    earnedStars = stars
                )
            }
            onQuestSucceeded(state.quest, stars, nextSteps)
        } else {
            val nextHearts = state.heartsRemaining - 1
            val failed = nextHearts <= 0
            val sideName = if (isLeft) "chap" else "o‘ng"
            val msg = if (failed) {
                "Jonlar tugadi! Qayta urinib ko‘ring."
            } else {
                "Noto‘g‘ri katak ($parentValue ning $sideName tomoni). ${state.quest.targetValue} sonini ildizdan solishtirib keling!"
            }
            _activeQuest.update {
                it?.copy(
                    heartsRemaining = nextHearts.coerceAtLeast(0),
                    mistakesMade = it.mistakesMade + 1,
                    stepsTaken = it.stepsTaken + 1,
                    wrongTapNode = parentValue,
                    feedbackMessage = msg,
                    isFailed = failed
                )
            }
            if (failed) currentSessionStreak = 0
        }
    }

    private fun onQuestSucceeded(quest: QuestDefinition, stars: Int, stepsTaken: Int) {
        currentSessionStreak++
        viewModelScope.launch {
            repository.recordQuestCompletion(
                userId = currentUserId,
                questId = quest.id,
                questTitle = quest.title,
                questMode = quest.mode.name,
                stars = stars,
                stepsTaken = stepsTaken,
                xpEarned = quest.xpReward,
                currentStreak = currentSessionStreak
            )
        }
    }

    // --- AI Guardian & Quest Generator ---

    fun askAiGuardian(question: String) {
        aiJob?.cancel()
        val state = _sandboxState.value
        aiJob = viewModelScope.launch {
            aiGuardian.streamTreeExplanation(
                root = state.root,
                userQuestion = question,
                recentTrace = state.traceHistory
            ).collect { aiResult ->
                _aiState.value = aiResult
            }
        }
    }

    fun generateAndLaunchAiQuest(preferredMode: QuestMode? = null) {
        if (_isGeneratingQuest.value) return
        _questGenError.value = null
        _isGeneratingQuest.value = true
        viewModelScope.launch {
            val result = aiGuardian.generateAiQuest(preferredMode)
            _isGeneratingQuest.value = false
            result.fold(
                onSuccess = { quest ->
                    questDao.insert(CachedQuestEntity.fromDomain(quest))
                    startQuest(quest)
                },
                onFailure = { error ->
                    _questGenError.value = error.localizedMessage ?: "AI kvest yaratib bo‘lmadi"
                }
            )
        }
    }

    fun clearQuestGenError() {
        _questGenError.value = null
    }

    fun setAnimationSpeed(speed: Float) {
        viewModelScope.launch { prefsRepo.setAnimationSpeed(speed) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    }

    companion object {
        private const val TAG = "TreasureViewModel"
    }
}
