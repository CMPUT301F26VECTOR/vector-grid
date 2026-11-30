package com.example.project_halfway

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.time.LocalDate

private const val RATED_PREFS = "rated_stays"
private const val RATED_KEY = "reservation_ids"

/**
 * The rating part of the entrant's campsite details (US 01.13.01). It only shows
 * for an entrant with a past stay at the campsite, and each stay is rated once.
 *
 * Outstanding issues: which stays were rated is remembered on this phone only.
 *
 * @param campsiteId id of the campsite being rated
 * @param onRated called after a rating is saved, so the average can be loaded again
 * @param entrantId id of the signed-in entrant; blank means nobody is signed in
 * @param loadReservations loads the entrant's reservations; Firestore by default, replaced in tests
 * @param save saves the stars and says whether it worked; Firestore by default, replaced in tests
 */
@Composable
fun RatingSection(
    campsiteId: String,
    onRated: () -> Unit = {},
    entrantId: String = FirebaseSecurity.auth.currentUser?.uid ?: "",
    loadReservations: (String, (List<Reservation>) -> Unit) -> Unit = { id, onResult ->
        ReservationRepository.getForEntrant(id, onResult)
    },
    save: (String, Int, (Boolean) -> Unit) -> Unit = { id, stars, onDone ->
        RatingRepository.add(id, stars, onDone = onDone)
    }
) {
    val prefs = LocalContext.current.getSharedPreferences(RATED_PREFS, Context.MODE_PRIVATE)
    var stay by remember(campsiteId) { mutableStateOf<Reservation?>(null) }
    var stars by remember(campsiteId) { mutableStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var message by remember(campsiteId) { mutableStateOf("") }

    LaunchedEffect(campsiteId, entrantId) {
        if (entrantId.isNotBlank()) {
            loadReservations(entrantId) { found ->
                val rated = prefs.getStringSet(RATED_KEY, emptySet()) ?: emptySet()
                stay = RatingRepository.stayToRate(found, campsiteId, LocalDate.now().toString(), rated)
            }
        }
    }

    val chosen = stay
    if (chosen == null && message == "") return

    Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
        if (chosen != null) {
            Text("Rate your stay", style = MaterialTheme.typography.titleMedium)
            Row {
                for (star in 1..5) {
                    IconButton(
                        onClick = { stars = star },
                        enabled = !saving,
                        modifier = Modifier.testTag("rating_star_$star")
                    ) {
                        Icon(
                            if (star <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = if (star == 1) "1 star" else "$star stars",
                            tint = Color(0xFFFFC107)
                        )
                    }
                }
            }
            Button(
                onClick = {
                    saving = true
                    message = "Saving..."
                    save(campsiteId, stars) { worked ->
                        saving = false
                        if (worked) {
                            val rated = prefs.getStringSet(RATED_KEY, emptySet()) ?: emptySet()
                            prefs.edit().putStringSet(RATED_KEY, rated + chosen.id).apply()
                            stay = null
                            message = "Thanks for your rating!"
                            onRated()
                        } else {
                            message = "Could not save your rating, please try again."
                        }
                    }
                },
                enabled = stars > 0 && !saving,
                colors = greenButtonColors(),
                modifier = Modifier.fillMaxWidth().testTag("rating_submit")
            ) { Text("Submit rating") }
        }
        if (message != "") Text(message, modifier = Modifier.testTag("rating_message"))
    }
}
