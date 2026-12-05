package com.example.domain

import java.util.ArrayDeque

enum class StepKind {
    FATHER,
    MOTHER,
    SON,
    DAUGHTER,
    SPOUSE
}

data class KinshipStep(
    val fromId: String,
    val toId: String,
    val kind: StepKind
)

enum class LineageSide {
    PATERNAL,
    MATERNAL,
    NONE
}

data class KinshipResult(
    val fromId: String,
    val toId: String,
    val shortEn: String,
    val shortHi: String,
    val titleEn: String,
    val titleHi: String,
    val descriptionEn: String,
    val descriptionHi: String,
    val isBlood: Boolean,
    val side: LineageSide,
    val commonAncestorId: String?,
    val pathIds: List<String>,
    val steps: List<KinshipStep>
) {
    fun shortLabel(lang: AppLanguage): String = if (lang == AppLanguage.HI) shortHi else shortEn
    fun displayTitle(lang: AppLanguage): String = if (lang == AppLanguage.HI) titleHi else titleEn
    fun secondaryTitle(lang: AppLanguage): String = if (lang == AppLanguage.HI) titleEn else titleHi
    fun description(lang: AppLanguage): String = if (lang == AppLanguage.HI) descriptionHi else descriptionEn
}

/**
 * Pure Kotlin BFS-based Indian Kinship Solver supporting 45+ authentic English & Hindi
 * family relationships with paternal/maternal differentiation, blood vs. marriage classification,
 * common ancestor detection, and shortest path chains for canvas highlighting.
 */
object IndianKinshipEngine {

    fun buildRelationMap(
        members: List<FamilyMember>,
        viewerId: String?
    ): Map<String, KinshipResult> {
        if (viewerId.isNullOrBlank() || members.isEmpty()) return emptyMap()
        val byId = members.associateBy { it.id }
        if (!byId.containsKey(viewerId)) return emptyMap()
        val adj = buildAdjacency(members, byId)
        val results = mutableMapOf<String, KinshipResult>()
        for (member in members) {
            solve(viewerId, member.id, byId, adj)?.let { results[member.id] = it }
        }
        return results
    }

    fun solveRelation(
        members: List<FamilyMember>,
        fromId: String,
        toId: String
    ): KinshipResult? {
        if (fromId.isBlank() || toId.isBlank()) return null
        val byId = members.associateBy { it.id }
        if (!byId.containsKey(fromId) || !byId.containsKey(toId)) return null
        val adj = buildAdjacency(members, byId)
        return solve(fromId, toId, byId, adj)
    }

    fun getDirectRelatives(
        members: List<FamilyMember>,
        personId: String
    ): DirectRelatives {
        val byId = members.associateBy { it.id }
        val person = byId[personId] ?: return DirectRelatives()
        val parents = listOfNotNull(
            person.fatherId.takeIf { it.isNotBlank() }?.let { byId[it] },
            person.motherId.takeIf { it.isNotBlank() }?.let { byId[it] }
        ).distinctBy { it.id }

        val spouses = (person.spouseIds.mapNotNull { byId[it] } +
            members.filter { it.spouseIds.contains(personId) }).distinctBy { it.id }

        val children = members.filter { it.fatherId == personId || it.motherId == personId }
            .distinctBy { it.id }

        val siblings = members.filter { other ->
            other.id != personId && (
                (person.fatherId.isNotBlank() && other.fatherId == person.fatherId) ||
                    (person.motherId.isNotBlank() && other.motherId == person.motherId)
                )
        }.distinctBy { it.id }

        return DirectRelatives(
            parents = parents,
            spouses = spouses,
            children = children,
            siblings = siblings
        )
    }

    private fun buildAdjacency(
        members: List<FamilyMember>,
        byId: Map<String, FamilyMember>
    ): Map<String, List<KinshipStep>> {
        val map = mutableMapOf<String, MutableList<KinshipStep>>()
        fun addEdge(from: String, to: String, kind: StepKind) {
            if (from == to || !byId.containsKey(from) || !byId.containsKey(to)) return
            val list = map.getOrPut(from) { mutableListOf() }
            if (list.none { it.toId == to && it.kind == kind }) {
                list.add(KinshipStep(from, to, kind))
            }
        }

        for (m in members) {
            if (m.fatherId.isNotBlank() && byId.containsKey(m.fatherId)) {
                addEdge(m.id, m.fatherId, StepKind.FATHER)
                addEdge(m.fatherId, m.id, if (m.gender == "F") StepKind.DAUGHTER else StepKind.SON)
            }
            if (m.motherId.isNotBlank() && byId.containsKey(m.motherId)) {
                addEdge(m.id, m.motherId, StepKind.MOTHER)
                addEdge(m.motherId, m.id, if (m.gender == "F") StepKind.DAUGHTER else StepKind.SON)
            }
            for (spId in m.spouseIds) {
                if (byId.containsKey(spId)) {
                    addEdge(m.id, spId, StepKind.SPOUSE)
                    addEdge(spId, m.id, StepKind.SPOUSE)
                }
            }
        }
        return map
    }

    private fun solve(
        fromId: String,
        toId: String,
        byId: Map<String, FamilyMember>,
        adj: Map<String, List<KinshipStep>>
    ): KinshipResult? {
        if (fromId == toId) {
            return KinshipResult(
                fromId = fromId,
                toId = toId,
                shortEn = "Me",
                shortHi = "स्वयं",
                titleEn = "Self",
                titleHi = "स्वयं",
                descriptionEn = "Viewing family lineage from your perspective",
                descriptionHi = "परिवार वृक्ष का वर्तमान दृष्टिकोण",
                isBlood = true,
                side = LineageSide.NONE,
                commonAncestorId = null,
                pathIds = listOf(fromId),
                steps = emptyList()
            )
        }

        // BFS shortest path (prioritizing blood links slightly by visiting parents/children before spouses)
        val visited = mutableSetOf(fromId)
        val queue = ArrayDeque<List<KinshipStep>>()
        queue.add(emptyList())

        var foundSteps: List<KinshipStep>? = null
        while (queue.isNotEmpty()) {
            val path = queue.removeFirst()
            val curr = if (path.isEmpty()) fromId else path.last().toId
            val neighbors = (adj[curr] ?: emptyList()).sortedBy {
                if (it.kind == StepKind.SPOUSE) 1 else 0
            }
            for (step in neighbors) {
                if (step.toId in visited) continue
                val nextPath = path + step
                if (step.toId == toId) {
                    foundSteps = nextPath
                    queue.clear()
                    break
                }
                visited.add(step.toId)
                queue.add(nextPath)
            }
        }

        val steps = foundSteps ?: return null
        val pathIds = listOf(fromId) + steps.map { it.toId }
        val target = byId[toId] ?: return null
        val isMale = target.gender == "M"
        val signature = steps.joinToString("-") {
            when (it.kind) {
                StepKind.FATHER -> "F"
                StepKind.MOTHER -> "M"
                StepKind.SON -> "S"
                StepKind.DAUGHTER -> "D"
                StepKind.SPOUSE -> "P"
            }
        }

        val isBlood = steps.none { it.kind == StepKind.SPOUSE }
        val side = when (steps.firstOrNull()?.kind) {
            StepKind.FATHER -> LineageSide.PATERNAL
            StepKind.MOTHER -> LineageSide.MATERNAL
            else -> LineageSide.NONE
        }

        // Detect highest ancestor in path (peak where UP transitions to DOWN)
        var commonAncestorId: String? = null
        for (i in 0 until steps.size - 1) {
            val up = steps[i].kind == StepKind.FATHER || steps[i].kind == StepKind.MOTHER
            val down = steps[i + 1].kind == StepKind.SON || steps[i + 1].kind == StepKind.DAUGHTER
            if (up && down) {
                commonAncestorId = steps[i].toId
                break
            }
        }

        val (shortEn, shortHi, titleEn, titleHi, descEn, descHi) = resolveSignature(
            sig = signature,
            isMale = isMale,
            steps = steps,
            byId = byId
        )

        return KinshipResult(
            fromId = fromId,
            toId = toId,
            shortEn = shortEn,
            shortHi = shortHi,
            titleEn = titleEn,
            titleHi = titleHi,
            descriptionEn = descEn,
            descriptionHi = descHi,
            isBlood = isBlood,
            side = side,
            commonAncestorId = commonAncestorId,
            pathIds = pathIds,
            steps = steps
        )
    }

    private data class KinshipMeta(
        val shortEn: String,
        val shortHi: String,
        val titleEn: String,
        val titleHi: String,
        val descEn: String,
        val descHi: String
    )

    private fun resolveSignature(
        sig: String,
        isMale: Boolean,
        steps: List<KinshipStep>,
        byId: Map<String, FamilyMember>
    ): KinshipMeta {
        return when (sig) {
            // Immediate family
            "F" -> KinshipMeta("Papa", "पिताजी", "Father (Papa)", "पिताजी", "Your father", "आपके पिताजी")
            "M" -> KinshipMeta("Mummy", "माताजी", "Mother (Mummy)", "माताजी", "Your mother", "आपकी माताजी")
            "S" -> KinshipMeta("Son", "पुत्र", "Son (Beta)", "पुत्र (बेटा)", "Your son", "आपका पुत्र")
            "D" -> KinshipMeta("Daughter", "पुत्री", "Daughter (Beti)", "पुत्री (बेटी)", "Your daughter", "आपकी पुत्री")
            "P" -> if (isMale) {
                KinshipMeta("Husband", "पति", "Husband (Pati)", "पति", "Your husband", "आपके पति")
            } else {
                KinshipMeta("Wife", "पत्नी", "Wife (Patni)", "पत्नी", "Your wife", "आपकी पत्नी")
            }

            // Siblings
            "F-S", "M-S" -> KinshipMeta("Brother", "भाई", "Brother (Bhai)", "भाई", "Your brother", "आपका भाई")
            "F-D", "M-D" -> KinshipMeta("Sister", "बहन", "Sister (Behen)", "बहन", "Your sister", "आपकी बहन")

            // Siblings' Spouses
            "F-S-P", "M-S-P" -> KinshipMeta("Bhabhi", "भाभीजी", "Sister-in-law (Bhabhi)", "भाभीजी", "Brother's wife", "भाई की पत्नी")
            "F-D-P", "M-D-P" -> KinshipMeta("Jija Ji", "जीजाजी", "Brother-in-law (Jija Ji)", "जीजाजी", "Sister's husband", "बहन के पति")

            // Grandparents
            "F-F" -> KinshipMeta("Dada Ji", "दादाजी", "Paternal Grandfather (Dada Ji)", "दादाजी", "Father's father", "पिता के पिता")
            "F-M" -> KinshipMeta("Dadi Ji", "दादीजी", "Paternal Grandmother (Dadi Ji)", "दादीजी", "Father's mother", "पिता की माता")
            "M-F" -> KinshipMeta("Nana Ji", "नानाजी", "Maternal Grandfather (Nana Ji)", "नानाजी", "Mother's father", "माता के पिता")
            "M-M" -> KinshipMeta("Nani Ji", "नानीजी", "Maternal Grandmother (Nani Ji)", "नानीजी", "Mother's mother", "माता की माता")

            // Great-Grandparents
            "F-F-F", "F-M-F" -> KinshipMeta("Pardada", "परदादाजी", "Paternal Great-Grandfather (Pardada)", "परदादाजी", "Grandfather's father", "दादाजी के पिता")
            "F-F-M", "F-M-M" -> KinshipMeta("Pardadi", "परदादीजी", "Paternal Great-Grandmother (Pardadi)", "परदादीजी", "Grandfather's mother", "दादाजी की माता")
            "M-F-F", "M-M-F" -> KinshipMeta("Parnana", "परनानाजी", "Maternal Great-Grandfather (Parnana)", "परनानाजी", "Maternal grandfather's father", "नानाजी के पिता")
            "M-F-M", "M-M-M" -> KinshipMeta("Parnani", "परनानीजी", "Maternal Great-Grandmother (Parnani)", "परनानीजी", "Maternal grandfather's mother", "नानाजी की माता")

            // Paternal Uncles & Aunts (Chacha/Tau, Chachi/Tai, Bua, Fufa)
            "F-F-S", "F-M-S" -> KinshipMeta("Chacha / Tau", "चाचा / ताऊजी", "Paternal Uncle (Chacha / Tau)", "चाचा / ताऊजी", "Father's brother", "पिता के भाई")
            "F-F-S-P", "F-M-S-P" -> KinshipMeta("Chachi / Tai", "चाची / ताईजी", "Paternal Aunt (Chachi / Tai)", "चाची / ताईजी", "Father's brother's wife", "चाचा / ताऊजी की पत्नी")
            "F-F-D", "F-M-D" -> KinshipMeta("Bua Ji", "बुआजी", "Paternal Aunt (Bua Ji)", "बुआजी", "Father's sister", "पिता की बहन")
            "F-F-D-P", "F-M-D-P" -> KinshipMeta("Fufa Ji", "फुफाजी", "Paternal Uncle (Fufa Ji)", "फुफाजी", "Father's sister's husband", "बुआजी के पति")

            // Maternal Uncles & Aunts (Mama, Mami, Mausi, Mausa)
            "M-F-S", "M-M-S" -> KinshipMeta("Mama Ji", "मामाजी", "Maternal Uncle (Mama Ji)", "मामाजी", "Mother's brother", "माता के भाई")
            "M-F-S-P", "M-M-S-P" -> KinshipMeta("Mami Ji", "मामीजी", "Maternal Aunt (Mami Ji)", "मामीजी", "Mother's brother's wife", "मामाजी की पत्नी")
            "M-F-D", "M-M-D" -> KinshipMeta("Mausi Ji", "मौसीजी", "Maternal Aunt (Mausi Ji)", "मौसीजी", "Mother's sister", "माता की बहन")
            "M-F-D-P", "M-M-D-P" -> KinshipMeta("Mausa Ji", "मौसाजी", "Maternal Uncle (Mausa Ji)", "मौसाजी", "Mother's sister's husband", "मौसीजी के पति")

            // Cousins (Chachera, Fufera, Mamera, Mausera)
            "F-F-S-S", "F-M-S-S" -> KinshipMeta("Cousin Bro", "चचेरा भाई", "Paternal Cousin (Chachera Bhai)", "चचेरा भाई", "Father's brother's son", "चाचा / ताऊजी का पुत्र")
            "F-F-S-D", "F-M-S-D" -> KinshipMeta("Cousin Sis", "चचेरी बहन", "Paternal Cousin (Chacheri Behen)", "चचेरी बहन", "Father's brother's daughter", "चाचा / ताऊजी की पुत्री")
            "F-F-D-S", "F-M-D-S" -> KinshipMeta("Cousin Bro", "फुफेरा भाई", "Paternal Cousin (Fufera Bhai)", "फुफेरा भाई", "Father's sister's son", "बुआजी का पुत्र")
            "F-F-D-D", "F-M-D-D" -> KinshipMeta("Cousin Sis", "फुफेरी बहन", "Paternal Cousin (Fuferi Behen)", "फुफेरी बहन", "Father's sister's daughter", "बुआजी की पुत्री")
            "M-F-S-S", "M-M-S-S" -> KinshipMeta("Cousin Bro", "ममेरा भाई", "Maternal Cousin (Mamera Bhai)", "ममेरा भाई", "Mother's brother's son", "मामाजी का पुत्र")
            "M-F-S-D", "M-M-S-D" -> KinshipMeta("Cousin Sis", "ममेरी बहन", "Maternal Cousin (Mameri Behen)", "ममेरी बहन", "Mother's brother's daughter", "मामाजी की पुत्री")
            "M-F-D-S", "M-M-D-S" -> KinshipMeta("Cousin Bro", "मौसेरा भाई", "Maternal Cousin (Mausera Bhai)", "मौसेरा भाई", "Mother's sister's son", "मौसीजी का पुत्र")
            "M-F-D-D", "M-M-D-D" -> KinshipMeta("Cousin Sis", "मौसेरी बहन", "Maternal Cousin (Mauseri Behen)", "मौसेरी बहन", "Mother's sister's daughter", "मौसीजी की पुत्री")

            // Grandchildren
            "S-S" -> KinshipMeta("Pota", "पोता", "Grandson (Pota)", "पोता", "Son's son", "पुत्र का पुत्र")
            "S-D" -> KinshipMeta("Poti", "पोती", "Granddaughter (Poti)", "पोती", "Son's daughter", "पुत्र की पुत्री")
            "D-S" -> KinshipMeta("Nati", "नाती", "Grandson (Nati / Dhevta)", "नाती (धेवता)", "Daughter's son", "पुत्री का पुत्र")
            "D-D" -> KinshipMeta("Natini", "नातिन", "Granddaughter (Natini)", "नातिन", "Daughter's daughter", "पुत्री की पुत्री")

            // Nephews & Nieces
            "F-S-S", "M-S-S" -> KinshipMeta("Bhatija", "भतीजा", "Nephew (Bhatija)", "भतीजा", "Brother's son", "भाई का पुत्र")
            "F-S-D", "M-S-D" -> KinshipMeta("Bhatiji", "भतीजी", "Niece (Bhatiji)", "भतीजी", "Brother's daughter", "भाई की पुत्री")
            "F-D-S", "M-D-S" -> KinshipMeta("Bhanja", "भांजा", "Nephew (Bhanja)", "भांजा", "Sister's son", "बहन का पुत्र")
            "F-D-D", "M-D-D" -> KinshipMeta("Bhanji", "भांजी", "Niece (Bhanji)", "भांजी", "Sister's daughter", "बहन की पुत्री")

            // In-Laws
            "P-F" -> KinshipMeta("Sasur Ji", "ससुरजी", "Father-in-law (Sasur Ji)", "ससुरजी", "Spouse's father", "जीवनसाथी के पिता")
            "P-M" -> KinshipMeta("Saas Ji", "सासूमाँ", "Mother-in-law (Saas Ji)", "सासूमाँ", "Spouse's mother", "जीवनसाथी की माता")
            "S-P" -> KinshipMeta("Bahu", "बहू", "Daughter-in-law (Bahu)", "बहू", "Son's wife", "पुत्र की पत्नी")
            "D-P" -> KinshipMeta("Damad", "दामाद", "Son-in-law (Damad)", "दामाद", "Daughter's husband", "पुत्री के पति")
            "P-F-S", "P-M-S" -> {
                val spouseIsMale = byId[steps.first().toId]?.gender == "M"
                if (spouseIsMale) {
                    KinshipMeta("Devar / Jeth", "देवर / जेठ", "Brother-in-law (Devar / Jeth)", "देवर / जेठ", "Husband's brother", "पति के भाई")
                } else {
                    KinshipMeta("Sala", "साला", "Brother-in-law (Sala)", "साला", "Wife's brother", "पत्नी के भाई")
                }
            }
            "P-F-D", "P-M-D" -> {
                val spouseIsMale = byId[steps.first().toId]?.gender == "M"
                if (spouseIsMale) {
                    KinshipMeta("Nanad", "ननद", "Sister-in-law (Nanad)", "ननद", "Husband's sister", "पति की बहन")
                } else {
                    KinshipMeta("Sali", "साली", "Sister-in-law (Sali)", "साली", "Wife's sister", "पत्नी की बहन")
                }
            }
            "P-F-S-P", "P-M-S-P" -> {
                val spouseIsMale = byId[steps.first().toId]?.gender == "M"
                if (spouseIsMale) {
                    KinshipMeta("Devrani / Jethani", "देवरानी / जेठानी", "Co-Sister (Devrani / Jethani)", "देवरानी / जेठानी", "Husband's brother's wife", "देवर / जेठ की पत्नी")
                } else {
                    KinshipMeta("Salhaj", "सलहज", "Sister-in-law (Salhaj)", "सलहज", "Wife's brother's wife", "साले की पत्नी")
                }
            }
            "P-F-D-P", "P-M-D-P" -> {
                val spouseIsMale = byId[steps.first().toId]?.gender == "M"
                if (spouseIsMale) {
                    KinshipMeta("Nandoi", "ननदोई", "Brother-in-law (Nandoi)", "ननदोई", "Husband's sister's husband", "ननद के पति")
                } else {
                    KinshipMeta("Sadhu Ji", "साढ़ूजी", "Co-Brother (Sadhu Ji)", "साढ़ूजी", "Wife's sister's husband", "साली के पति")
                }
            }

            // Fallback descriptive generator for deeper extended paths
            else -> {
                val ups = steps.count { it.kind == StepKind.FATHER || it.kind == StepKind.MOTHER }
                val downs = steps.count { it.kind == StepKind.SON || it.kind == StepKind.DAUGHTER }
                val hasSpouse = steps.any { it.kind == StepKind.SPOUSE }
                val stepDescEn = steps.joinToString(" → ") { stepWord(it.kind, AppLanguage.EN) }
                val stepDescHi = steps.joinToString(" → ") { stepWord(it.kind, AppLanguage.HI) }
                val titleEn = when {
                    hasSpouse && ups == 0 && downs == 0 -> "Extended In-Law"
                    ups > downs -> if (isMale) "Elder Relative (Gen +${ups - downs})" else "Elder Relative (Gen +${ups - downs})"
                    downs > ups -> "Younger Relative (Gen -${downs - ups})"
                    else -> if (hasSpouse) "Extended In-Law Relative" else "Extended Cousin"
                }
                val titleHi = when {
                    hasSpouse -> "विस्तारित वैवाहिक रिश्तेदार"
                    ups > downs -> "वरिष्ठ पीढ़ी के रिश्तेदार"
                    downs > ups -> "कनिष्ठ पीढ़ी के रिश्तेदार"
                    else -> "विस्तारित परिवार सदस्य"
                }
                KinshipMeta(
                    shortEn = if (hasSpouse) "In-Law" else "Relative",
                    shortHi = if (hasSpouse) "ससुराल पक्ष" else "रिश्तेदार",
                    titleEn = titleEn,
                    titleHi = titleHi,
                    descEn = stepDescEn,
                    descHi = stepDescHi
                )
            }
        }
    }

    fun stepWord(kind: StepKind, lang: AppLanguage): String = when (kind) {
        StepKind.FATHER -> if (lang == AppLanguage.HI) "पिता" else "Father"
        StepKind.MOTHER -> if (lang == AppLanguage.HI) "माता" else "Mother"
        StepKind.SON -> if (lang == AppLanguage.HI) "पुत्र" else "Son"
        StepKind.DAUGHTER -> if (lang == AppLanguage.HI) "पुत्री" else "Daughter"
        StepKind.SPOUSE -> if (lang == AppLanguage.HI) "जीवनसाथी" else "Spouse"
    }
}

data class DirectRelatives(
    val parents: List<FamilyMember> = emptyList(),
    val spouses: List<FamilyMember> = emptyList(),
    val children: List<FamilyMember> = emptyList(),
    val siblings: List<FamilyMember> = emptyList()
)
