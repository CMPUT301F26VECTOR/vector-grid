package com.example.project_halfway

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Admin screen that lists every review and lets the admin remove one (US 03.10.01).
 * Loads from [AdminReviewRepository]; the drawing is in [AdminReviewsList].
 *
 * Outstanding issues: removing a review doesn't ask first, and a review doesn't
 * show its campsite or who wrote it.
 *
 * @param toback called when the admin taps the back arrow or Go Back
 */
@Composable
fun AdminReviewsScreen(toback: () -> Unit = {}) {
    var reviews by remember { mutableStateOf(listOf<Review>()) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        AdminReviewRepository.getAll(
            onResult = { reviews = it; loading = false },
            onError = { message = it; loading = false }
        )
    }

    AdminScreen(title = "Reviews", toback = toback) {
        if (loading) {
            AdminMessage("Loading reviews...")
        } else {
            AdminReviewsList(
                reviews = reviews,
                message = message,
                onRemove = { review ->
                    AdminReviewRepository.delete(review.id) { ok ->
                        if (ok) {
                            reviews = reviews.filter { it.id != review.id }
                            message = "Review removed"
                        } else {
                            message = "Could not remove the review, please try again."
                        }
                    }
                }
            )
        }
    }
}

/**
 * Only draws the reviews, so tests can use fake data.
 *
 * @param reviews the reviews, in the order to show them
 * @param message shown above the list, or "" for none
 * @param onRemove called with the review to remove
 */
@Composable
fun AdminReviewsList(
    reviews: List<Review>,
    message: String,
    onRemove: (Review) -> Unit
) {
    Column {
        if (message.isNotEmpty()) {
            AdminMessage(message, modifier = Modifier.testTag("admin_review_message"))
        }
        if (reviews.isEmpty()) {
            AdminMessage("No reviews yet", modifier = Modifier.testTag("admin_review_empty"))
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(reviews) { review ->
                AdminCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(review.text, modifier = Modifier.weight(1f))
                    Button(
                        onClick = { onRemove(review) },
                        colors = dangerButtonColors(),
                        modifier = Modifier.testTag("admin_review_remove_${review.id}")
                    ) { Text("Remove") }
                }
                }
            }
        }
    }
}