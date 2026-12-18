package com.example.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveRide
import com.example.data.CloudMotoRepository
import com.example.data.IncomingRequest
import com.example.data.IstanbulCatalog
import com.example.data.TurkeyCatalog
import com.example.data.LocalMotoStore
import com.example.data.MainTab
import com.example.data.MapDistrict
import com.example.data.MotoProfile
import com.example.data.NearbyDriver
import com.example.data.PaymentMethod
import com.example.data.PlaceKind
import com.example.data.RidePhase
import com.example.data.RideTier
import com.example.data.SavedPlace
import com.example.data.TripRecord
import com.example.data.TripStatus
import com.example.data.UserRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

data class MotoUiState(
    val activeTab: MainTab = MainTab.MAP,
    val profile: MotoProfile = MotoProfile(),
    val isSignedIn: Boolean = false,
    val displayName: String? = null,
    val pickup: MapDistrict = TurkeyCatalog.districtById("istanbul"),
    val dropoff: MapDistrict = TurkeyCatalog.districtById("kocaeli"),
    val selectedTier: RideTier = RideTier.MOTO_TAG,
    val selectedPayment: PaymentMethod = PaymentMethod.CARD,
    val packageNote: String = "",
    val nearbyDrivers: List<NearbyDriver> = TurkeyCatalog.initialNearbyDrivers(),
    val userGpsLatLng: Pair<Double, Double>? = null,
    val activeRide: ActiveRide? = null,
    // Driver mode state
    val driverOnline: Boolean = false,
    val incomingRequest: IncomingRequest? = null,
    // Modals & sheets
    val showDestinationSheet: Boolean = false,
    val selectingForPickup: Boolean = false,
    val showSafetySheet: Boolean = false,
    val mapPickMode: String? = null, // "PICKUP" | "DROPOFF" | null
    val statusBanner: String? = null,
    val gpsMessage: String? = null,
) {
    val estimatedDistanceKm: Double
        get() = TurkeyCatalog.distanceKm(pickup, dropoff)

    val isCrossBridge: Boolean
        get() = pickup.id != dropoff.id && estimatedDistanceKm > 35.0

    fun fareFor(tier: RideTier): Int =
        TurkeyCatalog.estimateFareTry(estimatedDistanceKm, tier, isCrossBridge)

    fun etaFor(tier: RideTier): Int =
        TurkeyCatalog.estimateDurationMin(estimatedDistanceKm, tier)

    val nearestDriverEtaMin: Int
        get() {
            val minDist = nearbyDrivers.minOfOrNull { hypot(it.x - pickup.x, it.y - pickup.y) } ?: 0.04f
            return (minDist * 85f).toInt().coerceIn(2, 8)
        }
}

class MotoViewModel(
    private val localStore: LocalMotoStore,
    private val repository: CloudMotoRepository?,
    private val currentUserId: String?,
    displayName: String?,
) : ViewModel() {

    private val initialLocal = localStore.loadProfile()
    private val _uiState = MutableStateFlow(
        MotoUiState(
            profile = if (!displayName.isNullOrBlank() && initialLocal.displayName == "Misafir Kullanıcı") {
                initialLocal.copy(displayName = displayName)
            } else {
                initialLocal
            },
            isSignedIn = !currentUserId.isNullOrBlank() && repository != null,
            displayName = displayName,
            selectedPayment = initialLocal.defaultPayment,
        ),
    )
    val uiState: StateFlow<MotoUiState> = _uiState.asStateFlow()

    private var ambientJob: Job? = null
    private var rideJob: Job? = null
    private var dispatchJob: Job? = null
    private var requestCountdownJob: Job? = null
    private var driverCursor = 0

    init {
        startAmbientDriversLoop()
        if (repository != null && !currentUserId.isNullOrBlank()) {
            connectCloudSync(repository, currentUserId, displayName)
        }
    }

    private fun connectCloudSync(
        repo: CloudMotoRepository,
        uid: String,
        displayName: String?,
    ) {
        viewModelScope.launch {
            repo.ensureProfileExists(displayName, initialLocal).onFailure { err ->
                showBanner(err.localizedMessage ?: "Bulut eşitleme başlatılamadı.")
            }
        }
        viewModelScope.launch {
            repo.observeProfile(uid)
                .catch { e ->
                    if (e is CancellationException) throw e
                    showBanner("Profil senkronizasyon hatası.")
                }
                .collect { cloud ->
                    if (cloud != null) {
                        _uiState.update { state ->
                            val merged = state.profile.copy(
                                displayName = cloud.displayName.ifBlank { state.profile.displayName },
                                preferredRole = UserRole.fromKey(cloud.preferredRole),
                                totalTrips = cloud.totalTrips,
                                driverTrips = cloud.driverTrips,
                                driverEarningsTry = cloud.driverEarningsTry,
                                walletBalanceTry = cloud.walletBalanceTry,
                                ratingAvg = cloud.ratingAvg,
                                vehicleModel = cloud.vehicleModel.ifBlank { state.profile.vehicleModel },
                                vehiclePlate = cloud.vehiclePlate.ifBlank { state.profile.vehiclePlate },
                                defaultPayment = PaymentMethod.fromKey(cloud.defaultPayment),
                            )
                            localStore.saveProfile(merged)
                            state.copy(profile = merged, selectedPayment = merged.defaultPayment)
                        }
                    }
                }
        }
        viewModelScope.launch {
            repo.observeTrips(uid)
                .catch { e ->
                    if (e is CancellationException) throw e
                }
                .collect { trips ->
                    _uiState.update { state ->
                        val merged = state.profile.copy(trips = trips)
                        localStore.saveProfile(merged)
                        state.copy(profile = merged)
                    }
                }
        }
        viewModelScope.launch {
            repo.observeSavedPlaces(uid)
                .catch { e ->
                    if (e is CancellationException) throw e
                }
                .collect { places ->
                    if (places.isNotEmpty()) {
                        _uiState.update { state ->
                            val merged = state.profile.copy(savedPlaces = places)
                            localStore.saveProfile(merged)
                            state.copy(profile = merged)
                        }
                    }
                }
        }
    }

    private fun startAmbientDriversLoop() {
        ambientJob?.cancel()
        ambientJob = viewModelScope.launch {
            while (true) {
                delay(140L)
                _uiState.update { state ->
                    val cx = state.pickup.x
                    val cy = state.pickup.y
                    val span = 0.085f
                    val updated = state.nearbyDrivers.map { d ->
                        var nx = d.x + d.vx * 0.16f
                        var ny = d.y + d.vy * 0.16f
                        var vx = d.vx
                        var vy = d.vy
                        val minX = (cx - span).coerceAtLeast(0.05f)
                        val maxX = (cx + span).coerceAtMost(0.95f)
                        val minY = (cy - span).coerceAtLeast(0.14f)
                        val maxY = (cy + span).coerceAtMost(0.86f)
                        if (nx !in minX..maxX) vx = -vx
                        if (ny !in minY..maxY) vy = -vy
                        nx = nx.coerceIn(minX, maxX)
                        ny = ny.coerceIn(minY, maxY)
                        val heading = (atan2(vy.toDouble(), vx.toDouble()) * 180.0 / Math.PI).toFloat() + 90f
                        d.copy(x = nx, y = ny, vx = vx, vy = vy, headingDeg = heading)
                    }
                    state.copy(nearbyDrivers = updated)
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun switchRole(role: UserRole) {
        val currentRide = _uiState.value.activeRide
        if (currentRide != null && currentRide.phase != RidePhase.COMPLETED) {
            showBanner("Aktif yolculuk bitmeden mod değiştirilemez.")
            return
        }
        _uiState.update { state ->
            val updatedProfile = state.profile.copy(preferredRole = role)
            localStore.saveProfile(updatedProfile)
            state.copy(
                profile = updatedProfile,
                activeRide = null,
                driverOnline = if (role == UserRole.PASSENGER) false else state.driverOnline,
                incomingRequest = if (role == UserRole.PASSENGER) null else state.incomingRequest,
            )
        }
        if (role == UserRole.PASSENGER) {
            dispatchJob?.cancel()
            requestCountdownJob?.cancel()
        }
        syncProfileFields(mapOf("preferredRole" to role.storageKey))
    }

    fun openDestinationSheet(forPickup: Boolean = false) {
        _uiState.update {
            it.copy(showDestinationSheet = true, selectingForPickup = forPickup, mapPickMode = null)
        }
    }

    fun closeDestinationSheet() {
        _uiState.update { it.copy(showDestinationSheet = false) }
    }

    fun selectDistrict(district: MapDistrict, asPickup: Boolean) {
        _uiState.update { state ->
            if (asPickup) {
                val nextDropoff = if (state.dropoff.id == district.id) {
                    TurkeyCatalog.districts
                        .filter { it.id != district.id }
                        .minByOrNull { hypot(it.x - district.x, it.y - district.y) }
                        ?: state.dropoff
                } else state.dropoff
                state.copy(
                    pickup = district,
                    dropoff = nextDropoff,
                    nearbyDrivers = TurkeyCatalog.spawnNearbyDriversAround(district),
                    showDestinationSheet = false,
                    mapPickMode = null,
                )
            } else {
                val nextPickup = if (state.pickup.id == district.id) {
                    TurkeyCatalog.districts
                        .filter { it.id != district.id }
                        .minByOrNull { hypot(it.x - district.x, it.y - district.y) }
                        ?: state.pickup
                } else state.pickup
                state.copy(
                    pickup = nextPickup,
                    dropoff = district,
                    showDestinationSheet = false,
                    mapPickMode = null,
                )
            }
        }
    }

    fun onMapTap(normX: Float, normY: Float) {
        val state = _uiState.value
        if (state.activeRide != null && state.activeRide.phase != RidePhase.COMPLETED) return
        val nearest = IstanbulCatalog.nearestDistrict(normX, normY)
        when (state.mapPickMode) {
            "PICKUP" -> {
                selectDistrict(nearest, asPickup = true)
                showBanner("Alış ili: ${nearest.name}")
            }
            "DROPOFF" -> {
                selectDistrict(nearest, asPickup = false)
                showBanner("Varış ili: ${nearest.name}")
            }
            else -> {
                if (nearest.id != state.pickup.id) {
                    selectDistrict(nearest, asPickup = false)
                    showBanner("Varış seçildi: ${nearest.name}")
                }
            }
        }
    }

    fun swapEndpoints() {
        _uiState.update { state ->
            state.copy(pickup = state.dropoff, dropoff = state.pickup)
        }
    }

    fun applySavedPlace(place: SavedPlace) {
        val district = IstanbulCatalog.districtById(place.districtId)
        selectDistrict(district, asPickup = false)
        showBanner("${place.label} seçildi: ${district.name}")
    }

    fun selectTier(tier: RideTier) {
        _uiState.update { it.copy(selectedTier = tier) }
    }

    fun selectPayment(payment: PaymentMethod) {
        _uiState.update { state ->
            val updated = state.profile.copy(defaultPayment = payment)
            localStore.saveProfile(updated)
            state.copy(selectedPayment = payment, profile = updated)
        }
        syncProfileFields(mapOf("defaultPayment" to payment.storageKey))
    }

    fun updatePackageNote(note: String) {
        _uiState.update { it.copy(packageNote = note.take(80)) }
    }

    fun applyGpsCoordinates(lat: Double, lng: Double) {
        val nearest = TurkeyCatalog.nearestDistrictToGps(lat, lng)
        _uiState.update { state ->
            val nextDropoff = TurkeyCatalog.districts
                .filter { it.id != nearest.id }
                .minByOrNull { hypot(it.x - nearest.x, it.y - nearest.y) }
                ?: state.dropoff
            state.copy(
                pickup = nearest,
                dropoff = nextDropoff,
                userGpsLatLng = lat to lng,
                nearbyDrivers = TurkeyCatalog.spawnNearbyDriversAround(nearest),
                gpsMessage = "Konum algılandı: ${nearest.name}",
            )
        }
        showBanner("Bulunduğun konum (${nearest.name}) çevresindeki motorlar yüklendi!")
    }

    fun setGpsNotice(msg: String) {
        _uiState.update { it.copy(gpsMessage = msg) }
        showBanner(msg)
    }

    fun requestRide() {
        val state = _uiState.value
        val fare = state.fareFor(state.selectedTier)
        val dist = state.estimatedDistanceKm
        val eta = state.etaFor(state.selectedTier)
        val cand = IstanbulCatalog.driverPool[driverCursor % IstanbulCatalog.driverPool.size]
        driverCursor++

        // Start approaching driver near pickup
        val nearDriver = state.nearbyDrivers.minByOrNull { hypot(it.x - state.pickup.x, it.y - state.pickup.y) }
        val startX = nearDriver?.x ?: (state.pickup.x + 0.08f).coerceAtMost(0.88f)
        val startY = nearDriver?.y ?: (state.pickup.y - 0.07f).coerceAtLeast(0.14f)
        val pin = (1000 + Random.nextInt(9000)).toString()

        val ride = ActiveRide(
            id = "ride_${System.currentTimeMillis()}",
            role = UserRole.PASSENGER,
            phase = RidePhase.SEARCHING,
            pickup = state.pickup,
            dropoff = state.dropoff,
            tier = state.selectedTier,
            paymentMethod = state.selectedPayment,
            distanceKm = dist,
            durationMin = eta,
            fareTry = fare,
            partnerName = cand.name,
            partnerRating = cand.rating,
            partnerTrips = cand.completedTrips,
            vehicleModel = cand.vehicleModel,
            plate = cand.plate,
            pinCode = pin,
            driverStartX = startX,
            driverStartY = startY,
            riderX = startX,
            riderY = startY,
            packageNote = state.packageNote,
        )

        _uiState.update { it.copy(activeRide = ride, showDestinationSheet = false) }
        runPassengerSimulation()
    }

    private fun runPassengerSimulation() {
        rideJob?.cancel()
        rideJob = viewModelScope.launch {
            delay(2200L)
            // Driver accepts!
            _uiState.update { state ->
                val r = state.activeRide ?: return@update state
                if (r.phase != RidePhase.SEARCHING) return@update state
                state.copy(
                    activeRide = r.copy(phase = RidePhase.ARRIVING, progress = 0f),
                    statusBanner = "${r.partnerName} çağrını kabul etti!",
                )
            }

            // Animate driver arriving to pickup (~6.5s)
            val arriveSteps = 65
            for (step in 1..arriveSteps) {
                delay(100L)
                val p = step.toFloat() / arriveSteps.toFloat()
                _uiState.update { state ->
                    val r = state.activeRide ?: return@update state
                    if (r.phase != RidePhase.ARRIVING) return@update state
                    val nx = lerp(r.driverStartX, r.pickup.x, p)
                    val ny = lerp(r.driverStartY, r.pickup.y, p)
                    val heading = headingDeg(r.riderX, r.riderY, nx, ny, r.riderHeadingDeg)
                    state.copy(activeRide = r.copy(progress = p, riderX = nx, riderY = ny, riderHeadingDeg = heading))
                }
            }

            // Boarding complete -> IN_PROGRESS
            _uiState.update { state ->
                val r = state.activeRide ?: return@update state
                if (r.phase != RidePhase.ARRIVING) return@update state
                state.copy(
                    activeRide = r.copy(phase = RidePhase.IN_PROGRESS, progress = 0f, riderX = r.pickup.x, riderY = r.pickup.y),
                    statusBanner = if (r.tier == RideTier.MOTO_COURIER) "Paket teslim alındı, yolda!" else "Kaskını tak, yolculuk başladı!",
                )
            }

            // Animate route to dropoff (~9s)
            val rideSteps = 90
            for (step in 1..rideSteps) {
                delay(100L)
                val p = step.toFloat() / rideSteps.toFloat()
                _uiState.update { state ->
                    val r = state.activeRide ?: return@update state
                    if (r.phase != RidePhase.IN_PROGRESS) return@update state
                    val (nx, ny) = routePoint(r.pickup, r.dropoff, p)
                    val heading = headingDeg(r.riderX, r.riderY, nx, ny, r.riderHeadingDeg)
                    state.copy(activeRide = r.copy(progress = p, riderX = nx, riderY = ny, riderHeadingDeg = heading))
                }
            }

            // Completed!
            _uiState.update { state ->
                val r = state.activeRide ?: return@update state
                if (r.phase != RidePhase.IN_PROGRESS) return@update state
                state.copy(
                    activeRide = r.copy(phase = RidePhase.COMPLETED, progress = 1f, riderX = r.dropoff.x, riderY = r.dropoff.y),
                    statusBanner = "Varış noktasına ulaştın!",
                )
            }
        }
    }

    fun selectCompletionRating(rating: Int) {
        _uiState.update { state ->
            val r = state.activeRide ?: return@update state
            state.copy(activeRide = r.copy(selectedRating = rating.coerceIn(1, 5)))
        }
    }

    fun selectTip(tipTry: Int) {
        _uiState.update { state ->
            val r = state.activeRide ?: return@update state
            state.copy(activeRide = r.copy(selectedTipTry = if (r.selectedTipTry == tipTry) 0 else tipTry))
        }
    }

    fun toggleComplimentTag(tag: String) {
        _uiState.update { state ->
            val r = state.activeRide ?: return@update state
            val next = if (tag in r.selectedTags) r.selectedTags - tag else r.selectedTags + tag
            state.copy(activeRide = r.copy(selectedTags = next))
        }
    }

    fun finishCompletedRide() {
        val ride = _uiState.value.activeRide ?: return
        val record = TripRecord(
            id = ride.id,
            role = ride.role,
            tier = ride.tier,
            status = TripStatus.COMPLETED,
            pickupName = ride.pickup.name,
            dropoffName = ride.dropoff.name,
            distanceKm = ride.distanceKm,
            durationMin = ride.durationMin,
            fareTry = ride.fareTry,
            tipTry = ride.selectedTipTry,
            paymentMethod = ride.paymentMethod,
            partnerName = ride.partnerName,
            plate = ride.plate,
            vehicleModel = ride.vehicleModel,
            rating = ride.selectedRating,
            timestampMs = System.currentTimeMillis(),
        )
        persistTrip(record)
        _uiState.update { it.copy(activeRide = null, packageNote = "") }
        if (ride.role == UserRole.DRIVER && _uiState.value.driverOnline) {
            scheduleNextIncomingRequest(delayMs = 3500L)
        }
    }

    fun cancelActiveRide() {
        rideJob?.cancel()
        val ride = _uiState.value.activeRide ?: return
        val record = TripRecord(
            id = ride.id,
            role = ride.role,
            tier = ride.tier,
            status = TripStatus.CANCELLED,
            pickupName = ride.pickup.name,
            dropoffName = ride.dropoff.name,
            distanceKm = ride.distanceKm,
            durationMin = ride.durationMin,
            fareTry = 0,
            tipTry = 0,
            paymentMethod = ride.paymentMethod,
            partnerName = ride.partnerName,
            plate = ride.plate,
            vehicleModel = ride.vehicleModel,
            rating = 0,
            timestampMs = System.currentTimeMillis(),
        )
        persistTrip(record)
        _uiState.update { it.copy(activeRide = null, statusBanner = "Yolculuk iptal edildi.") }
        if (ride.role == UserRole.DRIVER && _uiState.value.driverOnline) {
            scheduleNextIncomingRequest(delayMs = 4000L)
        }
    }

    // ---------- DRIVER MODE ----------

    fun toggleDriverOnline() {
        val nextOnline = !_uiState.value.driverOnline
        dispatchJob?.cancel()
        requestCountdownJob?.cancel()
        _uiState.update {
            it.copy(
                driverOnline = nextOnline,
                incomingRequest = null,
                statusBanner = if (nextOnline) "Çevrimiçisin! Çağrılar aranıyor..." else "Çevrimdışı oldun.",
            )
        }
        if (nextOnline) {
            scheduleNextIncomingRequest(delayMs = 1800L)
        }
    }

    private fun scheduleNextIncomingRequest(delayMs: Long) {
        dispatchJob?.cancel()
        dispatchJob = viewModelScope.launch {
            delay(delayMs)
            val state = _uiState.value
            if (!state.driverOnline || state.activeRide != null || state.profile.preferredRole != UserRole.DRIVER) return@launch

            val pool = TurkeyCatalog.districts
            val pickup = state.pickup
            val nearbyTargets = pool
                .filter { it.id != pickup.id }
                .sortedBy { hypot(it.x - pickup.x, it.y - pickup.y) }
                .take(6)
                .ifEmpty { pool }
            val dropoff = nearbyTargets[Random.nextInt(nearbyTargets.size)]
            val tier = RideTier.entries[Random.nextInt(RideTier.entries.size)]
            val dist = TurkeyCatalog.distanceKm(pickup, dropoff)
            val dur = TurkeyCatalog.estimateDurationMin(dist, tier)
            val gross = TurkeyCatalog.estimateFareTry(dist, tier, dist > 35.0)
            val netPayout = (gross * 0.85).toInt().coerceAtLeast(40)
            val (pName, pRating) = IstanbulCatalog.passengerPool[Random.nextInt(IstanbulCatalog.passengerPool.size)]
            val payment = PaymentMethod.entries[Random.nextInt(PaymentMethod.entries.size)]

            val req = IncomingRequest(
                id = "req_${System.currentTimeMillis()}",
                passengerName = pName,
                passengerRating = pRating,
                pickup = pickup,
                dropoff = dropoff,
                tier = tier,
                distanceKm = dist,
                durationMin = dur,
                netPayoutTry = netPayout,
                secondsLeft = 18,
                paymentMethod = payment,
            )
            _uiState.update { it.copy(incomingRequest = req) }
            startRequestCountdown(req.id)
        }
    }

    private fun startRequestCountdown(requestId: String) {
        requestCountdownJob?.cancel()
        requestCountdownJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val curr = _uiState.value.incomingRequest ?: return@launch
                if (curr.id != requestId) return@launch
                if (curr.secondsLeft <= 1) {
                    declineIncomingRequest()
                    return@launch
                }
                _uiState.update { it.copy(incomingRequest = curr.copy(secondsLeft = curr.secondsLeft - 1)) }
            }
        }
    }

    fun acceptIncomingRequest() {
        val req = _uiState.value.incomingRequest ?: return
        requestCountdownJob?.cancel()
        dispatchJob?.cancel()
        val profile = _uiState.value.profile
        val ride = ActiveRide(
            id = req.id,
            role = UserRole.DRIVER,
            phase = RidePhase.ARRIVING,
            pickup = req.pickup,
            dropoff = req.dropoff,
            tier = req.tier,
            paymentMethod = req.paymentMethod,
            distanceKm = req.distanceKm,
            durationMin = req.durationMin,
            fareTry = req.netPayoutTry,
            partnerName = req.passengerName,
            partnerRating = req.passengerRating,
            partnerTrips = 0,
            vehicleModel = profile.vehicleModel,
            plate = profile.vehiclePlate,
            pinCode = (1000 + Random.nextInt(9000)).toString(),
            driverStartX = (req.pickup.x - 0.06f).coerceAtLeast(0.14f),
            driverStartY = (req.pickup.y + 0.05f).coerceAtMost(0.86f),
            riderX = (req.pickup.x - 0.06f).coerceAtLeast(0.14f),
            riderY = (req.pickup.y + 0.05f).coerceAtMost(0.86f),
        )
        _uiState.update {
            it.copy(
                incomingRequest = null,
                activeRide = ride,
                pickup = req.pickup,
                dropoff = req.dropoff,
                statusBanner = "${req.passengerName} alım noktasına yönlendiriliyorsun.",
            )
        }
    }

    fun declineIncomingRequest() {
        requestCountdownJob?.cancel()
        _uiState.update { it.copy(incomingRequest = null) }
        if (_uiState.value.driverOnline) {
            scheduleNextIncomingRequest(delayMs = 2600L)
        }
    }

    fun driverAdvanceTrip() {
        val ride = _uiState.value.activeRide ?: return
        if (ride.role != UserRole.DRIVER) return
        when (ride.phase) {
            RidePhase.ARRIVING -> {
                _uiState.update {
                    it.copy(
                        activeRide = ride.copy(
                            phase = RidePhase.IN_PROGRESS,
                            progress = 0.25f,
                            riderX = ride.pickup.x,
                            riderY = ride.pickup.y,
                        ),
                        statusBanner = "Yolcu alındı! Hedefe sürüş başladı.",
                    )
                }
            }
            RidePhase.IN_PROGRESS -> {
                _uiState.update {
                    it.copy(
                        activeRide = ride.copy(
                            phase = RidePhase.COMPLETED,
                            progress = 1f,
                            riderX = ride.dropoff.x,
                            riderY = ride.dropoff.y,
                        ),
                        statusBanner = "+${ride.fareTry} ₺ kazanç hesabına eklendi!",
                    )
                }
            }
            else -> Unit
        }
    }

    // ---------- SAVED PLACES & VEHICLE ----------

    fun savePlace(label: String, districtId: String, addressNote: String, kind: PlaceKind) {
        val cleanLabel = label.trim().take(30).ifBlank { kind.label }
        val cleanNote = addressNote.trim().take(120)
        val newPlace = SavedPlace(
            id = "place_${kind.storageKey.lowercase()}_${System.currentTimeMillis()}",
            label = cleanLabel,
            districtId = districtId,
            addressNote = cleanNote,
            kind = kind,
        )
        _uiState.update { state ->
            val updatedList = (listOf(newPlace) + state.profile.savedPlaces).take(8)
            val updated = state.profile.copy(savedPlaces = updatedList)
            localStore.saveProfile(updated)
            state.copy(profile = updated, statusBanner = "$cleanLabel kaydedildi.")
        }
        val repo = repository
        if (repo != null && !currentUserId.isNullOrBlank()) {
            viewModelScope.launch {
                repo.savePlace(newPlace).onFailure {
                    showBanner("Adres buluta kaydedilemedi.")
                }
            }
        }
    }

    fun deletePlace(placeId: String) {
        _uiState.update { state ->
            val updated = state.profile.copy(savedPlaces = state.profile.savedPlaces.filterNot { it.id == placeId })
            localStore.saveProfile(updated)
            state.copy(profile = updated)
        }
        val repo = repository
        if (repo != null && !currentUserId.isNullOrBlank()) {
            viewModelScope.launch {
                repo.deletePlace(placeId)
            }
        }
    }

    fun updateVehicleInfo(model: String, plate: String) {
        val cleanModel = model.trim().take(60).ifBlank { "Yamaha NMAX 155" }
        val cleanPlate = plate.trim().uppercase().take(20).ifBlank { "34 MY 482" }
        _uiState.update { state ->
            val updated = state.profile.copy(vehicleModel = cleanModel, vehiclePlate = cleanPlate)
            localStore.saveProfile(updated)
            state.copy(profile = updated, statusBanner = "Motor bilgileri güncellendi.")
        }
        syncProfileFields(mapOf("vehicleModel" to cleanModel, "vehiclePlate" to cleanPlate))
    }

    fun openSafetySheet() {
        _uiState.update { it.copy(showSafetySheet = true) }
    }

    fun closeSafetySheet() {
        _uiState.update { it.copy(showSafetySheet = false) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun showBanner(msg: String) {
        _uiState.update { it.copy(statusBanner = msg) }
    }

    private fun persistTrip(record: TripRecord) {
        _uiState.update { state ->
            val isCompleted = record.status == TripStatus.COMPLETED
            val p = state.profile
            val nextWallet = if (isCompleted && record.role == UserRole.PASSENGER && record.paymentMethod == PaymentMethod.WALLET) {
                (p.walletBalanceTry - (record.fareTry + record.tipTry)).coerceAtLeast(0)
            } else p.walletBalanceTry
            val nextProfile = p.copy(
                totalTrips = if (isCompleted && record.role == UserRole.PASSENGER) p.totalTrips + 1 else p.totalTrips,
                driverTrips = if (isCompleted && record.role == UserRole.DRIVER) p.driverTrips + 1 else p.driverTrips,
                driverEarningsTry = if (isCompleted && record.role == UserRole.DRIVER) p.driverEarningsTry + record.fareTry else p.driverEarningsTry,
                walletBalanceTry = nextWallet,
                trips = (listOf(record) + p.trips).take(40),
            )
            localStore.saveProfile(nextProfile)
            state.copy(profile = nextProfile)
        }
        val repo = repository
        if (repo != null && !currentUserId.isNullOrBlank()) {
            val latest = _uiState.value.profile
            viewModelScope.launch {
                repo.recordTrip(record)
                repo.updateProfileFields(
                    mapOf(
                        "totalTrips" to latest.totalTrips,
                        "driverTrips" to latest.driverTrips,
                        "driverEarningsTry" to latest.driverEarningsTry,
                        "walletBalanceTry" to latest.walletBalanceTry,
                    ),
                )
            }
        }
    }

    private fun syncProfileFields(fields: Map<String, Any>) {
        val repo = repository ?: return
        if (currentUserId.isNullOrBlank()) return
        viewModelScope.launch {
            repo.updateProfileFields(fields)
        }
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

    private fun routePoint(from: MapDistrict, to: MapDistrict, t: Float): Pair<Float, Float> {
        val u = t.coerceIn(0f, 1f)
        val cx = (from.x + to.x) * 0.5f + if (from.side != to.side) 0f else (from.y - to.y) * 0.14f
        val cy = (from.y + to.y) * 0.5f - if (from.side != to.side) 0.08f else (to.x - from.x) * 0.08f
        val inv = 1f - u
        val x = inv * inv * from.x + 2f * inv * u * cx + u * u * to.x
        val y = inv * inv * from.y + 2f * inv * u * cy + u * u * to.y
        return x to y
    }

    private fun headingDeg(x0: Float, y0: Float, x1: Float, y1: Float, fallback: Float): Float {
        val dx = x1 - x0
        val dy = y1 - y0
        if (hypot(dx, dy) < 0.0005f) return fallback
        return (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / Math.PI).toFloat() + 90f
    }
}
