package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CloudMotoRepository
import com.example.data.LocalMotoStore
import com.example.data.MainTab
import com.example.ui.AccountScreen
import com.example.ui.DestinationPickerSheet
import com.example.ui.MapHomeScreen
import com.example.ui.SafetyBottomSheet
import com.example.ui.TripsHistoryScreen
import com.example.ui.onGoogleSignInClicked
import com.example.ui.signOut
import com.example.ui.theme.AsphaltInk
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.MotoYolTheme
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateText
import com.example.vm.MotoViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MotoYolTheme {
                val context = LocalContext.current
                val firebaseReady = remember(context) {
                    runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
                }
                var currentUser by remember {
                    mutableStateOf(if (firebaseReady) Firebase.auth.currentUser else null)
                }
                var isConnectingGoogle by remember { mutableStateOf(false) }

                DisposableEffect(firebaseReady) {
                    if (!firebaseReady) return@DisposableEffect onDispose {}
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose { Firebase.auth.removeAuthStateListener(listener) }
                }

                val user = currentUser
                val vmKey = user?.uid ?: "guest_motoyol"
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }

                key(vmKey) {
                    val vm: MotoViewModel = viewModel(
                        key = vmKey,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                    "APPLICATION_KEY missing from CreationExtras"
                                }
                                val localStore = LocalMotoStore(app)
                                if (user != null) {
                                    val dbId = app.getString(R.string.firestore_database_id)
                                    val db = FirebaseFirestore.getInstance(dbId)
                                    MotoViewModel(
                                        localStore = localStore,
                                        repository = CloudMotoRepository(db),
                                        currentUserId = user.uid,
                                        displayName = user.displayName,
                                    )
                                } else {
                                    MotoViewModel(
                                        localStore = localStore,
                                        repository = null,
                                        currentUserId = null,
                                        displayName = null,
                                    )
                                }
                            }
                        },
                    )

                    val state by vm.uiState.collectAsStateWithLifecycle()

                    // Auto-dismiss transient status banners cleanly
                    LaunchedEffect(state.statusBanner) {
                        if (!state.statusBanner.isNullOrBlank()) {
                            delay(2800L)
                            vm.dismissBanner()
                        }
                    }

                    val launchGoogleLink: () -> Unit = {
                        if (!firebaseReady) {
                            vm.showBanner("Bu sürümde bulut giriş yapılandırılmamış; misafir modunda devam edebilirsin.")
                        } else {
                            isConnectingGoogle = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isConnectingGoogle = false
                                    currentUser = Firebase.auth.currentUser
                                },
                                onAuthError = { msg ->
                                    isConnectingGoogle = false
                                    vm.showBanner(msg)
                                },
                                scope = scope,
                                onAuthCancelled = { isConnectingGoogle = false },
                            )
                        }
                    }

                    Scaffold(
                        bottomBar = {
                            NavigationBar(containerColor = PureWhite) {
                                val items = listOf(
                                    Triple(
                                        MainTab.MAP,
                                        stringResource(R.string.nav_map),
                                        Icons.Rounded.Map to Icons.Outlined.Map,
                                    ),
                                    Triple(
                                        MainTab.TRIPS,
                                        stringResource(R.string.nav_trips),
                                        Icons.Rounded.History to Icons.Outlined.History,
                                    ),
                                    Triple(
                                        MainTab.ACCOUNT,
                                        stringResource(R.string.nav_account),
                                        Icons.Rounded.Person to Icons.Outlined.PersonOutline,
                                    ),
                                )
                                items.forEach { (tab, label, icons) ->
                                    val selected = state.activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { vm.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) icons.first else icons.second,
                                                contentDescription = label,
                                            )
                                        },
                                        label = { Text(label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = EmeraldDark,
                                            selectedTextColor = AsphaltInk,
                                            indicatorColor = EmeraldSoft,
                                            unselectedIconColor = SlateText,
                                            unselectedTextColor = SlateText,
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                    )
                                }
                            }
                        },
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = innerPadding.calculateBottomPadding()),
                        ) {
                            when (state.activeTab) {
                                MainTab.MAP -> {
                                    MapHomeScreen(
                                        state = state,
                                        onSwitchRole = vm::switchRole,
                                        onMapTap = vm::onMapTap,
                                        onOpenDestination = vm::openDestinationSheet,
                                        onSwapEndpoints = vm::swapEndpoints,
                                        onApplySavedPlace = vm::applySavedPlace,
                                        onSelectTier = vm::selectTier,
                                        onSelectPayment = vm::selectPayment,
                                        onPackageNoteChange = vm::updatePackageNote,
                                        onRequestRide = vm::requestRide,
                                        onCancelRide = vm::cancelActiveRide,
                                        onSelectRating = vm::selectCompletionRating,
                                        onSelectTip = vm::selectTip,
                                        onToggleTag = vm::toggleComplimentTag,
                                        onFinishCompleted = vm::finishCompletedRide,
                                        onToggleDriverOnline = vm::toggleDriverOnline,
                                        onAcceptRequest = vm::acceptIncomingRequest,
                                        onDeclineRequest = vm::declineIncomingRequest,
                                        onDriverAdvance = vm::driverAdvanceTrip,
                                        onOpenSafety = vm::openSafetySheet,
                                        onApplyGps = vm::applyGpsCoordinates,
                                        onGpsNotice = vm::setGpsNotice,
                                    )
                                }

                                MainTab.TRIPS -> {
                                    TripsHistoryScreen(
                                        trips = state.profile.trips,
                                        totalDriverEarningsTry = state.profile.driverEarningsTry,
                                        onStartNewTrip = { vm.selectTab(MainTab.MAP) },
                                    )
                                }

                                MainTab.ACCOUNT -> {
                                    AccountScreen(
                                        profile = state.profile,
                                        isSignedIn = state.isSignedIn,
                                        isConnectingGoogle = isConnectingGoogle,
                                        onConnectGoogle = launchGoogleLink,
                                        onSignOut = { signOut(credentialManager, scope) },
                                        onUpdateVehicle = vm::updateVehicleInfo,
                                        onSavePlace = vm::savePlace,
                                        onDeletePlace = vm::deletePlace,
                                        onOpenSafety = vm::openSafetySheet,
                                    )
                                }
                            }
                        }

                        if (state.showDestinationSheet) {
                            DestinationPickerSheet(
                                selectingForPickup = state.selectingForPickup,
                                pickup = state.pickup,
                                dropoff = state.dropoff,
                                savedPlaces = state.profile.savedPlaces,
                                onSelectDistrict = vm::selectDistrict,
                                onDismiss = vm::closeDestinationSheet,
                            )
                        }

                        if (state.showSafetySheet) {
                            SafetyBottomSheet(
                                activeRide = state.activeRide,
                                onDismiss = vm::closeSafetySheet,
                            )
                        }
                    }
                }
            }
        }
    }
}
