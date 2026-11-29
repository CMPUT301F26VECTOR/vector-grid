package com.example.project_halfway

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Admin screen that lists every profile with its role; pressing one opens its
 * details (US 03.05.01). Removing is on the entrant and owner lists.
 *
 * Outstanding issues: none known.
 *
 * @param toback called to return to the admin home
 * @param listen follows the list and gives back what stops it; Firestore by default, replaced in tests
 */
@Composable
fun AdminProfilesScreen(
    toback: () -> Unit,
    listen: ((List<AdminProfile>) -> Unit) -> (() -> Unit) = { onList ->
        val listener = AdminRepository.retrieveAllProfiles(onList);
        { listener.remove() }
    }
) {
    var profiles by remember { mutableStateOf<List<AdminProfile>>(emptyList()) }
    var opened by remember { mutableStateOf<AdminProfile?>(null) }

    DisposableEffect(Unit) {
        val stopListening = listen { found -> profiles = found.sortedBy { it.name.lowercase() } }
        onDispose { stopListening() }
    }

    val details = opened
    if (details != null) {
        AlertDialog(
            onDismissRequest = { opened = null },
            title = { Text(details.name.ifBlank { "No name" }) },
            text = {
                Column(modifier = Modifier.testTag("admin_profile_details")) {
                    Text("Role: ${details.roleLabel()}")
                    Text("Email: ${details.email.ifBlank { "Not set" }}")
                    Text("Phone: ${details.phone.ifBlank { "Not set" }}")
                    Text("Id: ${details.uid}")
                }
            },
            confirmButton = { TextButton(onClick = { opened = null }) { Text("Close", color = AppGreen) } },
            containerColor = Color.White,
            titleContentColor = Color.DarkGray,
            textContentColor = Color.DarkGray
        )
    }

    AdminScreen(title = "All Profiles", toback = toback) {
        if (profiles.isEmpty()) AdminMessage("No profiles yet")
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(profiles) { profile ->
                AdminCard(modifier = Modifier.clickable { opened = profile }.testTag("admin_profile_${profile.uid}")) {
                    AdminCardTitle(profile.name.ifBlank { "No name" })
                    AdminCardLine(profile.roleLabel())
                }
            }
        }
    }
}
