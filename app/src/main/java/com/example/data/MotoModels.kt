package com.example.data

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class MainTab {
    MAP,
    TRIPS,
    ACCOUNT,
}

enum class UserRole(val storageKey: String, val label: String) {
    PASSENGER("PASSENGER", "Yolcu"),
    DRIVER("DRIVER", "Sürücü"),
    ;

    companion object {
        fun fromKey(raw: String?): UserRole = entries.firstOrNull { it.storageKey == raw } ?: PASSENGER
    }
}

enum class RideTier(
    val storageKey: String,
    val title: String,
    val subtitle: String,
    val engineSpec: String,
    val baseFareTry: Int,
    val perKmTry: Int,
    val etaBonusMin: Int,
    val badge: String?,
) {
    MOTO_ECO(
        storageKey = "MOTO_ECO",
        title = "Moto Eko",
        subtitle = "Ekonomik şehir içi sürüş",
        engineSpec = "125cc · Kask dahil",
        baseFareTry = 38,
        perKmTry = 12,
        etaBonusMin = 1,
        badge = null,
    ),
    MOTO_TAG(
        storageKey = "MOTO_TAG",
        title = "MotoTAG Hızlı",
        subtitle = "Trafikten sıyrıl, anında var",
        engineSpec = "250cc · Çift kask",
        baseFareTry = 54,
        perKmTry = 15,
        etaBonusMin = 0,
        badge = "En Popüler",
    ),
    MOTO_COURIER(
        storageKey = "MOTO_COURIER",
        title = "Moto Kurye",
        subtitle = "Paket & evrak ekspres",
        engineSpec = "Kutu · 15 dk alım",
        baseFareTry = 46,
        perKmTry = 14,
        etaBonusMin = 2,
        badge = "Paket",
    ),
    ;

    companion object {
        fun fromKey(raw: String?): RideTier = entries.firstOrNull { it.storageKey == raw } ?: MOTO_TAG
    }
}

enum class PaymentMethod(val storageKey: String, val label: String, val shortLabel: String) {
    CARD("CARD", "Kayıtlı Kart •• 4242", "Kart"),
    CASH("CASH", "Nakit Ödeme", "Nakit"),
    WALLET("WALLET", "MotoYol Cüzdan", "Cüzdan"),
    ;

    companion object {
        fun fromKey(raw: String?): PaymentMethod = entries.firstOrNull { it.storageKey == raw } ?: CARD
    }
}

enum class TripStatus(val storageKey: String, val label: String) {
    COMPLETED("COMPLETED", "Tamamlandı"),
    CANCELLED("CANCELLED", "İptal Edildi"),
    ;

    companion object {
        fun fromKey(raw: String?): TripStatus = entries.firstOrNull { it.storageKey == raw } ?: COMPLETED
    }
}

enum class PlaceKind(val storageKey: String, val label: String) {
    HOME("HOME", "Ev"),
    WORK("WORK", "İş"),
    FAVORITE("FAVORITE", "Favori"),
    ;

    companion object {
        fun fromKey(raw: String?): PlaceKind = entries.firstOrNull { it.storageKey == raw } ?: FAVORITE
    }
}

enum class RidePhase {
    IDLE,
    SEARCHING,
    ARRIVING,
    IN_PROGRESS,
    COMPLETED,
}

data class MapDistrict(
    val id: String,
    val name: String,
    val area: String,
    /** Normalized map coordinate on Turkey map canvas (0f..1f) */
    val x: Float,
    val y: Float,
    /** Real WGS84 coordinates */
    val lat: Double,
    val lng: Double,
    /** Geographical region in Türkiye (Marmara, Ege, İç Anadolu, ...) */
    val side: String,
    val plateCode: String = "",
)

data class NearbyDriver(
    val id: String,
    val name: String,
    val vehicleModel: String,
    val plate: String,
    val rating: Double,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val headingDeg: Float,
    val tier: RideTier,
)

data class DriverCandidate(
    val name: String,
    val rating: Double,
    val completedTrips: Int,
    val vehicleModel: String,
    val plate: String,
    val colorName: String,
)

data class IncomingRequest(
    val id: String,
    val passengerName: String,
    val passengerRating: Double,
    val pickup: MapDistrict,
    val dropoff: MapDistrict,
    val tier: RideTier,
    val distanceKm: Double,
    val durationMin: Int,
    val netPayoutTry: Int,
    val secondsLeft: Int,
    val paymentMethod: PaymentMethod,
)

data class ActiveRide(
    val id: String,
    val role: UserRole,
    val phase: RidePhase,
    val pickup: MapDistrict,
    val dropoff: MapDistrict,
    val tier: RideTier,
    val paymentMethod: PaymentMethod,
    val distanceKm: Double,
    val durationMin: Int,
    val fareTry: Int,
    val partnerName: String,
    val partnerRating: Double,
    val partnerTrips: Int,
    val vehicleModel: String,
    val plate: String,
    val pinCode: String,
    val progress: Float = 0f,
    val driverStartX: Float = pickup.x,
    val driverStartY: Float = pickup.y,
    val riderX: Float = pickup.x,
    val riderY: Float = pickup.y,
    val riderHeadingDeg: Float = 0f,
    val selectedRating: Int = 5,
    val selectedTipTry: Int = 0,
    val selectedTags: Set<String> = emptySet(),
    val packageNote: String = "",
)

data class TripRecord(
    val id: String,
    val role: UserRole,
    val tier: RideTier,
    val status: TripStatus,
    val pickupName: String,
    val dropoffName: String,
    val distanceKm: Double,
    val durationMin: Int,
    val fareTry: Int,
    val tipTry: Int,
    val paymentMethod: PaymentMethod,
    val partnerName: String,
    val plate: String,
    val vehicleModel: String,
    val rating: Int,
    val timestampMs: Long,
)

data class SavedPlace(
    val id: String,
    val label: String,
    val districtId: String,
    val addressNote: String,
    val kind: PlaceKind,
)

data class MotoProfile(
    val displayName: String = "Misafir Kullanıcı",
    val preferredRole: UserRole = UserRole.PASSENGER,
    val totalTrips: Int = 0,
    val driverTrips: Int = 0,
    val driverEarningsTry: Int = 0,
    val walletBalanceTry: Int = 450,
    val ratingAvg: Double = 4.9,
    val vehicleModel: String = "KTM Duke 250",
    val vehiclePlate: String = "34 MY 482",
    val defaultPayment: PaymentMethod = PaymentMethod.CARD,
    val savedPlaces: List<SavedPlace> = TurkeyCatalog.defaultSavedPlaces(),
    val trips: List<TripRecord> = emptyList(),
)

/** Real WGS84 -> Normalized Turkey Map Canvas projection */
object TurkeyGeo {
    const val MIN_LNG = 25.0
    const val MAX_LNG = 45.4
    const val MIN_LAT = 34.9
    const val MAX_LAT = 43.1

    fun lngToX(lng: Double): Float = ((lng - MIN_LNG) / (MAX_LNG - MIN_LNG)).toFloat().coerceIn(0.02f, 0.98f)
    fun latToY(lat: Double): Float = ((MAX_LAT - lat) / (MAX_LAT - MIN_LAT)).toFloat().coerceIn(0.04f, 0.96f)
}

object TurkeyCatalog {
    private fun city(
        id: String,
        name: String,
        area: String,
        lat: Double,
        lng: Double,
        region: String,
        plateCode: String,
    ) = MapDistrict(
        id = id,
        name = name,
        area = area,
        x = TurkeyGeo.lngToX(lng),
        y = TurkeyGeo.latToY(lat),
        lat = lat,
        lng = lng,
        side = region,
        plateCode = plateCode,
    )

    val districts: List<MapDistrict> = listOf(
        // Marmara
        city("istanbul", "İstanbul", "Kadıköy · Beşiktaş · Taksim", 41.0082, 28.9784, "Marmara", "34"),
        city("kocaeli", "Kocaeli", "İzmit · Gebze", 40.7654, 29.9408, "Marmara", "41"),
        city("sakarya", "Sakarya", "Adapazarı · Serdivan", 40.7569, 30.3783, "Marmara", "54"),
        city("bursa", "Bursa", "Nilüfer · Osmangazi", 40.1885, 29.0610, "Marmara", "16"),
        city("tekirdag", "Tekirdağ", "Süleymanpaşa · Çorlu", 40.9833, 27.5167, "Marmara", "59"),
        city("edirne", "Edirne", "Selimiye · Merkez", 41.6771, 26.5557, "Marmara", "22"),
        city("canakkale", "Çanakkale", "Kordon · İskele", 40.1553, 26.4142, "Marmara", "17"),
        city("balikesir", "Balıkesir", "Merkez · Edremit", 39.6484, 27.8826, "Marmara", "10"),
        // Ege
        city("izmir", "İzmir", "Konak · Karşıyaka · Bornova", 38.4237, 27.1428, "Ege", "35"),
        city("manisa", "Manisa", "Yunusemre · Şehzadeler", 38.6191, 27.4289, "Ege", "45"),
        city("aydin", "Aydın", "Efeler · Kuşadası", 37.8560, 27.8416, "Ege", "09"),
        city("mugla", "Muğla", "Bodrum · Marmaris · Merkez", 37.2153, 28.3636, "Ege", "48"),
        city("denizli", "Denizli", "Pamukkale · Merkezefendi", 37.7765, 29.0864, "Ege", "20"),
        city("afyon", "Afyonkarahisar", "Merkez · Termal", 38.7507, 30.5567, "Ege", "03"),
        // Akdeniz
        city("antalya", "Antalya", "Muratpaşa · Konyaaltı · Lara", 36.8969, 30.7133, "Akdeniz", "07"),
        city("mersin", "Mersin", "Yenişehir · Mezitli", 36.8121, 34.6415, "Akdeniz", "33"),
        city("adana", "Adana", "Seyhan · Çukurova", 37.0000, 35.3213, "Akdeniz", "01"),
        city("hatay", "Hatay", "Antakya · İskenderun", 36.2023, 36.1613, "Akdeniz", "31"),
        city("isparta", "Isparta", "Merkez · SDÜ", 37.7648, 30.5566, "Akdeniz", "32"),
        // İç Anadolu
        city("ankara", "Ankara", "Çankaya · Kızılay · Batıkent", 39.9334, 32.8597, "İç Anadolu", "06"),
        city("eskisehir", "Eskişehir", "Tepebaşı · Odunpazarı", 39.7767, 30.5206, "İç Anadolu", "26"),
        city("konya", "Konya", "Selçuklu · Meram", 37.8746, 32.4932, "İç Anadolu", "42"),
        city("kayseri", "Kayseri", "Melikgazi · Kocasinan", 38.7312, 35.4787, "İç Anadolu", "38"),
        city("nevsehir", "Nevşehir", "Kapadokya · Ürgüp", 38.6244, 34.7144, "İç Anadolu", "50"),
        city("sivas", "Sivas", "Merkez · İstasyon", 39.7477, 37.0179, "İç Anadolu", "58"),
        // Karadeniz
        city("bolu", "Bolu", "Merkez · Abant", 40.7350, 31.6061, "Karadeniz", "14"),
        city("zonguldak", "Zonguldak", "Merkez · Sahil", 41.4564, 31.7987, "Karadeniz", "67"),
        city("samsun", "Samsun", "Atakum · İlkadım", 41.2867, 36.3300, "Karadeniz", "55"),
        city("ordu", "Ordu", "Altınordu · Sahil", 40.9839, 37.8764, "Karadeniz", "52"),
        city("trabzon", "Trabzon", "Ortahisar · Meydan", 41.0027, 39.7168, "Karadeniz", "61"),
        city("rize", "Rize", "Merkez · Çayeli", 41.0201, 40.5234, "Karadeniz", "53"),
        // Doğu Anadolu
        city("erzurum", "Erzurum", "Yakutiye · Palandöken", 39.9043, 41.2679, "Doğu Anadolu", "25"),
        city("malatya", "Malatya", "Battalgazi · Yeşilyurt", 38.3552, 38.3095, "Doğu Anadolu", "44"),
        city("elazig", "Elazığ", "Merkez · Harput", 38.6810, 39.2264, "Doğu Anadolu", "23"),
        city("van", "Van", "İpekyolu · Edremit", 38.4891, 43.4089, "Doğu Anadolu", "65"),
        city("kars", "Kars", "Merkez · Sarıkamış", 40.6013, 43.0975, "Doğu Anadolu", "36"),
        // Güneydoğu Anadolu
        city("gaziantep", "Gaziantep", "Şehitkamil · Şahinbey", 37.0662, 37.3833, "Güneydoğu", "27"),
        city("sanliurfa", "Şanlıurfa", "Haliliye · Karaköprü", 37.1591, 38.7969, "Güneydoğu", "63"),
        city("diyarbakir", "Diyarbakır", "Kayapınar · Sur", 37.9144, 40.2306, "Güneydoğu", "21"),
        city("mardin", "Mardin", "Artuklu · Eski Mardin", 37.3212, 40.7245, "Güneydoğu", "47"),
    )

    val driverPool: List<DriverCandidate> = listOf(
        DriverCandidate("Kerem Yılmaz", 4.94, 612, "KTM Duke 250", "34 MY 482", "Turuncu/Siyah"),
        DriverCandidate("Burak Kaya", 4.89, 438, "Honda PCX 125", "06 MT 917", "Mat Gri"),
        DriverCandidate("Deniz Arslan", 4.96, 824, "Yamaha MT-25", "35 TAG 305", "Karbon"),
        DriverCandidate("Emre Çelik", 4.87, 305, "Ducati Scrambler", "07 KT 612", "Bakır"),
        DriverCandidate("Mert Aydın", 4.92, 540, "Honda Forza 250", "16 VS 128", "Antrasit"),
        DriverCandidate("Selin Demir", 4.98, 709, "Yamaha NMAX 155", "61 SL 741", "Beyaz"),
    )

    val passengerPool: List<Pair<String, Double>> = listOf(
        "Ayşe T." to 4.95,
        "Can B." to 4.88,
        "Zeynep K." to 4.97,
        "Murat Ö." to 4.82,
        "Elif S." to 4.93,
        "Oğuz D." to 4.90,
    )

    val complimentTags: List<String> = listOf(
        "Kask tertemiz",
        "Çok hızlı",
        "Güvenli sürüş",
        "Güler yüzlü",
    )

    fun districtById(id: String?): MapDistrict =
        districts.firstOrNull { it.id == id } ?: districts.first { it.id == "istanbul" }

    fun nearestDistrict(x: Float, y: Float): MapDistrict =
        districts.minByOrNull { hypot(it.x - x, it.y - y) } ?: districts.first()

    fun nearestDistrictToGps(lat: Double, lng: Double): MapDistrict =
        districts.minByOrNull { haversineKm(lat, lng, it.lat, it.lng) } ?: districtById("istanbul")

    fun distanceKm(from: MapDistrict, to: MapDistrict): Double {
        if (from.id == to.id) return 4.5
        val raw = haversineKm(from.lat, from.lng, to.lat, to.lng)
        val roadFactor = if (raw > 30) 1.22 else 1.28
        return ((raw * roadFactor * 10.0).roundToInt() / 10.0).coerceAtLeast(2.0)
    }

    fun estimateDurationMin(distanceKm: Double, tier: RideTier): Int {
        // City commute vs intercity highway touring motorcycle speed
        val avgSpeedKmh = if (distanceKm > 35.0) {
            when (tier) {
                RideTier.MOTO_TAG -> 88.0
                RideTier.MOTO_COURIER -> 78.0
                RideTier.MOTO_ECO -> 70.0
            }
        } else {
            when (tier) {
                RideTier.MOTO_TAG -> 38.0
                RideTier.MOTO_ECO -> 31.0
                RideTier.MOTO_COURIER -> 33.0
            }
        }
        return max(5, (distanceKm / avgSpeedKmh * 60.0).roundToInt() + tier.etaBonusMin + 2)
    }

    fun estimateFareTry(distanceKm: Double, tier: RideTier, isInterCity: Boolean): Int {
        val raw = if (isInterCity && distanceKm > 35.0) {
            // Intercity touring/express courier tiered rate (lower per-km after 35 km)
            val basePart = tier.baseFareTry + (35.0 * tier.perKmTry)
            val extraKm = (distanceKm - 35.0) * (tier.perKmTry * 0.42)
            basePart + extraKm
        } else {
            tier.baseFareTry + (distanceKm * tier.perKmTry)
        }
        return ((raw / 5.0).roundToInt() * 5).coerceAtLeast(45)
    }

    fun defaultSavedPlaces(): List<SavedPlace> = listOf(
        SavedPlace("home_default", "Ev", "istanbul", "Merkez · İstanbul", PlaceKind.HOME),
        SavedPlace("work_default", "İş", "ankara", "Çankaya · Ankara", PlaceKind.WORK),
    )

    /** Spawns nearby patrol motorcycles dynamically centered around any Turkish city/location! */
    fun spawnNearbyDriversAround(center: MapDistrict): List<NearbyDriver> {
        val offsets = listOf(
            Triple(-0.042f, -0.028f, 0.004f to 0.003f),
            Triple(0.038f, -0.022f, -0.004f to 0.003f),
            Triple(-0.025f, 0.036f, 0.005f to -0.002f),
            Triple(0.046f, 0.032f, -0.003f to -0.004f),
            Triple(0.008f, -0.052f, 0.003f to 0.004f),
            Triple(-0.064f, 0.008f, 0.004f to -0.003f),
            Triple(0.068f, -0.006f, -0.004f to 0.003f),
            Triple(0.014f, 0.056f, -0.003f to -0.004f),
        )
        return offsets.mapIndexed { idx, (dx, dy, vel) ->
            val d = driverPool[idx % driverPool.size]
            val tier = RideTier.entries[idx % RideTier.entries.size]
            val px = (center.x + dx).coerceIn(0.06f, 0.94f)
            val py = (center.y + dy).coerceIn(0.14f, 0.86f)
            val plate = if (center.plateCode.isNotBlank()) {
                "${center.plateCode} MY ${120 + idx * 73}"
            } else d.plate
            NearbyDriver(
                id = "drv_${center.id}_$idx",
                name = d.name,
                vehicleModel = d.vehicleModel,
                plate = plate,
                rating = d.rating,
                x = px,
                y = py,
                vx = vel.first,
                vy = vel.second,
                headingDeg = (atan2(vel.second.toDouble(), vel.first.toDouble()) * 180.0 / Math.PI).toFloat() + 90f,
                tier = tier,
            )
        }
    }

    fun initialNearbyDrivers(): List<NearbyDriver> = spawnNearbyDriversAround(districtById("istanbul"))

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}

/** Temporary compatibility alias so unchanged imports stay concise */
typealias IstanbulCatalog = TurkeyCatalog
