package com.example.project_halfway

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Confirms reservation cancellation (US 01.07.01).
 *
 * Outstanding issues: None known.
 *
 * @param campsiteName the reserved campsite's name
 * @param onConfirm called when Cancel reservation is pressed
 * @param onDismiss called when Keep reservation is pressed
 */

@Composable
fun CancellationConfirmationDialog(
    campsiteName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Cancel reservation?")
        },
        text = {
            Text(
                "Are you sure you want to cancel your " +
                        "reservation at $campsiteName? " +
                        "This action cannot be undone."
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC62828),
                    contentColor = Color.White
                )
            ) {
                Text("Cancel reservation")
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF566C11),
                    contentColor = Color.White
                )
            ) {
                Text("Keep reservation")
            }
        }
    )
}