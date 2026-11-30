package com.example.project_halfway

import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.project_halfway.CampsiteRepository.updateLocation


/**
 * Shows whichever campsite owner screen is open and moves between them: the
 * owner home, Register Campsite (US 02.01.01, US 02.01.02), My Campsites
 * (US 02.03.01), one campsite's details and editing them (US 02.01.04), changing its map
 * location with LocationPickerDialog (US 02.01.03), its lottery's
 * waitlist and winners (US 02.05.01, US 02.09.01) and Create Lottery
 * (US 02.04.01, US 02.04.03, US 02.04.04, US 02.04.05, US 02.04.07).
 *
 * Part 4 screens: Reservations with Active, Past and Cancelled tabs
 * (US 02.07.01, 02.07.02, 02.07.03), a campsite's booked dates (US 02.06.01),
 * Edit Lottery (US 02.04.06) and the campsite's QR code (US 02.02.01). Only the
 * campsite's own owner sees the Edit details button (US 02.01.03).
 *
 * It works like AuthGate: one variable holds the name of the open screen, and
 * each screen gets callbacks that change it. The back arrows and the phone's
 * back button go one step back, as ownerBackTarget says.
 *
 * Outstanding issues: which screen is open is kept in memory only, so turning
 * the phone or restarting the app returns to the owner home.
 *
 * **AI assistance (Samarth Sathya Karthik):** the Part 4 routes and buttons
 * were implemented using Claude AI; Samarth tested them and checked that they work.
 *
 * Anthropic. (2026). *Claude* (Claude Opus 5.5) [Large language model]. https://claude.ai
 *
 * @param ownerId user id of the signed in owner; saved on new campsites and
 * used to load My Campsites
 * @param onSignOut called when the owner presses Sign Out on the owner home
 * @param adminActing true when an admin uses these screens with their admin
 * account (US 03.11.01); the owner home's button then goes back to the admin home
 * @param drawDueLotteries draws the owner's lotteries that are due, once, when these
 * screens open after signing in (US 02.05.01). AuthGate passes
 * LotteryRepository.drawDueForOwner; it does nothing by default, so tests don't need Firestore
 */
@Composable
fun OwnerScreens(
    ownerId: String,
    onSignOut: () -> Unit,
    adminActing: Boolean = false,
    drawDueLotteries: (String) -> Unit = {}
) {

    // US 02.05.01: draw this owner's lotteries that closed while they were away
    LaunchedEffect(ownerId) { drawDueLotteries(ownerId) }


    // Which owner screen is open: "home", "register", "mine", "details", "edit",
    // "waitlist", "createLottery", "lotteryCampsites", "reservations",
    // "bookedDates", "editLottery", "qr" or "notifications"
    var screen by remember { mutableStateOf("home") }

    // The campsite the owner tapped in My Campsites (used by "details", "waitlist"
    // "createLottery" or "lotteryCampsites")
    var selectedCampsite by remember { mutableStateOf<CampsiteModel?>(null) }

    // true while the "Change location" map pop-up is open on the details screen
    var showLocationPicker by remember { mutableStateOf(false) }

    // Shown under the details buttons after changing the location ("Saving...", errors)
    var locationMessage by remember { mutableStateOf("") }

    // The phone's back button does the same as the back arrows.
    // On the owner home there is nowhere to go back to, so it is turned off there.
    BackHandler(enabled = screen != "home") {
        screen = ownerBackTarget(screen)
    }

    val chosen = selectedCampsite

    when (screen) {
        // Register Campsite draws its own green header with the back arrow
        "register" -> RegisterCampsiteScreen(
            ownerId = ownerId,
            onBackClick = { screen = ownerBackTarget(screen) }
        )

        "mine" -> {
            WithBackArrow(title = "My Campsites", onBack = { screen = ownerBackTarget(screen) }) {
                RegisteredCampsitesScreen(
                    ownerId = ownerId,
                    onCampsiteClick = { campsite ->
                        selectedCampsite = campsite
                        screen = "details"
                    }
                )
            }
        }

        "details" -> {
            if (chosen != null) {
                // Mirah's details card, with a waitlist button where entrants see Join
                CampsiteDetailedCard(
                    campsite = chosen,
                    isLotteryActive = false,
                    onBackClick = { screen = ownerBackTarget(screen) },
                    onJoinClick = {},
                    actionArea = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {

                            Button(
                                onClick = { screen = "waitlist" },
                                modifier = Modifier.testTag("view_waitlist_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xff566C11))
                            ) {
                                Text("View waitlist and winners")
                            }
                            // US 02.01.04 / 02.01.03: edit the campsite's details,
                            // only shown to the owner who registered it
                            if (CampsiteForm.canEdit(chosen, ownerId)) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { screen = "edit" },
                                    modifier = Modifier.testTag("edit_campsite_button")
                                ) {
                                    Text("Edit details", color = Color(0xff566C11))
                                }
                            }
                            // US 02.06.01: calendar of the booked nights
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { screen = "bookedDates" },
                                modifier = Modifier.testTag("booked_dates_button")
                            ) {
                                Text("View booked dates", color = Color(0xff566C11))
                            }
                            // US 02.02.01: the campsite's QR code
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { screen = "qr" },
                                modifier = Modifier.testTag("show_qr_button")
                            ) {
                                Text("Show QR code", color = Color(0xff566C11))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { screen = "createLottery" },
                                modifier = Modifier.testTag("create_lottery_button")
                            ) {
                                Text("Create lottery", color = Color(0xff566C11))
                            }

                            // US 02.04.06: change a lottery this campsite is in
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { screen = "editLottery" },
                                modifier = Modifier.testTag("edit_lottery_button")
                            ) {
                                Text("Edit lottery", color = Color(0xff566C11))
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { screen = "lotteryCampsites" },
                                modifier = Modifier.testTag("manage_lottery_campsites_button")
                            ) {
                                Text("Manage lottery campsites", color = Color(0xff566C11))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { locationMessage = ""; showLocationPicker = true },
                                modifier = Modifier.testTag("change_location_button")
                            ) {
                                Text(
                                    if (chosen.hasMapLocation()) "Change location" else "Set location on map",
                                    color = Color(0xff566C11)
                                )
                            }
                            if (locationMessage.isNotEmpty()) {
                                Text(locationMessage, modifier = Modifier.testTag("location_message_text"))
                            }
                        }
                    }
                )

                if (showLocationPicker) {
                    LocationPickerDialog(
                        initial = chosen.mapPosition(),
                        title = "Move the pin for ${chosen.getCampsiteName()}",
                        onDismiss = { showLocationPicker = false },
                        onSave = { point, _ ->
                            showLocationPicker = false
                            locationMessage = "Saving..."
                            updateLocation(
                                chosen.getId(),
                                point.latitude,
                                point.longitude
                            ) { worked ->
                                if (worked) {
                                    // Reload, so the map on the card shows the new pin
                                    CampsiteRepository.getById(chosen.getId(), FirebaseSecurity.ownerDb) { updated ->
                                        selectedCampsite = updated
                                        locationMessage = "Location saved"
                                    }
                                } else {
                                    locationMessage = "Could not save the location, please try again."
                                }
                            }
                        }
                    )
                }
            }
        }

        // US 02.01.04: the Register Campsite form, filled in with this campsite
        "edit" -> {
            if (chosen != null) {
                RegisterCampsiteScreen(
                    ownerId = ownerId,
                    existing = chosen,
                    onBackClick = { screen = ownerBackTarget(screen) },
                    onSaved = { updated ->
                        selectedCampsite = updated
                        screen = "details"
                    }
                )
            }
        }

        "waitlist" -> {
            if (chosen != null) {
                WithBackArrow(title = "Waitlist and Winners", onBack = { screen = ownerBackTarget(screen) }) {
                    LotteryEntrantsScreen(campsiteId = chosen.getId())
                }
            }
        }

        "createLottery" -> {
            if (chosen != null) {
                WithBackArrow(title = "Create Lottery", onBack = { screen = ownerBackTarget(screen) }) {
                    CreateLotteryScreen(
                        campsiteId = chosen.getId(),
                        campsiteName = chosen.getCampsiteName(),
                        ownerId = ownerId
                    )
                }
            }
        }

        "lotteryCampsites" -> {
            if (chosen != null) {
                WithBackArrow(title = "Lottery Campsites", onBack = { screen = ownerBackTarget(screen) }) {
                    LotteryCampsitesScreen(campsiteId = chosen.getId(), ownerId = ownerId)
                }
            }
        }

        // US 02.07.01, 02.07.02, 02.07.03: draws its own green header with the back arrow
        "reservations" -> OwnerReservationsScreen(
            ownerId = ownerId,
            onBackClick = { screen = ownerBackTarget(screen) }
        )

        // US 02.06.01
        "bookedDates" -> {
            if (chosen != null) {
                BookedDatesScreen(campsite = chosen, onBackClick = { screen = ownerBackTarget(screen) })
            }
        }

        // US 02.04.06
        "editLottery" -> {
            if (chosen != null) {
                WithBackArrow(title = "Edit Lottery", onBack = { screen = ownerBackTarget(screen) }) {
                    EditLotteryScreen(campsiteId = chosen.getId(), ownerId = ownerId)
                }
            }
        }

        // US 02.02.01
        "qr" -> {
            if (chosen != null) {
                CampsiteQrScreen(campsite = chosen, onBackClick = { screen = ownerBackTarget(screen) })
            }
        }

        // US 02.10.02
        "notifications" -> {
            OwnerNotificationLogScreen(onBack = { screen = ownerBackTarget(screen) }, ownerId)
        }

        else -> {
            OwnerHomeScreenUI(
                onSignOut = onSignOut,
                onRegisterClick = { screen = "register" },
                onMyCampsitesClick = { screen = "mine" },
                onReservationsClick = { screen = "reservations" },
                onNotificationsClick = { screen = "notifications"},
                adminActing = adminActing
            )
        }
    }
}

/**
 * Says which owner screen the back arrow or the phone's back button leads to.
 * Details goes back to My Campsites; the waitlist, Create Lottery, the
 * lottery's campsites, Edit, booked dates, Edit Lottery and the QR code go
 * back to details; and everything else (including Reservations) goes back to
 * the owner home.
 *
 * @param screen the name of the screen that is open now
 * @return the name of the screen to go back to
 */
fun ownerBackTarget(screen: String): String {
    return when (screen) {
        "details" -> "mine"
        "waitlist", "createLottery", "lotteryCampsites", "edit",
        "bookedDates", "editLottery", "qr" -> "details"
        else -> "home"
    }
}

/**
 * Puts the green header with a back arrow above a screen that has none of its
 * own, and gives the screen the rest of the space.
 *
 * @param title the title next to the arrow
 * @param onBack called when the arrow is pressed
 * @param content the screen
 */
@Composable
private fun WithBackArrow(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    LightStatusBarIcons()
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppGreen)
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp)
        ) {
            GreenScreenHeader(title = title, onBackClick = onBack, backButtonTag = "owner_back_button")
        }
        // The header already left room for the status bar
        Box(modifier = Modifier.weight(1f).consumeWindowInsets(WindowInsets.statusBars)) {
            content()
        }
    }
}
