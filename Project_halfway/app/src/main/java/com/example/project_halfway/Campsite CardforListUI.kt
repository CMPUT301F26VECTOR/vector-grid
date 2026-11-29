package com.example.project_halfway

import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * One campsite on the admin's campsite list, with a delete button that asks first.
 *
 * Outstanding issues: none known.
 *
 * @param currentcampsite the campsite to show
 * @param ownerName the owner's name, or "" to show none
 * @param onClick called when the card is pressed, to open its details
 * @param onDelete called once the admin confirms
 */
@Composable
fun CampsiteCardUI (currentcampsite: CampsiteModel,
                    ownerName: String = "",
                    onClick: () -> Unit = {},
                    onDelete: ()-> Unit) {
    // this is a card ui that we have created and we will use this
    //with lazy column to view them
    var openDialog by remember{mutableStateOf(false)}

    AdminCard(modifier = Modifier.clickable(onClick = onClick).testTag("admin_campsite_${currentcampsite.getId()}")) {
        AdminCardTitle(currentcampsite.getCampsiteName())
        if (ownerName.isNotBlank()) AdminCardLine("Owner: $ownerName")
        AdminCardLine("Campground Name: ${currentcampsite.getCampgroundName()}")
        AdminCardLine("Location: ${currentcampsite.getCampsiteLocation()}")
        AdminCardLine("Occupancy: ${currentcampsite.getOccupancy()}")
        AdminCardLine("Description:\n${currentcampsite.getDescription()}")
        AdminCardLine("Campsite Price: ${currentcampsite.getPricePerNight()}")
        AdminDeleteButton("delete Button", onClick = { openDialog = true })
    }

    if (openDialog) {
        AdminDeleteDialog(
            title = "Delete Item",
            question = "Are you sure, you want to delete this Campsite?",
            onConfirm = {
                openDialog = false
                onDelete()
            },
            onDismiss = { openDialog = false }
        )
    }
}
