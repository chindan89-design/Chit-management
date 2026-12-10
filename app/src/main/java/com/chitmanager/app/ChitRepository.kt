package com.chitmanager.app

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class Member(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val idProof: String = "",
    val aadhaarImageBase64: String = "",
    val referredBy: String = ""
)

data class ChitGroup(
    val id: String = "",
    val name: String = "",
    val groupCode: String = "Group A",
    val startDate: String = "",
    val chitValue: Double = 0.0,
    val memberCount: Int = 0,
    val durationMonths: Int = 0,
    val commissionPercent: Double = 5.0,
    val memberIds: List<String> = emptyList(),
    val status: String = "ACTIVE"
) {
    val displayTitle: String
        get() {
            val base = if (name.isNotBlank()) name else "₹${chitValue.toInt()} Chit"
            val dateTag = if (startDate.isNotBlank()) " [$startDate]" else ""
            return "$base - $groupCode$dateTag"
        }

    val monthlyInstallment: Double
        get() = if (memberCount > 0) chitValue / memberCount else 0.0
}

data class CollectionEntry(
    val id: String = "",
    val chitId: String = "",
    val chitName: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val monthNo: Int = 1,
    val amount: Double = 0.0,
    val mode: String = "Cash",
    val receiptNo: String = "",
    val date: String = ""
)

data class AuctionEntry(
    val id: String = "",
    val chitId: String = "",
    val chitName: String = "",
    val monthNo: Int = 1,
    val date: String = "",
    val bidAmount: Double = 0.0,
    val commissionAmount: Double = 0.0,
    val dividendPerMember: Double = 0.0,
    val winnerMemberName: String = "",
    val prizeAmount: Double = 0.0
)

class ChitRepository {
    private val db = FirebaseFirestore.getInstance()

    fun getMembersFlow(): Flow<List<Member>> = callbackFlow {
        val reg = db.collection("members").addSnapshotListener { snap, _ ->
            trySend(snap?.toObjects(Member::class.java) ?: emptyList())
        }
        awaitClose { reg.remove() }
    }

    fun addMember(member: Member) {
        val doc = db.collection("members").document()
        doc.set(member.copy(id = doc.id))
    }

    fun updateMember(member: Member) {
        if (member.id.isNotBlank()) {
            db.collection("members").document(member.id).set(member)
        }
    }

    fun deleteMember(memberId: String) {
        if (memberId.isNotBlank()) {
            db.collection("members").document(memberId).delete()
        }
    }

    fun getChitsFlow(): Flow<List<ChitGroup>> = callbackFlow {
        val reg = db.collection("chits").addSnapshotListener { snap, _ ->
            trySend(snap?.toObjects(ChitGroup::class.java) ?: emptyList())
        }
        awaitClose { reg.remove() }
    }

    fun addChitGroup(group: ChitGroup) {
        val doc = db.collection("chits").document()
        doc.set(group.copy(id = doc.id))
    }

    fun assignMemberToChit(chitId: String, memberId: String) {
        db.collection("chits").document(chitId)
            .update("memberIds", FieldValue.arrayUnion(memberId))
    }

    fun removeMemberFromChit(chitId: String, memberId: String) {
        db.collection("chits").document(chitId)
            .update("memberIds", FieldValue.arrayRemove(memberId))
    }

    fun getCollectionsFlow(): Flow<List<CollectionEntry>> = callbackFlow {
        val reg = db.collection("collections").addSnapshotListener { snap, _ ->
            trySend(snap?.toObjects(CollectionEntry::class.java) ?: emptyList())
        }
        awaitClose { reg.remove() }
    }

    fun addCollection(entry: CollectionEntry, onSaved: (CollectionEntry) -> Unit) {
        val doc = db.collection("collections").document()
        val recNo = "REC-${System.currentTimeMillis().toString().takeLast(6)}"
        val savedEntry = entry.copy(id = doc.id, receiptNo = recNo)
        doc.set(savedEntry).addOnSuccessListener { onSaved(savedEntry) }
    }

    fun getAuctionsFlow(): Flow<List<AuctionEntry>> = callbackFlow {
        val reg = db.collection("auctions").addSnapshotListener { snap, _ ->
            trySend(snap?.toObjects(AuctionEntry::class.java) ?: emptyList())
        }
        awaitClose { reg.remove() }
    }

    fun addAuction(entry: AuctionEntry) {
        val doc = db.collection("auctions").document()
        doc.set(entry.copy(id = doc.id))
    }
}
