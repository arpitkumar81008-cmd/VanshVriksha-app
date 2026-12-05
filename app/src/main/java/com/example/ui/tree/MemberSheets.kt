package com.example.ui.tree

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EscalatorWarning
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.PortraitUtils
import com.example.domain.AppLanguage
import com.example.domain.BilingualStrings
import com.example.domain.FamilyMember
import com.example.domain.IndianKinshipEngine
import com.example.domain.KinshipResult
import com.example.domain.RelativeLinkType
import com.example.ui.components.MemberAvatar
import com.example.ui.theme.LocalVanshColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberInspectorBottomSheet(
    member: FamilyMember,
    allMembers: List<FamilyMember>,
    kinship: KinshipResult?,
    lang: AppLanguage,
    canEdit: Boolean,
    onDismiss: () -> Unit,
    onFocusInTree: (String) -> Unit,
    onSelectRelative: (String) -> Unit,
    onOpenAddRelative: (FamilyMember) -> Unit,
    onFindRelationTo: (String) -> Unit,
    onUpdatePhoto: (String, String) -> Unit,
    onEditMember: (FamilyMember) -> Unit,
    onDeleteMember: (String) -> Unit
) {
    val colors = LocalVanshColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val directRelatives = remember(allMembers, member.id) {
        IndianKinshipEngine.getDirectRelatives(allMembers, member.id)
    }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val base64 = PortraitUtils.compressUriToBase64(context, uri)
                if (base64 != null) {
                    onUpdatePhoto(member.id, base64)
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            // Hero Header: 72dp Portrait + Bilingual Name + Live Kinship Subtitle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clickable(enabled = canEdit) {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("inspector_portrait_button")
                ) {
                    MemberAvatar(
                        photoBase64 = member.photoBase64,
                        initials = member.initials(lang),
                        gender = member.gender,
                        size = 72.dp,
                        contentDescription = member.displayName(lang),
                        modifier = Modifier.align(Alignment.Center)
                    )
                    if (canEdit) {
                        Surface(
                            shape = CircleShape,
                            color = colors.accentCta,
                            border = BorderStroke(2.dp, colors.surface),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "Update portrait",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = member.displayName(lang),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.ink,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (member.deceased) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.lateTagBg,
                                border = BorderStroke(1.dp, colors.lateTagBorder)
                            ) {
                                Text(
                                    text = BilingualStrings.lateBadge(lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.lateTagInk,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    val sec = member.secondaryName(lang)
                    if (sec.isNotBlank()) {
                        Text(
                            text = sec,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted
                        )
                    }
                    if (kinship != null) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.accentSoft
                        ) {
                            Text(
                                text = kinship.displayTitle(lang),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.rel,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Primary Dual Pill CTAs: Focus in Tree + Add Relative
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onFocusInTree(member.id)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentCta,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("inspector_focus_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(BilingualStrings.focusInTree(lang))
                }

                if (canEdit) {
                    OutlinedButton(
                        onClick = { onOpenAddRelative(member) },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, colors.lineStrong),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("inspector_add_relative_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            tint = colors.ink,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(BilingualStrings.addRelative(lang), color = colors.ink)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Direct Relation Chips (Tap any chip to jump directly to that relative)
            val groups = listOf(
                BilingualStrings.t(lang, "Parents", "माता-पिता") to directRelatives.parents,
                BilingualStrings.t(lang, "Spouse", "जीवनसाथी") to directRelatives.spouses,
                BilingualStrings.t(lang, "Children", "संतान") to directRelatives.children,
                BilingualStrings.t(lang, "Siblings", "भाई-बहन") to directRelatives.siblings
            ).filter { it.second.isNotEmpty() }

            if (groups.isNotEmpty()) {
                groups.forEach { (groupLabel, relatives) ->
                    Text(
                        text = groupLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.muted,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        relatives.forEach { rel ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.bg,
                                border = BorderStroke(1.dp, colors.line),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onSelectRelative(rel.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MemberAvatar(
                                        photoBase64 = rel.photoBase64,
                                        initials = rel.initials(lang),
                                        gender = rel.gender,
                                        size = 28.dp,
                                        contentDescription = rel.displayName(lang)
                                    )
                                    Text(
                                        text = rel.displayName(lang),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.ink
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Milestones & Life Details Card (Apple Inset Grouped Style)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.bg,
                border = BorderStroke(1.dp, colors.line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DetailRow(
                        icon = Icons.Rounded.Cake,
                        label = BilingualStrings.t(lang, "Birth Date", "जन्म तिथि"),
                        value = member.birthDate.ifBlank { BilingualStrings.t(lang, "Not recorded", "दर्ज नहीं") }
                    )
                    if (member.anniversaryDate.isNotBlank()) {
                        DetailRow(
                            icon = Icons.Rounded.Favorite,
                            label = BilingualStrings.t(lang, "Anniversary", "विवाह वर्षगांठ"),
                            value = member.anniversaryDate
                        )
                    }
                    DetailRow(
                        icon = Icons.Rounded.LocationOn,
                        label = BilingualStrings.t(lang, "City / Hometown", "शहर / निवास"),
                        value = member.city.ifBlank { BilingualStrings.t(lang, "Not recorded", "दर्ज नहीं") }
                    )
                    if (member.note.isNotBlank()) {
                        DetailRow(
                            icon = Icons.Rounded.Notes,
                            label = BilingualStrings.t(lang, "Life Story & Milestones", "जीवन परिचय"),
                            value = member.note
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Secondary Actions Row: Find Relation + Edit + Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onFindRelationTo(member.id) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.lineStrong),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(BilingualStrings.findRelationTo(lang), color = colors.ink, maxLines = 1)
                }

                if (canEdit) {
                    OutlinedButton(
                        onClick = { onEditMember(member) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.lineStrong),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = colors.ink,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(BilingualStrings.editMember(lang), color = colors.ink, maxLines = 1)
                    }
                }
            }

            if (canEdit && allMembers.size > 1) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = colors.danger,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(BilingualStrings.deleteMember(lang), color = colors.danger)
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = {
                Text(BilingualStrings.t(lang, "Remove ${member.name}?", "${member.displayName(lang)} को हटाएं?"))
            },
            text = {
                Text(
                    BilingualStrings.t(
                        lang,
                        "This removes the member and cleans up parent/spouse links across the tree.",
                        "यह सदस्य को वृक्ष से हटा देगा और जुड़े लिंक साफ कर देगा।"
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteMember(member.id)
                }) {
                    Text(BilingualStrings.deleteMember(lang), color = colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(BilingualStrings.cancel(lang))
                }
            }
        )
    }
}

@Composable
private fun DetailRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    val colors = LocalVanshColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.muted)
            Text(text = value, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
        }
    }
}

/**
 * Guided 2-step Add Relative / Edit Member Bottom Sheet with visual relationship tiles
 * and zero-permission Android Photo Picker portrait capture.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditMemberBottomSheet(
    anchorMember: FamilyMember?,
    editingMember: FamilyMember?,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSubmitAdd: (anchor: FamilyMember?, linkType: RelativeLinkType?, draft: FamilyMember) -> Unit,
    onSubmitEdit: (updated: FamilyMember) -> Unit
) {
    val colors = LocalVanshColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEditing = editingMember != null

    var selectedLinkType by remember {
        mutableStateOf(if (anchorMember != null && !isEditing) RelativeLinkType.CHILD else null)
    }
    var name by remember { mutableStateOf(editingMember?.name ?: "") }
    var nameHi by remember { mutableStateOf(editingMember?.nameHi ?: "") }
    var gender by remember { mutableStateOf(editingMember?.gender ?: "M") }
    var deceased by remember { mutableStateOf(editingMember?.deceased ?: false) }
    var birthDate by remember { mutableStateOf(editingMember?.birthDate ?: "") }
    var anniversaryDate by remember { mutableStateOf(editingMember?.anniversaryDate ?: "") }
    var city by remember { mutableStateOf(editingMember?.city ?: "") }
    var subTreeLabel by remember { mutableStateOf(editingMember?.subTreeLabel ?: anchorMember?.subTreeLabel ?: "") }
    var note by remember { mutableStateOf(editingMember?.note ?: "") }
    var photoBase64 by remember { mutableStateOf(editingMember?.photoBase64 ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = PortraitUtils.compressUriToBase64(context, uri)
                if (compressed != null) photoBase64 = compressed
            }
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when {
                    isEditing -> BilingualStrings.t(lang, "Edit Family Member", "सदस्य संपादित करें")
                    anchorMember != null -> BilingualStrings.t(
                        lang,
                        "Add Relative for ${anchorMember.displayName(lang)}",
                        "${anchorMember.displayName(lang)} के रिश्तेदार जोड़ें"
                    )
                    else -> BilingualStrings.t(lang, "Add Family Member", "नया सदस्य जोड़ें")
                },
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink
            )

            // Step 1: Visual Relationship Picker Tiles when adding relative to an anchor
            if (!isEditing && anchorMember != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinkTile(
                        label = BilingualStrings.parentTile(lang),
                        icon = Icons.Rounded.EscalatorWarning,
                        selected = selectedLinkType == RelativeLinkType.PARENT,
                        onClick = { selectedLinkType = RelativeLinkType.PARENT },
                        modifier = Modifier.weight(1f)
                    )
                    LinkTile(
                        label = BilingualStrings.spouseTile(lang),
                        icon = Icons.Rounded.Favorite,
                        selected = selectedLinkType == RelativeLinkType.SPOUSE,
                        onClick = {
                            selectedLinkType = RelativeLinkType.SPOUSE
                            gender = if (anchorMember.gender == "M") "F" else "M"
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinkTile(
                        label = BilingualStrings.childTile(lang),
                        icon = Icons.Rounded.ChildCare,
                        selected = selectedLinkType == RelativeLinkType.CHILD,
                        onClick = { selectedLinkType = RelativeLinkType.CHILD },
                        modifier = Modifier.weight(1f)
                    )
                    LinkTile(
                        label = BilingualStrings.siblingTile(lang),
                        icon = Icons.Rounded.Group,
                        selected = selectedLinkType == RelativeLinkType.SIBLING,
                        onClick = { selectedLinkType = RelativeLinkType.SIBLING },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Portrait Picker Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MemberAvatar(
                    photoBase64 = photoBase64,
                    initials = name.trim().take(2).uppercase().ifBlank { "?" },
                    gender = gender,
                    size = 56.dp,
                    contentDescription = "Selected portrait preview"
                )
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        BilingualStrings.t(
                            lang,
                            if (photoBase64.isBlank()) "Add Portrait Photo" else "Change Portrait",
                            if (photoBase64.isBlank()) "फोटो चुनें" else "फोटो बदलें"
                        )
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(80); validationError = null },
                label = { Text(BilingualStrings.t(lang, "Full Name (English) *", "पूरा नाम (अंग्रेज़ी) *")) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_name_input")
            )

            OutlinedTextField(
                value = nameHi,
                onValueChange = { nameHi = it.take(80) },
                label = { Text(BilingualStrings.t(lang, "Name in Hindi (Devanagari, optional)", "हिंदी नाम (वैकल्पिक)")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Gender Segmented Selection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GenderChoicePill(
                    label = BilingualStrings.t(lang, "Male", "पुरुष"),
                    selected = gender == "M",
                    tint = colors.avMaleBg,
                    ink = colors.avMaleInk,
                    onClick = { gender = "M" },
                    modifier = Modifier.weight(1f)
                )
                GenderChoicePill(
                    label = BilingualStrings.t(lang, "Female", "महिला"),
                    selected = gender == "F",
                    tint = colors.avFemaleBg,
                    ink = colors.avFemaleInk,
                    onClick = { gender = "F" },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = birthDate,
                    onValueChange = { birthDate = it.take(20) },
                    label = { Text(BilingualStrings.t(lang, "Birth (YYYY-MM-DD)", "जन्म तिथि")) },
                    placeholder = { Text("1992-08-15") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = anniversaryDate,
                    onValueChange = { anniversaryDate = it.take(20) },
                    label = { Text(BilingualStrings.t(lang, "Anniversary", "वर्षगांठ")) },
                    placeholder = { Text("2018-11-24") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it.take(80) },
                    label = { Text(BilingualStrings.t(lang, "City / Hometown", "शहर")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = subTreeLabel,
                    onValueChange = { subTreeLabel = it.take(60) },
                    label = { Text(BilingualStrings.t(lang, "Family Branch", "शाखा")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(400) },
                label = { Text(BilingualStrings.t(lang, "Life Story / Milestone Note", "जीवन परिचय / नोट")) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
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
                    Column {
                        Text(
                            text = BilingualStrings.t(lang, "Remembered Elder (Late)", "स्वर्गीय (स्मृति में)"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                        Text(
                            text = BilingualStrings.t(lang, "Shows gentle dashed frame & amber badge", "कार्ड पर स्वर्गीय बैज दिखेगा"),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    }
                    Switch(checked = deceased, onCheckedChange = { deceased = it })
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.danger
                )
            }

            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        validationError = BilingualStrings.t(lang, "Please enter a name.", "कृपया नाम दर्ज करें।")
                        return@Button
                    }
                    if (isEditing && editingMember != null) {
                        onSubmitEdit(
                            editingMember.copy(
                                name = name.trim(),
                                nameHi = nameHi.trim(),
                                gender = gender,
                                deceased = deceased,
                                birthDate = birthDate.trim(),
                                anniversaryDate = anniversaryDate.trim(),
                                city = city.trim(),
                                subTreeLabel = subTreeLabel.trim(),
                                note = note.trim(),
                                photoBase64 = photoBase64
                            )
                        )
                    } else {
                        onSubmitAdd(
                            anchorMember,
                            selectedLinkType,
                            FamilyMember(
                                name = name.trim(),
                                nameHi = nameHi.trim(),
                                gender = gender,
                                deceased = deceased,
                                birthDate = birthDate.trim(),
                                anniversaryDate = anniversaryDate.trim(),
                                city = city.trim(),
                                subTreeLabel = subTreeLabel.trim(),
                                note = note.trim(),
                                photoBase64 = photoBase64
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentCta,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_member_button")
            ) {
                Text(
                    text = BilingualStrings.saveChanges(lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun LinkTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVanshColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.accentSoft else colors.bg,
        border = BorderStroke(if (selected) 1.8.dp else 1.dp, if (selected) colors.accent else colors.line),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.accent else colors.muted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) colors.accent else colors.ink
            )
        }
    }
}

@Composable
private fun GenderChoicePill(
    label: String,
    selected: Boolean,
    tint: Color,
    ink: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVanshColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) tint else colors.bg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) ink else colors.line),
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) ink else colors.muted,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}
