package com.example.project_halfway

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp


/**
 * The admin's list of every campsite, where one can be deleted.
 *
 * Outstanding issues: a failed delete shows no message.
 *
 * @param toback called to return to the admin home
 */
@Composable
fun CampsiteListUI (toback: ()->Unit) {

    var ourCampsites by remember { mutableStateOf<List<CampsiteModel>>(emptyList()) }
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        CampsiteRepository.getAll {output->
            ourCampsites = output
        }
    }
    AdminScreen(title = "Registered Campsites", toback = toback) {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)){items(ourCampsites)
            {
                eachcampsite ->CampsiteCardUI(currentcampsite = eachcampsite,
                    onDelete = {
                        AdminRepository.campsitedelete(
                            campsiteId = eachcampsite.getId(),
                            onDone = {success ->
                                if (success){
                                    ourCampsites = ourCampsites.filter{it.getId() !=eachcampsite.getId()}
                                    Toast.makeText(
                                        context,
                                        "Campsite deleted Successfully!",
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
