package com.example.domain

import kotlin.math.max
import kotlin.math.min

enum class ConnectorKind {
    MAIN_BRANCH,
    OTHER_BRANCH,
    BRIDGE
}

data class PointF(val x: Float, val y: Float)

data class OrthogonalConnector(
    val points: List<PointF>,
    val kind: ConnectorKind,
    val fromIds: Set<String> = emptySet(),
    val toId: String = ""
)

data class PositionedNode(
    val member: FamilyMember,
    val x: Float,
    val y: Float,
    val generation: Int
)

data class GenerationRowMarker(
    val generation: Int,
    val yCenter: Float
)

data class SubTreeCluster(
    val label: String,
    val minX: Float,
    val minY: Float,
    val maxX: Float,
    val maxY: Float,
    val memberCount: Int
)

data class TreeLayoutResult(
    val nodes: List<PositionedNode>,
    val connectors: List<OrthogonalConnector>,
    val generations: List<GenerationRowMarker>,
    val subTrees: List<SubTreeCluster>,
    val canvasWidth: Float,
    val canvasHeight: Float
) {
    fun nodeById(id: String): PositionedNode? = nodes.firstOrNull { it.member.id == id }
}

/**
 * Pure Kotlin Orthogonal Family Tree Layout Engine preserving VanshVriksha's exact
 * 96 x 138 dp card geometry, side-by-side couple pairings, multi-generation bands,
 * orthogonal elbow connectors, and sub-tree visual clusters.
 */
object OrthogonalTreeLayoutEngine {

    const val CARD_WIDTH = 96f
    const val CARD_HEIGHT = 138f
    private const val COUPLE_GAP = 22f
    private const val UNIT_GAP = 42f
    private const val GENERATION_STEP_Y = 204f
    private const val PADDING_LEFT = 76f
    private const val PADDING_TOP = 132f
    private const val PADDING_RIGHT = 72f
    private const val PADDING_BOTTOM = 160f

    private data class FamilyUnit(
        val id: String,
        val primary: FamilyMember,
        val spouse: FamilyMember?,
        val generation: Int,
        val parentKey: String
    ) {
        val width: Float
            get() = if (spouse != null) CARD_WIDTH * 2f + COUPLE_GAP else CARD_WIDTH
    }

    fun computeLayout(members: List<FamilyMember>): TreeLayoutResult {
        if (members.isEmpty()) {
            return TreeLayoutResult(
                nodes = emptyList(),
                connectors = emptyList(),
                generations = emptyList(),
                subTrees = emptyList(),
                canvasWidth = 420f,
                canvasHeight = 520f
            )
        }

        val byId = members.associateBy { it.id }

        // 1. Assign generation level to every member via constraint relaxation
        val genMap = mutableMapOf<String, Int>()
        members.forEach { genMap[it.id] = 0 }

        repeat(members.size + 4) {
            var changed = false
            for (m in members) {
                val pGens = listOfNotNull(
                    m.fatherId.takeIf { it.isNotBlank() && byId.containsKey(it) }?.let { genMap[it] },
                    m.motherId.takeIf { it.isNotBlank() && byId.containsKey(it) }?.let { genMap[it] }
                )
                if (pGens.isNotEmpty()) {
                    val target = pGens.max() + 1
                    if ((genMap[m.id] ?: 0) < target) {
                        genMap[m.id] = target
                        changed = true
                    }
                }
            }
            // Align spouses to the same generation
            for (m in members) {
                for (spId in m.spouseIds) {
                    if (byId.containsKey(spId)) {
                        val gA = genMap[m.id] ?: 0
                        val gB = genMap[spId] ?: 0
                        val aligned = max(gA, gB)
                        if (gA != aligned) {
                            genMap[m.id] = aligned
                            changed = true
                        }
                        if (gB != aligned) {
                            genMap[spId] = aligned
                            changed = true
                        }
                    }
                }
            }
            if (!changed) return@repeat
        }

        // Normalize generations to start at 1
        val minGen = genMap.values.minOrNull() ?: 0
        members.forEach { genMap[it.id] = (genMap[it.id] ?: 0) - minGen + 1 }

        // 2. Pair spouses into FamilyUnits within each generation
        val paired = mutableSetOf<String>()
        val unitsByGen = sortedMapOf<Int, MutableList<FamilyUnit>>()

        val sortedMembers = members.sortedWith(
            compareBy<FamilyMember> { genMap[it.id] ?: 1 }
                .thenBy { if (it.subTreeLabel.equals("Verma Parivar", ignoreCase = true) || it.subTreeLabel.equals("Main Lineage", ignoreCase = true)) 0 else 1 }
                .thenBy { it.subTreeLabel }
                .thenBy { it.fatherId.ifBlank { it.motherId } }
                .thenBy { it.birthDate.ifBlank { "9999" } }
                .thenBy { it.name }
        )

        for (m in sortedMembers) {
            if (m.id in paired) continue
            val gen = genMap[m.id] ?: 1
            val sp = m.spouseIds
                .mapNotNull { byId[it] }
                .firstOrNull { it.id !in paired && (genMap[it.id] ?: 1) == gen }

            paired.add(m.id)
            if (sp != null) paired.add(sp.id)

            // Prefer male on left or member with parents on left for clean vertical drops
            val (leftM, rightM) = when {
                sp == null -> m to null
                m.fatherId.isBlank() && m.motherId.isBlank() && (sp.fatherId.isNotBlank() || sp.motherId.isNotBlank()) -> sp to m
                else -> m to sp
            }

            val parentKey = buildParentKey(leftM, rightM)
            unitsByGen.getOrPut(gen) { mutableListOf() }.add(
                FamilyUnit(
                    id = "u_${leftM.id}",
                    primary = leftM,
                    spouse = rightM,
                    generation = gen,
                    parentKey = parentKey
                )
            )
        }

        // 3. Position units row by row, centering children gently under parent midpoints while preventing overlaps
        val positionedMap = mutableMapOf<String, PositionedNode>()
        val genMarkers = mutableListOf<GenerationRowMarker>()
        var maxCanvasX = PADDING_LEFT + 320f
        var maxCanvasY = PADDING_TOP + CARD_HEIGHT + PADDING_BOTTOM

        val gens = unitsByGen.keys.sorted()
        for (gen in gens) {
            val rowUnits = unitsByGen[gen] ?: continue
            val y = PADDING_TOP + (gen - 1) * GENERATION_STEP_Y
            genMarkers.add(GenerationRowMarker(generation = gen, yCenter = y + CARD_HEIGHT / 2f))

            // Sort units in row by desired parent center X if parents are already positioned
            val desiredCenterX = rowUnits.associate { unit ->
                val parentXs = listOfNotNull(
                    unit.primary.fatherId.takeIf { it.isNotBlank() }?.let { positionedMap[it]?.let { n -> n.x + CARD_WIDTH / 2f } },
                    unit.primary.motherId.takeIf { it.isNotBlank() }?.let { positionedMap[it]?.let { n -> n.x + CARD_WIDTH / 2f } },
                    unit.spouse?.fatherId?.takeIf { it.isNotBlank() }?.let { positionedMap[it]?.let { n -> n.x + CARD_WIDTH / 2f } },
                    unit.spouse?.motherId?.takeIf { it.isNotBlank() }?.let { positionedMap[it]?.let { n -> n.x + CARD_WIDTH / 2f } }
                )
                unit.id to (if (parentXs.isNotEmpty()) parentXs.average().toFloat() else Float.MAX_VALUE)
            }

            val orderedUnits = rowUnits.sortedWith(
                compareBy<FamilyUnit> { desiredCenterX[it.id] ?: Float.MAX_VALUE }
                    .thenBy { it.primary.subTreeLabel }
                    .thenBy { it.primary.birthDate.ifBlank { "9999" } }
            )

            var cursorX = PADDING_LEFT
            for (unit in orderedUnits) {
                val desired = desiredCenterX[unit.id]
                val x = if (desired != null && desired < Float.MAX_VALUE / 2f) {
                    max(cursorX, desired - unit.width / 2f)
                } else {
                    cursorX
                }

                positionedMap[unit.primary.id] = PositionedNode(unit.primary, x, y, gen)
                if (unit.spouse != null) {
                    positionedMap[unit.spouse.id] = PositionedNode(
                        unit.spouse,
                        x + CARD_WIDTH + COUPLE_GAP,
                        y,
                        gen
                    )
                }
                cursorX = x + unit.width + UNIT_GAP
                maxCanvasX = max(maxCanvasX, x + unit.width + PADDING_RIGHT)
            }
            maxCanvasY = max(maxCanvasY, y + CARD_HEIGHT + PADDING_BOTTOM)
        }

        // Second pass: center single-row or top-row parent units above their positioned children if there's room
        val nodes = positionedMap.values.toList()

        // 4. Build Orthogonal Connectors (Couple bridges + Parent-to-Child elbows)
        val connectors = mutableListOf<OrthogonalConnector>()
        val drawnBridges = mutableSetOf<String>()

        for (node in nodes) {
            val m = node.member
            for (spId in m.spouseIds) {
                val spNode = positionedMap[spId] ?: continue
                val key = listOf(m.id, spId).sorted().joinToString("|")
                if (key in drawnBridges) continue
                drawnBridges.add(key)

                val left = if (node.x <= spNode.x) node else spNode
                val right = if (node.x <= spNode.x) spNode else node
                val bridgeY = left.y + CARD_HEIGHT * 0.44f
                connectors.add(
                    OrthogonalConnector(
                        points = listOf(
                            PointF(left.x + CARD_WIDTH, bridgeY),
                            PointF(right.x, bridgeY)
                        ),
                        kind = ConnectorKind.BRIDGE,
                        fromIds = setOf(left.member.id, right.member.id),
                        toId = right.member.id
                    )
                )
            }
        }

        // Group children by parent pair so sibling rails share clean horizontal orthogonal trunks
        val childrenByParentPair = mutableMapOf<String, MutableList<PositionedNode>>()
        for (node in nodes) {
            val fId = node.member.fatherId.takeIf { it.isNotBlank() && positionedMap.containsKey(it) }
            val mId = node.member.motherId.takeIf { it.isNotBlank() && positionedMap.containsKey(it) }
            if (fId == null && mId == null) continue
            val pairKey = "${fId ?: ""}|${mId ?: ""}"
            childrenByParentPair.getOrPut(pairKey) { mutableListOf() }.add(node)
        }

        for ((pairKey, childNodes) in childrenByParentPair) {
            val parts = pairKey.split("|")
            val fNode = parts[0].takeIf { it.isNotBlank() }?.let { positionedMap[it] }
            val mNode = parts[1].takeIf { it.isNotBlank() }?.let { positionedMap[it] }

            val anchorX: Float
            val anchorY: Float
            val parentIds = mutableSetOf<String>()
            if (fNode != null && mNode != null) {
                parentIds.add(fNode.member.id)
                parentIds.add(mNode.member.id)
                val left = if (fNode.x <= mNode.x) fNode else mNode
                val right = if (fNode.x <= mNode.x) mNode else fNode
                anchorX = (left.x + CARD_WIDTH + right.x) / 2f
                anchorY = left.y + CARD_HEIGHT * 0.44f
            } else {
                val single = fNode ?: mNode ?: continue
                parentIds.add(single.member.id)
                anchorX = single.x + CARD_WIDTH / 2f
                anchorY = single.y + CARD_HEIGHT
            }

            val isMainLineage = (fNode ?: mNode)?.member?.subTreeLabel.let { label ->
                label.isNullOrBlank() ||
                    label.contains("Verma", ignoreCase = true) ||
                    label.contains("Main", ignoreCase = true)
            }
            val kind = if (isMainLineage) ConnectorKind.MAIN_BRANCH else ConnectorKind.OTHER_BRANCH

            val sortedKids = childNodes.sortedBy { it.x }
            val minChildY = sortedKids.minOf { it.y }
            val railY = minChildY - 30f

            // Vertical stem down from couple/parent to sibling rail
            connectors.add(
                OrthogonalConnector(
                    points = listOf(PointF(anchorX, anchorY), PointF(anchorX, railY)),
                    kind = kind,
                    fromIds = parentIds
                )
            )

            // Horizontal sibling bar spanning anchorX and all child centers
            val childCenters = sortedKids.map { it.x + CARD_WIDTH / 2f }
            val barMinX = min(anchorX, childCenters.min())
            val barMaxX = max(anchorX, childCenters.max())
            if (barMaxX - barMinX > 1f) {
                connectors.add(
                    OrthogonalConnector(
                        points = listOf(PointF(barMinX, railY), PointF(barMaxX, railY)),
                        kind = kind,
                        fromIds = parentIds
                    )
                )
            }

            // Individual vertical drop to each child card top center
            for (kid in sortedKids) {
                val cx = kid.x + CARD_WIDTH / 2f
                connectors.add(
                    OrthogonalConnector(
                        points = listOf(PointF(cx, railY), PointF(cx, kid.y)),
                        kind = kind,
                        fromIds = parentIds,
                        toId = kid.member.id
                    )
                )
            }
        }

        // 5. Compute sub-tree bounding clusters (for secondary/in-law branches)
        val subTrees = nodes
            .filter { it.member.subTreeLabel.isNotBlank() }
            .groupBy { it.member.subTreeLabel }
            .map { (label, group) ->
                SubTreeCluster(
                    label = label,
                    minX = group.minOf { it.x } - 16f,
                    minY = group.minOf { it.y } - 28f,
                    maxX = group.maxOf { it.x + CARD_WIDTH } + 16f,
                    maxY = group.maxOf { it.y + CARD_HEIGHT } + 16f,
                    memberCount = group.size
                )
            }
            .sortedByDescending { it.memberCount }

        return TreeLayoutResult(
            nodes = nodes,
            connectors = connectors,
            generations = genMarkers,
            subTrees = subTrees,
            canvasWidth = maxCanvasX,
            canvasHeight = maxCanvasY
        )
    }

    /**
     * Generates bold orthogonal highlight paths linking consecutive members in a solved kinship chain.
     */
    fun buildHighlightPaths(
        layout: TreeLayoutResult,
        pathIds: List<String>
    ): List<List<PointF>> {
        if (pathIds.size < 2) return emptyList()
        val result = mutableListOf<List<PointF>>()
        for (i in 0 until pathIds.size - 1) {
            val a = layout.nodeById(pathIds[i]) ?: continue
            val b = layout.nodeById(pathIds[i + 1]) ?: continue
            val ax = a.x + CARD_WIDTH / 2f
            val ay = a.y + CARD_HEIGHT / 2f
            val bx = b.x + CARD_WIDTH / 2f
            val by = b.y + CARD_HEIGHT / 2f
            if (a.generation == b.generation) {
                result.add(listOf(PointF(ax, ay), PointF(bx, by)))
            } else {
                val midY = (ay + by) / 2f
                result.add(
                    listOf(
                        PointF(ax, ay),
                        PointF(ax, midY),
                        PointF(bx, midY),
                        PointF(bx, by)
                    )
                )
            }
        }
        return result
    }

    private fun buildParentKey(a: FamilyMember, b: FamilyMember?): String {
        val f = a.fatherId.ifBlank { b?.fatherId ?: "" }
        val m = a.motherId.ifBlank { b?.motherId ?: "" }
        return "$f|$m"
    }
}
