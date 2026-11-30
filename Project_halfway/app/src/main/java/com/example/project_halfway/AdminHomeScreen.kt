package com.example.project_halfway

import androidx.compose.material.icons.outlined.Groups
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cabin
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.filled.HolidayVillage
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Hiking
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


/**
 * Admin home: cards for every admin screen, and for using the app as an
 * entrant or a campsite owner with the admin's own account (US 03.11.01), in
 * the same green look as the entrant and owner homes.
 *
 * Outstanding issues: None known.
 *
 * @param onSignOut called when SIGN OUT is pressed
 * @param onUseAsEntrant called when Use App as Entrant is pressed
 * @param onUseAsOwner called when Use App as Campsite Owner is pressed
 */
@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AdminHomeScreen (
    onSignOut:()->Unit={},
    onUseAsEntrant: () -> Unit = {},
    onUseAsOwner: () -> Unit = {}
) {
    // Which admin screen is open, the same way AuthGate does it
    var myScreen by remember{ mutableStateOf("home") }

    when(myScreen) {
        "home" -> {
            LightStatusBarIcons()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppGreen)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            ) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Welcome, Admin!",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(start = 4.dp)
                )
                Spacer(Modifier.height(20.dp))

                // The cards scroll; Sign Out below them always stays on screen
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeCard(
                        icon = Icons.Filled.Cabin,
                        title = "Campsites",
                        subtitle = "See and remove registered campsites",
                        onClick = { myScreen = "campsites" }
                    )
                    // US 03.05.01
                    HomeCard(
                        icon = Icons.Outlined.Groups,
                        title = "All Profiles",
                        subtitle = "Everyone, with their role",
                        onClick = { myScreen = "allProfiles" },
                        modifier = Modifier.testTag("admin_all_profiles_card")
                    )
                    HomeCard(
                        icon = Icons.Outlined.AccountCircle,
                        title = "Entrant Profiles",
                        subtitle = "See and remove entrants",
                        onClick = { myScreen = "profiles" }
                    )
                    HomeCard(
                        icon = Icons.Filled.HolidayVillage,
                        title = "Owner Profiles",
                        subtitle = "See and remove campsite owners",
                        onClick = { myScreen = "Ownerprofiles" }
                    )
                    HomeCard(
                        icon = Icons.Outlined.Image,
                        title = "Uploaded Images",
                        subtitle = "See and remove campsite and profile images",
                        onClick = { myScreen = "Images" }
                    )
                    // US 03.10.01
                    HomeCard(
                        icon = Icons.Outlined.RateReview,
                        title = "Reviews",
                        subtitle = "See and remove entrants' reviews",
                        onClick = { myScreen = "Reviews" }
                    )
                    // US 03.09.01
                    HomeCard(
                        icon = Icons.Outlined.StarOutline,
                        title = "Ratings",
                        subtitle = "See and remove campsite ratings",
                        onClick = { myScreen = "Ratings" }
                    )
                    // US 02.05.01: draw a lottery now
                    HomeCard(
                        icon = Icons.Outlined.EmojiEvents,
                        title = "Lotteries",
                        subtitle = "See every lottery and draw winners",
                        onClick = { myScreen = "Lotteries" },
                        modifier = Modifier.testTag("admin_lotteries_card")
                    )
                    // Parneet: US 03.08.01
                    HomeCard(
                        icon = Icons.Outlined.Notifications,
                        title = "Notification Logs",
                        subtitle = "Every notification the app sent",
                        onClick = { myScreen = "NotificationLogs" }
                    )
                    // Parneet: US 03.12.01
                    HomeCard(
                        icon = Icons.Outlined.Forum,
                        title = "Owner Message Logs",
                        subtitle = "Messages owners sent to entrants",
                        onClick = { myScreen = "MessageLogs" }
                    )
                    // US 03.11.01: use the app with the admin's own account
                    HomeCard(
                        icon = Icons.Outlined.Hiking,
                        title = "Use App as Entrant",
                        subtitle = "Browse campsites and join lotteries",
                        onClick = onUseAsEntrant,
                        modifier = Modifier.testTag("admin_use_as_entrant")
                    )
                    HomeCard(
                        icon = Icons.Filled.AddLocationAlt,
                        title = "Use App as Campsite Owner",
                        subtitle = "Register campsites and run lotteries",
                        onClick = onUseAsOwner,
                        modifier = Modifier.testTag("admin_use_as_owner")
                    )
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onSignOut() },
                    colors = whiteButtonColors(),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("SIGN OUT", fontWeight = FontWeight.Bold)
                }
            }
        }

        "campsites" -> {
            CampsiteListUI(
                toback = { myScreen = "home" }
            )
        }

        "allProfiles" -> {
            AdminProfilesScreen(
                toback = { myScreen = "home" }
            )
        }

        "profiles" -> {
            ProfilesListUI(
                toback = { myScreen = "home" }
            )
        }


        "Ownerprofiles" ->{
            OwnerProfileListUI(
                toback = {myScreen = "home"}
            )
        }

        "Images" -> {
            ImagesListUI(
                toback = { myScreen = "home" }
            )
        }

        "Reviews" -> {
            AdminReviewsScreen(
                toback = { myScreen = "home" }
            )
        }

        "Lotteries" -> {
            AdminLotteriesScreen(
                toback = { myScreen = "home" }
            )
        }

        "Ratings" -> {
            AdminRatingsScreen(
                toback = { myScreen = "home" }
            )
        }

        // Parneet: the two log screens (US 03.08.01, US 03.12.01)
        "NotificationLogs" -> {
            NotificationLogsUI(
                ownerMessagesOnly = false,
                toback = { myScreen = "home" }
            )
        }

        "MessageLogs" -> {
            NotificationLogsUI(
                ownerMessagesOnly = true,
                toback = { myScreen = "home" }
            )
        }
    }
}