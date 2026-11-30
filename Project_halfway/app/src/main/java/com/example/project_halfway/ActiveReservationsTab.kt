package com.example.project_halfway

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Displays the entrant's active reservations (US 01.06.01) and lets them cancel
 * one (US 01.07.01).
 *
 * Outstanding issues: a card doesn't show the campsite's location and can't be
 * opened for more details (US 01.06.01), and past stays aren't listed (US 01.06.02).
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

    val reservations = remember { mutableStateListOf<Reservation>() }
    val campsiteNames = remember { mutableStateMapOf<String, String>() }
    var loading by remember { mutableStateOf(true) }
    // Reservation cancellation (US 01.07.01)
    var cancellingReservation by remember { mutableStateOf<Reservation?>(null) }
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
                reservations.clear()
                reservations.addAll(
                    found.filter { it.isActive(today) }
                )

                for (reservation in reservations) {
                    loadCampsite(
                        reservation.campsiteId
                    ) { campsite ->
                        campsiteNames[reservation.campsiteId] =
                            campsite.getCampsiteName()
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
        Text(
            "Active reservations",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(12.dp))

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
        }

        if (entrantId.isBlank()) {
            Text("Please sign in first", color = Color.White)
        } else if (loading) {
            Text("Loading...", color = Color.White)
        } else if (reservations.isEmpty()) {
            Text(
                "You have no active reservations",
                color = Color.White
            )
        }

        for (reservation in reservations) {
            ActiveReservationCard(
                reservation = reservation,
                campsiteName = campsiteNames[reservation.campsiteId]
                    ?: "Campsite",
                onCancel = {
                    if (!cancelling) {
                        cancellingReservation = reservation
                    }
                }
            )
        }
        // Confirm cancellation before updating Firebase (US 01.07.01)
        cancellingReservation?.let { reservation ->
            CancellationConfirmationDialog(
                campsiteName = campsiteNames[reservation.campsiteId]
                    ?: "Campsite",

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
                            reservations.removeAll {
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
 * One active reservation: the campsite, dates, guests, cost and a Cancel button
 * (US 01.06.01, 01.07.01).
 *
 * @param reservation the reservation to show
 * @param campsiteName the campsite's name
 * @param onCancel called when Cancel reservation is pressed
 */
@Composable
fun ActiveReservationCard(
    reservation: Reservation,
    campsiteName: String,
    onCancel: () -> Unit
) {
    var messagingOpen by remember { mutableStateOf(false)}
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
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
            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC62828),
                    contentColor = Color.White
                )
            ) {
                Text("Cancel reservation")
            }

            Button(
                onClick = {
                    messagingOpen = !messagingOpen
                },
                colors = greenOutlinedButtonColors(),
                modifier = Modifier.testTag("message_owner")
            ) { Text("Message campsite owner") }

            if (messagingOpen) {
                MessagingScreen(reservationId = reservation.id, isOwner = false,
                    onBackClick = { messagingOpen = false})
            }

            Text("Start date: ${reservation.startDate}")
            Text("End date: ${reservation.endDate}")
            Text("Guests: ${reservation.guests}")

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