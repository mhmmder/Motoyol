package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class CloudMotoProfile(
    val userId: String = "",
    val displayName: String = "MotoYol Kullanıcısı",
    val preferredRole: String = UserRole.PASSENGER.storageKey,
    val totalTrips: Int = 0,
    val driverTrips: Int = 0,
    val driverEarningsTry: Int = 0,
    val walletBalanceTry: Int = 450,
    val ratingAvg: Double = 4.9,
    val vehicleModel: String = "Yamaha NMAX 155",
    val vehiclePlate: String = "34 MY 482",
    val defaultPayment: String = PaymentMethod.CARD.storageKey,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudTripRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = UserRole.PASSENGER.storageKey,
    val tier: String = RideTier.MOTO_TAG.storageKey,
    val status: String = TripStatus.COMPLETED.storageKey,
    val pickupName: String = "",
    val dropoffName: String = "",
    val distanceKm: Double = 1.2,
    val durationMin: Int = 5,
    val fareTry: Int = 0,
    val tipTry: Int = 0,
    val paymentMethod: String = PaymentMethod.CARD.storageKey,
    val partnerName: String = "",
    val plate: String = "",
    val vehicleModel: String = "",
    val rating: Int = 5,
    val createdAt: Timestamp? = null,
) {
    fun toDomain(): TripRecord = TripRecord(
        id = id,
        role = UserRole.fromKey(role),
        tier = RideTier.fromKey(tier),
        status = TripStatus.fromKey(status),
        pickupName = pickupName,
        dropoffName = dropoffName,
        distanceKm = distanceKm,
        durationMin = durationMin,
        fareTry = fareTry,
        tipTry = tipTry,
        paymentMethod = PaymentMethod.fromKey(paymentMethod),
        partnerName = partnerName,
        plate = plate,
        vehicleModel = vehicleModel,
        rating = rating,
        timestampMs = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class CloudSavedPlace(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val districtId: String = "kadikoy",
    val addressNote: String = "",
    val kind: String = PlaceKind.FAVORITE.storageKey,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toDomain(): SavedPlace = SavedPlace(
        id = id,
        label = label,
        districtId = districtId,
        addressNote = addressNote,
        kind = PlaceKind.fromKey(kind),
    )
}
