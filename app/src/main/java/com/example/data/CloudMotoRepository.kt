package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudMotoRepository(
    private val db: FirebaseFirestore,
) {
    private fun requireUserId(): String {
        val uid = Firebase.auth.currentUser?.uid
        require(!uid.isNullOrBlank()) { "Kullanıcı oturumu açık değil." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun tripsCol(uid: String) = userDoc(uid).collection("trips")
    private fun placesCol(uid: String) = userDoc(uid).collection("savedPlaces")

    fun observeProfile(userId: String): Flow<CloudMotoProfile?> {
        require(userId.isNotBlank()) { "UID boş olamaz." }
        return userDoc(userId).snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(CloudMotoProfile::class.java, ServerTimestampBehavior.ESTIMATE)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.GET, "users/$userId")
                throw e
            }
    }

    fun observeTrips(userId: String): Flow<List<TripRecord>> {
        require(userId.isNotBlank()) { "UID boş olamaz." }
        return tripsCol(userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(CloudTripRecord::class.java, ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, "users/$userId/trips")
                throw e
            }
    }

    fun observeSavedPlaces(userId: String): Flow<List<SavedPlace>> {
        require(userId.isNotBlank()) { "UID boş olamaz." }
        return placesCol(userId)
            .limit(12)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(CloudSavedPlace::class.java, ServerTimestampBehavior.ESTIMATE)?.toDomain()
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, "users/$userId/savedPlaces")
                throw e
            }
    }

    suspend fun ensureProfileExists(
        displayName: String?,
        initialLocal: MotoProfile,
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val ref = userDoc(uid)
        val snap = ref.get().await()
        if (!snap.exists()) {
            val cleanName = (displayName?.takeIf { it.isNotBlank() } ?: initialLocal.displayName).take(60)
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "displayName" to cleanName.ifBlank { "MotoYol Kullanıcısı" },
                "preferredRole" to initialLocal.preferredRole.storageKey,
                "totalTrips" to initialLocal.totalTrips.coerceIn(0, 1_000_000),
                "driverTrips" to initialLocal.driverTrips.coerceIn(0, 1_000_000),
                "driverEarningsTry" to initialLocal.driverEarningsTry.coerceIn(0, 100_000_000),
                "walletBalanceTry" to initialLocal.walletBalanceTry.coerceIn(0, 1_000_000),
                "ratingAvg" to initialLocal.ratingAvg.coerceIn(1.0, 5.0),
                "vehicleModel" to initialLocal.vehicleModel.take(60),
                "vehiclePlate" to initialLocal.vehiclePlate.take(20),
                "defaultPayment" to initialLocal.defaultPayment.storageKey,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            initialLocal.savedPlaces.take(6).forEach { p ->
                savePlace(p)
            }
        }
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "users")
    }

    suspend fun updateProfileFields(fields: Map<String, Any>): Result<Unit> = runCatching {
        val uid = requireUserId()
        val safeFields = fields.toMutableMap().apply {
            put("updatedAt", FieldValue.serverTimestamp())
        }
        userDoc(uid).update(safeFields).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "users")
    }

    suspend fun recordTrip(trip: TripRecord): Result<Unit> = runCatching {
        val uid = requireUserId()
        val docId = trip.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100).ifBlank { "trip_${System.currentTimeMillis()}" }
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "role" to trip.role.storageKey,
            "tier" to trip.tier.storageKey,
            "status" to trip.status.storageKey,
            "pickupName" to trip.pickupName.take(80).ifBlank { "Kadıköy" },
            "dropoffName" to trip.dropoffName.take(80).ifBlank { "Beşiktaş" },
            "distanceKm" to trip.distanceKm.coerceIn(0.1, 500.0),
            "durationMin" to trip.durationMin.coerceIn(1, 600),
            "fareTry" to trip.fareTry.coerceIn(0, 100_000),
            "tipTry" to trip.tipTry.coerceIn(0, 10_000),
            "paymentMethod" to trip.paymentMethod.storageKey,
            "partnerName" to trip.partnerName.take(60).ifBlank { "MotoYol Sürücüsü" },
            "plate" to trip.plate.take(20).ifBlank { "34 MY 482" },
            "vehicleModel" to trip.vehicleModel.take(60).ifBlank { "Yamaha NMAX 155" },
            "rating" to trip.rating.coerceIn(0, 5),
            "createdAt" to FieldValue.serverTimestamp(),
        )
        tripsCol(uid).document(docId).set(payload).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "users/trips")
    }

    suspend fun savePlace(place: SavedPlace): Result<Unit> = runCatching {
        val uid = requireUserId()
        val docId = place.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100).ifBlank { "place_${System.currentTimeMillis()}" }
        val ref = placesCol(uid).document(docId)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "label" to place.label.take(30).ifBlank { "Favori" },
                    "districtId" to place.districtId.take(40).ifBlank { "kadikoy" },
                    "addressNote" to place.addressNote.take(120),
                    "kind" to place.kind.storageKey,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "label" to place.label.take(30).ifBlank { "Favori" },
                    "districtId" to place.districtId.take(40).ifBlank { "kadikoy" },
                    "addressNote" to place.addressNote.take(120),
                    "kind" to place.kind.storageKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "users/savedPlaces")
    }

    suspend fun deletePlace(placeId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val docId = placeId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        placesCol(uid).document(docId).delete().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "users/savedPlaces")
    }
}
