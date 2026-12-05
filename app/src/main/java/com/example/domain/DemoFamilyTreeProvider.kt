package com.example.domain

/**
 * Rich 4-generation Indian starter family tree (Verma & Sharma Parivar)
 * demonstrating paternal & maternal lineages, in-law branches, late elders,
 * milestones, and authentic Hindi/English kinship terminology.
 */
object DemoFamilyTreeProvider {

    const val DEMO_TREE_ID = "demo_verma_parivar"
    const val DEMO_DEFAULT_VIEWER_ID = "m_arjun"

    fun createDemoTree(ownerUid: String, ownerName: String): FamilyTree = FamilyTree(
        id = DEMO_TREE_ID,
        ownerUid = ownerUid,
        ownerName = ownerName.ifBlank { "Family Historian" },
        title = "Verma Parivar (Demo)",
        titleHi = "वर्मा परिवार (डेमो)",
        visibility = "private",
        defaultLang = "en",
        rootViewerMemberId = DEMO_DEFAULT_VIEWER_ID,
        memberCount = 18L,
        editorUids = emptyList(),
        viewerUids = emptyList(),
        accessUids = listOf(ownerUid)
    )

    fun createDemoMembers(treeId: String, ownerUid: String): List<FamilyMember> {
        val access = listOf(ownerUid)
        fun m(
            id: String,
            name: String,
            nameHi: String,
            gender: String,
            deceased: Boolean = false,
            birthDate: String = "",
            anniversaryDate: String = "",
            city: String = "",
            note: String = "",
            fatherId: String = "",
            motherId: String = "",
            spouseIds: List<String> = emptyList(),
            subTreeLabel: String = "Main Lineage"
        ) = FamilyMember(
            id = id,
            treeId = treeId,
            ownerUid = ownerUid,
            accessUids = access,
            editorUids = emptyList(),
            name = name,
            nameHi = nameHi,
            gender = gender,
            deceased = deceased,
            birthDate = birthDate,
            anniversaryDate = anniversaryDate,
            city = city,
            note = note,
            fatherId = fatherId,
            motherId = motherId,
            spouseIds = spouseIds,
            subTreeLabel = subTreeLabel
        )

        return listOf(
            // Generation 1 — Paternal Grandparents (Dada / Dadi)
            m(
                id = "m_harish",
                name = "Harish Chandra Verma",
                nameHi = "हरीश चंद्र वर्मा",
                gender = "M",
                deceased = true,
                birthDate = "1938-03-14",
                anniversaryDate = "1960-05-12",
                city = "Lucknow",
                note = "Retired railway chief engineer and beloved storyteller who planted the courtyard banyan in 1972.",
                spouseIds = listOf("m_savita"),
                subTreeLabel = "Verma Parivar"
            ),
            m(
                id = "m_savita",
                name = "Savita Devi Verma",
                nameHi = "सविता देवी वर्मा",
                gender = "F",
                deceased = false,
                birthDate = "1943-12-18",
                anniversaryDate = "1960-05-12",
                city = "Lucknow",
                note = "Heart of the family kitchen; famous for winter gajar ka halwa and folk songs.",
                spouseIds = listOf("m_harish"),
                subTreeLabel = "Verma Parivar"
            ),

            // Generation 1 — Maternal Grandparents (Nana / Nani)
            m(
                id = "m_raghav",
                name = "Raghavendra Sharma",
                nameHi = "राघवेंद्र शर्मा",
                gender = "M",
                deceased = true,
                birthDate = "1940-07-09",
                anniversaryDate = "1963-11-24",
                city = "Varanasi",
                note = "Sanskrit scholar and school principal in Varanasi.",
                spouseIds = listOf("m_kamla"),
                subTreeLabel = "Sharma (Maternal)"
            ),
            m(
                id = "m_kamla",
                name = "Kamla Sharma",
                nameHi = "कमला शर्मा",
                gender = "F",
                deceased = false,
                birthDate = "1945-01-22",
                anniversaryDate = "1963-11-24",
                city = "Varanasi",
                note = "Passionate classical music lover and avid gardener.",
                spouseIds = listOf("m_raghav"),
                subTreeLabel = "Sharma (Maternal)"
            ),

            // Generation 2 — Parents, Chacha/Chachi, Bua/Fufa, Mama/Mami
            m(
                id = "m_vikram",
                name = "Vikram Verma",
                nameHi = "विक्रम वर्मा",
                gender = "M",
                birthDate = "1965-12-27",
                anniversaryDate = "1991-12-11",
                city = "Lucknow",
                note = "Architect and heritage conservation enthusiast.",
                fatherId = "m_harish",
                motherId = "m_savita",
                spouseIds = listOf("m_sunita"),
                subTreeLabel = "Verma Parivar"
            ),
            m(
                id = "m_sunita",
                name = "Sunita Verma",
                nameHi = "सुनीता वर्मा",
                gender = "F",
                birthDate = "1968-04-06",
                anniversaryDate = "1991-12-11",
                city = "Lucknow",
                note = "Literature professor and keeper of old family photo albums.",
                fatherId = "m_raghav",
                motherId = "m_kamla",
                spouseIds = listOf("m_vikram"),
                subTreeLabel = "Verma Parivar"
            ),
            m(
                id = "m_deepak",
                name = "Deepak Verma",
                nameHi = "दीपक वर्मा",
                gender = "M",
                birthDate = "1969-09-15",
                anniversaryDate = "1995-02-19",
                city = "Jaipur",
                note = "Pediatrician who hosts every Diwali reunion in Jaipur.",
                fatherId = "m_harish",
                motherId = "m_savita",
                spouseIds = listOf("m_rekha"),
                subTreeLabel = "Verma Parivar"
            ),
            m(
                id = "m_rekha",
                name = "Rekha Verma",
                nameHi = "रेखा वर्मा",
                gender = "F",
                birthDate = "1972-01-08",
                anniversaryDate = "1995-02-19",
                city = "Jaipur",
                note = "Textile designer specializing in Jaipur hand-block prints.",
                spouseIds = listOf("m_deepak"),
                subTreeLabel = "Verma Parivar"
            ),
            m(
                id = "m_kavita",
                name = "Kavita Tiwari",
                nameHi = "कविता तिवारी",
                gender = "F",
                birthDate = "1963-11-04",
                anniversaryDate = "1986-04-28",
                city = "New Delhi",
                note = "Eldest daughter of Harish & Savita; classical sitar player.",
                fatherId = "m_harish",
                motherId = "m_savita",
                spouseIds = listOf("m_suresh"),
                subTreeLabel = "Tiwari (In-Laws)"
            ),
            m(
                id = "m_suresh",
                name = "Suresh Tiwari",
                nameHi = "सुरेश तिवारी",
                gender = "M",
                birthDate = "1961-06-21",
                anniversaryDate = "1986-04-28",
                city = "New Delhi",
                note = "Civil servant and avid chess mentor to all nephews and nieces.",
                spouseIds = listOf("m_kavita"),
                subTreeLabel = "Tiwari (In-Laws)"
            ),
            m(
                id = "m_rajesh",
                name = "Rajesh Sharma",
                nameHi = "राजेश शर्मा",
                gender = "M",
                birthDate = "1971-08-30",
                anniversaryDate = "1998-11-18",
                city = "Varanasi",
                note = "Runs the family publishing house in Varanasi.",
                fatherId = "m_raghav",
                motherId = "m_kamla",
                spouseIds = listOf("m_pooja"),
                subTreeLabel = "Sharma (Maternal)"
            ),
            m(
                id = "m_pooja",
                name = "Pooja Sharma",
                nameHi = "पूजा शर्मा",
                gender = "F",
                birthDate = "1974-12-14",
                anniversaryDate = "1998-11-18",
                city = "Varanasi",
                note = "Watercolor artist and music teacher.",
                spouseIds = listOf("m_rajesh"),
                subTreeLabel = "Sharma (Maternal)"
            ),

            // Generation 3 — Arjun (Default Viewer), Wife Meera, Sister Ananya, Jija Rohan, Cousins
            m(
                id = "m_arjun",
                name = "Arjun Verma",
                nameHi = "अर्जुन वर्मा",
                gender = "M",
                birthDate = "1995-12-09",
                anniversaryDate = "2022-02-14",
                city = "Bengaluru",
                note = "Software designer building the digital VanshVriksha family archive.",
                fatherId = "m_vikram",
                motherId = "m_sunita",
                spouseIds = listOf("m_meera"),
                subTreeLabel = "Verma Parivar"
            ),
            m(
                id = "m_meera",
                name = "Meera Verma",
                nameHi = "मीरा वर्मा",
                gender = "F",
                birthDate = "1996-05-19",
                anniversaryDate = "2022-02-14",
                city = "Bengaluru",
                note = "Product researcher and amateur photographer documenting family gatherings.",
                spouseIds = listOf("m_arjun"),
                subTreeLabel = "Verma Parivar"
            ),
            m(
                id = "m_ananya",
                name = "Ananya Verma",
                nameHi = "अनन्या वर्मा",
                gender = "F",
                birthDate = "1998-10-12",
                city = "Pune",
                note = "Environmental urban planner and marathon runner.",
                fatherId = "m_vikram",
                motherId = "m_sunita",
                subTreeLabel = "Verma Parivar"
            ),
            m(
                id = "m_kabir",
                name = "Kabir Verma",
                nameHi = "कबीर वर्मा",
                gender = "M",
                birthDate = "1997-07-03",
                city = "Jaipur",
                note = "Wildlife photographer traveling across Rajasthan.",
                fatherId = "m_deepak",
                motherId = "m_rekha",
                subTreeLabel = "Verma Parivar"
            ),
            m(
                id = "m_diya",
                name = "Diya Sharma",
                nameHi = "दीया शर्मा",
                gender = "F",
                birthDate = "2001-01-16",
                city = "Varanasi",
                note = "Medical student and Kathak dancer.",
                fatherId = "m_rajesh",
                motherId = "m_pooja",
                subTreeLabel = "Sharma (Maternal)"
            ),

            // Generation 4 — Youngest Generation (Aarav)
            m(
                id = "m_aarav",
                name = "Aarav Verma",
                nameHi = "आरव वर्मा",
                gender = "M",
                birthDate = "2024-12-21",
                city = "Bengaluru",
                note = "The newest sprout on the Verma banyan tree!",
                fatherId = "m_arjun",
                motherId = "m_meera",
                subTreeLabel = "Verma Parivar"
            )
        )
    }
}
