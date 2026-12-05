package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String) {
    EN("en"),
    HI("hi");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}

enum class ThemePreference(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemePreference =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SYSTEM
    }
}

enum class TextScalePreference(val key: String) {
    DEFAULT("default"),
    LARGE("large"),
    XLARGE("xlarge");

    companion object {
        fun fromKey(key: String?): TextScalePreference =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DEFAULT
    }
}

enum class RelativeLinkType {
    PARENT,
    SPOUSE,
    CHILD,
    SIBLING
}

enum class AppTab {
    TREE,
    KINSHIP,
    TREES,
    SETTINGS
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class FamilyTree(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val title: String = "",
    val titleHi: String = "",
    val visibility: String = "private",
    val defaultLang: String = "en",
    val rootViewerMemberId: String = "",
    val memberCount: Long = 0L,
    val editorUids: List<String> = emptyList(),
    val viewerUids: List<String> = emptyList(),
    val accessUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayTitle(lang: AppLanguage): String =
        if (lang == AppLanguage.HI && titleHi.isNotBlank()) titleHi else title

    fun canEdit(uid: String): Boolean = ownerUid == uid || editorUids.contains(uid)
    fun isOwner(uid: String): Boolean = ownerUid == uid
    fun roleLabel(uid: String, lang: AppLanguage): String = when {
        ownerUid == uid -> if (lang == AppLanguage.HI) "स्वामी" else "Owner"
        editorUids.contains(uid) -> if (lang == AppLanguage.HI) "संपादक" else "Editor"
        else -> if (lang == AppLanguage.HI) "दर्शक" else "Viewer"
    }
}

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val treeId: String = "",
    val ownerUid: String = "",
    val accessUids: List<String> = emptyList(),
    val editorUids: List<String> = emptyList(),
    val name: String = "",
    val nameHi: String = "",
    val gender: String = "M",
    val deceased: Boolean = false,
    val birthDate: String = "",
    val anniversaryDate: String = "",
    val city: String = "",
    val note: String = "",
    val photoBase64: String = "",
    val fatherId: String = "",
    val motherId: String = "",
    val spouseIds: List<String> = emptyList(),
    val subTreeLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayName(lang: AppLanguage): String =
        if (lang == AppLanguage.HI && nameHi.isNotBlank()) nameHi else name

    fun secondaryName(lang: AppLanguage): String =
        if (lang == AppLanguage.HI) name else nameHi

    fun initials(lang: AppLanguage): String {
        val text = displayName(lang).trim()
        if (text.isEmpty()) return "?"
        val parts = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        return if (parts.size >= 2) {
            "${parts.first().first()}${parts.last().first()}".uppercase()
        } else {
            text.take(2).uppercase()
        }
    }

    fun birthYear(): String? {
        val trimmed = birthDate.trim()
        if (trimmed.length >= 4 && trimmed.take(4).all { it.isDigit() }) {
            return trimmed.take(4)
        }
        return null
    }
}

@Keep
@IgnoreExtraProperties
data class TreeSharingConfig(
    @DocumentId val id: String = "",
    val treeId: String = "",
    val ownerUid: String = "",
    val shareCode: String = "",
    val shareRole: String = "viewer",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShareCodeLookup(
    @DocumentId val id: String = "",
    val code: String = "",
    val treeId: String = "",
    val treeTitle: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val grantedRole: String = "viewer",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JoinRequest(
    @DocumentId val id: String = "",
    val treeId: String = "",
    val ownerUid: String = "",
    val requesterUid: String = "",
    val requesterName: String = "",
    val note: String = "",
    val requestedRole: String = "viewer",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
