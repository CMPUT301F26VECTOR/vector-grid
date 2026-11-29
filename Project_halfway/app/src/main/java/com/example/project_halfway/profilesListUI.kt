package com.example.project_halfway

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * The admin's list of entrants, where one can be deleted.
 *
 * Outstanding issues: none known.
 *
 * @param toback called to return to the admin home
 * @param listen follows the list and gives back what stops it; Firestore by default, replaced in tests
 * @param delete deletes a profile by id and says whether it worked; Firestore by default, replaced in tests
 */
@Composable
fun ProfilesListUI(
    toback:()->Unit,
    listen: ((List<EntrantProfile>) -> Unit) -> (() -> Unit) = { onList ->
        val listener = AdminRepository.retrieveAllEntrants(onList);
        { listener.remove() }
    },
    delete: (String, (Boolean) -> Unit) -> Unit = AdminRepository::deleteUser
) {

    var ourEntrants by remember{ mutableStateOf<List<EntrantProfile>>(emptyList()) }
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val stopListening = listen { entrants->
            ourEntrants = entrants // we here receive the full lsit of entrants
        }
        onDispose{
            stopListening()
        }
    }
    AdminScreen(title = "Entrant Profiles", toback = toback) {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)){
           items(ourEntrants){entrant->
               EntrantCardui(currentrant = entrant,
                   onDelete={
                       delete(
                           entrant.uid,
                           {Success->
                               if(Success){
                                   Toast.makeText(
                                       context,
                                       "Entrant Deleted Successfully!",
                                       Toast.LENGTH_LONG
                                   ).show()
                               }
                               else {
                                   Toast.makeText(context, "Could not delete the entrant, please try again.", Toast.LENGTH_LONG).show()
                               }
                           }
                       )
                   })
           }

        }
    }
}
