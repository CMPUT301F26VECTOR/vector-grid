package com.example.project_halfway

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Displays the entrant's active reservations (US 01.06.01) and, under them, the past
 * ones (US 01.06.02). Each opens its details, and an active one can be cancelled
 * (US 01.07.01).
 *
 * Outstanding issues: None known.
 *
 * @param entrantId the signed in entrant's id, or "" if nobody is signed in
 * @param loadReservations loads the entrant's reservations; Firestore by default, replaced in tests
 * @param loadCampsite loads one campsite; Firestore by default, replaced in tests
 * @param cancel cancels a reservation (its id and the entrant's) and says whether it
 * worked; Firestore by default, replaced in tests
 */
@Composable
fun ActiveReservationsTab(
    entrantId: String = FirebaseSecurity.auth.currentUser?.uid ?: "",
    loadReservations: (String, (List<Reservation>) -> Unit) -> Unit = { id, onResult ->
        ReservationRepository.getForEntrant(id, onResult)
    },
    loadCampsite: (String, (CampsiteModel) -> Unit) -> Unit = { id, onResult ->
        CampsiteRepository.getById(id, onResult = onResult)
    },
    cancel: (String, String, (Boolean) -> Unit) -> Unit = { id, entrant, onDone ->
        ReservationRepository.cancelReservation(id, entrant, onDone)
    }
) {

    val activeReservations = remember { mutableStateListOf<Reservation>() }
    val pastReservations = remember { mutableStateListOf<Reservation>() }
    val campsiteNames = remember { mutableStateMapOf<String, String>() }
    val campsiteLocations = remember { mutableStateMapOf<String, String>() }
    val campsites = remember { mutableStateMapOf<String, CampsiteModel>() }
    var loading by remember { mutableStateOf(true) }
    // Reservation cancellation (US 01.07.01)
    var cancellingReservation by remember { mutableStateOf<Reservation?>(null) }
    var viewingReservationDetails by remember { mutableStateOf<Reservation?>(null) }
    var cancelling by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val today = SimpleDateFormat(
        "yyyy-MM-dd", Locale.CANADA
    ).format(Date())

    LaunchedEffect(entrantId) {
        if (entrantId.isBlank()) {
            loading = false
        } else {
            loadReservations(entrantId) { found ->
                activeReservations.clear()
                activeReservations.addAll(
                    found.filter { it.isActive(today) }
                )

                pastReservations.clear()
                pastReservations.addAll(
                    found.filter { it.isPast(today) }
                )

                val allReservations = activeReservations + pastReservations
                for (reservation in allReservations) {
                    loadCampsite(
                        reservation.campsiteId
                    ) { campsite ->
                        campsiteNames[reservation.campsiteId] = campsite.getCampsiteName()
                        campsiteLocations[reservation.campsiteId] = campsite.getCampsiteLocation()
                        campsites[reservation.campsiteId] = campsite
                    }
                }

                loading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        message?.let {
            Text(
                text = it,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (cancelling) {
            Text(
                "Cancelling reservation...",
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (entrantId.isBlank()) {
            Text("Please sign in first", color = Color.White)
        } else if (loading) {
            Text("Loading...", color = Color.White)
        } else {
            // Active Reservations Section
            Text(
                "Active reservations",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (activeReservations.isEmpty()) {
                Text(
                    "You have no active reservations",
                    color = Color.White
                )
            } else {
                for (reservation in activeReservations) {
                    ActiveReservationCard(
                        reservation = reservation,
                        campsiteName = campsiteNames[reservation.campsiteId] ?: "Campsite",
                        campsiteLocation = campsiteLocations[reservation.campsiteId] ?: "",
                        onCancel = {
                            if (!cancelling) {
                                cancellingReservation = reservation
                            }
                        },
                        onViewDetails = {
                            viewingReservationDetails = reservation
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))


            Text(
                "Past reservations",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (pastReservations.isEmpty()) {
                Text(
                    "You have no past reservations",
                    color = Color.White
                )
            } else {
                for (reservation in pastReservations) {
                    PastReservationCard(
                        reservation = reservation,
                        campsiteName = campsiteNames[reservation.campsiteId] ?: "Campsite",
                        campsiteLocation = campsiteLocations[reservation.campsiteId] ?: "Location unavailable",
                        onViewDetails = {
                            viewingReservationDetails = reservation
                        }
                    )
                }
            }
        }

        viewingReservationDetails?.let { reservation ->
            ReservationDetails(
                reservation = reservation,
                campsiteName = campsiteNames[reservation.campsiteId] ?: "Campsite",
                campsiteLocation = campsiteLocations[reservation.campsiteId] ?: "",
                campsite = campsites[reservation.campsiteId],
                onDismiss = { viewingReservationDetails = null },
                onCancel = if (reservation.isActive(today)) {
                    {
                        val resToCancel = viewingReservationDetails
                        viewingReservationDetails = null
                        if (!cancelling && resToCancel != null) {
                            cancellingReservation = resToCancel
                        }
                    }
                } else null
            )
        }

        // Confirm cancellation before updating Firebase (US 01.07.01)
        cancellingReservation?.let { reservation ->
            CancellationConfirmationDialog(
                campsiteName = campsiteNames[reservation.campsiteId] ?: "Campsite",

                onConfirm = {
                    cancellingReservation = null
                    cancelling = true
                    message = null

                    cancel(
                        reservation.id,
                        entrantId
                    ) { success ->
                        cancelling = false

                        if (success) {
                            activeReservations.removeAll {
                                it.id == reservation.id
                            }
                            message = "Reservation cancelled successfully."
                        } else {
                            message = "Could not cancel reservation. Try again."
                        }
                    }
                },

                onDismiss = {
                    cancellingReservation = null
                }
            )
        }
    }
}

/**
 * Card displaying an active reservation with quick actions to view details or cancel.
 *
 * - Shows the campsite name, optional location, start/end dates, guest count, and
 *   formatted total cost (when greater than zero).
 * - Provides a "View details" outlined button and a "Cancel" button, and opens
 *   reservation details when the card itself is tapped.
 *
 * @param reservation the active Reservation to display
 * @param campsiteName the display name of the reserved campsite
 * @param campsiteLocation optional location text for the campsite
 * @param onCancel called when the user taps the "Cancel" button
 * @param onViewDetails called when the card or "View details" button is pressed
 */
@Composable
fun ActiveReservationCard(
    reservation: Reservation,
    campsiteName: String,
    campsiteLocation: String = "",
    onCancel: () -> Unit,
    onViewDetails: () -> Unit = {}
) {
    var messagingOpen by remember { mutableStateOf(false)}
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clickable { onViewDetails() }
            .testTag("active_reservation_card"),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                campsiteName,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            if (campsiteLocation.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "Location: $campsiteLocation",
                    fontSize = 14.sp,
                    color = Color.DarkGray
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onViewDetails,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("view_details_button")
                ) {
                    Text("View details")
                }

                Button(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC62828),
                        contentColor = Color.White
                    )
                ) {
                    Text("Cancel")
                }
            }

            // US 01.14.01: message the owner about this reservation
            OutlinedButton(
                onClick = { messagingOpen = true },
                colors = greenOutlinedButtonColors(),
                modifier = Modifier.fillMaxWidth().testTag("message_owner")
            ) { Text("Message campsite owner") }

            if (messagingOpen) {
                MessagingScreen(
                    reservationId = reservation.id,
                    isOwner = false,
                    onBackClick = { messagingOpen = false },
                    lotteryId = reservation.lotteryId,
                    entrantId = reservation.entrantId
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Start date: ${reservation.startDate}")
            Text("End date: ${reservation.endDate}")
            Text("Guests: ${reservation.guests}")

            if (reservation.totalCost > 0.0) {
                Text(
                    "Total cost: $" + String.format(
                        Locale.CANADA,
                        "%.2f",
                        reservation.totalCost
                    )
                )
            }
        }
    }
}

/**
 * Card displaying a past reservation for an entrant.
 *
 * - Shows the campsite name, location, stay date range, optional guest count, and
 *   formatted total cost (when greater than zero).
 * - Includes a "View details" button and supports tapping the card to inspect full
 *   reservation and campsite information.
 *
 * @param reservation the completed Reservation to display
 * @param campsiteName the display name of the reserved campsite
 * @param campsiteLocation the location text for the campsite
 * @param onViewDetails called when the card or "View details" button is pressed
 */
@Composable
fun PastReservationCard(
    reservation: Reservation,
    campsiteName: String,
    campsiteLocation: String,
    onViewDetails: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clickable { onViewDetails() }
            .testTag("past_reservation_card"),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = campsiteName,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Location: $campsiteLocation",
                fontSize = 14.sp,
                color = Color.DarkGray
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Dates: ${reservation.startDate} to ${reservation.endDate}",
                fontSize = 14.sp,
                color = Color.DarkGray
            )
            if (reservation.guests > 0) {
                Text(
                    text = "Guests: ${reservation.guests}",
                    fontSize = 14.sp,
                    color = Color.DarkGray
                )
            }
            if (reservation.totalCost > 0.0) {
                Text(
                    text = "Total cost: $" + String.format(
                        Locale.CANADA,
                        "%.2f",
                        reservation.totalCost
                    ),
                    fontSize = 14.sp,
                    color = Color.DarkGray
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onViewDetails,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("view_details_button_past")
            ) {
                Text("View details")
            }
        }
    }
}

/**
 * Dialog displaying full details of a reservation and its associated campsite.
 *
 * - Shows campsite name, optional location, and campground name (when available),
 *   followed by check-in/check-out dates, guest count, total cost, and rules agreement.
 * - Also displays site type, amenities/services,
 *   nightly price, description, and campsite rules in a scrollable container.
 * - Always provides a "Close" button, and optionally shows a "Cancel reservation"
 *   action when onCancel.
 *
 * @param reservation the Reservation whose booking details are shown
 * @param campsiteName the display name of the reserved campsite
 * @param campsiteLocation location string for the campsite
 * @param campsite optional CampsiteModel supplying extra site specs, pricing, and rules
 * @param onDismiss called when the dialog is dismissed or "Close" is pressed
 * @param onCancel optional callback shown as "Cancel reservation" when cancellation is available
 */
@Composable
fun ReservationDetails(
    reservation: Reservation,
    campsiteName: String,
    campsiteLocation: String,
    campsite: CampsiteModel? = null,
    onDismiss: () -> Unit,
    onCancel: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("reservation_details_dialog"),
        title = {
            Text(
                text = "Reservation Details",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("reservation_details_title")
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = campsiteName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("reservation_details_campsite_name")
                )
                if (campsiteLocation.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Location: $campsiteLocation",
                        fontSize = 14.sp,
                        color = Color.DarkGray,
                        modifier = Modifier.testTag("reservation_details_location")
                    )
                }

                campsite?.getCampgroundName()?.let { campground ->
                    if (campground.isNotBlank()) {
                        Text(
                            text = "Campground: $campground",
                            fontSize = 14.sp,
                            color = Color.DarkGray
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                Text(
                    text = "Check-in: ${reservation.startDate}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("reservation_details_start_date")
                )
                Text(
                    text = "Check-out: ${reservation.endDate}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("reservation_details_end_date")
                )
                Text(
                    text = "Guests: ${if (reservation.guests > 0) reservation.guests else "Not specified"}",
                    fontSize = 14.sp,
                    modifier = Modifier.testTag("reservation_details_guests")
                )

                if (reservation.totalCost > 0.0) {
                    Text(
                        text = "Total cost: $" + String.format(Locale.CANADA, "%.2f", reservation.totalCost),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("reservation_details_cost")
                    )
                }

                if (reservation.rulesAgreed) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Rules Agreed: Yes",
                        fontSize = 14.sp,
                        color = Color(0xFF2E7D32)
                    )
                }

                campsite?.let { cs ->
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    if (cs.getType().isNotBlank()) {
                        Text(
                            text = "Site Type: ${cs.getType()}",
                            fontSize = 14.sp
                        )
                    }

                    if (cs.getServices().isNotEmpty()) {
                        Text(
                            text = "Services: ${cs.getServices().joinToString(", ")}",
                            fontSize = 14.sp
                        )
                    }

                    if (cs.getPricePerNight() > 0.0) {
                        Text(
                            text = "Price per night: $" + String.format(Locale.CANADA, "%.2f", cs.getPricePerNight()),
                            fontSize = 14.sp
                        )
                    }

                    if (cs.getDescription().isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Description:",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = cs.getDescription(),
                            fontSize = 14.sp,
                            color = Color.DarkGray
                        )
                    }

                    if (cs.getRules().isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Campsite Rules:",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = cs.getRules(),
                            fontSize = 13.sp,
                            color = Color.DarkGray
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_details_button")
            ) {
                Text("Close")
            }
        },
        dismissButton = {
            if (onCancel != null) {
                OutlinedButton(
                    onClick = onCancel,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC62828)),
                    modifier = Modifier.testTag("cancel_from_details_button")
                ) {
                    Text("Cancel reservation")
                }
            }
        }
    )
}

