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
 * Outstanding issues: deleting doesn't ask first, an image doesn't say what it
 * belongs to, and a loading error isn't shown.
 *
 * @param toback called to return to the admin home
 */
@Composable
fun ImagesListUI (toback: ()->Unit) {
    var Images by remember { mutableStateOf<List<ImageAdmin>>(emptyList()) }
    var loading by remember {mutableStateOf(true)}
    var message by remember { mutableStateOf("") }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        AdminRepository.gettingAllImages(
            onResult = {result->
                Images = result
                loading = false
            },
            onError = {Error->
                message =Error
                loading = false
            }
        )
    }

    AdminScreen(title = "Uploaded Images", toback = toback) {
        if (loading){ AdminMessage("Loading....") }
        if (!loading && Images.isEmpty()&& message.isBlank()){
            AdminMessage("No Uploaded images found")
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(Images){image->
                AdminCard {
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
                        onClick = {
                            AdminRepository.ImageDelete(
                                image = image,
                                onSuccess = {
                                    Images = Images.filter{
                                        it !=image
                                    }
                                  Toast.makeText(
                                      context,
                                      "Image deleted Successfully",
                                      Toast.LENGTH_LONG
                                  ).show()
                                },
                                onError = {error->
                                   Toast.makeText(
                                       context,
                                       error,
                                       Toast.LENGTH_LONG
                                   ).show()
                                }
                            )
                        }
                    )

                }
                }
            }
        }
    }
}
