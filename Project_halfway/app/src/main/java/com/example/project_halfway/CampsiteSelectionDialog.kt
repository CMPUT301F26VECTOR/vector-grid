package com.example.project_halfway

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/**
 * US 01.04.02 - Allows a lottery winner to view
 * all campsites and select one to check availability.
 */
@Composable
fun CampsiteSelectionDialog(
    campsiteIds: List<String>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val campsites = remember {
        mutableStateMapOf<String, CampsiteModel>()
    }

    LaunchedEffect(campsiteIds) {
        campsites.clear()

        for (id in campsiteIds) {
            CampsiteRepository.getById(id) { campsite ->
                campsites[id] = campsite
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Choose a campsite")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 450.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("You won! Choose one campsite to reserve.")

                for (id in campsiteIds) {
                    val campsite = campsites[id]

                    if (campsite == null) {
                        Text("Loading campsite...")
                    } else {
                        CampsiteOfferCard(
                            campsite = campsite,
                            onSelect = { onSelect(id) }
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Back", color = AppGreen)
            }
        }
    )
}

/**
 * Displays campsite information and a button
 * to view its available dates.
 */
@Composable
private fun CampsiteOfferCard(
    campsite: CampsiteModel,
    onSelect: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                campsite.getCampsiteName(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Text(campsite.getCampsiteLocation())

            Text("Maximum guests: ${campsite.getOccupancy()}")

            Text(
                String.format(
                    Locale.CANADA,
                    "$%.2f per night",
                    campsite.getPricePerNight()
                )
            )

            Text(
                if (campsite.getRatingCount() == 0) {
                    "Not rated yet"
                } else {
                    String.format(
                        Locale.CANADA,
                        "Rating: %.1f / 5",
                        campsite.getAverageRating()
                    )
                }
            )

            Button(
                onClick = onSelect,
                colors = greenButtonColors(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("View availability")
            }
        }
    }
}