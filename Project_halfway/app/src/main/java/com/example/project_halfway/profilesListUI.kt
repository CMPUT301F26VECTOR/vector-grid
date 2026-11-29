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
 * Outstanding issues: a failed delete still says it worked, because
 * AdminRepository.deleteUser reports success on failure.
 *
 * @param toback called to return to the admin home
 */
@Composable
fun ProfilesListUI(toback:()->Unit) {

    var ourEntrants by remember{ mutableStateOf<List<EntrantProfile>>(emptyList()) }
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val mylistener= AdminRepository.retrieveAllEntrants { entrants->
            ourEntrants = entrants // we here receive the full lsit of entrants
        }
        onDispose{
            mylistener.remove()
        }
    }
    AdminScreen(title = "Entrant Profiles", toback = toback) {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)){
           items(ourEntrants){entrant->
               EntrantCardui(currentrant = entrant,
                   onDelete={
                       AdminRepository.deleteUser(
                           uid = entrant.uid,
                           onDone = {Success->
                               if(Success){
                                   Toast.makeText(
                                       context,
                                       "Entrant Deleted Successfully!",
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
