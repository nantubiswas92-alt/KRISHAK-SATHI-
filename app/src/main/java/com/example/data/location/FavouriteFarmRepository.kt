package com.example.data.location

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.remote.ForumOperationType
import com.example.data.remote.handleForumFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

private const val FAV_FARM_TAG = "FavouriteFarmRepo"
private const val ADMIN_LOC_SCOPE = "india"

/**
 * Cloud + offline-merged repository for:
 * - Hierarchical administrativeLocations/{scopeId}/{states,districts,blocks,villages}
 * - Private user favouriteFarms under users/{userId}/favouriteFarms/{farmId}
 */
class FavouriteFarmRepository(private val context: Context) {

    private val db: FirebaseFirestore by lazy {
        val dbId = context.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }

    private fun requireSignedInUid(): String {
        return Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")
    }

    private fun Throwable.findFirestoreException(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    suspend fun getStates(): List<AdminLocationState> {
        val local = AdministrativeLocationCatalog.states
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) return local
        val path = "administrativeLocations/$ADMIN_LOC_SCOPE/states"
        return try {
            val snap = db.collection("administrativeLocations")
                .document(ADMIN_LOC_SCOPE)
                .collection("states")
                .get()
                .await()
            val remote = snap.documents.mapNotNull { it.toObject(AdminLocationState::class.java) }
                .filter { it.code.isNotBlank() && it.name.isNotBlank() }
            if (remote.isEmpty()) local else (remote + local).distinctBy { it.code }.sortedBy { it.name }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleForumFirestoreError(e, ForumOperationType.LIST, path)
            local
        }
    }

    suspend fun getDistricts(stateCode: String): List<AdminLocationDistrict> {
        val local = AdministrativeLocationCatalog.districtsForState(stateCode)
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank() || stateCode.isBlank()) return local
        val path = "administrativeLocations/$ADMIN_LOC_SCOPE/districts"
        return try {
            val snap = db.collection("administrativeLocations")
                .document(ADMIN_LOC_SCOPE)
                .collection("districts")
                .whereEqualTo("stateCode", stateCode)
                .get()
                .await()
            val remote = snap.documents.mapNotNull { it.toObject(AdminLocationDistrict::class.java) }
                .filter { it.code.isNotBlank() && it.name.isNotBlank() }
            if (remote.isEmpty()) local else (remote + local).distinctBy { it.code }.sortedBy { it.name }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleForumFirestoreError(e, ForumOperationType.LIST, path)
            local
        }
    }

    suspend fun getBlocks(districtCode: String): List<AdminLocationBlock> {
        val local = AdministrativeLocationCatalog.blocksForDistrict(districtCode)
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank() || districtCode.isBlank()) return local
        val path = "administrativeLocations/$ADMIN_LOC_SCOPE/blocks"
        return try {
            val snap = db.collection("administrativeLocations")
                .document(ADMIN_LOC_SCOPE)
                .collection("blocks")
                .whereEqualTo("districtCode", districtCode)
                .get()
                .await()
            val remote = snap.documents.mapNotNull { it.toObject(AdminLocationBlock::class.java) }
                .filter { it.code.isNotBlank() && it.name.isNotBlank() }
            if (remote.isEmpty()) local else (remote + local).distinctBy { it.code }.sortedBy { it.name }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleForumFirestoreError(e, ForumOperationType.LIST, path)
            local
        }
    }

    suspend fun getVillages(blockCode: String): List<AdminLocationVillage> {
        val local = AdministrativeLocationCatalog.villagesForBlock(blockCode)
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank() || blockCode.isBlank()) return local
        val path = "administrativeLocations/$ADMIN_LOC_SCOPE/villages"
        return try {
            val snap = db.collection("administrativeLocations")
                .document(ADMIN_LOC_SCOPE)
                .collection("villages")
                .whereEqualTo("blockCode", blockCode)
                .get()
                .await()
            val remote = snap.documents.mapNotNull { it.toObject(AdminLocationVillage::class.java) }
                .filter { it.code.isNotBlank() && it.name.isNotBlank() }
            if (remote.isEmpty()) local else (remote + local).distinctBy { it.code }.sortedBy { it.name }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleForumFirestoreError(e, ForumOperationType.LIST, path)
            local
        }
    }

    fun observeFavouriteFarms(userId: String): Flow<List<FavouriteFarm>> {
        val authUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (userId.isBlank() || authUid.isNullOrBlank() || authUid != userId) {
            return flowOf(emptyList())
        }
        val path = "users/$userId/favouriteFarms"
        return db.collection("users")
            .document(userId)
            .collection("favouriteFarms")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        FavouriteFarm::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { error ->
                val fsErr = error.findFirestoreException()
                if (fsErr == null && error is CancellationException) throw error
                handleForumFirestoreError(error, ForumOperationType.LIST, path)
                Log.w(FAV_FARM_TAG, "Favourite farms listener error: ${fsErr?.code ?: error.message}")
                emit(emptyList())
            }
    }

    suspend fun saveFavouriteFarm(farm: FavouriteFarm): Result<FavouriteFarm> {
        val cleanName = farm.farmName.trim()
        if (cleanName.isEmpty() || cleanName.length > 100) {
            return Result.failure(IllegalArgumentException("Farm name must be 1 to 100 characters."))
        }
        if (farm.latitude !in -90.0..90.0 || farm.longitude !in -180.0..180.0) {
            return Result.failure(IllegalArgumentException("GPS coordinates out of range."))
        }

        val uid = try {
            requireSignedInUid()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val existingId = farm.id.takeIf { it.isNotBlank() && it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) }
        val isUpdate = existingId != null
        val docId = existingId ?: "farm_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$uid/favouriteFarms/$docId"

        return try {
            val docRef = db.collection("users")
                .document(uid)
                .collection("favouriteFarms")
                .document(docId)
            if (isUpdate) {
                docRef.update(farm.copy(farmName = cleanName).toUpdateMap()).await()
            } else {
                docRef.set(farm.copy(farmName = cleanName).toCreateMap()).await()
            }
            Result.success(farm.copy(id = docId, farmName = cleanName))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleForumFirestoreError(
                e,
                if (isUpdate) ForumOperationType.UPDATE else ForumOperationType.CREATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun deleteFavouriteFarm(farmId: String): Result<Unit> {
        if (farmId.isBlank()) return Result.success(Unit)
        val uid = try {
            requireSignedInUid()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/favouriteFarms/$farmId"
        return try {
            db.collection("users")
                .document(uid)
                .collection("favouriteFarms")
                .document(farmId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleForumFirestoreError(e, ForumOperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
