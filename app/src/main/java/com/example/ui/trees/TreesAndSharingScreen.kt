package com.example.ui.trees

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppLanguage
import com.example.domain.BilingualStrings
import com.example.domain.FamilyTree
import com.example.domain.JoinRequest
import com.example.domain.ShareCodeLookup
import com.example.domain.TreeSharingConfig
import com.example.domain.UiState
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.theme.LocalVanshColors
import com.example.viewmodel.JoinCodeLookupUiState
import com.example.viewmodel.WorkspaceUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreesAndSharingScreen(
    workspace: WorkspaceUiState,
    cloudTreesState: UiState<List<FamilyTree>>,
    joinCodeState: JoinCodeLookupUiState,
    currentUserId: String,
    currentUserName: String,
    isGuest: Boolean,
    lang: AppLanguage,
    isBusy: Boolean,
    bottomInsetPadding: Dp,
    onSignInWithGoogle: () -> Unit,
    onSwitchTree: (String) -> Unit,
    onSwitchToDemo: () -> Unit,
    onCloneDemoToCloud: () -> Unit,
    onCreateTree: (title: String, titleHi: String, founderName: String, founderNameHi: String, founderGender: String, onCreated: () -> Unit) -> Unit,
    onToggleVisibility: (FamilyTree, Boolean) -> Unit,
    onGenerateShareCode: (FamilyTree, TreeSharingConfig?, String) -> Unit,
    onUpdateShareRole: (FamilyTree, TreeSharingConfig, String) -> Unit,
    onLookupInviteCode: (String) -> Unit,
    onSubmitJoinRequest: (ShareCodeLookup, String) -> Unit,
    onClearJoinLookup: () -> Unit,
    onResolveJoinRequest: (JoinRequest, Boolean, String) -> Unit
) {
    val colors = LocalVanshColors.current
    var subTab by remember { mutableIntStateOf(0) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = BilingualStrings.t(lang, "Family Trees & Sharing", "परिवार वृक्ष व शेयरिंग"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.ink
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.accentCta,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            if (isGuest) onSignInWithGoogle() else showCreateSheet = true
                        }
                        .testTag("create_new_tree_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(
                            text = BilingualStrings.createTree(lang),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            GlassSegmentedControl(
                options = listOf(
                    BilingualStrings.myTreesTab(lang),
                    BilingualStrings.joinByCodeTab(lang)
                ),
                selectedIndex = subTab,
                onSelect = { subTab = it }
            )

            Spacer(Modifier.height(14.dp))

            if (subTab == 0) {
                val cloudTrees = (cloudTreesState as? UiState.Success)?.data.orEmpty()
                LazyColumn(
                    contentPadding = PaddingValues(bottom = bottomInsetPadding + 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Guest Mode Prompt Card
                    if (isGuest) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = colors.accentSoft,
                                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = BilingualStrings.t(
                                            lang,
                                            "Sign in to Create & Sync Your Family Tree",
                                            "अपना परिवार वृक्ष बनाने व सिंक करने हेतु साइन इन करें"
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = BilingualStrings.t(
                                            lang,
                                            "You are currently browsing in Guest Mode. Sign in with Google to save trees to the cloud, invite relatives by code, and sync across devices.",
                                            "आप अभी अतिथि मोड में हैं। क्लाउड में सहेजने, रिश्तेदारों को कोड से आमंत्रित करने व सभी उपकरणों पर सिंक करने के लिए Google से साइन इन करें।"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.ink
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Button(
                                        onClick = onSignInWithGoogle,
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.accentCta,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("guest_trees_sign_in_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(BilingualStrings.signInWithGoogle(lang), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Error banner if Firestore query failed
                    if (cloudTreesState is UiState.Error) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.danger.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = cloudTreesState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.danger,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    // Active Tree Sharing & Approvals Quick Banner (for owned cloud trees)
                    if (!workspace.isDemoMode && workspace.activeTree.isOwner(currentUserId)) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = colors.accentSoft,
                                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { showShareSheet = true }
                                    .testTag("open_share_hub_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${BilingualStrings.shareAndAccess(lang)} · ${workspace.activeTree.displayTitle(lang)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = if (workspace.pendingRequestCount > 0) {
                                                BilingualStrings.t(
                                                    lang,
                                                    "${workspace.pendingRequestCount} family member request(s) waiting for approval",
                                                    "${workspace.pendingRequestCount} जुड़ने के अनुरोध प्रतीक्षारत हैं"
                                                )
                                            } else {
                                                BilingualStrings.t(
                                                    lang,
                                                    "Generate invite codes & approve relatives to join",
                                                    "आमंत्रण कोड बनाएं और रिश्तेदारों को मंजूरी दें"
                                                )
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.ink
                                        )
                                    }
                                    if (workspace.pendingRequestCount > 0) {
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.accentCta,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "${workspace.pendingRequestCount}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = null,
                                            tint = colors.accent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Cloud Trees List
                    items(cloudTrees, key = { it.id }) { tree ->
                        val isActive = !workspace.isDemoMode && workspace.activeTree.id == tree.id
                        val isOwner = tree.isOwner(currentUserId)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surface,
                            border = BorderStroke(
                                if (isActive) 1.8.dp else 1.dp,
                                if (isActive) colors.accent else colors.line
                            ),
                            shadowElevation = if (isActive) 3.dp else 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onSwitchTree(tree.id) }
                                .testTag("tree_card_${tree.id}")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.accentSoft,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AccountTree,
                                                    contentDescription = null,
                                                    tint = colors.accent,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = tree.displayTitle(lang),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${tree.memberCount} ${BilingualStrings.t(lang, "members", "सदस्य")} · ${tree.roleLabel(currentUserId, lang)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.muted
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (tree.visibility == "public") colors.success.copy(alpha = 0.14f) else colors.surfaceElevated
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (tree.visibility == "public") Icons.Rounded.Public else Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = if (tree.visibility == "public") colors.success else colors.muted,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (tree.visibility == "public") {
                                                    BilingualStrings.t(lang, "Public", "सार्वजनिक")
                                                } else {
                                                    BilingualStrings.t(lang, "Private", "निजी")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (tree.visibility == "public") colors.success else colors.muted
                                            )
                                        }
                                    }
                                }

                                if (isOwner && isActive) {
                                    Spacer(Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = { showShareSheet = true },
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(BilingualStrings.shareAndAccess(lang), color = colors.accent)
                                    }
                                }
                            }
                        }
                    }

                    // Demo Starter Tree Card (always accessible & 1-tap clonable to Cloud)
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surface,
                            border = BorderStroke(
                                if (workspace.isDemoMode) 1.8.dp else 1.dp,
                                if (workspace.isDemoMode) colors.accent else colors.line
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onSwitchToDemo)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = BilingualStrings.demoBannerTitle(lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = BilingualStrings.demoBannerSubtitle(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = if (isGuest) onSignInWithGoogle else onCloneDemoToCloud,
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentCta,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("clone_demo_to_cloud_button")
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (isGuest) Icons.AutoMirrored.Rounded.Login else Icons.Rounded.CloudUpload,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (isGuest) BilingualStrings.signInWithGoogle(lang)
                                            else BilingualStrings.cloneDemoTree(lang)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (isGuest) {
                // Guest Mode prompt on Join by Code tab
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.line),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = colors.accentSoft,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Key, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = BilingualStrings.t(lang, "Sign in to Join a Family Tree", "परिवार वृक्ष से जुड़ने हेतु साइन इन करें"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink
                                )
                                Text(
                                    text = BilingualStrings.t(
                                        lang,
                                        "Tree owners approve join requests using your Google account.",
                                        "वृक्ष स्वामी आपके Google खाते के आधार पर जुड़ने का अनुरोध स्वीकृत करते हैं।"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted
                                )
                            }
                        }
                        Button(
                            onClick = onSignInWithGoogle,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentCta,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("guest_join_sign_in_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(BilingualStrings.signInWithGoogle(lang), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // Join by Family Invite Code Tab
                JoinByCodePanel(
                    state = joinCodeState,
                    lang = lang,
                    bottomInsetPadding = bottomInsetPadding,
                    onLookup = onLookupInviteCode,
                    onSubmitRequest = onSubmitJoinRequest,
                    onReset = onClearJoinLookup
                )
            }
        }
    }

    // Create New Cloud Tree Modal Sheet
    if (showCreateSheet) {
        var title by remember { mutableStateOf("") }
        var titleHi by remember { mutableStateOf("") }
        var founderName by remember { mutableStateOf(currentUserName) }
        var founderNameHi by remember { mutableStateOf("") }
        var founderGender by remember { mutableStateOf("M") }

        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = BilingualStrings.t(lang, "Create Private Family Tree", "नया निजी परिवार वृक्ष बनाएं"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text(BilingualStrings.t(lang, "Family Tree Name *", "परिवार वृक्ष का नाम *")) },
                    placeholder = { Text("e.g. Gupta Family Tree") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_tree_title_input")
                )
                OutlinedTextField(
                    value = titleHi,
                    onValueChange = { titleHi = it.take(80) },
                    label = { Text(BilingualStrings.t(lang, "Hindi Title (Optional)", "हिंदी नाम (वैकल्पिक)")) },
                    placeholder = { Text("उदा. गुप्ता परिवार वृक्ष") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = founderName,
                    onValueChange = { founderName = it.take(80) },
                    label = { Text(BilingualStrings.t(lang, "First Member Name (You / Elder)", "पहले सदस्य का नाम")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = founderNameHi,
                    onValueChange = { founderNameHi = it.take(80) },
                    label = { Text(BilingualStrings.t(lang, "First Member Name in Hindi", "पहले सदस्य का हिंदी नाम")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { founderGender = "M" },
                        border = BorderStroke(if (founderGender == "M") 2.dp else 1.dp, if (founderGender == "M") colors.accent else colors.line),
                        modifier = Modifier.weight(1f)
                    ) { Text(BilingualStrings.t(lang, "Male", "पुरुष")) }
                    OutlinedButton(
                        onClick = { founderGender = "F" },
                        border = BorderStroke(if (founderGender == "F") 2.dp else 1.dp, if (founderGender == "F") colors.accent else colors.line),
                        modifier = Modifier.weight(1f)
                    ) { Text(BilingualStrings.t(lang, "Female", "महिला")) }
                }
                Button(
                    onClick = {
                        if (title.trim().isNotBlank()) {
                            onCreateTree(title, titleHi, founderName, founderNameHi, founderGender) {
                                showCreateSheet = false
                            }
                        }
                    },
                    enabled = title.trim().isNotBlank() && !isBusy,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentCta, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_create_tree_button")
                ) {
                    Text(BilingualStrings.createTree(lang), fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Owner Share, Invite Code & Join Requests Approval Sheet
    if (showShareSheet && !workspace.isDemoMode && workspace.activeTree.isOwner(currentUserId)) {
        ShareAndApprovalsSheet(
            tree = workspace.activeTree,
            sharingConfig = workspace.sharingConfig,
            joinRequests = workspace.joinRequests,
            lang = lang,
            isBusy = isBusy,
            onDismiss = { showShareSheet = false },
            onToggleVisibility = { onToggleVisibility(workspace.activeTree, it) },
            onGenerateCode = { role -> onGenerateShareCode(workspace.activeTree, workspace.sharingConfig, role) },
            onUpdateRole = { role ->
                workspace.sharingConfig?.let { cfg -> onUpdateShareRole(workspace.activeTree, cfg, role) }
            },
            onResolveRequest = onResolveJoinRequest
        )
    }
}

@Composable
private fun JoinByCodePanel(
    state: JoinCodeLookupUiState,
    lang: AppLanguage,
    bottomInsetPadding: Dp,
    onLookup: (String) -> Unit,
    onSubmitRequest: (ShareCodeLookup, String) -> Unit,
    onReset: () -> Unit
) {
    val colors = LocalVanshColors.current
    var codeInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = bottomInsetPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.line),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = colors.accentSoft,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = BilingualStrings.t(lang, "Enter Family Access Code", "परिवार आमंत्रण कोड दर्ज करें"),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                        Text(
                            text = BilingualStrings.t(lang, "Ask the tree owner for their 8-character code", "वृक्ष स्वामी से 8 अक्षरों का कोड लें"),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    }
                }

                OutlinedTextField(
                    value = codeInput,
                    onValueChange = {
                        codeInput = it.uppercase().take(12)
                        if (state.result != null || state.notFound || state.error != null) onReset()
                    },
                    label = { Text(BilingualStrings.t(lang, "Invite Code", "आमंत्रण कोड")) },
                    placeholder = { Text("e.g. VERMA82K") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_code_input")
                )

                Button(
                    onClick = { onLookup(codeInput) },
                    enabled = codeInput.trim().length >= 6 && !state.isLoading,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentCta, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("lookup_invite_code_button")
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text(BilingualStrings.lookupCode(lang), fontWeight = FontWeight.Bold)
                    }
                }

                if (state.notFound) {
                    Text(
                        text = BilingualStrings.t(lang, "No active family tree found for this code.", "इस कोड से कोई सक्रिय परिवार वृक्ष नहीं मिला।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.danger
                    )
                }
                if (state.error != null) {
                    Text(
                        text = state.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.danger
                    )
                }
            }
        }

        // Matched Tree Card + Request Access Flow
        val found = state.result
        if (found != null) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = BorderStroke(1.5.dp, colors.accent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = found.treeTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.ink
                    )
                    Text(
                        text = BilingualStrings.t(
                            lang,
                            "Owner: ${found.ownerName} · Role: ${found.grantedRole.replaceFirstChar { it.uppercase() }}",
                            "स्वामी: ${found.ownerName} · भूमिका: ${if (found.grantedRole == "editor") "संपादक" else "दर्शक"}"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )

                    if (state.requestSent) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.success.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.success)
                                Text(
                                    text = BilingualStrings.t(
                                        lang,
                                        "Request pending owner approval. Once approved, this tree appears in My & Shared.",
                                        "आपका अनुरोध स्वामी की मंजूरी के लिए लंबित है।"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.ink
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it.take(200) },
                            label = { Text(BilingualStrings.t(lang, "How are you related? (Optional note)", "अपना परिचय लिखें (वैकल्पिक)")) },
                            placeholder = { Text("e.g. Cousin from Pune") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onSubmitRequest(found, noteInput) },
                            enabled = !state.isLoading,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentCta, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("submit_join_request_button")
                        ) {
                            Text(BilingualStrings.requestAccess(lang), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShareAndApprovalsSheet(
    tree: FamilyTree,
    sharingConfig: TreeSharingConfig?,
    joinRequests: List<JoinRequest>,
    lang: AppLanguage,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onToggleVisibility: (Boolean) -> Unit,
    onGenerateCode: (String) -> Unit,
    onUpdateRole: (String) -> Unit,
    onResolveRequest: (JoinRequest, Boolean, String) -> Unit
) {
    val colors = LocalVanshColors.current
    val context = LocalContext.current
    val pendingRequests = joinRequests.filter { it.status == "pending" }
    val activeRole = sharingConfig?.shareRole ?: "viewer"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = BilingualStrings.shareAndAccess(lang),
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink
            )

            // Visibility Toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.bg,
                border = BorderStroke(1.dp, colors.line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = BilingualStrings.t(lang, "Public Read-Only Tree", "सार्वजनिक वृक्ष"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                        Text(
                            text = BilingualStrings.t(lang, "Keep off for private family-only access", "निजी परिवार वृक्ष के लिए बंद रखें"),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    }
                    Switch(
                        checked = tree.visibility == "public",
                        onCheckedChange = onToggleVisibility
                    )
                }
            }

            // Family Access Code Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.bg,
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = BilingualStrings.t(lang, "Family Access Code", "परिवार आमंत्रण कोड"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.muted
                    )

                    if (sharingConfig != null && sharingConfig.shareCode.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.lineStrong),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = sharingConfig.shareCode,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 4.sp,
                                color = colors.accent,
                                modifier = Modifier
                                    .padding(vertical = 12.dp)
                                    .align(Alignment.CenterHorizontally)
                            )
                        }

                        // Invited role toggle
                        GlassSegmentedControl(
                            options = listOf(
                                BilingualStrings.approveViewer(lang),
                                BilingualStrings.approveEditor(lang)
                            ),
                            selectedIndex = if (activeRole == "editor") 1 else 0,
                            onSelect = { idx -> onUpdateRole(if (idx == 1) "editor" else "viewer") }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val shareText = "Join our family tree '${tree.title}' on VanshVriksha! Use Family Access Code: ${sharingConfig.shareCode}"
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Family Code"))
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentCta, contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("native_share_code_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(BilingualStrings.shareInvite(lang), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onGenerateCode(activeRole) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = BilingualStrings.regenerateCode(lang), modifier = Modifier.size(18.dp))
                            }
                        }
                    } else {
                        Button(
                            onClick = { onGenerateCode("viewer") },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentCta, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("generate_share_code_button")
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(BilingualStrings.t(lang, "Generate Family Access Code", "आमंत्रण कोड बनाएं"))
                        }
                    }
                }
            }

            // Owner Approval Inbox for Join Requests
            Text(
                text = "${BilingualStrings.pendingRequests(lang)} (${pendingRequests.size})",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )

            if (pendingRequests.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.bg,
                    border = BorderStroke(1.dp, colors.line),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = BilingualStrings.t(
                            lang,
                            "No pending join requests right now.",
                            "अभी कोई लंबित अनुरोध नहीं है।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                pendingRequests.forEach { req ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.bg,
                        border = BorderStroke(1.dp, colors.lineStrong),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(req.requesterName, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                            if (req.note.isNotBlank()) {
                                Text(req.note, style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = { onResolveRequest(req, true, "viewer") },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.success, contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(BilingualStrings.approveViewer(lang), maxLines = 1)
                                }
                                Button(
                                    onClick = { onResolveRequest(req, true, "editor") },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentCta, contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(BilingualStrings.approveEditor(lang), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onResolveRequest(req, false, "viewer") },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.5f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(BilingualStrings.decline(lang), color = colors.danger, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
