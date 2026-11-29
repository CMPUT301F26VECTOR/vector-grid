package com.example.project_halfway

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage


/**
 * The admin's list of every uploaded campsite and profile image, where one can
 * be deleted.
 *
 * Outstanding issues: none known.
 *
 * @param toback called to return to the admin home
 * @param load loads every image, or gives an error; Firestore by default, replaced in tests
 * @param delete deletes one image; Storage and Firestore by default, replaced in tests
 */
@Composable
fun ImagesListUI (
    toback: ()->Unit,
    load: ((List<ImageAdmin>) -> Unit, (String) -> Unit) -> Unit = AdminRepository::gettingAllImages,
    delete: (ImageAdmin, () -> Unit, (String) -> Unit) -> Unit = AdminRepository::ImageDelete
) {
    var Images by remember { mutableStateOf<List<ImageAdmin>>(emptyList()) }
    var loading by remember {mutableStateOf(true)}
    var message by remember { mutableStateOf("") }
    val context = LocalContext.current
    // The image whose delete button was pressed, while the admin is asked (US 03.03.01)
    var confirming by remember { mutableStateOf<ImageAdmin?>(null) }
    val chosen = confirming
    if (chosen != null) {
        AdminDeleteDialog(
            title = "Delete Image",
            question = "Are you sure you want to delete this image? ${chosen.label}",
            onConfirm = {
                confirming = null
                delete(
                    chosen,
                    {
                        Images = Images.filter { it != chosen }
                        Toast.makeText(context, "Image deleted Successfully", Toast.LENGTH_LONG).show()
                    },
                    { error -> Toast.makeText(context, error, Toast.LENGTH_LONG).show() }
                )
            },
            onDismiss = { confirming = null }
        )
    }

    LaunchedEffect(Unit) {
        load(
            {result->
                Images = result
                loading = false
            },
            {Error->
                message =Error
                loading = false
            }
        )
    }

    AdminScreen(title = "Uploaded Images", toback = toback) {
        if (loading){ AdminMessage("Loading....") }
        if (message.isNotBlank()) { AdminMessage(message) }
        if (!loading && Images.isEmpty()&& message.isBlank()){
            AdminMessage("No Uploaded images found")
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(Images){image->
                AdminCard {
                if (image.label.isNotBlank()) AdminCardTitle(image.label)
                Row(modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ){
                    AsyncImage(
                        model = image.imageURL,
                        contentDescription = "Image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(140.dp).clip(RoundedCornerShape(12.dp))
                    )
                    AdminDeleteButton(
                        description = "Delete Image",
                        onClick = { confirming = image }
                    )

                }
                }
            }
        }
    }
}
