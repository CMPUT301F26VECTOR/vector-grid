package com.example.project_halfway

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Admin screen that shows the ratings of every campsite and lets the admin
 * remove one rating (US 03.09.01). Loads from [AdminRatingRepository]; the
 * drawing is in [AdminRatingsList].
 *
 * Outstanding issues: removing a rating doesn't ask first.
 *
 * @param toback called when the admin taps the back arrow or Go Back
 */
@Composable
fun AdminRatingsScreen(toback: () -> Unit = {}) {
    var campsites by remember { mutableStateOf(listOf<CampsiteModel>()) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }

    fun load() {
        AdminRatingRepository.getCampsites(
            onResult = { campsites = it; loading = false },
            onError = { message = it; loading = false }
        )
    }

    LaunchedEffect(Unit) { load() }

    AdminScreen(title = "Ratings", toback = toback) {
        if (loading) {
            AdminMessage("Loading ratings...")
        } else {
            AdminRatingsList(
                campsites = campsites,
                message = message,
                onRemove = { campsite, index ->
                    AdminRatingRepository.removeRating(campsite, index) { ok ->
                        if (ok) {
                            message = "Rating removed"
                            load()
                        } else {
                            message = "Could not remove the rating, please try again."
                        }
                    }
                }
            )
        }
    }
}

/**
 * Only draws the campsites that have ratings, so tests can use fake data.
 *
 * @param campsites every campsite; ones with no ratings are left out
 * @param message shown above the list, or "" for none
 * @param onRemove called with the campsite and which of its ratings to remove
 */
@Composable
fun AdminRatingsList(
    campsites: List<CampsiteModel>,
    message: String,
    onRemove: (CampsiteModel, Int) -> Unit
) {
    val rated = campsites.filter { it.getRatings().isNotEmpty() }

    Column {
        if (message.isNotEmpty()) {
            AdminMessage(message, modifier = Modifier.testTag("admin_rating_message"))
        }
        if (rated.isEmpty()) {
            AdminMessage("No ratings yet", modifier = Modifier.testTag("admin_rating_empty"))
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(rated) { campsite ->
                AdminCard {
                    AdminCardTitle(campsite.getCampsiteName())
                    campsite.getRatings().forEachIndexed { index, rating ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("$rating stars", color = Color(0xFF5F6368))
                            Button(
                                onClick = { onRemove(campsite, index) },
                                colors = dangerButtonColors(),
                                modifier = Modifier.testTag(
                                    "admin_rating_remove_${campsite.getId()}_$index"
                                )
                            ) { Text("Remove") }
                        }
                    }
                }
            }
        }
    }
}