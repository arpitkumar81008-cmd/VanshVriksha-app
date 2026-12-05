package com.example.ui.tree

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserPreferences
import com.example.domain.AppLanguage
import com.example.domain.BilingualStrings
import com.example.domain.ConnectorKind
import com.example.domain.FamilyMember
import com.example.domain.OrthogonalTreeLayoutEngine
import com.example.domain.PositionedNode
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.MemberAvatar
import com.example.ui.components.QuickTipCoachmarkStrip
import com.example.ui.theme.LocalVanshColors
import com.example.viewmodel.CameraFocusEvent
import com.example.viewmodel.WorkspaceUiState
import kotlin.math.roundToInt

private const val MIN_ZOOM = 0.35f
private const val MAX_ZOOM = 2.15f
private const val COMPACT_ZOOM_THRESHOLD = 0.62f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreeCanvasScreen(
    workspace: WorkspaceUiState,
    preferences: UserPreferences,
    cameraFocusEvent: CameraFocusEvent?,
    currentUserId: String,
    isGuest: Boolean,
    bottomInsetPadding: androidx.compose.ui.unit.Dp,
    onConsumeCameraFocus: () -> Unit,
    onToggleLanguage: () -> Unit,
    onUpdateSearch: (String) -> Unit,
    onStepSearch: (Int) -> Unit,
    onSelectSubTree: (String?) -> Unit,
    onSelectViewer: (String?) -> Unit,
    onSelectMember: (String) -> Unit,
    onClearPathHighlight: () -> Unit,
    onOpenAddStandalone: () -> Unit,
    onSaveDemoToCloud: () -> Unit,
    onDismissQuickTips: () -> Unit
) {
    val colors = LocalVanshColors.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val lang = preferences.language

    var scale by remember { mutableFloatStateOf(0.88f) }
    var offsetX by remember { mutableFloatStateOf(16f) }
    var offsetY by remember { mutableFloatStateOf(32f) }
    var dockExpanded by remember { mutableStateOf(false) }
    var showSubTreeSheet by remember { mutableStateOf(false) }
    var showPerspectiveSheet by remember { mutableStateOf(false) }

    val layout = workspace.layout
    val canEdit = workspace.isDemoMode || workspace.activeTree.canEdit(currentUserId)
    val highlightedPathIds = remember(workspace.highlightedKinship) {
        workspace.highlightedKinship?.pathIds?.toSet().orEmpty()
    }
    val highlightSegments = remember(layout, workspace.highlightedKinship) {
        workspace.highlightedKinship?.let {
            OrthogonalTreeLayoutEngine.buildHighlightPaths(layout, it.pathIds)
        }.orEmpty()
    }
    val activeSearchMemberId = workspace.searchMatches.getOrNull(workspace.activeSearchIndex)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        val viewportWidthPx = with(density) { maxWidth.toPx() }
        val viewportHeightPx = with(density) { maxHeight.toPx() }

        fun fitTreeToViewport() {
            if (layout.nodes.isEmpty()) return
            val canvasW = with(density) { layout.canvasWidth.dp.toPx() }
            val canvasH = with(density) { layout.canvasHeight.dp.toPx() }
            val fitScale = minOf(
                (viewportWidthPx * 0.92f) / canvasW.coerceAtLeast(1f),
                (viewportHeightPx * 0.72f) / canvasH.coerceAtLeast(1f)
            ).coerceIn(MIN_ZOOM, 1.05f)
            scale = fitScale
            offsetX = (viewportWidthPx - canvasW * fitScale) / 2f
            offsetY = (viewportHeightPx - canvasH * fitScale) / 2f + with(density) { 28.dp.toPx() }
        }

        fun centerOnNode(memberId: String, targetScale: Float = 0.96f) {
            val node = layout.nodeById(memberId) ?: return
            val clamped = targetScale.coerceIn(MIN_ZOOM, MAX_ZOOM)
            val nodeCenterXPx = with(density) { (node.x + OrthogonalTreeLayoutEngine.CARD_WIDTH / 2f).dp.toPx() }
            val nodeCenterYPx = with(density) { (node.y + OrthogonalTreeLayoutEngine.CARD_HEIGHT / 2f).dp.toPx() }
            scale = clamped
            offsetX = viewportWidthPx / 2f - nodeCenterXPx * clamped
            offsetY = viewportHeightPx / 2f - nodeCenterYPx * clamped
        }

        // Initial centering on active viewer when tree changes
        LaunchedEffect(workspace.activeTree.id, workspace.activeSubTreeFilter, layout.nodes.size) {
            val focusTarget = workspace.viewerId ?: layout.nodes.firstOrNull()?.member?.id
            if (focusTarget != null && layout.nodeById(focusTarget) != null) {
                centerOnNode(focusTarget, 0.88f)
            } else {
                fitTreeToViewport()
            }
        }

        // Handle programmatic camera focus events (Search, Focus in Tree, Highlight Path)
        LaunchedEffect(cameraFocusEvent) {
            val evt = cameraFocusEvent ?: return@LaunchedEffect
            if (highlightedPathIds.size >= 2) {
                val pathNodes = layout.nodes.filter { it.member.id in highlightedPathIds }
                if (pathNodes.isNotEmpty()) {
                    val minX = with(density) { pathNodes.minOf { it.x }.dp.toPx() }
                    val maxX = with(density) { pathNodes.maxOf { it.x + OrthogonalTreeLayoutEngine.CARD_WIDTH }.dp.toPx() }
                    val minY = with(density) { pathNodes.minOf { it.y }.dp.toPx() }
                    val maxY = with(density) { pathNodes.maxOf { it.y + OrthogonalTreeLayoutEngine.CARD_HEIGHT }.dp.toPx() }
                    val spanW = (maxX - minX).coerceAtLeast(180f)
                    val spanH = (maxY - minY).coerceAtLeast(220f)
                    val pathScale = minOf(
                        (viewportWidthPx * 0.78f) / spanW,
                        (viewportHeightPx * 0.56f) / spanH
                    ).coerceIn(0.45f, 1.05f)
                    scale = pathScale
                    offsetX = viewportWidthPx / 2f - ((minX + maxX) / 2f) * pathScale
                    offsetY = viewportHeightPx / 2f - ((minY + maxY) / 2f) * pathScale
                }
            } else {
                centerOnNode(evt.memberId, 1.0f)
            }
            onConsumeCameraFocus()
        }

        // 1. Subtle 24dp Apple Freeform Dotted Canvas Background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spacing = 24.dp.toPx()
            val dotRadius = 1.1.dp.toPx()
            val startX = ((offsetX % spacing) + spacing) % spacing
            val startY = ((offsetY % spacing) + spacing) % spacing
            var x = startX
            while (x < size.width) {
                var y = startY
                while (y < size.height) {
                    drawCircle(color = colors.dotPattern, radius = dotRadius, center = Offset(x, y))
                    y += spacing
                }
                x += spacing
            }
        }

        // 2. Interactive Pinch-to-Zoom & Pan Tree Stage
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val oldScale = scale
                        val newScale = (oldScale * zoom).coerceIn(MIN_ZOOM, MAX_ZOOM)
                        val factor = newScale / oldScale
                        offsetX = centroid.x - (centroid.x - offsetX) * factor + pan.x
                        offsetY = centroid.y - (centroid.y - offsetY) * factor + pan.y
                        scale = newScale
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { tapOffset ->
                            val target = if (scale < 0.9f) 1.05f else 0.72f
                            val factor = target / scale
                            offsetX = tapOffset.x - (tapOffset.x - offsetX) * factor
                            offsetY = tapOffset.y - (tapOffset.y - offsetY) * factor
                            scale = target
                        }
                    )
                }
        ) {
            val isCompact = scale < COMPACT_ZOOM_THRESHOLD
            val hasHighlight = highlightedPathIds.isNotEmpty()

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = offsetX
                        translationY = offsetY
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                    }
                    .size(layout.canvasWidth.dp, layout.canvasHeight.dp)
            ) {
                // Orthogonal SVG-style Connectors & Sub-Tree Dashed Clusters
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val dpScale = density.density
                    val strokeBoost = if (preferences.highContrast) 1.35f else 1f

                    // Sub-tree soft enclosures (when showing multiple branches)
                    if (layout.subTrees.size > 1) {
                        layout.subTrees.drop(1).forEach { cluster ->
                            drawRoundRect(
                                color = colors.otherBranch.copy(alpha = 0.06f),
                                topLeft = Offset(cluster.minX * dpScale, cluster.minY * dpScale),
                                size = Size(
                                    (cluster.maxX - cluster.minX) * dpScale,
                                    (cluster.maxY - cluster.minY) * dpScale
                                ),
                                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                            )
                            drawRoundRect(
                                color = colors.otherBranch.copy(alpha = 0.28f),
                                topLeft = Offset(cluster.minX * dpScale, cluster.minY * dpScale),
                                size = Size(
                                    (cluster.maxX - cluster.minX) * dpScale,
                                    (cluster.maxY - cluster.minY) * dpScale
                                ),
                                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                                style = Stroke(
                                    width = 1.2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                )
                            )
                        }
                    }

                    // Orthogonal Connectors
                    for (conn in layout.connectors) {
                        if (conn.points.size < 2) continue
                        val path = Path().apply {
                            moveTo(conn.points.first().x * dpScale, conn.points.first().y * dpScale)
                            conn.points.drop(1).forEach { pt ->
                                lineTo(pt.x * dpScale, pt.y * dpScale)
                            }
                        }
                        val baseColor = when (conn.kind) {
                            ConnectorKind.MAIN_BRANCH -> colors.mainBranch
                            ConnectorKind.OTHER_BRANCH -> colors.otherBranch
                            ConnectorKind.BRIDGE -> colors.bridgeLine
                        }
                        val alpha = if (hasHighlight) 0.20f else if (conn.kind == ConnectorKind.MAIN_BRANCH) 0.92f else 0.78f
                        val widthPx = when (conn.kind) {
                            ConnectorKind.MAIN_BRANCH -> 1.85.dp.toPx() * strokeBoost
                            else -> 1.5.dp.toPx() * strokeBoost
                        }
                        val dash = when (conn.kind) {
                            ConnectorKind.MAIN_BRANCH -> null
                            ConnectorKind.OTHER_BRANCH -> PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                            ConnectorKind.BRIDGE -> PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        }
                        drawPath(
                            path = path,
                            color = baseColor.copy(alpha = alpha),
                            style = Stroke(
                                width = widthPx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                                pathEffect = dash
                            )
                        )
                    }

                    // Highlighted Kinship Path Overlay
                    for (segment in highlightSegments) {
                        if (segment.size < 2) continue
                        val path = Path().apply {
                            moveTo(segment.first().x * dpScale, segment.first().y * dpScale)
                            segment.drop(1).forEach { pt ->
                                lineTo(pt.x * dpScale, pt.y * dpScale)
                            }
                        }
                        // Soft outer glow
                        drawPath(
                            path = path,
                            color = colors.accent.copy(alpha = 0.22f),
                            style = Stroke(
                                width = 9.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        drawPath(
                            path = path,
                            color = colors.accent,
                            style = Stroke(
                                width = 3.4.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                // Sub-tree header pills
                if (layout.subTrees.size > 1) {
                    layout.subTrees.drop(1).forEach { cluster ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.glassRegular,
                            border = BorderStroke(1.dp, colors.line),
                            modifier = Modifier
                                .offset(x = (cluster.minX + 10f).dp, y = (cluster.minY - 10f).dp)
                        ) {
                            Text(
                                text = "${cluster.label} · ${cluster.memberCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Positioned 96 x 138 dp Member Cards
                layout.nodes.forEach { node ->
                    val relationLabel = workspace.relationMap[node.member.id]?.shortLabel(lang)
                    val isMe = node.member.id == workspace.viewerId
                    val isPathNode = node.member.id in highlightedPathIds
                    val isDimmed = hasHighlight && !isPathNode
                    val isSearchHit = node.member.id == activeSearchMemberId
                    val isSelected = node.member.id == workspace.selectedMemberId

                    MemberNodeCard(
                        node = node,
                        relationLabel = relationLabel,
                        lang = lang,
                        highContrast = preferences.highContrast,
                        isMe = isMe,
                        isPathActive = isPathNode,
                        isDimmed = isDimmed,
                        isSearchHit = isSearchHit,
                        isSelected = isSelected,
                        isCompact = isCompact,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMember(node.member.id)
                        }
                    )
                }
            }
        }

        // 3. Left Floating Generation Rail Pills (Gen 1, Gen 2...)
        layout.generations.forEach { marker ->
            val screenY = offsetY + with(density) { marker.yCenter.dp.toPx() } * scale
            if (screenY > with(density) { 150.dp.toPx() } && screenY < viewportHeightPx - with(density) { 120.dp.toPx() }) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.glassUltra,
                    border = BorderStroke(1.dp, colors.line),
                    modifier = Modifier
                        .offset { IntOffset(with(density) { 8.dp.roundToPx() }, screenY.roundToInt() - 14) }
                ) {
                    Text(
                        text = BilingualStrings.genLabel(lang, marker.generation),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 4. Top Floating Liquid Glass Chrome (Search Capsule + Perspective / Path Banner)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Capsule Bar
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.glassRegular,
                border = BorderStroke(1.dp, colors.lineStrong),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Sub-Trees Drawer Button
                    Box {
                        IconButton(
                            onClick = { showSubTreeSheet = true },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("subtrees_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountTree,
                                contentDescription = "Filter branches and sub-trees",
                                tint = if (workspace.activeSubTreeFilter != null) colors.accent else colors.ink
                            )
                        }
                        if (workspace.subTreeLabels.size > 1) {
                            Surface(
                                shape = CircleShape,
                                color = colors.accentCta,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 4.dp, end = 4.dp)
                                    .size(16.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${workspace.subTreeLabels.size}",
                                        fontSize = 9.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Search Field
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.surfaceElevated.copy(alpha = 0.65f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.muted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (workspace.searchQuery.isEmpty()) {
                                Text(
                                    text = BilingualStrings.searchPlaceholder(lang),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = workspace.searchQuery,
                                onValueChange = onUpdateSearch,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                                cursorBrush = SolidColor(colors.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tree_search_input")
                            )
                        }
                        if (workspace.searchMatches.isNotEmpty()) {
                            Text(
                                text = "${workspace.activeSearchIndex + 1}/${workspace.searchMatches.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous search match",
                                tint = colors.ink,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable { onStepSearch(-1) }
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Next search match",
                                tint = colors.ink,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable { onStepSearch(1) }
                            )
                        }
                        if (workspace.searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = colors.muted,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .clickable { onUpdateSearch("") }
                            )
                        }
                    }

                    // Instant EN | हिं Bilingual Toggle
                    LanguageTogglePill(
                        language = lang,
                        onToggle = onToggleLanguage
                    )
                }
            }

            // Secondary Floating Strip: Kinship Path Highlight Banner OR Perspective Pill + Demo Cloud CTA
            val activeHighlight = workspace.highlightedKinship
            if (activeHighlight != null) {
                val fromName = workspace.members.firstOrNull { it.id == activeHighlight.fromId }?.displayName(lang) ?: ""
                val toName = workspace.members.firstOrNull { it.id == activeHighlight.toId }?.displayName(lang) ?: ""
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.glassThick,
                    border = BorderStroke(1.5.dp, colors.accent),
                    shadowElevation = 5.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$fromName → $toName",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeHighlight.displayTitle(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.accentCta,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onClearPathHighlight)
                                .testTag("clear_path_banner_button")
                        ) {
                            Text(
                                text = BilingualStrings.clear(lang),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val viewerMember = workspace.members.firstOrNull { it.id == workspace.viewerId }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.glassUltra,
                        border = BorderStroke(1.dp, colors.line),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { showPerspectiveSheet = true }
                            .testTag("perspective_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${BilingualStrings.viewingAs(lang)}: ${viewerMember?.displayName(lang)?.substringBefore(" ") ?: "—"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.ink,
                                maxLines = 1
                            )
                        }
                    }

                    if (workspace.isDemoMode) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.accentCta,
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onSaveDemoToCloud)
                                .testTag("save_demo_cloud_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudUpload,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isGuest) {
                                        BilingualStrings.signInToSave(lang)
                                    } else if (lang == AppLanguage.HI) {
                                        "क्लाउड सहेजें"
                                    } else {
                                        "Save to Cloud"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else if (workspace.activeSubTreeFilter != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.accentSoft,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectSubTree(null) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = workspace.activeSubTreeFilter,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear branch filter",
                                    tint = colors.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Optional 3-Step Quick Tip Coachmark Strip
        if (!preferences.hasSeenQuickTips) {
            QuickTipCoachmarkStrip(
                language = lang,
                onDismiss = onDismissQuickTips,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 14.dp, end = 14.dp, bottom = bottomInsetPadding + 74.dp)
            )
        }

        // 6. Collapsible Bottom-Right Star Canvas Dock (`✦`)
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = bottomInsetPadding + 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = dockExpanded,
                enter = fadeIn() + expandHorizontally(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                exit = fadeOut() + shrinkHorizontally()
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.glassThick,
                    border = BorderStroke(1.dp, colors.lineStrong),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        DockIconAction(
                            icon = Icons.Rounded.FitScreen,
                            contentDescription = "Fit full tree",
                            onClick = { fitTreeToViewport() }
                        )
                        DockIconAction(
                            icon = Icons.Rounded.CenterFocusStrong,
                            contentDescription = "Reset zoom to 100%",
                            onClick = {
                                val target = workspace.viewerId ?: layout.nodes.firstOrNull()?.member?.id
                                if (target != null) centerOnNode(target, 1.0f) else scale = 1.0f
                            }
                        )
                        DockIconAction(
                            icon = Icons.Rounded.MyLocation,
                            contentDescription = "Back to Me",
                            onClick = {
                                workspace.viewerId?.let { centerOnNode(it, 0.96f) }
                            }
                        )
                        if (canEdit) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.accentCta,
                                modifier = Modifier
                                    .padding(start = 2.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        dockExpanded = false
                                        onOpenAddStandalone()
                                    }
                                    .testTag("dock_add_member_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (lang == AppLanguage.HI) "जोड़ें" else "Add",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Star Dock Toggle Trigger (`✦`)
            Surface(
                shape = CircleShape,
                color = colors.dockDarkBg,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        dockExpanded = !dockExpanded
                    }
                    .testTag("star_canvas_dock_toggle")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (dockExpanded) Icons.Rounded.Close else Icons.Rounded.AutoAwesome,
                        contentDescription = if (dockExpanded) "Collapse tree controls" else "Expand tree controls",
                        tint = colors.dockDarkInk,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }

    // Sub-Trees & Branches Bottom Sheet
    if (showSubTreeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSubTreeSheet = false },
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (lang == AppLanguage.HI) "शाखाएं और उप-परिवार" else "Branches & Sub-Trees",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = workspace.activeTree.displayTitle(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
                Spacer(Modifier.height(14.dp))

                BranchFilterRow(
                    label = if (lang == AppLanguage.HI) "सभी शाखाएं (${workspace.members.size})" else "All Branches (${workspace.members.size})",
                    selected = workspace.activeSubTreeFilter == null,
                    onClick = {
                        onSelectSubTree(null)
                        showSubTreeSheet = false
                    }
                )
                Spacer(Modifier.height(8.dp))
                workspace.subTreeLabels.forEach { label ->
                    val count = workspace.members.count { it.subTreeLabel == label }
                    BranchFilterRow(
                        label = "$label ($count)",
                        selected = workspace.activeSubTreeFilter == label,
                        onClick = {
                            onSelectSubTree(label)
                            showSubTreeSheet = false
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Perspective Picker Bottom Sheet ("Viewing as: ...")
    if (showPerspectiveSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPerspectiveSheet = false },
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (lang == AppLanguage.HI) "रिश्तों का दृष्टिकोण चुनें" else "View Kinship Perspective As",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                        Text(
                            text = if (lang == AppLanguage.HI) "सभी कार्ड पर रिश्ते इस सदस्य के अनुसार दिखेंगे" else "Every card updates its Hindi & English relation label",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    }
                    IconButton(onClick = {
                        onSelectViewer(null)
                        showPerspectiveSheet = false
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = BilingualStrings.reset(lang),
                            tint = colors.accent
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(workspace.members, key = { it.id }) { m ->
                        val isCurrent = m.id == workspace.viewerId
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCurrent) colors.accentSoft else colors.bg,
                            border = BorderStroke(1.dp, if (isCurrent) colors.accent else colors.line),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onSelectViewer(m.id)
                                    showPerspectiveSheet = false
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
                                    size = 40.dp,
                                    contentDescription = m.displayName(lang)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = m.displayName(lang),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.ink
                                    )
                                    val sec = m.secondaryName(lang)
                                    if (sec.isNotBlank()) {
                                        Text(
                                            text = sec,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.muted
                                        )
                                    }
                                }
                                if (isCurrent) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = colors.accent
                                    )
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
private fun MemberNodeCard(
    node: PositionedNode,
    relationLabel: String?,
    lang: AppLanguage,
    highContrast: Boolean,
    isMe: Boolean,
    isPathActive: Boolean,
    isDimmed: Boolean,
    isSearchHit: Boolean,
    isSelected: Boolean,
    isCompact: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalVanshColors.current
    val member = node.member
    val isMale = member.gender == "M"
    val cardBg = if (isMale) colors.cardMaleBg else colors.cardFemaleBg
    val baseBorder = when {
        highContrast -> colors.ink
        isMale -> colors.cardMaleBorder
        else -> colors.cardFemaleBorder
    }
    val borderColor = when {
        isPathActive || isMe || isSelected -> colors.accent
        isSearchHit -> colors.warning
        else -> baseBorder
    }
    val borderWidth = if (isPathActive || isMe || isSelected || isSearchHit || highContrast) 2.dp else 1.dp
    val cardAlpha by animateFloatAsState(
        targetValue = if (isDimmed) 0.28f else 1f,
        label = "cardAlpha"
    )

    Box(
        modifier = Modifier
            .offset(x = node.x.dp, y = node.y.dp)
            .size(
                width = OrthogonalTreeLayoutEngine.CARD_WIDTH.dp,
                height = OrthogonalTreeLayoutEngine.CARD_HEIGHT.dp
            )
            .graphicsLayer { alpha = cardAlpha }
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .drawBehind {
                val strokePx = borderWidth.toPx()
                val dash = if (member.deceased && !isMe && !isPathActive) {
                    PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                } else null
                drawRoundRect(
                    color = borderColor,
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(width = strokePx, pathEffect = dash)
                )
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp)
            .testTag("member_card_${member.id}"),
        contentAlignment = if (isCompact) Alignment.Center else Alignment.TopCenter
    ) {
        if (isCompact) {
            // Semantic Zoom Compact Circular Portrait Mode
            MemberAvatar(
                photoBase64 = member.photoBase64,
                initials = member.initials(lang),
                gender = member.gender,
                size = 56.dp,
                contentDescription = member.displayName(lang)
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top,
                modifier = Modifier.fillMaxSize()
            ) {
                MemberAvatar(
                    photoBase64 = member.photoBase64,
                    initials = member.initials(lang),
                    gender = member.gender,
                    size = 46.dp,
                    contentDescription = member.displayName(lang)
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = member.displayName(lang),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = if (lang == AppLanguage.HI) 11.5.sp else 11.5.sp,
                        lineHeight = if (lang == AppLanguage.HI) 15.5.sp else 14.sp
                    ),
                    color = colors.ink,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!relationLabel.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = relationLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            lineHeight = if (lang == AppLanguage.HI) 13.sp else 11.5.sp
                        ),
                        color = colors.rel,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (member.deceased) {
                    Spacer(Modifier.height(3.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.lateTagBg,
                        border = BorderStroke(0.8.dp, colors.lateTagBorder)
                    ) {
                        Text(
                            text = BilingualStrings.lateBadge(lang),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.lateTagInk,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockIconAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = LocalVanshColors.current
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.ink,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun BranchFilterRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalVanshColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.accentSoft else colors.bg,
        border = BorderStroke(1.dp, if (selected) colors.accent else colors.line),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) colors.accent else colors.ink
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Active branch",
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
