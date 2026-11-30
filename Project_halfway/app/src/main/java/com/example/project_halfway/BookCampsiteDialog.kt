package com.example.project_halfway

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

/**
 * US 01.04.02 - Displays the booking details
 * before the entrant confirms their reservation.
 *
 * Outstanding issues: None known.
 *
 * @param campsite the campsite being reserved
 * @param reservation the reservation that is about to be saved
 * @param nights how many nights are charged
 * @param subtotal the price before tax
 * @param gst the tax
 * @param saving true while it is being saved; turns the buttons off
 * @param error shown under the total, or "" for none
 * @param onBook called when Book now is pressed
 * @param onBack called when Back is pressed
 */
@Composable
fun BookCampsiteDialog(
    campsite: CampsiteModel,
    reservation: Reservation,
    nights: Long,
    subtotal: Double,
    gst: Double,
    saving: Boolean,
    error: String,
    onBook: () -> Unit,
    onBack: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!saving) onBack()
        },
        title = {
            Text("Book Campsite")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    campsite.getCampsiteName(),
                    fontWeight = FontWeight.Bold
                )

                Text(campsite.getCampsiteLocation())
                Text("Guests: ${reservation.guests}")
                Text("From: ${reservation.startDate}")
                Text("To: ${reservation.endDate}")

                HorizontalDivider()

                Text(
                    "$nights nights at " +
                            bookingPrice(campsite.getPricePerNight()) +
                            " = " + bookingPrice(subtotal)
                )

                Text("GST (5%): ${bookingPrice(gst)}")

                HorizontalDivider()

                Text(
                    "Total: ${bookingPrice(reservation.totalCost)}",
                    fontWeight = FontWeight.Bold
                )

                if (error.isNotEmpty()) {
                    Text(error, color = Color.Red)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onBook,
                enabled = !saving,
                colors = greenButtonColors()
            ) {
                Text(if (saving) "Booking..." else "Book now")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onBack,
                enabled = !saving
            ) {
                Text("Back", color = AppGreen)
            }
        }
    )
}

private fun bookingPrice(amount: Double): String {
    return String.format(Locale.CANADA, "$%.2f", amount)
}