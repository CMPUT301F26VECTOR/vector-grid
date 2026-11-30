package com.example.project_halfway

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import java.time.LocalDate

/**
 * The Lottery tab of My Reservations & Entries: the entrant's draw results
 * (US 02.05.01). Each result says whether they won. A winner can press
 * Reserve dates and pick their stay, but only inside the lottery's booking
 * period (US 02.04.04); the reservation is then shown on the card.
 *
 * An entrant with a reservation can also write a message to the campsite
 * owner from it (US 01.14.01, see MessagingScreen).
 *
 * Supports campsite selection, date availability, offer decline,
 * booking review and reservation confirmation.
 *
 * Outstanding issues: None known.
 *
 * @param offerLotteryId the lottery whose result is shown first, when its notification was tapped, or ""
 */
@Composable
fun LotteryResultsTab(offerLotteryId: String = "") {
    val entrantId = FirebaseSecurity.auth.currentUser?.uid ?: ""

    val results = remember { mutableStateListOf<LotteryResultNotification>() }
    // campsite id -> name, and lottery id -> the entrant's reservation for it
    val campsiteNames = remember { mutableStateMapOf<String, String>() }
    val reservations = remember { mutableStateMapOf<String, Reservation>() }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }
    // the win the entrant is reserving dates for, while the calendar is open
    var reserving by remember { mutableStateOf<LotteryResultNotification?>(null) }
    // Reservation confirmation (US 01.05.01)
    var confirmedReservation by remember { mutableStateOf<Reservation?>(null) }
    // The winning offer the entrant wants to decline (US 01.04.03).
    var declining by remember { mutableStateOf<LotteryResultNotification?>(null) }
    // The reservation whose messages are open, or null (US 01.14.01)
    var messagingReservation by remember { mutableStateOf<Reservation?>(null) }

    LaunchedEffect(entrantId) {
        if (entrantId == "") {
            loading = false
            message = "Please sign in first"
            return@LaunchedEffect
        }
        ReservationRepository.getNotifications(entrantId) { found ->
            results.clear()
            results.addAll(offerFirst(found, offerLotteryId))
            for (result in found) {
                CampsiteRepository.getById(result.campsiteId) { campsite ->
                    campsiteNames[result.campsiteId] = campsite.getCampsiteName()
                }
            }
            ReservationRepository.getForEntrant(entrantId) { list ->
                // An active reservation wins over one that was called off
                for (reservation in list.sortedBy { !it.isCancelled() }) {
                    reservations[reservation.lotteryId] = reservation
                    CampsiteRepository.getById(reservation.campsiteId) { campsite ->
                        campsiteNames[reservation.campsiteId] =
                            campsite.getCampsiteName()
                    }
                }
                loading = false
            }
        }
    }

    val messaging = messagingReservation
    if (messaging != null) {
        MessagingScreen(
            reservationId = messaging.id,
            isOwner = false,
            onBackClick = { messagingReservation = null },
            lotteryId = messaging.lotteryId,
            entrantId = messaging.entrantId
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        if (loading) {
            Text("Loading...", color = Color.White)
        } else if (results.isEmpty() && message == "") {
            Text("No lottery results yet. They show here once a lottery you joined is drawn.", color = Color.White)
        }

        for (result in results.toList()) {
            val reservation = reservations[result.lotteryId]
            LotteryResultCard(
                campsiteName = campsiteNames[
                    reservation?.campsiteId ?: result.campsiteId
                ] ?: "Campsite",
                message = result.message,
                isWin = result.isWin(),
                reservedText = reservation?.let { WaitlistHelper.reservedText(it) },
                offerStatus = result.offerStatus,
                onReserve = { reserving = result },
                onDecline = { declining = result },
                // US 01.14.01: an entrant with a reservation can message the owner
                messageArea = {
                    if (reservation != null && !reservation.isCancelled()) {
                        Button(
                            onClick = { messagingReservation = reservation },
                            colors = greenButtonColors(),
                            modifier = Modifier.padding(top = 8.dp).testTag("message_button")
                        ) {
                            Text("Message Campsite Owner")
                        }
                    }
                }
            )
        }

        if (message != "") {
            Text(message, color = Color.White, modifier = Modifier.padding(top = 8.dp))
        }
    }

    val win = reserving
    if (win != null) {
        ReserveDatesDialog(
            entrantId = entrantId,
            lotteryId = win.lotteryId,
            onDismiss = { reserving = null },
            onReserved = { reservation ->
                reservations[reservation.lotteryId] = reservation
                reserving = null

                CampsiteRepository.getById(reservation.campsiteId) { campsite ->
                    campsiteNames[reservation.campsiteId] =
                        campsite.getCampsiteName()
                }

                confirmedReservation = reservation
            }
        )
    }
    // Show confirmation after successful reservation (US 01.05.01)
    confirmedReservation?.let { reservation ->
        ReservationConfirmationDialog(
            reservation = reservation,
            campsiteName = campsiteNames[reservation.campsiteId]
                ?: "Campsite",
            onDismiss = {
                confirmedReservation = null
            }
        )
    }

    // Confirms that the entrant wants to decline their winning offer (US 01.04.03).
    val offer = declining

    if (offer != null) {
        var decliningInProgress by remember { mutableStateOf(false) }


        DeclineOfferConfirmationDialog(
            decliningInProgress = decliningInProgress,
            onDismiss = {
                declining = null
            },
            onConfirm = {
                decliningInProgress = true

                ReservationRepository.declineOffer(
                    notificationId = offer.id,
                    entrantId = entrantId
                ) { success ->
                    decliningInProgress = false

                    if (success) {
                        val index = results.indexOfFirst {
                            it.id == offer.id
                        }

                        if (index != -1) {
                            results[index] = results[index].copy(
                                offerStatus =
                                    LotteryResultNotification.OFFER_DECLINED
                            )
                        }

                        declining = null
                        message = "Reservation offer declined"
                    } else {
                        declining = null
                        message = "Could not decline the offer. Please try again."
                    }
                }
            }
        )

    }
}


/**
 * Confirmation dialog for declining a winning lottery offer.
 * US 01.04.03 - Acceptance Criterion 2.
 *
 * @param decliningInProgress true while saving the decline
 * @param onDismiss called when the entrant keeps the offer
 * @param onConfirm called when the entrant confirms declining
 */
@Composable
fun DeclineOfferConfirmationDialog(
    decliningInProgress: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!decliningInProgress) onDismiss()
        },
        title = {
            Text("Decline reservation offer?")
        },
        text = {
            Text(
                "Are you sure you want to decline? " +
                        "You won't be able to reserve dates " +
                        "for this offer afterward."
            )
        },
        confirmButton = {
            TextButton(
                enabled = !decliningInProgress,
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_decline")
            ) {
                Text("Decline", color = Color.Red)
            }
        },
        dismissButton = {
            TextButton(
                enabled = !decliningInProgress,
                onClick = onDismiss,
                modifier = Modifier.testTag("keep_offer")
            ) {
                Text("Keep offer")
            }
        }
    )
}


/**
 * One draw result: the campsite, whether the entrant won, and for a winner
 * either their reserved dates or a Reserve dates button. Does not talk to
 * Firestore, so it can be tested on its own.
 *
 * @param campsiteName name of the lottery's campsite
 * @param message the notification text
 * @param isWin true if the entrant won
 * @param reservedText e.g. "Reserved: 2026-11-10 to 2026-11-12", or null if not reserved yet
 * @param offerStatus the winner's reservation offer status (US 01.04.03)
 * @param onReserve called when Reserve dates is pressed
 * @param onDecline called when Decline offer is pressed (US 01.04.03)
 * @param messageArea shown under the reserved dates, for writing to the owner (US 01.14.01)
 */
@Composable
fun LotteryResultCard(
    campsiteName: String,
    message: String,
    isWin: Boolean,
    reservedText: String?,
    offerStatus: String = LotteryResultNotification.OFFER_PENDING,
    onDecline: () -> Unit = {},
    onReserve: () -> Unit = {},
    messageArea: @Composable () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(campsiteName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            Text(
                text = if (isWin) "You won!" else "Not selected",
                fontWeight = FontWeight.Bold,
                color = if (isWin) AppGreen else Color.DarkGray,
                modifier = Modifier.padding(top = 4.dp).testTag("result_status")
            )
            Text(message, color = Color.DarkGray, modifier = Modifier.padding(top = 2.dp))
            if (isWin) {
                if (reservedText != null) {
                    Text(
                        reservedText,
                        fontWeight = FontWeight.Bold,
                        color = AppGreen,
                        modifier = Modifier.padding(top = 8.dp).testTag("reserved_text")
                    )
                    messageArea()
                } else if (offerStatus == LotteryResultNotification.OFFER_DECLINED) {

                    /** Shows that the winner has declined their reservation offer. */
                    Text(
                        text = "Offer declined",
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .testTag("offer_declined")
                    )

                } else {

                    /** Allows a winner to reserve dates or decline their offer (US 01.04.03). */
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onReserve,
                            colors = greenButtonColors(),
                            modifier = Modifier.testTag("reserve_button")
                        ) {
                            Text("Reserve dates")
                        }

                        OutlinedButton(
                            onClick = onDecline,
                            modifier = Modifier.testTag("decline_button")
                        ) {
                            Text("Decline offer")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Calendar pop-up for a winner to pick their stay (US 02.04.04). Loads the
 * lottery first, then only lets the winner pick days inside its booking
 * period; Reserve stays off until a valid stay is picked.
 *
 * @param entrantId the winner's id
 * @param lotteryId the lottery they won
 * @param onDismiss called when Cancel is pressed
 * @param onReserved called with the saved reservation
 */
@Composable
fun ReserveDatesDialog(
    entrantId: String,
    lotteryId: String,
    onDismiss: () -> Unit,
    onReserved: (Reservation) -> Unit
) {
    var lottery by remember { mutableStateOf<Lottery?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    // Selected campsite for US 01.04.02
    var selectedCampsiteId by remember(lotteryId) { mutableStateOf<String?>(null) }

    LaunchedEffect(lotteryId) {
        LotteryRepository.getById(lotteryId) { found ->
            if (found == null) loadFailed = true else lottery = found
        }
    }

    val loaded = lottery
    if (loaded == null) {
        // Nothing to pick from until the lottery (and its booking period) has loaded
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {},
            dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = AppGreen) } }
        ) {
            Text(
                if (loadFailed) "Could not load the lottery. Try again later." else "Loading the booking period...",
                modifier = Modifier.padding(24.dp)
            )
        }
    } else {
        val multipleCampsites = loaded.campsiteIds.size > 1

        if (multipleCampsites && selectedCampsiteId == null) {
            CampsiteSelectionDialog(
                campsiteIds = loaded.campsiteIds,
                onSelect = { selectedCampsiteId = it },
                onDismiss = onDismiss
            )
        } else {
            BookingPeriodPicker(
                entrantId = entrantId,
                lottery = loaded,
                onDismiss = {
                    if (multipleCampsites) {
                        selectedCampsiteId = null
                    } else {
                        onDismiss()
                    }
                },
                onReserved = onReserved,
                selectedCampsiteId = selectedCampsiteId
                    ?: loaded.campsiteId
            )
        }
    }
}

// Loads the campsite and its reservations, then shows the form; the form needs both to
// know which days can be picked
@Composable
private fun BookingPeriodPicker(
    entrantId: String,
    lottery: Lottery,
    onDismiss: () -> Unit,
    onReserved: (Reservation) -> Unit,
    selectedCampsiteId: String = lottery.campsiteId
) {
    var campsite by remember(selectedCampsiteId) { mutableStateOf<CampsiteModel?>(null) }
    var campsiteFailed by remember(selectedCampsiteId) { mutableStateOf(false) }
    //for us 01.04.01
    var bookedReservations by remember(selectedCampsiteId) { mutableStateOf<List<Reservation>?>(null) }
    var availabilityError by remember(selectedCampsiteId) { mutableStateOf(false) }

    LaunchedEffect(selectedCampsiteId) {
        CampsiteRepository.getById(selectedCampsiteId, onMissing = { campsiteFailed = true }) { found -> campsite = found }
    }

    DisposableEffect(selectedCampsiteId) {
        val listener = ReservationRepository.listenForCampsiteReservations(selectedCampsiteId) { found ->
            availabilityError = found == null
            if (found != null) bookedReservations = found
        }
        onDispose { listener?.remove() }
    }

    val loadedCampsite = campsite
    val loadedReservations = bookedReservations
    if (loadedCampsite == null || loadedReservations == null || availabilityError) {
        val failed = campsiteFailed || availabilityError
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {},
            dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = AppGreen) } }
        ) {
            Text(
                if (failed) "Could not load the dates. Check your connection and try again." else "Loading the dates...",
                modifier = Modifier.padding(24.dp)
            )
        }
    } else {
        BookingForm(
            lottery = lottery,
            campsite = loadedCampsite,
            reservations = loadedReservations,
            entrantId = entrantId,
            campsiteId = selectedCampsiteId,
            onDismiss = onDismiss,
            onReserved = onReserved
        )
    }
}

/**
 * Reserving a stay, in three steps: the days, then guests and rules, then a review
 * (US 01.04.01, 01.04.02, 01.05.01, 02.11.01). Each step says what is missing while
 * its button is off. Does not load anything, so it can be tested on its own.
 *
 * Outstanding issues: None known.
 *
 * @param lottery the lottery the entrant won
 * @param campsite the campsite to reserve
 * @param reservations the campsite's reservations
 * @param entrantId the winner's id
 * @param campsiteId the campsite's id
 * @param onDismiss called when Cancel is pressed
 * @param onReserved called with the saved reservation
 * @param today the first day that can be reserved
 * @param initialStart first day already picked, in milliseconds (midnight UTC), for tests
 * @param initialEnd last day already picked, in milliseconds (midnight UTC), for tests
 * @param save saves the reservation, or gives null; Firestore by default, replaced in tests
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingForm(
    lottery: Lottery,
    campsite: CampsiteModel,
    reservations: List<Reservation>,
    entrantId: String,
    campsiteId: String,
    onDismiss: () -> Unit,
    onReserved: (Reservation) -> Unit,
    today: LocalDate = LocalDate.now(),
    initialStart: Long? = null,
    initialEnd: Long? = null,
    save: (Reservation, (Reservation?) -> Unit) -> Unit = ReservationRepository::save
) {
    val ranges = campsite.getAvailableDateRanges()

    val bookable = remember(lottery, ranges, reservations, today) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                BookingRules.canPick(lottery, ranges, reservations, utcTimeMillis, today)
        }
    }

    // The calendar opens on the first month with a free day, which can be far away
    val firstFree = remember { BookingRules.firstFreeDay(lottery, ranges, reservations, today) }
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStart,
        initialSelectedEndDateMillis = initialEnd,
        initialDisplayedMonthMillis = firstFree,
        selectableDates = bookable
    )
    val start = state.selectedStartDateMillis
    val end = state.selectedEndDateMillis
    val dateProblem = if (firstFree == null) BookingRules.NO_FREE_DAYS
    else BookingRules.dateProblem(lottery, ranges, reservations, start, end, today)

    var choosingGuests by remember { mutableStateOf(false) }
    var guests by remember { mutableStateOf("1") }
    var rulesAgreed by remember { mutableStateOf(false) }
    val guestProblem = BookingRules.guestProblem(guests, campsite.getOccupancy(), rulesAgreed)

    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    // Booking review for US 01.04.02
    var pendingReservation by remember { mutableStateOf<Reservation?>(null) }
    val pending = pendingReservation

    if (pending != null && start != null && end != null) {
        // Step 3: the review
        val nights = ((end - start) / 86_400_000L) + 1
        val subtotal = nights * campsite.getPricePerNight()

        BookCampsiteDialog(
            campsite = campsite,
            reservation = pending,
            nights = nights,
            subtotal = subtotal,
            gst = subtotal * 0.05,
            saving = saving,
            error = error,
            onBook = {
                if (dateProblem != null) {
                    // somebody took the dates while this was open
                    pendingReservation = null
                    choosingGuests = false
                } else {
                    saving = true
                    error = ""
                    save(pending) { saved ->
                        saving = false
                        if (saved != null) {
                            pendingReservation = null
                            onReserved(saved)
                        } else {
                            error = "Could not reserve. The dates may have just been taken, please check and try again."
                        }
                    }
                }
            },
            onBack = {
                pendingReservation = null
                error = ""
            }
        )
        return
    }

    if (choosingGuests && dateProblem == null && start != null && end != null) {
        // Step 2: guests and rules
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Guests and rules") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("${CampsiteForm.millisToDate(start)} to ${CampsiteForm.millisToDate(end)}", fontWeight = FontWeight.Bold)
                    // Guest input for US 01.05.01
                    OutlinedTextField(
                        value = guests,
                        onValueChange = { typed -> if (typed.all { it.isDigit() }) guests = typed },
                        label = { Text("Number of guests") },
                        supportingText = { Text("Maximum guests: ${campsite.getOccupancy()}") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("guests_field")
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { rulesAgreed = !rulesAgreed }
                    ) {
                        Checkbox(
                            checked = rulesAgreed,
                            onCheckedChange = { rulesAgreed = it },
                            modifier = Modifier.testTag("rules_checkbox")
                        )
                        Text("I have read and agree to the campsite rules", fontSize = 14.sp)
                    }
                    if (guestProblem != null) {
                        Text(guestProblem, color = Color(0xFFB3261E), modifier = Modifier.testTag("booking_problem"))
                    }
                    Text("Campsite Rules & Policies", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                    Text(campsite.getRules(), fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = guestProblem == null,
                    onClick = {
                        val nights = ((end - start) / 86_400_000L) + 1
                        pendingReservation = Reservation(
                            entrantId = entrantId,
                            lotteryId = lottery.id,
                            campsiteId = campsiteId,
                            startDate = CampsiteForm.millisToDate(start),
                            endDate = CampsiteForm.millisToDate(end),
                            createdAt = System.currentTimeMillis(),
                            guests = guests.toInt(),
                            rulesAgreed = rulesAgreed,
                            totalCost = nights * campsite.getPricePerNight() * 1.05
                        )
                    },
                    modifier = Modifier.testTag("booking_continue")
                ) { Text("Continue to booking", color = if (guestProblem == null) AppGreen else Color.Gray) }
            },
            dismissButton = {
                TextButton(onClick = { choosingGuests = false }) { Text("Back", color = AppGreen) }
            },
            containerColor = Color.White,
            titleContentColor = Color.DarkGray,
            textContentColor = Color.DarkGray
        )
        return
    }

    // Step 1: the days
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = dateProblem == null,
                onClick = { choosingGuests = true },
                modifier = Modifier.testTag("booking_next")
            ) { Text("Next", color = if (dateProblem == null) AppGreen else Color.Gray) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = AppGreen) } }
    ) {
        Column {
            Text(
                "Booking period: " + WaitlistHelper.bookingPeriodText(lottery),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp).testTag("booking_period_text")
            )
            if (ranges.isNotEmpty()) {
                Text("Campsite open: " + datesText(ranges), fontSize = 13.sp, modifier = Modifier.padding(horizontal = 24.dp))
            }
            Text(
                dateProblem ?: "${CampsiteForm.millisToDate(start ?: 0L)} to ${CampsiteForm.millisToDate(end ?: 0L)}",
                color = if (dateProblem == null) AppGreen else Color(0xFFB3261E),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp).testTag("booking_problem")
            )
            DateRangePicker(
                state = state,
                modifier = Modifier.weight(1f),
                showModeToggle = false,
                title = null,
                headline = null
            )
        }
    }
}

/** Android Studio preview of a winner's and a non-winner's result. */
@Preview(showBackground = true)
@Composable
private fun LotteryResultCardPreview() {
    Column(Modifier.padding(16.dp)) {
        LotteryResultCard(
            "Site 7 – Upper Waterton",
            LotteryResultNotification.WON_MESSAGE,
            true,
            null,
            LotteryResultNotification.OFFER_PENDING,
            {},
            {}
        )

        LotteryResultCard(
            "Site 42 - Lakeview",
            LotteryResultNotification.NOT_SELECTED_MESSAGE,
            false,
            null,
            LotteryResultNotification.OFFER_PENDING,
            {},
            {}
        )
    }
}

/**
 * Puts one lottery's results first, and leaves the rest in order (US 01.03.01).
 *
 * @param results the entrant's lottery results
 * @param lotteryId the lottery to put first, or "" for none
 * @return the same results
 */
fun offerFirst(results: List<LotteryResultNotification>, lotteryId: String): List<LotteryResultNotification> =
    if (lotteryId.isBlank()) results else results.sortedByDescending { it.lotteryId == lotteryId }
