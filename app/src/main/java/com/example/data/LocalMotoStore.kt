package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LocalMotoStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadProfile(): MotoProfile {
        val places = loadPlaces().ifEmpty { IstanbulCatalog.defaultSavedPlaces() }
        val trips = loadTrips()
        return MotoProfile(
            displayName = prefs.getString(KEY_DISPLAY_NAME, "Misafir Kullanıcı").orEmpty().ifBlank { "Misafir Kullanıcı" },
            preferredRole = UserRole.fromKey(prefs.getString(KEY_ROLE, UserRole.PASSENGER.storageKey)),
            totalTrips = prefs.getInt(KEY_TOTAL_TRIPS, 0).coerceAtLeast(0),
            driverTrips = prefs.getInt(KEY_DRIVER_TRIPS, 0).coerceAtLeast(0),
            driverEarningsTry = prefs.getInt(KEY_DRIVER_EARNINGS, 0).coerceAtLeast(0),
            walletBalanceTry = prefs.getInt(KEY_WALLET, 450).coerceAtLeast(0),
            ratingAvg = prefs.getFloat(KEY_RATING, 4.9f).toDouble().coerceIn(1.0, 5.0),
            vehicleModel = prefs.getString(KEY_VEHICLE_MODEL, "Yamaha NMAX 155").orEmpty().ifBlank { "Yamaha NMAX 155" },
            vehiclePlate = prefs.getString(KEY_VEHICLE_PLATE, "34 MY 482").orEmpty().ifBlank { "34 MY 482" },
            defaultPayment = PaymentMethod.fromKey(prefs.getString(KEY_PAYMENT, PaymentMethod.CARD.storageKey)),
            savedPlaces = places,
            trips = trips,
        )
    }

    fun saveProfile(profile: MotoProfile) {
        prefs.edit()
            .putString(KEY_DISPLAY_NAME, profile.displayName)
            .putString(KEY_ROLE, profile.preferredRole.storageKey)
            .putInt(KEY_TOTAL_TRIPS, profile.totalTrips)
            .putInt(KEY_DRIVER_TRIPS, profile.driverTrips)
            .putInt(KEY_DRIVER_EARNINGS, profile.driverEarningsTry)
            .putInt(KEY_WALLET, profile.walletBalanceTry)
            .putFloat(KEY_RATING, profile.ratingAvg.toFloat())
            .putString(KEY_VEHICLE_MODEL, profile.vehicleModel)
            .putString(KEY_VEHICLE_PLATE, profile.vehiclePlate)
            .putString(KEY_PAYMENT, profile.defaultPayment.storageKey)
            .apply()
        savePlaces(profile.savedPlaces)
        saveTrips(profile.trips)
    }

    private fun savePlaces(places: List<SavedPlace>) {
        val arr = JSONArray()
        places.take(12).forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("label", p.label)
                    put("districtId", p.districtId)
                    put("addressNote", p.addressNote)
                    put("kind", p.kind.storageKey)
                },
            )
        }
        prefs.edit().putString(KEY_PLACES, arr.toString()).apply()
    }

    private fun loadPlaces(): List<SavedPlace> {
        val raw = prefs.getString(KEY_PLACES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        SavedPlace(
                            id = obj.optString("id", "place_$i"),
                            label = obj.optString("label", "Favori"),
                            districtId = obj.optString("districtId", "kadikoy"),
                            addressNote = obj.optString("addressNote", ""),
                            kind = PlaceKind.fromKey(obj.optString("kind", "FAVORITE")),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveTrips(trips: List<TripRecord>) {
        val arr = JSONArray()
        trips.take(40).forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("role", t.role.storageKey)
                    put("tier", t.tier.storageKey)
                    put("status", t.status.storageKey)
                    put("pickupName", t.pickupName)
                    put("dropoffName", t.dropoffName)
                    put("distanceKm", t.distanceKm)
                    put("durationMin", t.durationMin)
                    put("fareTry", t.fareTry)
                    put("tipTry", t.tipTry)
                    put("paymentMethod", t.paymentMethod.storageKey)
                    put("partnerName", t.partnerName)
                    put("plate", t.plate)
                    put("vehicleModel", t.vehicleModel)
                    put("rating", t.rating)
                    put("timestampMs", t.timestampMs)
                },
            )
        }
        prefs.edit().putString(KEY_TRIPS, arr.toString()).apply()
    }

    private fun loadTrips(): List<TripRecord> {
        val raw = prefs.getString(KEY_TRIPS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        TripRecord(
                            id = o.optString("id", "trip_$i"),
                            role = UserRole.fromKey(o.optString("role")),
                            tier = RideTier.fromKey(o.optString("tier")),
                            status = TripStatus.fromKey(o.optString("status")),
                            pickupName = o.optString("pickupName", "Kadıköy"),
                            dropoffName = o.optString("dropoffName", "Beşiktaş"),
                            distanceKm = o.optDouble("distanceKm", 2.0),
                            durationMin = o.optInt("durationMin", 8),
                            fareTry = o.optInt("fareTry", 0),
                            tipTry = o.optInt("tipTry", 0),
                            paymentMethod = PaymentMethod.fromKey(o.optString("paymentMethod")),
                            partnerName = o.optString("partnerName", "MotoYol Sürücüsü"),
                            plate = o.optString("plate", "34 MY 482"),
                            vehicleModel = o.optString("vehicleModel", "Yamaha NMAX 155"),
                            rating = o.optInt("rating", 5),
                            timestampMs = o.optLong("timestampMs", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val PREFS_NAME = "motoyol_demo_prefs"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_ROLE = "preferred_role"
        private const val KEY_TOTAL_TRIPS = "total_trips"
        private const val KEY_DRIVER_TRIPS = "driver_trips"
        private const val KEY_DRIVER_EARNINGS = "driver_earnings"
        private const val KEY_WALLET = "wallet_balance"
        private const val KEY_RATING = "rating_avg"
        private const val KEY_VEHICLE_MODEL = "vehicle_model"
        private const val KEY_VEHICLE_PLATE = "vehicle_plate"
        private const val KEY_PAYMENT = "default_payment"
        private const val KEY_PLACES = "saved_places_json"
        private const val KEY_TRIPS = "trips_json"
    }
}
