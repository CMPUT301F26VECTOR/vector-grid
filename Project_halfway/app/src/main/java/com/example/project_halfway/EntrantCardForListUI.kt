package com.example.project_halfway

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * One entrant on the admin's list, with a delete button that asks first.
 *
 * Outstanding issues: None known.
 *
 * @param currentrant the entrant to show
 * @param onDelete called once the admin confirms
 */
@Composable
fun EntrantCardui (currentrant: EntrantProfile, onDelete: () -> Unit) {
    var openDialog by remember { mutableStateOf(false) }

    AdminCard {
        AdminCardTitle("Entrant Name: ${currentrant.Name.ifBlank {"Not Updated"}}")
        AdminCardLine("Role: Entrant")
        AdminCardLine("Entrant Email: ${currentrant.EmailAddress.ifBlank {"Not Updated"}}")
        AdminCardLine("Phone Number: ${currentrant.PhoneNumber.ifBlank { "Not Updated" }}")
        AdminDeleteButton("Delete Button", onClick = { openDialog = true })
    }

    if (openDialog) {
        AdminDeleteDialog(
            title = "Delete Entrant",
            question = "Are you sure, you want to delete this Entrant?",
            onConfirm = {
                openDialog = false
                onDelete()
            },
            onDismiss = { openDialog = false }
        )
    }
}

//@Preview(showBackground = true)
//@Composable
//fun samplePreview () {
//    var tester = EntrantProfile(
//        Name  = "Varun",
//        EmailAddress = "vtalwar@ualberta.ca",
//        PhoneNumber = "(647) 907-1230",
//        ProfilePicture = "",
//        uid = "123"
//    )
//    EntrantCardui(tester)
//}