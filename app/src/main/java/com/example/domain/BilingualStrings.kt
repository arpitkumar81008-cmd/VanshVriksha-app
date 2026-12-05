package com.example.domain

/**
 * Complete bilingual English & Hindi copy dictionary for instant zero-reload EN | हिं switching.
 */
object BilingualStrings {
    fun t(lang: AppLanguage, en: String, hi: String): String =
        if (lang == AppLanguage.HI) hi else en

    fun tabTree(lang: AppLanguage) = t(lang, "Tree", "वृक्ष")
    fun tabKinship(lang: AppLanguage) = t(lang, "Kinship", "रिश्ते")
    fun tabTrees(lang: AppLanguage) = t(lang, "Trees", "परिवार")
    fun tabSettings(lang: AppLanguage) = t(lang, "Settings", "सेटिंग्स")

    fun appTagline(lang: AppLanguage) = t(
        lang,
        "Preserve portraits, milestones & authentic Indian kinship across generations.",
        "पीढ़ियों के चित्र, जीवन पड़ाव और पारंपरिक भारतीय रिश्ते संजोकर रखें।"
    )

    fun signInWithGoogle(lang: AppLanguage) = t(lang, "Sign in with Google", "Google से साइन इन करें")
    fun continueAsGuest(lang: AppLanguage) = t(lang, "Continue as Guest", "अतिथि के रूप में देखें")
    fun guestModeLabel(lang: AppLanguage) = t(lang, "Guest Mode", "अतिथि मोड")
    fun guestBadge(lang: AppLanguage) = t(lang, "Guest", "अतिथि")
    fun signInToSave(lang: AppLanguage) = t(lang, "Sign in to Save", "सहेजने हेतु साइन इन")
    fun exitGuestMode(lang: AppLanguage) = t(lang, "Back to Welcome", "स्वागत स्क्रीन पर जाएं")
    fun searchPlaceholder(lang: AppLanguage) = t(lang, "Search family...", "सदस्य खोजें...")
    fun viewingAs(lang: AppLanguage) = t(lang, "Viewing as", "दृष्टिकोण")
    fun reset(lang: AppLanguage) = t(lang, "Reset", "रीसेट")
    fun clear(lang: AppLanguage) = t(lang, "Clear", "हटाएं")
    fun lateBadge(lang: AppLanguage) = t(lang, "LATE", "स्वर्गीय")
    fun genLabel(lang: AppLanguage, gen: Int) = if (lang == AppLanguage.HI) "पीढ़ी $gen" else "Gen $gen"

    fun focusInTree(lang: AppLanguage) = t(lang, "Focus in Tree", "वृक्ष में देखें")
    fun addRelative(lang: AppLanguage) = t(lang, "+ Add Relative", "+ रिश्तेदार जोड़ें")
    fun findRelationTo(lang: AppLanguage) = t(lang, "Find Relation", "रिश्ता खोजें")
    fun editMember(lang: AppLanguage) = t(lang, "Edit", "संपादित करें")
    fun deleteMember(lang: AppLanguage) = t(lang, "Remove Member", "सदस्य हटाएं")
    fun saveChanges(lang: AppLanguage) = t(lang, "Save", "सहेजें")
    fun cancel(lang: AppLanguage) = t(lang, "Cancel", "रद्द करें")

    fun parentTile(lang: AppLanguage) = t(lang, "Parent", "माता-पिता")
    fun spouseTile(lang: AppLanguage) = t(lang, "Spouse", "जीवनसाथी")
    fun childTile(lang: AppLanguage) = t(lang, "Child", "संतान")
    fun siblingTile(lang: AppLanguage) = t(lang, "Sibling", "भाई-बहन")

    fun relationFinderTab(lang: AppLanguage) = t(lang, "Relation Finder", "रिश्ता खोजें")
    fun milestonesTab(lang: AppLanguage) = t(lang, "Milestones", "जन्मदिन व पड़ाव")
    fun highlightOnTree(lang: AppLanguage) = t(lang, "Highlight Path on Tree", "वृक्ष पर रिश्ता पथ दिखाएं")
    fun bloodRelation(lang: AppLanguage) = t(lang, "Blood Relation", "रक्त संबंध")
    fun marriageRelation(lang: AppLanguage) = t(lang, "By Marriage", "वैवाहिक संबंध")
    fun paternalSide(lang: AppLanguage) = t(lang, "Paternal Side", "पितृ पक्ष")
    fun maternalSide(lang: AppLanguage) = t(lang, "Maternal Side", "मातृ पक्ष")
    fun commonAncestor(lang: AppLanguage) = t(lang, "Common Ancestor", "साझा पूर्वज")

    fun myTreesTab(lang: AppLanguage) = t(lang, "My & Shared", "मेरे परिवार")
    fun joinByCodeTab(lang: AppLanguage) = t(lang, "Join by Code", "कोड से जुड़ें")
    fun createTree(lang: AppLanguage) = t(lang, "New Tree", "नया वृक्ष")
    fun cloneDemoTree(lang: AppLanguage) = t(lang, "Save Demo to Cloud", "डेमो क्लाउड में सहेजें")
    fun demoBannerTitle(lang: AppLanguage) = t(lang, "Exploring Demo Family Tree", "डेमो परिवार वृक्ष")
    fun demoBannerSubtitle(lang: AppLanguage) = t(
        lang,
        "Save to your cloud account to edit, add photos & invite family.",
        "संपादित करने, फोटो जोड़ने व परिवार को आमंत्रित करने के लिए क्लाउड में सहेजें।"
    )

    fun shareAndAccess(lang: AppLanguage) = t(lang, "Share & Access", "शेयर और अनुमति")
    fun pendingRequests(lang: AppLanguage) = t(lang, "Pending Requests", "लंबित अनुरोध")
    fun approveViewer(lang: AppLanguage) = t(lang, "Viewer", "दर्शक")
    fun approveEditor(lang: AppLanguage) = t(lang, "Editor", "संपादक")
    fun decline(lang: AppLanguage) = t(lang, "Decline", "अस्वीकार")
    fun shareInvite(lang: AppLanguage) = t(lang, "Share Invite Code", "आमंत्रण कोड शेयर करें")
    fun regenerateCode(lang: AppLanguage) = t(lang, "New Code", "नया कोड")
    fun lookupCode(lang: AppLanguage) = t(lang, "Find Tree", "वृक्ष खोजें")
    fun requestAccess(lang: AppLanguage) = t(lang, "Request Access", "जुड़ने का अनुरोध करें")

    fun quickTip(lang: AppLanguage, step: Int): Pair<String, String> = when (step) {
        0 -> t(lang, "Pinch & Pan Canvas", "ज़ूम और पैन करें") to t(
            lang,
            "Pinch to zoom out into compact portraits or drag to explore generations.",
            "पीढ़ियों को देखने के लिए ज़ूम करें या उंगली से वृक्ष को घुमाएं।"
        )
        1 -> t(lang, "Tap Any Portrait", "किसी भी सदस्य पर टैप करें") to t(
            lang,
            "View bilingual kinship terms, milestones, portraits, or add relatives.",
            "हिंदी-अंग्रेज़ी रिश्ते, जन्मदिन, फोटो देखें या नए सदस्य जोड़ें।"
        )
        else -> t(lang, "Switch Perspective", "दृष्टिकोण बदलें") to t(
            lang,
            "Tap 'Viewing as' to see every relationship calculated from anyone's eyes.",
            "किसी भी सदस्य के अनुसार पूरे परिवार के रिश्ते देखने के लिए 'दृष्टिकोण' बदलें।"
        )
    }
}
