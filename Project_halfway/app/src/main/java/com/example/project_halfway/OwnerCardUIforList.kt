package com.example.project_halfway

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * One owner on the admin's list, with a delete button that asks first.
 *
 * Outstanding issues: none known.
 *
 * @param currowner the owner to show
 * @param onDelete called once the admin confirms
 */
@Composable
fun OwnerCardUIlIST (currowner: Owner, onDelete: () -> Unit) {
    var openDialog by remember { mutableStateOf(false) }

    AdminCard {
        AdminCardTitle("Owner's Name: ${currowner.Name}")
        AdminCardLine("Role: Campsite owner")
        AdminCardLine("Email Address: ${currowner.EmailAddress}")
        AdminDeleteButton("Delete Button", onClick = { openDialog = true })
    }

    if (openDialog) {
        AdminDeleteDialog(
            title = "Delete Owner",
            question = "Are you sure, you want to delete this Owner?",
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
//fun samplecard () {
//    val tester = Owner(
//        Name = "Varun",
//        EmailAddress = "vtalwar@ualberta.ca",
//        ProfilePictureURL = "",
//        uid = "xyz"
//    )
//
//    OwnerCardUIlIST(tester,
//        onDelete = )
//}