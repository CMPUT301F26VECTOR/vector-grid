package com.example.project_halfway

import androidx.activity.compose.BackHandler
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
 * Outstanding issues: none known.
 *
 * @param toback called to return to the admin home
 * @param load loads every campsite; Firestore by default, replaced in tests
 * @param delete deletes a campsite by id and says whether it worked; Firestore by default, replaced in tests
 * @param loadNames loads user id -> name, to show owners; Firestore by default, replaced in tests
 */
@Composable
fun CampsiteListUI (
    toback: ()->Unit,
    load: ((List<CampsiteModel>) -> Unit) -> Unit = { CampsiteRepository.getAll(db = FirebaseSecurity.adminDB, onResult = it) },
    delete: (String, (Boolean) -> Unit) -> Unit = AdminRepository::campsitedelete,
    loadNames: ((Map<String, String>) -> Unit) -> Unit = NotificationRepository::loadNamesForAdmin
) {

    var ourCampsites by remember { mutableStateOf<List<CampsiteModel>>(emptyList()) }
    // user id -> name, to show each owner
    var names by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        load {output->
            ourCampsites = output
        }
        loadNames { found -> names = found }
    }

    // The campsite whose details are open (US 03.04.01)
    var opened by remember { mutableStateOf<CampsiteModel?>(null) }
    val details = opened
    if (details != null) {
        BackHandler { opened = null }
        CampsiteDetailedCard(
            campsite = details,
            isLotteryActive = false,
            onBackClick = { opened = null },
            onJoinClick = {},
            actionArea = {}
        )
        return
    }

    AdminScreen(title = "Registered Campsites", toback = toback) {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)){items(ourCampsites)
            {
                eachcampsite ->CampsiteCardUI(currentcampsite = eachcampsite,
                    ownerName = NotificationHelper.nameOrId(names, eachcampsite.getOwnerId()),
                    onClick = { opened = eachcampsite },
                    onDelete = {
                        delete(
                            eachcampsite.getId(),
                            {success ->
                                if (success){
                                    ourCampsites = ourCampsites.filter{it.getId() !=eachcampsite.getId()}
                                    Toast.makeText(
                                        context,
                                        "Campsite deleted Successfully!",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } else {
                                    Toast.makeText(context, "Could not delete the campsite, please try again.", Toast.LENGTH_LONG).show()
                                }
                            }
                        )
                    })

            }
        }
    }
}
