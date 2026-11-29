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
 * Outstanding issues: a failed delete still says it worked, because
 * AdminRepository.deleteUser reports success on failure.
 *
 * @param toback called to return to the admin home
 */
@Composable
fun OwnerProfileListUI(toback:()->Unit) {

    var ourOwners by remember { mutableStateOf<List<Owner>>(emptyList()) }
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val mylistener = AdminRepository.retrieveAllOwners { owners ->
            ourOwners = owners
        }
        onDispose {
            mylistener.remove()
        }
    }


    AdminScreen(title = "Campsite Owners", toback = toback) {
        LazyColumn (modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)){
            items(ourOwners) { owner ->
                OwnerCardUIlIST(currowner = owner,
                    onDelete= {
                        AdminRepository.deleteUser(
                            uid = owner.uid,
                            onDone = {Success ->
                                if (Success){
                                    Toast.makeText(
                                        context,
                                        "Owner Deleted Successfully",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        )
                    })
            }
        }
    }
}
