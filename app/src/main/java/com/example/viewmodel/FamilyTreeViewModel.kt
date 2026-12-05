package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FamilyTreeRepository
import com.example.data.UserPreferences
import com.example.data.UserPreferencesRepository
import com.example.domain.AppLanguage
import com.example.domain.AppTab
import com.example.domain.BirthdayMilestoneCalculator
import com.example.domain.DemoFamilyTreeProvider
import com.example.domain.FamilyMember
import com.example.domain.FamilyTree
import com.example.domain.IndianKinshipEngine
import com.example.domain.JoinRequest
import com.example.domain.KinshipResult
import com.example.domain.OrthogonalTreeLayoutEngine
import com.example.domain.RelativeLinkType
import com.example.domain.ShareCodeLookup
import com.example.domain.TextScalePreference
import com.example.domain.ThemePreference
import com.example.domain.TreeLayoutResult
import com.example.domain.TreeSharingConfig
import com.example.domain.UiState
import com.example.domain.UpcomingMilestone
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CameraFocusEvent(
    val memberId: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class JoinCodeLookupUiState(
    val isLoading: Boolean = false,
    val result: ShareCodeLookup? = null,
    val notFound: Boolean = false,
    val requestSent: Boolean = false,
    val error: String? = null
)

data class WorkspaceUiState(
    val activeTree: FamilyTree,
    val isDemoMode: Boolean,
    val members: List<FamilyMember>,
    val filteredMembers: List<FamilyMember>,
    val layout: TreeLayoutResult,
    val viewerId: String?,
    val relationMap: Map<String, KinshipResult>,
    val milestones: List<UpcomingMilestone>,
    val subTreeLabels: List<String>,
    val activeSubTreeFilter: String?,
    val searchQuery: String,
    val searchMatches: List<String>,
    val activeSearchIndex: Int,
    val highlightedKinship: KinshipResult?,
    val selectedMemberId: String?,
    val sharingConfig: TreeSharingConfig?,
    val joinRequests: List<JoinRequest>,
    val pendingRequestCount: Int
)

@OptIn(ExperimentalCoroutinesApi::class)
class FamilyTreeViewModel(
    private val repository: FamilyTreeRepository?,
    private val prefsRepository: UserPreferencesRepository,
    val currentUserId: String,
    val currentUserName: String
) : ViewModel() {

    val isGuest: Boolean = repository == null

    private companion object {
        const val TAG = "FamilyTreeVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UserPreferences())

    private val _selectedTab = MutableStateFlow(AppTab.TREE)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    // Explicit selected cloud tree ID; null auto-selects first cloud tree or demo mode
    private val _selectedTreeId = MutableStateFlow<String?>(null)
    private val _forceDemoMode = MutableStateFlow(false)

    // Local sandbox mutations for demo mode so demo feels alive before saving to cloud
    private val _demoMembers = MutableStateFlow(
        DemoFamilyTreeProvider.createDemoMembers(DemoFamilyTreeProvider.DEMO_TREE_ID, currentUserId)
    )

    // UI transient states
    private val _viewerOverrideId = MutableStateFlow<String?>(null)
    private val _subTreeFilter = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _activeSearchIndex = MutableStateFlow(0)
    private val _highlightedKinship = MutableStateFlow<KinshipResult?>(null)
    private val _selectedMemberId = MutableStateFlow<String?>(null)
    private val _cameraFocusEvent = MutableStateFlow<CameraFocusEvent?>(null)
    val cameraFocusEvent: StateFlow<CameraFocusEvent?> = _cameraFocusEvent.asStateFlow()

    // Kinship solver pickers
    private val _kinshipFromId = MutableStateFlow<String?>(null)
    private val _kinshipToId = MutableStateFlow<String?>(null)
    val kinshipFromId: StateFlow<String?> = _kinshipFromId.asStateFlow()
    val kinshipToId: StateFlow<String?> = _kinshipToId.asStateFlow()

    // Join code lookup state
    private val _joinCodeState = MutableStateFlow(JoinCodeLookupUiState())
    val joinCodeState: StateFlow<JoinCodeLookupUiState> = _joinCodeState.asStateFlow()

    // Busy & status feedback
    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Observe cloud trees belonging to or shared with currentUserId (disabled in Guest Mode)
    val cloudTreesState: StateFlow<UiState<List<FamilyTree>>> = if (repository == null) {
        MutableStateFlow<UiState<List<FamilyTree>>>(UiState.Success(emptyList())).asStateFlow()
    } else {
        repository.observeUserTrees(currentUserId)
            .map<List<FamilyTree>, UiState<List<FamilyTree>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing trees", root)
                emit(UiState.Error(root.localizedMessage ?: "Unable to sync family trees."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    }

    private val activeCloudTreeFlow = combine(
        cloudTreesState,
        _selectedTreeId,
        _forceDemoMode
    ) { treesUi, selectedId, forceDemo ->
        if (repository == null || forceDemo) return@combine null
        val list = (treesUi as? UiState.Success)?.data.orEmpty()
        if (list.isEmpty()) null
        else list.firstOrNull { it.id == selectedId } ?: list.first()
    }

    private val cloudMembersFlow = activeCloudTreeFlow.flatMapLatest { tree ->
        val repo = repository
        if (tree == null || repo == null) {
            flowOf(emptyList())
        } else {
            repo.observeMembers(tree.id, currentUserId)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing members for ${tree.id}", fsErr ?: error)
                    emit(emptyList())
                }
        }
    }

    private val sharingConfigFlow = activeCloudTreeFlow.flatMapLatest { tree ->
        val repo = repository
        if (tree == null || repo == null || !tree.isOwner(currentUserId)) {
            flowOf(null)
        } else {
            repo.observeSharingConfig(tree.id, currentUserId)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing sharing config", fsErr ?: error)
                    emit(null)
                }
        }
    }

    private val joinRequestsFlow = activeCloudTreeFlow.flatMapLatest { tree ->
        val repo = repository
        if (tree == null || repo == null || !tree.isOwner(currentUserId)) {
            flowOf(emptyList())
        } else {
            repo.observeJoinRequests(tree.id, currentUserId)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing join requests", fsErr ?: error)
                    emit(emptyList())
                }
        }
    }

    private val demoTree: FamilyTree
        get() = DemoFamilyTreeProvider.createDemoTree(currentUserId, currentUserName)

    private data class CoreWorkspaceInputs(
        val activeCloudTree: FamilyTree?,
        val cloudMembers: List<FamilyMember>,
        val demoMembers: List<FamilyMember>,
        val sharingConfig: TreeSharingConfig?,
        val joinRequests: List<JoinRequest>
    )

    private data class UiFilterInputs(
        val viewerOverride: String?,
        val subTreeFilter: String?,
        val searchQuery: String,
        val searchIndex: Int,
        val highlightedKinship: KinshipResult?,
        val selectedMemberId: String?
    )

    private val coreInputsFlow = combine(
        activeCloudTreeFlow,
        cloudMembersFlow,
        _demoMembers,
        sharingConfigFlow,
        joinRequestsFlow
    ) { tree, cloudM, demoM, sharing, requests ->
        CoreWorkspaceInputs(tree, cloudM, demoM, sharing, requests)
    }

    private val uiFilterFlow = combine(
        _viewerOverrideId,
        _subTreeFilter,
        _searchQuery,
        _activeSearchIndex,
        _highlightedKinship,
        _selectedMemberId
    ) { arr ->
        UiFilterInputs(
            viewerOverride = arr[0] as String?,
            subTreeFilter = arr[1] as String?,
            searchQuery = arr[2] as String,
            searchIndex = arr[3] as Int,
            highlightedKinship = arr[4] as KinshipResult?,
            selectedMemberId = arr[5] as String?
        )
    }

    val workspace: StateFlow<WorkspaceUiState> = combine(
        coreInputsFlow,
        uiFilterFlow
    ) { core, ui ->
        val isDemo = core.activeCloudTree == null
        val tree = core.activeCloudTree ?: demoTree
        val members = if (isDemo) core.demoMembers else core.cloudMembers

        val subTreeLabels = members.mapNotNull { it.subTreeLabel.takeIf { s -> s.isNotBlank() } }
            .distinct()
            .sorted()

        val activeFilter = ui.subTreeFilter?.takeIf { it in subTreeLabels }
        val filteredMembers = if (activeFilter == null) {
            members
        } else {
            members.filter { it.subTreeLabel == activeFilter }
        }

        val effectiveViewer = ui.viewerOverride?.takeIf { id -> members.any { it.id == id } }
            ?: tree.rootViewerMemberId.takeIf { id -> members.any { it.id == id } }
            ?: members.firstOrNull()?.id

        val layout = OrthogonalTreeLayoutEngine.computeLayout(filteredMembers)
        val relationMap = IndianKinshipEngine.buildRelationMap(members, effectiveViewer)
        val milestones = BirthdayMilestoneCalculator.computeUpcoming(members)

        val q = ui.searchQuery.trim()
        val matches = if (q.isEmpty()) {
            emptyList()
        } else {
            filteredMembers.filter { m ->
                m.name.contains(q, ignoreCase = true) ||
                    m.nameHi.contains(q, ignoreCase = true) ||
                    m.city.contains(q, ignoreCase = true)
            }.map { it.id }
        }
        val clampedSearchIdx = if (matches.isEmpty()) 0 else ui.searchIndex.coerceIn(0, matches.lastIndex)
        val pendingCount = core.joinRequests.count { it.status == "pending" }

        WorkspaceUiState(
            activeTree = tree,
            isDemoMode = isDemo,
            members = members,
            filteredMembers = filteredMembers,
            layout = layout,
            viewerId = effectiveViewer,
            relationMap = relationMap,
            milestones = milestones,
            subTreeLabels = subTreeLabels,
            activeSubTreeFilter = activeFilter,
            searchQuery = ui.searchQuery,
            searchMatches = matches,
            activeSearchIndex = clampedSearchIdx,
            highlightedKinship = ui.highlightedKinship,
            selectedMemberId = ui.selectedMemberId?.takeIf { id -> members.any { it.id == id } },
            sharingConfig = core.sharingConfig,
            joinRequests = core.joinRequests,
            pendingRequestCount = pendingCount
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialDemoWorkspace()
    )

    private fun initialDemoWorkspace(): WorkspaceUiState {
        val m = _demoMembers.value
        val t = demoTree
        return WorkspaceUiState(
            activeTree = t,
            isDemoMode = true,
            members = m,
            filteredMembers = m,
            layout = OrthogonalTreeLayoutEngine.computeLayout(m),
            viewerId = DemoFamilyTreeProvider.DEMO_DEFAULT_VIEWER_ID,
            relationMap = IndianKinshipEngine.buildRelationMap(m, DemoFamilyTreeProvider.DEMO_DEFAULT_VIEWER_ID),
            milestones = BirthdayMilestoneCalculator.computeUpcoming(m),
            subTreeLabels = m.mapNotNull { it.subTreeLabel.takeIf { s -> s.isNotBlank() } }.distinct().sorted(),
            activeSubTreeFilter = null,
            searchQuery = "",
            searchMatches = emptyList(),
            activeSearchIndex = 0,
            highlightedKinship = null,
            selectedMemberId = null,
            sharingConfig = null,
            joinRequests = emptyList(),
            pendingRequestCount = 0
        )
    }

    // --- NAVIGATION & PREFERENCES ---

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun toggleLanguage() {
        val next = if (preferences.value.language == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
        viewModelScope.launch { prefsRepository.setLanguage(next) }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { prefsRepository.setLanguage(lang) }
    }

    fun setTheme(theme: ThemePreference) {
        viewModelScope.launch { prefsRepository.setTheme(theme) }
    }

    fun setTextScale(scale: TextScalePreference) {
        viewModelScope.launch { prefsRepository.setTextScale(scale) }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setHighContrast(enabled) }
    }

    fun dismissQuickTips() {
        viewModelScope.launch { prefsRepository.setHasSeenQuickTips(true) }
    }

    fun replayQuickTips() {
        viewModelScope.launch {
            prefsRepository.setHasSeenQuickTips(false)
            _selectedTab.value = AppTab.TREE
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    // --- TREE SELECTION, SEARCH, PERSPECTIVE & CAMERA ---

    fun switchToTree(treeId: String) {
        _forceDemoMode.value = false
        _selectedTreeId.value = treeId
        _viewerOverrideId.value = null
        _subTreeFilter.value = null
        _highlightedKinship.value = null
        _selectedMemberId.value = null
        _selectedTab.value = AppTab.TREE
    }

    fun switchToDemoTree() {
        _forceDemoMode.value = true
        _viewerOverrideId.value = DemoFamilyTreeProvider.DEMO_DEFAULT_VIEWER_ID
        _subTreeFilter.value = null
        _highlightedKinship.value = null
        _selectedMemberId.value = null
        _selectedTab.value = AppTab.TREE
    }

    fun setViewerPerspective(memberId: String?) {
        _viewerOverrideId.value = memberId
    }

    fun setSubTreeFilter(label: String?) {
        _subTreeFilter.value = label
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        _activeSearchIndex.value = 0
        val currentMatches = workspace.value.filteredMembers.filter { m ->
            val q = query.trim()
            q.isNotEmpty() && (m.name.contains(q, true) || m.nameHi.contains(q, true) || m.city.contains(q, true))
        }
        currentMatches.firstOrNull()?.let { focusOnMember(it.id) }
    }

    fun stepSearchMatch(delta: Int) {
        val matches = workspace.value.searchMatches
        if (matches.isEmpty()) return
        val next = (_activeSearchIndex.value + delta + matches.size) % matches.size
        _activeSearchIndex.value = next
        focusOnMember(matches[next])
    }

    fun selectMember(memberId: String?) {
        _selectedMemberId.value = memberId
    }

    fun focusOnMember(memberId: String) {
        _cameraFocusEvent.value = CameraFocusEvent(memberId)
    }

    fun consumeCameraFocus() {
        _cameraFocusEvent.value = null
    }

    // --- KINSHIP SOLVER & PATH HIGHLIGHTING ---

    fun setKinshipFrom(memberId: String) {
        _kinshipFromId.value = memberId
    }

    fun setKinshipTo(memberId: String) {
        _kinshipToId.value = memberId
    }

    fun swapKinshipMembers() {
        val a = _kinshipFromId.value
        val b = _kinshipToId.value
        _kinshipFromId.value = b
        _kinshipToId.value = a
    }

    fun openKinshipForMember(targetMemberId: String) {
        val ws = workspace.value
        _kinshipFromId.value = ws.viewerId ?: ws.members.firstOrNull()?.id
        _kinshipToId.value = targetMemberId
        _selectedMemberId.value = null
        _selectedTab.value = AppTab.KINSHIP
    }

    fun highlightKinshipPathOnTree(result: KinshipResult) {
        _subTreeFilter.value = null
        _highlightedKinship.value = result
        _selectedTab.value = AppTab.TREE
        result.pathIds.firstOrNull()?.let { focusOnMember(it) }
    }

    fun clearHighlightedKinship() {
        _highlightedKinship.value = null
    }

    fun jumpToMemberFromMilestone(memberId: String) {
        _subTreeFilter.value = null
        _selectedTab.value = AppTab.TREE
        _selectedMemberId.value = memberId
        focusOnMember(memberId)
    }

    // --- CLOUD TREE & MEMBER MUTATIONS ---

    fun saveDemoTreeToCloud() {
        val repo = repository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.cloneDemoTreeToCloud()
            _isBusy.value = false
            res.onSuccess { newTreeId ->
                _forceDemoMode.value = false
                _selectedTreeId.value = newTreeId
                _statusMessage.value = if (preferences.value.language == AppLanguage.HI) {
                    "डेमो परिवार वृक्ष आपके क्लाउड खाते में सहेजा गया!"
                } else {
                    "Demo family tree saved to your cloud account!"
                }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save tree to cloud."
            }
        }
    }

    fun createNewCloudTree(
        title: String,
        titleHi: String,
        founderName: String,
        founderNameHi: String,
        founderGender: String,
        onCreated: () -> Unit = {}
    ) {
        val repo = repository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.createBlankTree(title, titleHi, founderName, founderNameHi, founderGender)
            _isBusy.value = false
            res.onSuccess { newTreeId ->
                _forceDemoMode.value = false
                _selectedTreeId.value = newTreeId
                _selectedTab.value = AppTab.TREE
                _statusMessage.value = if (preferences.value.language == AppLanguage.HI) {
                    "नया परिवार वृक्ष बनाया गया!"
                } else {
                    "New family tree created!"
                }
                onCreated()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not create tree."
            }
        }
    }

    fun addRelative(
        anchorMember: FamilyMember?,
        linkType: RelativeLinkType?,
        draft: FamilyMember,
        onDone: () -> Unit
    ) {
        val ws = workspace.value
        if (ws.isDemoMode) {
            // Instant local demo update so users can test adding relatives even before cloning to cloud
            val newId = "demo_${System.currentTimeMillis()}"
            _demoMembers.update { list ->
                val mutable = list.toMutableList()
                var fId = draft.fatherId
                var mId = draft.motherId
                var spIds = draft.spouseIds
                if (anchorMember != null && linkType != null) {
                    when (linkType) {
                        RelativeLinkType.CHILD -> {
                            if (anchorMember.gender == "M") {
                                fId = anchorMember.id
                                mId = anchorMember.spouseIds.firstOrNull() ?: ""
                            } else {
                                mId = anchorMember.id
                                fId = anchorMember.spouseIds.firstOrNull() ?: ""
                            }
                        }
                        RelativeLinkType.SIBLING -> {
                            fId = anchorMember.fatherId
                            mId = anchorMember.motherId
                        }
                        RelativeLinkType.SPOUSE -> {
                            spIds = listOf(anchorMember.id)
                            val idx = mutable.indexOfFirst { it.id == anchorMember.id }
                            if (idx >= 0) {
                                mutable[idx] = mutable[idx].copy(
                                    spouseIds = (mutable[idx].spouseIds + newId).distinct()
                                )
                            }
                        }
                        RelativeLinkType.PARENT -> {
                            val idx = mutable.indexOfFirst { it.id == anchorMember.id }
                            if (idx >= 0) {
                                mutable[idx] = if (draft.gender == "M") {
                                    mutable[idx].copy(fatherId = newId)
                                } else {
                                    mutable[idx].copy(motherId = newId)
                                }
                            }
                        }
                    }
                }
                mutable.add(
                    draft.copy(
                        id = newId,
                        treeId = ws.activeTree.id,
                        fatherId = fId,
                        motherId = mId,
                        spouseIds = spIds,
                        subTreeLabel = draft.subTreeLabel.ifBlank { anchorMember?.subTreeLabel ?: "Verma Parivar" }
                    )
                )
                mutable
            }
            _statusMessage.value = if (preferences.value.language == AppLanguage.HI) {
                "डेमो में सदस्य जोड़ा गया (स्थायी सहेजने हेतु क्लाउड में सहेजें)"
            } else {
                "Added in demo preview (save to cloud to sync across devices)"
            }
            onDone()
            return
        }

        val repo = repository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.addRelativeAtomic(ws.activeTree, anchorMember, linkType, draft)
            _isBusy.value = false
            res.onSuccess { newId ->
                _selectedMemberId.value = newId
                focusOnMember(newId)
                _statusMessage.value = if (preferences.value.language == AppLanguage.HI) {
                    "नया सदस्य सफलतापूर्वक जोड़ा गया"
                } else {
                    "Relative added and synced to cloud"
                }
                onDone()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to add relative."
            }
        }
    }

    fun updateMember(member: FamilyMember, onDone: () -> Unit = {}) {
        val ws = workspace.value
        if (ws.isDemoMode) {
            _demoMembers.update { list -> list.map { if (it.id == member.id) member else it } }
            onDone()
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.updateMember(ws.activeTree.id, member)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = if (preferences.value.language == AppLanguage.HI) {
                    "विवरण अपडेट किया गया"
                } else {
                    "Member details updated"
                }
                onDone()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to update member."
            }
        }
    }

    fun updateMemberPortrait(memberId: String, photoBase64: String) {
        val ws = workspace.value
        if (ws.isDemoMode) {
            _demoMembers.update { list ->
                list.map { if (it.id == memberId) it.copy(photoBase64 = photoBase64) else it }
            }
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.updateMemberPhoto(ws.activeTree.id, memberId, photoBase64)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = if (preferences.value.language == AppLanguage.HI) {
                    "चित्र अपडेट किया गया"
                } else {
                    "Portrait updated and synced"
                }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not save portrait."
            }
        }
    }

    fun deleteMember(memberId: String) {
        val ws = workspace.value
        if (ws.isDemoMode) {
            _demoMembers.update { list -> list.filterNot { it.id == memberId } }
            _selectedMemberId.value = null
            return
        }
        val repo = repository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.deleteMember(ws.activeTree, memberId, ws.members)
            _isBusy.value = false
            res.onSuccess {
                _selectedMemberId.value = null
                _statusMessage.value = if (preferences.value.language == AppLanguage.HI) {
                    "सदस्य हटाया गया"
                } else {
                    "Member removed from tree"
                }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not remove member."
            }
        }
    }

    // --- SHARING CODES & JOIN REQUESTS ---

    fun toggleTreeVisibility(tree: FamilyTree, isPublic: Boolean) {
        val repo = repository ?: return
        viewModelScope.launch {
            val res = repo.updateTreeVisibility(tree.id, isPublic)
            res.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to change tree visibility."
            }
        }
    }

    fun generateOrRotateShareCode(tree: FamilyTree, existing: TreeSharingConfig?, role: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.generateOrRotateShareCode(tree, existing, role)
            _isBusy.value = false
            res.onSuccess { code ->
                _statusMessage.value = if (preferences.value.language == AppLanguage.HI) {
                    "नया आमंत्रण कोड तैयार: $code"
                } else {
                    "Family invite code ready: $code"
                }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to generate invite code."
            }
        }
    }

    fun updateShareRole(tree: FamilyTree, config: TreeSharingConfig, role: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            val res = repo.updateShareRole(tree, config, role)
            res.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to update invite role."
            }
        }
    }

    fun lookupInviteCode(codeInput: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            _joinCodeState.value = JoinCodeLookupUiState(isLoading = true)
            val res = repo.lookupShareCode(codeInput)
            res.onSuccess { found ->
                _joinCodeState.value = JoinCodeLookupUiState(
                    isLoading = false,
                    result = found,
                    notFound = found == null
                )
            }.onFailure { err ->
                _joinCodeState.value = JoinCodeLookupUiState(
                    isLoading = false,
                    error = err.localizedMessage ?: "Invalid invite code."
                )
            }
        }
    }

    fun submitJoinRequest(lookup: ShareCodeLookup, note: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            _joinCodeState.update { it.copy(isLoading = true, error = null) }
            val res = repo.submitJoinRequest(lookup, note)
            res.onSuccess {
                _joinCodeState.update { it.copy(isLoading = false, requestSent = true) }
                _statusMessage.value = if (preferences.value.language == AppLanguage.HI) {
                    "जुड़ने का अनुरोध स्वामी को भेज दिया गया है!"
                } else {
                    "Join request sent to ${lookup.ownerName} for approval!"
                }
            }.onFailure { err ->
                _joinCodeState.update {
                    it.copy(isLoading = false, error = err.localizedMessage ?: "Failed to submit request.")
                }
            }
        }
    }

    fun clearJoinLookup() {
        _joinCodeState.value = JoinCodeLookupUiState()
    }

    fun resolveJoinRequest(request: JoinRequest, approve: Boolean, role: String) {
        val ws = workspace.value
        val repo = repository ?: return
        if (ws.isDemoMode) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.resolveJoinRequest(ws.activeTree, request, approve, role, ws.members)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = if (approve) {
                    if (preferences.value.language == AppLanguage.HI) {
                        "${request.requesterName} को परिवार में जोड़ा गया"
                    } else {
                        "Approved ${request.requesterName} as $role"
                    }
                } else {
                    if (preferences.value.language == AppLanguage.HI) {
                        "अनुरोध अस्वीकार किया गया"
                    } else {
                        "Join request declined"
                    }
                }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Unable to process request."
            }
        }
    }
}
