package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FamilyTreeRepository
import com.example.data.UserPreferences
import com.example.data.UserPreferencesRepository
import com.example.data.authStateFlow
import com.example.data.onGoogleSignInClicked
import com.example.data.signOutUser
import com.example.domain.AppLanguage
import com.example.domain.AppTab
import com.example.domain.BilingualStrings
import com.example.domain.FamilyMember
import com.example.ui.auth.AuthScreen
import com.example.ui.kinship.KinshipExplorerScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.LocalVanshColors
import com.example.ui.theme.VanshVrikshaTheme
import com.example.ui.tree.AddEditMemberBottomSheet
import com.example.ui.tree.MemberInspectorBottomSheet
import com.example.ui.tree.TreeCanvasScreen
import com.example.ui.trees.TreesAndSharingScreen
import com.example.viewmodel.FamilyTreeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VanshVrikshaAppRoot()
        }
    }
}

@Composable
private fun VanshVrikshaAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsRepo = remember(context) { UserPreferencesRepository(context) }
    val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = UserPreferences())

    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    var isGuestMode by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            isGuestMode = false
        }
    }

    VanshVrikshaTheme(
        themePreference = prefs.theme,
        language = prefs.language,
        textScale = prefs.textScale
    ) {
        val user = currentUser
        if (user == null && !isGuestMode) {
            AuthScreen(
                language = prefs.language,
                onToggleLanguage = {
                    val next = if (prefs.language == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
                    scope.launch { prefsRepo.setLanguage(next) }
                },
                onAuthSuccess = { isGuestMode = false },
                onContinueAsGuest = { isGuestMode = true }
            )
        } else if (user == null) {
            key("guest_local") {
                AuthenticatedWorkspace(
                    currentUserId = "guest_local",
                    currentUserName = BilingualStrings.guestModeLabel(prefs.language),
                    currentUserEmail = "",
                    isGuest = true,
                    prefsRepo = prefsRepo,
                    onExitGuestMode = { isGuestMode = false }
                )
            }
        } else {
            val uid = user.uid
            val displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Family Member"
            val email = user.email ?: ""
            key(uid) {
                AuthenticatedWorkspace(
                    currentUserId = uid,
                    currentUserName = displayName,
                    currentUserEmail = email,
                    isGuest = false,
                    prefsRepo = prefsRepo,
                    onExitGuestMode = { }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    currentUserId: String,
    currentUserName: String,
    currentUserEmail: String,
    isGuest: Boolean,
    prefsRepo: UserPreferencesRepository,
    onExitGuestMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Keyed ViewModel factory resolving named R.string.firestore_database_id at DI boundary (null repository in Guest Mode)
    val viewModel: FamilyTreeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val repo = if (isGuest) {
                    null
                } else {
                    val app = checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                    }
                    val databaseId = app.getString(R.string.firestore_database_id)
                    FamilyTreeRepository(FirebaseFirestore.getInstance(databaseId))
                }
                FamilyTreeViewModel(
                    repository = repo,
                    prefsRepository = prefsRepo,
                    currentUserId = currentUserId,
                    currentUserName = currentUserName
                )
            }
        }
    )

    val workspace by viewModel.workspace.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val cloudTreesState by viewModel.cloudTreesState.collectAsStateWithLifecycle()
    val cameraFocusEvent by viewModel.cameraFocusEvent.collectAsStateWithLifecycle()
    val kinshipFromId by viewModel.kinshipFromId.collectAsStateWithLifecycle()
    val kinshipToId by viewModel.kinshipToId.collectAsStateWithLifecycle()
    val joinCodeState by viewModel.joinCodeState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    val launchGoogleSignIn: () -> Unit = {
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { /* authStateFlow switches reactively from guest to cloud workspace */ },
            onAuthError = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            },
            onAuthCancelled = { /* Stay in Guest Mode */ }
        )
    }

    // Back press on secondary tabs returns cleanly to Tree canvas
    BackHandler(enabled = selectedTab != AppTab.TREE) {
        viewModel.selectTab(AppTab.TREE)
    }

    // Add / Edit Member Sheet state
    var showAddEditSheet by remember { mutableStateOf(false) }
    var addAnchorMember by remember { mutableStateOf<FamilyMember?>(null) }
    var editingMember by remember { mutableStateOf<FamilyMember?>(null) }

    val lang = preferences.language
    val colors = LocalVanshColors.current
    val canEdit = workspace.isDemoMode || workspace.activeTree.canEdit(currentUserId)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 700.dp
        val bottomDockClearance = if (isExpanded) 16.dp else 88.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isExpanded) {
                NavigationRail(
                    containerColor = colors.surface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Spacer(Modifier.weight(1f))
                    AppTab.entries.forEach { tab ->
                        val active = selectedTab == tab
                        NavigationRailItem(
                            selected = active,
                            onClick = { viewModel.selectTab(tab) },
                            icon = {
                                TabIconWithBadge(
                                    tab = tab,
                                    selected = active,
                                    badgeCount = if (tab == AppTab.TREES) workspace.pendingRequestCount else 0
                                )
                            },
                            label = { Text(tabTitle(tab, lang)) }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (selectedTab) {
                    AppTab.TREE -> TreeCanvasScreen(
                        workspace = workspace,
                        preferences = preferences,
                        cameraFocusEvent = cameraFocusEvent,
                        currentUserId = currentUserId,
                        isGuest = isGuest,
                        bottomInsetPadding = bottomDockClearance,
                        onConsumeCameraFocus = viewModel::consumeCameraFocus,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onUpdateSearch = viewModel::updateSearchQuery,
                        onStepSearch = viewModel::stepSearchMatch,
                        onSelectSubTree = viewModel::setSubTreeFilter,
                        onSelectViewer = viewModel::setViewerPerspective,
                        onSelectMember = viewModel::selectMember,
                        onClearPathHighlight = viewModel::clearHighlightedKinship,
                        onOpenAddStandalone = {
                            addAnchorMember = workspace.members.firstOrNull { it.id == workspace.viewerId }
                            editingMember = null
                            showAddEditSheet = true
                        },
                        onSaveDemoToCloud = {
                            if (isGuest) launchGoogleSignIn() else viewModel.saveDemoTreeToCloud()
                        },
                        onDismissQuickTips = viewModel::dismissQuickTips
                    )

                    AppTab.KINSHIP -> KinshipExplorerScreen(
                        workspace = workspace,
                        lang = lang,
                        fromId = kinshipFromId,
                        toId = kinshipToId,
                        bottomInsetPadding = bottomDockClearance,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onSelectFrom = viewModel::setKinshipFrom,
                        onSelectTo = viewModel::setKinshipTo,
                        onSwap = viewModel::swapKinshipMembers,
                        onHighlightPath = viewModel::highlightKinshipPathOnTree,
                        onTapMilestoneMember = viewModel::jumpToMemberFromMilestone
                    )

                    AppTab.TREES -> TreesAndSharingScreen(
                        workspace = workspace,
                        cloudTreesState = cloudTreesState,
                        joinCodeState = joinCodeState,
                        currentUserId = currentUserId,
                        currentUserName = currentUserName,
                        isGuest = isGuest,
                        lang = lang,
                        isBusy = isBusy,
                        bottomInsetPadding = bottomDockClearance,
                        onSignInWithGoogle = launchGoogleSignIn,
                        onSwitchTree = viewModel::switchToTree,
                        onSwitchToDemo = viewModel::switchToDemoTree,
                        onCloneDemoToCloud = viewModel::saveDemoTreeToCloud,
                        onCreateTree = viewModel::createNewCloudTree,
                        onToggleVisibility = viewModel::toggleTreeVisibility,
                        onGenerateShareCode = viewModel::generateOrRotateShareCode,
                        onUpdateShareRole = viewModel::updateShareRole,
                        onLookupInviteCode = viewModel::lookupInviteCode,
                        onSubmitJoinRequest = viewModel::submitJoinRequest,
                        onClearJoinLookup = viewModel::clearJoinLookup,
                        onResolveJoinRequest = viewModel::resolveJoinRequest
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        userName = currentUserName,
                        userEmail = currentUserEmail,
                        isGuest = isGuest,
                        isDemoMode = workspace.isDemoMode,
                        preferences = preferences,
                        bottomInsetPadding = bottomDockClearance,
                        onSetLanguage = viewModel::setLanguage,
                        onSetTheme = viewModel::setTheme,
                        onSetTextScale = viewModel::setTextScale,
                        onSetHighContrast = viewModel::setHighContrast,
                        onReplayQuickTips = viewModel::replayQuickTips,
                        onSignInWithGoogle = launchGoogleSignIn,
                        onExitGuestMode = onExitGuestMode,
                        onSignOut = { signOutUser(credentialManager, scope) }
                    )
                }

                // Floating Liquid Glass 4-Tab Bottom Dock on Compact Screens (with navigationBarsPadding)
                if (!isExpanded) {
                    FloatingGlassBottomDock(
                        selectedTab = selectedTab,
                        lang = lang,
                        pendingRequests = workspace.pendingRequestCount,
                        onSelectTab = viewModel::selectTab,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }

                // Floating Snackbar Host
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = if (isExpanded) 16.dp else 82.dp, start = 16.dp, end = 16.dp)
                )
            }
        }
    }

    // Member Inspector Modal Bottom Sheet
    val inspectedMember = workspace.selectedMemberId?.let { id ->
        workspace.members.firstOrNull { it.id == id }
    }
    if (inspectedMember != null) {
        MemberInspectorBottomSheet(
            member = inspectedMember,
            allMembers = workspace.members,
            kinship = workspace.relationMap[inspectedMember.id],
            lang = lang,
            canEdit = canEdit,
            onDismiss = { viewModel.selectMember(null) },
            onFocusInTree = { id ->
                viewModel.focusOnMember(id)
            },
            onSelectRelative = { relId ->
                viewModel.selectMember(relId)
                viewModel.focusOnMember(relId)
            },
            onOpenAddRelative = { anchor ->
                viewModel.selectMember(null)
                addAnchorMember = anchor
                editingMember = null
                showAddEditSheet = true
            },
            onFindRelationTo = viewModel::openKinshipForMember,
            onUpdatePhoto = viewModel::updateMemberPortrait,
            onEditMember = { target ->
                viewModel.selectMember(null)
                addAnchorMember = null
                editingMember = target
                showAddEditSheet = true
            },
            onDeleteMember = viewModel::deleteMember
        )
    }

    // Guided Add / Edit Relative Modal Bottom Sheet
    if (showAddEditSheet) {
        AddEditMemberBottomSheet(
            anchorMember = addAnchorMember,
            editingMember = editingMember,
            lang = lang,
            onDismiss = {
                showAddEditSheet = false
                addAnchorMember = null
                editingMember = null
            },
            onSubmitAdd = { anchor, linkType, draft ->
                viewModel.addRelative(anchor, linkType, draft) {
                    showAddEditSheet = false
                    addAnchorMember = null
                }
            },
            onSubmitEdit = { updated ->
                viewModel.updateMember(updated) {
                    showAddEditSheet = false
                    editingMember = null
                }
            }
        )
    }
}

@Composable
private fun FloatingGlassBottomDock(
    selectedTab: AppTab,
    lang: AppLanguage,
    pendingRequests: Int,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVanshColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.glassThick,
        border = BorderStroke(1.dp, colors.lineStrong),
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val active = selectedTab == tab
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) colors.accentSoft else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelectTab(tab) }
                        .testTag("nav_tab_${tab.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        TabIconWithBadge(
                            tab = tab,
                            selected = active,
                            badgeCount = if (tab == AppTab.TREES) pendingRequests else 0
                        )
                        Text(
                            text = tabTitle(tab, lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) colors.accent else colors.muted,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: AppTab,
    selected: Boolean,
    badgeCount: Int
) {
    val colors = LocalVanshColors.current
    val icon: ImageVector = when (tab) {
        AppTab.TREE -> if (selected) Icons.Rounded.AccountTree else Icons.Outlined.AccountTree
        AppTab.KINSHIP -> if (selected) Icons.Rounded.Route else Icons.Outlined.Route
        AppTab.TREES -> if (selected) Icons.Rounded.Diversity3 else Icons.Outlined.Diversity3
        AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
    }
    Box {
        Icon(
            imageVector = icon,
            contentDescription = tab.name,
            tint = if (selected) colors.accent else colors.muted,
            modifier = Modifier.size(22.dp)
        )
        if (badgeCount > 0) {
            Surface(
                shape = CircleShape,
                color = colors.accentCta,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(14.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = badgeCount.coerceAtMost(9).toString(),
                        fontSize = 8.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun tabTitle(tab: AppTab, lang: AppLanguage): String = when (tab) {
    AppTab.TREE -> BilingualStrings.tabTree(lang)
    AppTab.KINSHIP -> BilingualStrings.tabKinship(lang)
    AppTab.TREES -> BilingualStrings.tabTrees(lang)
    AppTab.SETTINGS -> BilingualStrings.tabSettings(lang)
}
