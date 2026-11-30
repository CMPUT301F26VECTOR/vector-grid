package com.example.project_halfway

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * The admin's list of campsite owners, where one can be deleted.
 *
 * Outstanding issues: None known.
 *
 * @param toback called to return to the admin home
 * @param listen follows the list and gives back what stops it; Firestore by default, replaced in tests
 * @param delete deletes a profile by id and says whether it worked; Firestore by default, replaced in tests
 */
@Composable
fun OwnerProfileListUI(
    toback:()->Unit,
    listen: ((List<Owner>) -> Unit) -> (() -> Unit) = { onList ->
        val listener = AdminRepository.retrieveAllOwners(onList);
        { listener.remove() }
    },
    delete: (String, (Boolean) -> Unit) -> Unit = AdminRepository::deleteOwner
) {

    var ourOwners by remember { mutableStateOf<List<Owner>>(emptyList()) }
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val stopListening = listen { owners ->
            ourOwners = owners
        }
        onDispose {
            stopListening()
        }
    }


    AdminScreen(title = "Campsite Owners", toback = toback) {
        LazyColumn (modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)){
            items(ourOwners) { owner ->
                OwnerCardUIlIST(currowner = owner,
                    onDelete= {
                        delete(
                            owner.uid,
                            {Success ->
                                if (Success){
                                    Toast.makeText(
                                        context,
                                        "Owner Deleted Successfully",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                               else {
                                   Toast.makeText(context, "Could not delete the owner, please try again.", Toast.LENGTH_LONG).show()
                               }
                            }
                        )
                    })
            }
        }
    }
}
