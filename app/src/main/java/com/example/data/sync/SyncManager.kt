package com.example.data.sync

import android.util.Log
import com.example.data.local.ExpenseEntity
import com.example.data.local.HisabDao
import com.example.data.model.PaymentMode
import com.example.util.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.SecureRandom

data class SyncSummary(
    val pushedCount: Int,
    val pulledCount: Int,
    val syncedAt: Long
)

/**
 * Handles 2-phone Family Cloud Sync using Firestore:
 * - families/{familyId}
 * - families/{familyId}/members/{uid}
 * - families/{familyId}/expenses/{expenseId}
 *
 * Sync invariants:
 * - Every expense document contains `id` (matching expenseId / syncId) and `updatedAt` (Long millis).
 * - Never performs hard deletes (Firestore rules enforce `allow delete: if false`); uses soft delete (`isDeleted: true`).
 * - Resolves conflicts with latest `updatedAt` winning.
 */
class SyncManager(
    private val dao: HisabDao,
    private val firestore: FirebaseFirestore = Firebase.firestore
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")
    }

    suspend fun createFamily(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val uid = requireUserId()
            val user = auth.currentUser
            val familyId = generateFamilyCode()
            val now = System.currentTimeMillis()

            val familyRef = firestore.collection("families").document(familyId)
            val memberRef = familyRef.collection("members").document(uid)

            val familyData = mapOf(
                "id" to familyId,
                "ownerUid" to uid,
                "createdAt" to now,
                "updatedAt" to now
            )
            val memberData = mapOf(
                "uid" to uid,
                "email" to (user?.email ?: ""),
                "displayName" to (user?.displayName ?: ""),
                "role" to "owner",
                "joinedAt" to now
            )

            val batch = firestore.batch()
            batch.set(familyRef, familyData)
            batch.set(memberRef, memberData)
            batch.commit().await()

            Result.success(familyId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("SyncManager", "createFamily failed", e)
            Result.failure(e)
        }
    }

    suspend fun joinFamily(rawFamilyId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val uid = requireUserId()
            val user = auth.currentUser
            val familyId = rawFamilyId.trim().uppercase()

            if (!familyId.matches(Regex("[A-Z0-9_-]{4,40}"))) {
                return@withContext Result.failure(
                    IllegalArgumentException("Enter a valid Family ID (4–40 letters, numbers, - or _).")
                )
            }

            val familyRef = firestore.collection("families").document(familyId)
            val memberRef = familyRef.collection("members").document(uid)

            val memberData = mapOf(
                "uid" to uid,
                "email" to (user?.email ?: ""),
                "displayName" to (user?.displayName ?: ""),
                "role" to "member",
                "joinedAt" to System.currentTimeMillis()
            )

            // Write membership first so member-gated read rules succeed, then verify family doc exists.
            memberRef.set(memberData, SetOptions.merge()).await()
            val familySnap = try {
                familyRef.get().await()
            } catch (readErr: Exception) {
                Log.w("SyncManager", "Could not verify family doc after join: ${readErr.message}")
                null
            }

            if (familySnap != null && !familySnap.exists()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Family ID \"$familyId\" was not found.")
                )
            }

            Result.success(familyId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("SyncManager", "joinFamily failed", e)
            Result.failure(e)
        }
    }

    suspend fun syncNow(rawFamilyId: String): Result<SyncSummary> = withContext(Dispatchers.IO) {
        try {
            val uid = requireUserId()
            val familyId = rawFamilyId.trim().uppercase()
            if (familyId.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Create or join a family before syncing.")
                )
            }

            val expensesCol = firestore
                .collection("families")
                .document(familyId)
                .collection("expenses")

            // 1. Load local (including soft-deleted rows) and remote docs
            val localExpenses = dao.getAllExpensesIncludingDeleted()
            val localBySyncId = localExpenses.associateBy { it.syncId }

            val remoteSnapshot = expensesCol.get().await()
            val remoteBySyncId = remoteSnapshot.documents.associateBy { it.id }

            val allSyncIds = localBySyncId.keys + remoteBySyncId.keys

            val toPush = mutableListOf<ExpenseEntity>()
            val toApplyLocally = mutableListOf<ExpenseEntity>()

            // 2. Merge by updatedAt (latest wins)
            for (syncId in allSyncIds) {
                val local = localBySyncId[syncId]
                val remoteDoc = remoteBySyncId[syncId]

                when {
                    local != null && remoteDoc == null -> {
                        toPush.add(local)
                    }

                    local == null && remoteDoc != null -> {
                        parseRemoteExpense(syncId, remoteDoc.data)?.let { remote ->
                            toApplyLocally.add(remote)
                        }
                    }

                    local != null && remoteDoc != null -> {
                        val remoteUpdatedAt = (remoteDoc.get("updatedAt") as? Number)?.toLong() ?: 0L
                        when {
                            local.updatedAt > remoteUpdatedAt -> toPush.add(local)
                            remoteUpdatedAt > local.updatedAt -> {
                                parseRemoteExpense(syncId, remoteDoc.data, existingLocalId = local.id)?.let { remote ->
                                    toApplyLocally.add(remote)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Push local winners to Firestore in chunks <= 400 (limit is 500 per batch)
            toPush.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { expense ->
                    val docRef = expensesCol.document(expense.syncId)
                    batch.set(docRef, expense.toFirestoreMap(uid), SetOptions.merge())
                }
                batch.commit().await()
            }

            // 4. Apply remote winners to local SQLite
            if (toApplyLocally.isNotEmpty()) {
                dao.upsertSyncedExpenses(toApplyLocally)
            }

            Result.success(
                SyncSummary(
                    pushedCount = toPush.size,
                    pulledCount = toApplyLocally.size,
                    syncedAt = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("SyncManager", "syncNow failed", e)
            Result.failure(e)
        }
    }

    private fun ExpenseEntity.toFirestoreMap(uid: String): Map<String, Any> = mapOf(
        "id" to syncId,
        "amount" to amount,
        "categoryId" to categoryId,
        "paymentMode" to paymentMode,
        "dateIso" to dateIso,
        "note" to note,
        "createdAt" to createdAt,
        "updatedAt" to updatedAt,
        "isDeleted" to isDeleted,
        "updatedBy" to uid
    )

    private fun parseRemoteExpense(
        syncId: String,
        data: Map<String, Any>?,
        existingLocalId: Long = 0L
    ): ExpenseEntity? {
        if (data == null) return null
        val amount = (data["amount"] as? Number)?.toDouble() ?: return null
        val updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: 0L
        val createdAt = (data["createdAt"] as? Number)?.toLong() ?: updatedAt
        val dateIso = (data["dateIso"] as? String)
            ?.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
            ?: DateUtils.todayIso()
        val categoryId = (data["categoryId"] as? String)?.takeIf { it.isNotBlank() } ?: "misc"
        val paymentMode = (data["paymentMode"] as? String)
            ?.takeIf { PaymentMode.entries.any { mode -> mode.id == it } }
            ?: PaymentMode.UPI.id
        val note = data["note"] as? String ?: ""
        val isDeleted = data["isDeleted"] as? Boolean ?: false

        return ExpenseEntity(
            id = existingLocalId,
            syncId = syncId,
            amount = amount,
            categoryId = categoryId,
            paymentMode = paymentMode,
            dateIso = dateIso,
            note = note,
            createdAt = createdAt,
            updatedAt = updatedAt,
            isDeleted = isDeleted
        )
    }

    private fun generateFamilyCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(8) {
            repeat(8) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
    }
}
