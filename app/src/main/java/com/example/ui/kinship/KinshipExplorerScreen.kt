package com.example.ui.kinship

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.BilingualStrings
import com.example.domain.FamilyMember
import com.example.domain.IndianKinshipEngine
import com.example.domain.KinshipResult
import com.example.domain.LineageSide
import com.example.domain.MilestoneKind
import com.example.domain.UpcomingMilestone
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.MemberAvatar
import com.example.ui.theme.LocalVanshColors
import com.example.viewmodel.WorkspaceUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KinshipExplorerScreen(
    workspace: WorkspaceUiState,
    lang: AppLanguage,
    fromId: String?,
    toId: String?,
    bottomInsetPadding: Dp,
    onToggleLanguage: () -> Unit,
    onSelectFrom: (String) -> Unit,
    onSelectTo: (String) -> Unit,
    onSwap: () -> Unit,
    onHighlightPath: (KinshipResult) -> Unit,
    onTapMilestoneMember: (String) -> Unit
) {
    val colors = LocalVanshColors.current
    var subTab by remember { mutableIntStateOf(0) }
    var pickingFor by remember { mutableStateOf<String?>(null) } // "from" or "to"

    val members = workspace.members
    val resolvedFrom = fromId?.takeIf { id -> members.any { it.id == id } }
        ?: workspace.viewerId
        ?: members.firstOrNull()?.id
    val resolvedTo = toId?.takeIf { id -> members.any { it.id == id } }
        ?: members.firstOrNull { it.id != resolvedFrom }?.id
        ?: resolvedFrom

    val fromMember = members.firstOrNull { it.id == resolvedFrom }
    val toMember = members.firstOrNull { it.id == resolvedTo }
    val kinshipResult = remember(members, resolvedFrom, resolvedTo) {
        if (resolvedFrom != null && resolvedTo != null) {
            IndianKinshipEngine.solveRelation(members, resolvedFrom, resolvedTo)
        } else null
    }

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
                Column {
                    Text(
                        text = BilingualStrings.t(lang, "Kinship & Milestones", "रिश्ते व जीवन पड़ाव"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.ink
                    )
                    Text(
                        text = workspace.activeTree.displayTitle(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                }
                LanguageTogglePill(language = lang, onToggle = onToggleLanguage)
            }

            GlassSegmentedControl(
                options = listOf(
                    BilingualStrings.relationFinderTab(lang),
                    BilingualStrings.milestonesTab(lang)
                ),
                selectedIndex = subTab,
                onSelect = { subTab = it }
            )

            Spacer(Modifier.height(14.dp))

            if (subTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = bottomInsetPadding + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Dual Member Selector Card + Floating Swap Button
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.line),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                MemberPickerField(
                                    caption = BilingualStrings.t(lang, "From (Perspective)", "इनके अनुसार"),
                                    member = fromMember,
                                    lang = lang,
                                    onClick = { pickingFor = "from" },
                                    testTag = "kinship_from_picker"
                                )
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(colors.line)
                                )
                                Spacer(Modifier.height(10.dp))
                                MemberPickerField(
                                    caption = BilingualStrings.t(lang, "To (Relative)", "इनका रिश्ता"),
                                    member = toMember,
                                    lang = lang,
                                    onClick = { pickingFor = "to" },
                                    testTag = "kinship_to_picker"
                                )
                            }
                        }

                        // Floating Swap Pill
                        Surface(
                            shape = CircleShape,
                            color = colors.accentCta,
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 18.dp)
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onSwap)
                                .testTag("kinship_swap_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = "Swap members",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Solved Kinship Result Card
                    if (kinshipResult != null && fromMember != null && toMember != null) {
                        KinshipResultCard(
                            result = kinshipResult,
                            members = members,
                            lang = lang,
                            onHighlight = { onHighlightPath(kinshipResult) }
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.line),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Route,
                                    contentDescription = null,
                                    tint = colors.muted,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = BilingualStrings.t(
                                        lang,
                                        "No direct family link found between these two members yet.",
                                        "इन दोनों सदस्यों के बीच अभी कोई सीधा रिश्ता जुड़ा नहीं है।"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.muted
                                )
                            }
                        }
                    }
                }
            } else {
                // Milestones & Upcoming Birthdays Tab
                if (workspace.milestones.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Cake,
                                contentDescription = null,
                                tint = colors.muted,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = BilingualStrings.t(
                                    lang,
                                    "Add birth or anniversary dates on member cards to track family milestones.",
                                    "परिवार के जन्मदिन व वर्षगांठ देखने के लिए सदस्यों की तिथियां जोड़ें।"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.muted
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = bottomInsetPadding + 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = workspace.milestones,
                            key = { "${it.memberId}_${it.kind.name}" }
                        ) { milestone ->
                            MilestoneRowCard(
                                milestone = milestone,
                                lang = lang,
                                onClick = { onTapMilestoneMember(milestone.memberId) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Searchable Member Picker Bottom Sheet
    if (pickingFor != null) {
        var filter by remember { mutableStateOf("") }
        val filtered = remember(members, filter) {
            val q = filter.trim()
            if (q.isEmpty()) members
            else members.filter { it.name.contains(q, true) || it.nameHi.contains(q, true) }
        }
        ModalBottomSheet(
            onDismissRequest = { pickingFor = null },
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = if (pickingFor == "from") {
                        BilingualStrings.t(lang, "Select Starting Member", "पहला सदस्य चुनें")
                    } else {
                        BilingualStrings.t(lang, "Select Relative", "दूसरा सदस्य चुनें")
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    placeholder = { Text(BilingualStrings.searchPlaceholder(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { m ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.bg,
                            border = BorderStroke(1.dp, colors.line),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (pickingFor == "from") onSelectFrom(m.id) else onSelectTo(m.id)
                                    pickingFor = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MemberAvatar(
                                    photoBase64 = m.photoBase64,
                                    initials = m.initials(lang),
                                    gender = m.gender,
                                    size = 38.dp,
                                    contentDescription = m.displayName(lang)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(m.displayName(lang), style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                    val sec = m.secondaryName(lang)
                                    if (sec.isNotBlank()) {
                                        Text(sec, style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberPickerField(
    caption: String,
    member: FamilyMember?,
    lang: AppLanguage,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalVanshColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (member != null) {
            MemberAvatar(
                photoBase64 = member.photoBase64,
                initials = member.initials(lang),
                gender = member.gender,
                size = 42.dp,
                contentDescription = member.displayName(lang)
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(caption, style = MaterialTheme.typography.labelSmall, color = colors.muted)
            Text(
                text = member?.displayName(lang) ?: "—",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.padding(end = 36.dp)
        )
    }
}

@Composable
private fun KinshipResultCard(
    result: KinshipResult,
    members: List<FamilyMember>,
    lang: AppLanguage,
    onHighlight: () -> Unit
) {
    val colors = LocalVanshColors.current
    val byId = remember(members) { members.associateBy { it.id } }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.28f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(colors.accentSoft, colors.surface, colors.surface)
                    )
                )
                .padding(18.dp)
        ) {
            // Editorial Bilingual Headline
            Text(
                text = result.displayTitle(lang),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.accent,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = result.secondaryTitle(lang),
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = result.description(lang),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted
            )

            Spacer(Modifier.height(14.dp))

            // Semantic Badges: Blood vs Marriage + Paternal/Maternal + Common Ancestor
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BadgeChip(
                    label = if (result.isBlood) BilingualStrings.bloodRelation(lang) else BilingualStrings.marriageRelation(lang),
                    bg = colors.accentSoft,
                    fg = colors.rel
                )
                if (result.side != LineageSide.NONE) {
                    BadgeChip(
                        label = if (result.side == LineageSide.PATERNAL) {
                            BilingualStrings.paternalSide(lang)
                        } else {
                            BilingualStrings.maternalSide(lang)
                        },
                        bg = colors.surfaceElevated,
                        fg = colors.ink
                    )
                }
                result.commonAncestorId?.let { ancId ->
                    byId[ancId]?.let { anc ->
                        BadgeChip(
                            label = "${BilingualStrings.commonAncestor(lang)}: ${anc.displayName(lang)}",
                            bg = colors.lateTagBg,
                            fg = colors.lateTagInk
                        )
                    }
                }
            }

            // Interactive Horizontal Path Chain
            if (result.pathIds.size >= 2) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = BilingualStrings.t(lang, "Lineage Path", "रिश्ता श्रृंखला"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.muted
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    result.pathIds.forEachIndexed { index, id ->
                        val person = byId[id]
                        if (person != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (index == 0 || index == result.pathIds.lastIndex) colors.accentSoft else colors.bg,
                                border = BorderStroke(
                                    1.dp,
                                    if (index == 0 || index == result.pathIds.lastIndex) colors.accent else colors.line
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MemberAvatar(
                                        photoBase64 = person.photoBase64,
                                        initials = person.initials(lang),
                                        gender = person.gender,
                                        size = 24.dp,
                                        contentDescription = person.displayName(lang)
                                    )
                                    Text(
                                        text = person.displayName(lang).substringBefore(" "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.ink
                                    )
                                }
                            }
                        }
                        if (index < result.steps.size) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = IndianKinshipEngine.stepWord(result.steps[index].kind, lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.rel
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = colors.muted,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Primary CTA: Highlight Path on Tree
                Button(
                    onClick = onHighlight,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentCta,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("highlight_path_on_tree_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountTree,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = BilingualStrings.highlightOnTree(lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgeChip(label: String, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun MilestoneRowCard(
    milestone: UpcomingMilestone,
    lang: AppLanguage,
    onClick: () -> Unit
) {
    val colors = LocalVanshColors.current
    val isBday = milestone.kind == MilestoneKind.BIRTHDAY
    val countdownText = when (milestone.daysUntil) {
        0 -> BilingualStrings.t(lang, "Today!", "आज!")
        1 -> BilingualStrings.t(lang, "Tomorrow", "कल")
        else -> BilingualStrings.t(lang, "In ${milestone.daysUntil}d", "${milestone.daysUntil} दिन में")
    }
    val subText = buildString {
        append(milestone.formattedDate(lang))
        milestone.yearsTurning?.let { yrs ->
            if (yrs > 0) {
                append(" · ")
                append(
                    if (isBday) {
                        BilingualStrings.t(lang, "Turning $yrs", "$yrs वर्ष")
                    } else {
                        BilingualStrings.t(lang, "${yrs}th Anniversary", "${yrs}वीं वर्षगांठ")
                    }
                )
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, if (milestone.daysUntil <= 7) colors.accent.copy(alpha = 0.45f) else colors.line),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                MemberAvatar(
                    photoBase64 = milestone.photoBase64,
                    initials = milestone.memberName.take(2).uppercase(),
                    gender = milestone.gender,
                    size = 46.dp,
                    contentDescription = milestone.displayTitle(lang)
                )
                Surface(
                    shape = CircleShape,
                    color = if (isBday) colors.accentCta else colors.lateTagInk,
                    border = BorderStroke(1.5.dp, colors.surface),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isBday) Icons.Rounded.Cake else Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = milestone.displayTitle(lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (milestone.daysUntil <= 14) colors.accentSoft else colors.surfaceElevated
            ) {
                Text(
                    text = countdownText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (milestone.daysUntil <= 14) colors.accent else colors.muted,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
