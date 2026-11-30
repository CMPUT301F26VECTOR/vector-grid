package com.example.project_halfway

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Shared look for the admin's screens, built from the app's green style in
 * AppScreenStyle: the green background, the white title with a back arrow,
 * white rounded cards and the red delete colours.
 *
 * Outstanding issues: None known.
 */

/**
 * An admin screen: the green header with a back arrow, the content, and a white
 * Go Back button, like App Policy and Guidelines. The phone's back button does
 * the same as the back arrow.
 *
 * @param title the screen's title
 * @param toback called to return to the admin home
 * @param content what goes between the header and the button; use
 * Modifier.weight(1f) for a list
 */
@Composable
internal fun AdminScreen(title: String, toback: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = toback)
    LightStatusBarIcons()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppGreen)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        GreenScreenHeader(title = title, onBackClick = toback)
        Spacer(Modifier.height(HeaderGap))
        Column(modifier = Modifier.weight(1f).fillMaxWidth(), content = content)
        Spacer(Modifier.height(HeaderGap))
        Button(
            onClick = toback,
            colors = whiteButtonColors(),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Go Back", fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * A line of white text on the green background, for "Loading..." and messages.
 *
 * @param text the message
 * @param modifier modifier for the text
 */
@Composable
internal fun AdminMessage(text: String, modifier: Modifier = Modifier) {
    Text(text, color = Color.White, modifier = modifier.padding(bottom = 8.dp))
}

/**
 * A white rounded card for one row of an admin list, the same as the
 * campsite and reservation cards.
 *
 * @param modifier modifier for the card
 * @param content what goes in the card
 */
@Composable
internal fun AdminCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), content = content)
    }
}

/**
 * The title on an [AdminCard].
 *
 * @param text the title
 * @param modifier modifier for the text
 */
@Composable
internal fun AdminCardTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1C1B1F), modifier = modifier)
}

/**
 * A grey detail line on an [AdminCard].
 *
 * @param text the line
 */
@Composable
internal fun AdminCardLine(text: String) {
    Text(text, fontSize = 14.sp, color = Color(0xFF5F6368))
}

/**
 * The red bin button on an [AdminCard].
 *
 * @param description what it deletes, for screen readers
 * @param onClick called when it is pressed
 * @param modifier modifier for the button
 */
@Composable
internal fun AdminDeleteButton(description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(Icons.Outlined.Delete, contentDescription = description, tint = Color(0xFFB3261E))
    }
}

/**
 * Asks before something is deleted, in the same colours as Delete Profile.
 *
 * @param title the question's title
 * @param question what is about to be deleted
 * @param onConfirm called when Delete is pressed
 * @param onDismiss called when Cancel is pressed or the pop-up is closed
 */
@Composable
internal fun AdminDeleteDialog(title: String, question: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Delete, contentDescription = "delete icon") },
        title = { Text(title) },
        text = { Text(question) },
        confirmButton = {
            Button(onClick = onConfirm, colors = dangerButtonColors(), modifier = Modifier.testTag("admin_delete_confirm")) {
                Text("Delete")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss, colors = greenOutlinedButtonColors(), modifier = Modifier.testTag("admin_delete_cancel")) {
                Text("Cancel")
            }
        },
        containerColor = Color.White,
        titleContentColor = Color.DarkGray,
        textContentColor = Color.DarkGray
    )
}
