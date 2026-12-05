package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.DemoFamilyTreeProvider
import com.example.domain.FamilyMember
import com.example.domain.FamilyTree
import com.example.domain.JoinRequest
import com.example.domain.RelativeLinkType
import com.example.domain.ShareCodeLookup
import com.example.domain.TreeSharingConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.UUID

class FamilyTreeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun requireUserName(): String =
        auth.currentUser?.displayName?.trim()?.take(80)?.ifBlank { null }
            ?: auth.currentUser?.email?.substringBefore("@")?.take(80)?.ifBlank { null }
            ?: "Family Member"

    private fun cleanDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private fun generateRandomShareCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(8) {
            repeat(8) { append(chars[random.nextInt(chars.length)]) }
        }
    }

    // --- REALTIME SNAPSHOT LISTENERS (strictly scoped to match firestore.rules) ---

    fun observeUserTrees(uid: String): Flow<List<FamilyTree>> = flow {
        require(uid.isNotBlank()) { "Authenticated UID required to observe trees." }
        val path = "trees"
        emitAll(
            db.collection(path)
                .whereArrayContains("accessUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FamilyTree::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMembers(treeId: String, uid: String): Flow<List<FamilyMember>> = flow {
        require(treeId.isNotBlank() && uid.isNotBlank()) { "Valid treeId and uid required." }
        val path = "trees/$treeId/members"
        emitAll(
            db.collection("trees").document(treeId).collection("members")
                .whereArrayContains("accessUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FamilyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSharingConfig(treeId: String, ownerUid: String): Flow<TreeSharingConfig?> = flow {
        require(treeId.isNotBlank() && ownerUid.isNotBlank())
        val path = "trees/$treeId/private/sharing"
        emitAll(
            db.collection("trees").document(treeId).collection("private").document("sharing")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(TreeSharingConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == ownerUid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeJoinRequests(treeId: String, ownerUid: String): Flow<List<JoinRequest>> = flow {
        require(treeId.isNotBlank() && ownerUid.isNotBlank())
        val path = "trees/$treeId/joinRequests"
        emitAll(
            db.collection("trees").document(treeId).collection("joinRequests")
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(JoinRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == ownerUid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- TREE CREATION & DEMO SEEDING ---

    suspend fun cloneDemoTreeToCloud(
        customTitle: String = "Verma Family Tree",
        customTitleHi: String = "वर्मा परिवार वृक्ष"
    ): Result<String> {
        val treeId = cleanDocId("tree")
        val path = "trees/$treeId"
        return try {
            val uid = requireUserId()
            val ownerName = requireUserName()
            val demoMembers = DemoFamilyTreeProvider.createDemoMembers(treeId, uid)
            val batch = db.batch()
            val treeRef = db.collection("trees").document(treeId)

            val treePayload = buildTreeCreateMap(
                ownerUid = uid,
                ownerName = ownerName,
                title = customTitle.trim().take(80).ifBlank { "My Family Tree" },
                titleHi = customTitleHi.trim().take(80),
                rootViewerMemberId = DemoFamilyTreeProvider.DEMO_DEFAULT_VIEWER_ID,
                memberCount = demoMembers.size
            )
            batch.set(treeRef, treePayload)

            for (m in demoMembers) {
                val mRef = treeRef.collection("members").document(m.id)
                batch.set(mRef, buildMemberCreateMap(m, treeId, uid, listOf(uid), emptyList()))
            }

            batch.commit().await()
            Result.success(treeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createBlankTree(
        title: String,
        titleHi: String,
        founderName: String,
        founderNameHi: String,
        founderGender: String
    ): Result<String> {
        val treeId = cleanDocId("tree")
        val path = "trees/$treeId"
        return try {
            val uid = requireUserId()
            val ownerName = requireUserName()
            val safeTitle = title.trim().take(80)
            require(safeTitle.isNotBlank()) { "Tree title cannot be empty." }
            val safeFounder = founderName.trim().take(80).ifBlank { ownerName }
            val founderId = cleanDocId("m")

            val batch = db.batch()
            val treeRef = db.collection("trees").document(treeId)
            batch.set(
                treeRef,
                buildTreeCreateMap(
                    ownerUid = uid,
                    ownerName = ownerName,
                    title = safeTitle,
                    titleHi = titleHi.trim().take(80),
                    rootViewerMemberId = founderId,
                    memberCount = 1
                )
            )
            val founder = FamilyMember(
                id = founderId,
                treeId = treeId,
                ownerUid = uid,
                accessUids = listOf(uid),
                editorUids = emptyList(),
                name = safeFounder,
                nameHi = founderNameHi.trim().take(80),
                gender = if (founderGender == "F") "F" else "M",
                deceased = false,
                subTreeLabel = safeTitle.take(60)
            )
            batch.set(
                treeRef.collection("members").document(founderId),
                buildMemberCreateMap(founder, treeId, uid, listOf(uid), emptyList())
            )
            batch.commit().await()
            Result.success(treeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTreeVisibility(treeId: String, isPublic: Boolean): Result<Unit> {
        val path = "trees/$treeId"
        return try {
            requireUserId()
            db.collection("trees").document(treeId).update(
                mapOf(
                    "visibility" to if (isPublic) "public" else "private",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- MEMBER CRUD & RECIPROCAL RELATIVE LINKING ---

    suspend fun addRelativeAtomic(
        tree: FamilyTree,
        anchorMember: FamilyMember?,
        linkType: RelativeLinkType?,
        draft: FamilyMember
    ): Result<String> {
        val newMemberId = cleanDocId("m")
        val path = "trees/${tree.id}/members/$newMemberId"
        return try {
            val uid = requireUserId()
            require(tree.canEdit(uid)) { "You do not have edit permissions for this tree." }
            val safeName = draft.name.trim().take(80)
            require(safeName.isNotBlank()) { "Member name is required." }

            val batch = db.batch()
            val treeRef = db.collection("trees").document(tree.id)
            val membersCol = treeRef.collection("members")

            var fatherId = draft.fatherId
            var motherId = draft.motherId
            var spouseIds = draft.spouseIds.take(5)

            if (anchorMember != null && linkType != null) {
                when (linkType) {
                    RelativeLinkType.CHILD -> {
                        if (anchorMember.gender == "M") {
                            fatherId = anchorMember.id
                            motherId = anchorMember.spouseIds.firstOrNull() ?: ""
                        } else {
                            motherId = anchorMember.id
                            fatherId = anchorMember.spouseIds.firstOrNull() ?: ""
                        }
                    }
                    RelativeLinkType.SIBLING -> {
                        fatherId = anchorMember.fatherId
                        motherId = anchorMember.motherId
                    }
                    RelativeLinkType.SPOUSE -> {
                        spouseIds = listOf(anchorMember.id)
                        val updatedAnchorSpouses = (anchorMember.spouseIds + newMemberId).distinct().take(5)
                        batch.update(
                            membersCol.document(anchorMember.id),
                            mapOf(
                                "spouseIds" to updatedAnchorSpouses,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    RelativeLinkType.PARENT -> {
                        val isMale = draft.gender == "M"
                        val existingOtherParentId = if (isMale) anchorMember.motherId else anchorMember.fatherId
                        if (existingOtherParentId.isNotBlank()) {
                            spouseIds = listOf(existingOtherParentId)
                            batch.update(
                                membersCol.document(existingOtherParentId),
                                mapOf(
                                    "spouseIds" to FieldValue.arrayUnion(newMemberId),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        val parentField = if (isMale) "fatherId" else "motherId"
                        batch.update(
                            membersCol.document(anchorMember.id),
                            mapOf(
                                parentField to newMemberId,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }

            val finalMember = draft.copy(
                id = newMemberId,
                name = safeName,
                fatherId = fatherId,
                motherId = motherId,
                spouseIds = spouseIds,
                subTreeLabel = draft.subTreeLabel.ifBlank { anchorMember?.subTreeLabel ?: tree.title.take(60) }
            )

            batch.set(
                membersCol.document(newMemberId),
                buildMemberCreateMap(
                    member = finalMember,
                    treeId = tree.id,
                    ownerUid = tree.ownerUid,
                    accessUids = tree.accessUids.ifEmpty { listOf(tree.ownerUid) },
                    editorUids = tree.editorUids
                )
            )
            batch.update(
                treeRef,
                mapOf(
                    "memberCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(newMemberId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMember(treeId: String, member: FamilyMember): Result<Unit> {
        val path = "trees/$treeId/members/${member.id}"
        return try {
            requireUserId()
            require(member.id.isNotBlank()) { "Member ID required." }
            val safeName = member.name.trim().take(80)
            require(safeName.isNotBlank()) { "Member name is required." }

            val updates = mutableMapOf<String, Any>(
                "name" to safeName,
                "nameHi" to member.nameHi.trim().take(80),
                "gender" to if (member.gender == "F") "F" else "M",
                "deceased" to member.deceased,
                "birthDate" to member.birthDate.trim().take(20),
                "anniversaryDate" to member.anniversaryDate.trim().take(20),
                "city" to member.city.trim().take(80),
                "note" to member.note.trim().take(400),
                "photoBase64" to member.photoBase64.take(65000),
                "subTreeLabel" to member.subTreeLabel.trim().take(60),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("trees").document(treeId).collection("members").document(member.id)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemberPhoto(treeId: String, memberId: String, photoBase64: String): Result<Unit> {
        val path = "trees/$treeId/members/$memberId"
        return try {
            requireUserId()
            require(photoBase64.length <= 65000) { "Portrait exceeds maximum allowed size." }
            db.collection("trees").document(treeId).collection("members").document(memberId)
                .update(
                    mapOf(
                        "photoBase64" to photoBase64,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(tree: FamilyTree, memberId: String, allMembers: List<FamilyMember>): Result<Unit> {
        val path = "trees/${tree.id}/members/$memberId"
        return try {
            requireUserId()
            val batch = db.batch()
            val treeRef = db.collection("trees").document(tree.id)
            val membersCol = treeRef.collection("members")

            // Clean up dangling parent/spouse references on remaining members
            for (other in allMembers) {
                if (other.id == memberId) continue
                val patch = mutableMapOf<String, Any>()
                if (other.fatherId == memberId) patch["fatherId"] = ""
                if (other.motherId == memberId) patch["motherId"] = ""
                if (other.spouseIds.contains(memberId)) {
                    patch["spouseIds"] = other.spouseIds.filter { it != memberId }
                }
                if (patch.isNotEmpty()) {
                    patch["updatedAt"] = FieldValue.serverTimestamp()
                    batch.update(membersCol.document(other.id), patch)
                }
            }
            batch.delete(membersCol.document(memberId))
            batch.update(
                treeRef,
                mapOf(
                    "memberCount" to (allMembers.size - 1).coerceAtLeast(0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SHARING CODES & OWNER JOIN REQUEST APPROVALS ---

    suspend fun generateOrRotateShareCode(
        tree: FamilyTree,
        existingConfig: TreeSharingConfig?,
        role: String
    ): Result<String> {
        val safeRole = if (role == "editor") "editor" else "viewer"
        val newCode = generateRandomShareCode()
        val path = "trees/${tree.id}/private/sharing"
        return try {
            val uid = requireUserId()
            require(tree.ownerUid == uid) { "Only the tree owner can manage invite codes." }
            val batch = db.batch()
            val sharingRef = db.collection("trees").document(tree.id)
                .collection("private").document("sharing")

            if (existingConfig != null && existingConfig.shareCode.isNotBlank()) {
                // Deactivate or remove previous code lookup
                batch.delete(db.collection("shareCodes").document(existingConfig.shareCode))
                batch.update(
                    sharingRef,
                    mapOf(
                        "shareCode" to newCode,
                        "shareRole" to safeRole,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    sharingRef,
                    mapOf(
                        "treeId" to tree.id,
                        "ownerUid" to uid,
                        "shareCode" to newCode,
                        "shareRole" to safeRole,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                db.collection("shareCodes").document(newCode),
                mapOf(
                    "code" to newCode,
                    "treeId" to tree.id,
                    "treeTitle" to tree.title.take(80),
                    "ownerUid" to uid,
                    "ownerName" to tree.ownerName.ifBlank { requireUserName() }.take(80),
                    "grantedRole" to safeRole,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(newCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateShareRole(tree: FamilyTree, config: TreeSharingConfig, newRole: String): Result<Unit> {
        val safeRole = if (newRole == "editor") "editor" else "viewer"
        val path = "trees/${tree.id}/private/sharing"
        return try {
            val uid = requireUserId()
            require(tree.ownerUid == uid)
            val batch = db.batch()
            batch.update(
                db.collection("trees").document(tree.id).collection("private").document("sharing"),
                mapOf(
                    "shareRole" to safeRole,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("shareCodes").document(config.shareCode),
                mapOf(
                    "grantedRole" to safeRole,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun lookupShareCode(rawInput: String): Result<ShareCodeLookup?> {
        val code = rawInput.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (code.length !in 6..12) {
            return Result.failure(IllegalArgumentException("Enter a valid 6–12 character family invite code."))
        }
        val path = "shareCodes/$code"
        return try {
            requireUserId()
            val snap = db.collection("shareCodes").document(code).get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                val lookup = snap.toObject(ShareCodeLookup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                Result.success(if (lookup?.active == true) lookup else null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun submitJoinRequest(lookup: ShareCodeLookup, note: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "trees/${lookup.treeId}/joinRequests/$uid"
        return try {
            if (lookup.ownerUid == uid) {
                return Result.failure(IllegalStateException("You already own this family tree."))
            }
            val payload = mutableMapOf<String, Any>(
                "treeId" to lookup.treeId,
                "ownerUid" to lookup.ownerUid,
                "requesterUid" to uid,
                "requesterName" to requireUserName(),
                "requestedRole" to if (lookup.grantedRole == "editor") "editor" else "viewer",
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val trimmedNote = note.trim().take(200)
            if (trimmedNote.isNotEmpty()) {
                payload["note"] = trimmedNote
            }
            db.collection("trees").document(lookup.treeId)
                .collection("joinRequests").document(uid)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveJoinRequest(
        tree: FamilyTree,
        request: JoinRequest,
        approve: Boolean,
        approvedRole: String,
        treeMembers: List<FamilyMember>
    ): Result<Unit> {
        val path = "trees/${tree.id}/joinRequests/${request.requesterUid}"
        return try {
            val uid = requireUserId()
            require(tree.ownerUid == uid) { "Only the tree owner can approve or decline join requests." }
            val safeRole = if (approvedRole == "editor") "editor" else "viewer"
            val batch = db.batch()
            val treeRef = db.collection("trees").document(tree.id)
            val reqRef = treeRef.collection("joinRequests").document(request.requesterUid)

            batch.update(
                reqRef,
                mapOf(
                    "status" to if (approve) "approved" else "declined",
                    "requestedRole" to safeRole,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (approve) {
                val newAccess = (tree.accessUids + request.requesterUid).distinct().take(150)
                val newEditors = if (safeRole == "editor") {
                    (tree.editorUids + request.requesterUid).distinct().take(50)
                } else {
                    tree.editorUids.filter { it != request.requesterUid }
                }
                val newViewers = if (safeRole == "viewer") {
                    (tree.viewerUids + request.requesterUid).distinct().take(100)
                } else {
                    tree.viewerUids.filter { it != request.requesterUid }
                }

                batch.update(
                    treeRef,
                    mapOf(
                        "accessUids" to newAccess,
                        "editorUids" to newEditors,
                        "viewerUids" to newViewers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                // Sync denormalized accessUids / editorUids on all members of this tree
                for (m in treeMembers) {
                    batch.update(
                        treeRef.collection("members").document(m.id),
                        mapOf(
                            "accessUids" to newAccess,
                            "editorUids" to newEditors,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PAYLOAD BUILDERS (strictly matching firestore.rules; no @DocumentId 'id', no nulls) ---

    private fun buildTreeCreateMap(
        ownerUid: String,
        ownerName: String,
        title: String,
        titleHi: String,
        rootViewerMemberId: String,
        memberCount: Int
    ): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "ownerUid" to ownerUid,
            "ownerName" to ownerName.take(80),
            "title" to title.take(80),
            "titleHi" to titleHi.takeIf { it.isNotBlank() }?.take(80),
            "visibility" to "private",
            "defaultLang" to "en",
            "rootViewerMemberId" to rootViewerMemberId.takeIf { it.isNotBlank() }?.take(128),
            "memberCount" to memberCount,
            "editorUids" to emptyList<String>(),
            "viewerUids" to emptyList<String>(),
            "accessUids" to listOf(ownerUid),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun buildMemberCreateMap(
        member: FamilyMember,
        treeId: String,
        ownerUid: String,
        accessUids: List<String>,
        editorUids: List<String>
    ): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "treeId" to treeId,
            "ownerUid" to ownerUid,
            "accessUids" to accessUids,
            "editorUids" to editorUids,
            "name" to member.name.trim().take(80),
            "nameHi" to member.nameHi.trim().takeIf { it.isNotBlank() }?.take(80),
            "gender" to if (member.gender == "F") "F" else "M",
            "deceased" to member.deceased,
            "birthDate" to member.birthDate.trim().takeIf { it.isNotBlank() }?.take(20),
            "anniversaryDate" to member.anniversaryDate.trim().takeIf { it.isNotBlank() }?.take(20),
            "city" to member.city.trim().takeIf { it.isNotBlank() }?.take(80),
            "note" to member.note.trim().takeIf { it.isNotBlank() }?.take(400),
            "photoBase64" to member.photoBase64.takeIf { it.isNotBlank() }?.take(65000),
            "fatherId" to member.fatherId.trim().takeIf { it.isNotBlank() }?.take(128),
            "motherId" to member.motherId.trim().takeIf { it.isNotBlank() }?.take(128),
            "spouseIds" to member.spouseIds.take(5),
            "subTreeLabel" to member.subTreeLabel.trim().takeIf { it.isNotBlank() }?.take(60),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}
