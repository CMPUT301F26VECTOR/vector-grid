package com.example.project_halfway

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlin.math.cos

/** Shown before the entrant has allowed the app to use their location. */
const val LOCATION_NEEDED = "Allow your location to see the campsites near you. It stays on your phone and isn't saved."

/** Shown when location is turned off in the phone's settings. */
const val LOCATION_OFF = "Location is turned off. Turn it on in your phone's settings, then try again."

/** Shown when the phone couldn't find its position. */
const val LOCATION_NOT_FOUND = "Could not find your location. Please try again."

/**
 * The entrant's map of campsites within a radius of their phone (WOW factor: Map view).
 * The entrant picks the radius; the map shows their position, the radius and a pin for
 * each campsite inside it, and the list under it has the distances, nearest first.
 * Browse Campsites opens it.
 *
 * It asks for the location permission when it opens. The position is kept in memory
 * only while the screen is open.
 *
 * Outstanding issues: the map is an empty grid in a build without a Google Maps key
 * (see README); the list still works. The position is found once, so a moving entrant
 * has to press Find me again.
 *
 * @param campsites every campsite
 * @param onBackClick called when the back arrow or the phone's back button is pressed
 * @param onCampsiteClick called with the campsite the entrant opens
 * @param radiusKm the chosen radius in kilometres
 * @param onRadiusChange called with the radius the entrant picks
 * @param loading true while the campsites are loading
 * @param loadError shown instead of the count if the campsites couldn't be loaded, or ""
 * @param locationAllowed says whether the app may use the location; Android's answer when null
 * @param askForLocation asks for the permission and gives the answer; Android's dialog when null
 * @param findLocation finds the phone and gives back what stops it; DeviceLocation when null
 * @param map draws the map from the position, radius and campsites; a Google Map by default,
 * replaced in tests
 */
@Composable
fun CampsiteMapScreen(
    campsites: List<CampsiteModel>,
    onBackClick: () -> Unit,
    onCampsiteClick: (CampsiteModel) -> Unit,
    radiusKm: Int = NearbyCampsites.DEFAULT_RADIUS_KM,
    onRadiusChange: (Int) -> Unit = {},
    loading: Boolean = false,
    loadError: String = "",
    locationAllowed: (() -> Boolean)? = null,
    askForLocation: (((Boolean) -> Unit) -> Unit)? = null,
    findLocation: (((LocationResult) -> Unit) -> (() -> Unit))? = null,
    map: @Composable (LocationResult.Found, Int, List<NearbyCampsite>, (CampsiteModel) -> Unit) -> Unit =
        { position, radius, nearby, onOpen -> NearbyMap(position, radius, nearby, onOpen) }
) {
    val context = LocalContext.current
    val isAllowed = { locationAllowed?.invoke() ?: DeviceLocation.hasPermission(context) }

    var allowed by remember { mutableStateOf(isAllowed()) }
    // Kept through a screen rotation, so Android's dialog isn't opened twice
    var asked by rememberSaveable { mutableStateOf(false) }
    // null while the phone is being found
    var result by remember { mutableStateOf<LocationResult?>(null) }
    // goes up to look again
    var attempt by remember { mutableIntStateOf(0) }

    val permissionDialog = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        allowed = isAllowed()
    }

    fun ask() {
        asked = true
        if (askForLocation != null) askForLocation { answer -> allowed = answer }
        else permissionDialog.launch(DeviceLocation.PERMISSIONS)
    }

    // Looks again, and notices a permission that was changed in the settings
    fun retry() {
        allowed = isAllowed()
        attempt++
    }

    LaunchedEffect(Unit) { if (!allowed && !asked) ask() }

    DisposableEffect(allowed, attempt) {
        result = null
        val stop = if (!allowed) {
            {}
        } else if (findLocation != null) {
            findLocation { found -> result = found }
        } else {
            DeviceLocation.find(context) { found -> result = found }
        }
        onDispose { stop() }
    }

    BackHandler(onBack = onBackClick)
    LightStatusBarIcons()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppGreen)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        GreenScreenHeader(title = "Campsites Near You", onBackClick = onBackClick)

        val current = result
        when {
            !allowed -> MapMessage(LOCATION_NEEDED) {
                MapButton("Allow location", "map_allow") { if (isAllowed()) retry() else ask() }
                // Android stops showing its dialog after it is refused twice
                MapButton("Open settings", "map_settings") {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    )
                }
                MapButton("Try again", "map_retry") { retry() }
            }

            current == null -> MapMessage("Finding your location...") {}

            current is LocationResult.TurnedOff -> MapMessage(LOCATION_OFF) {
                MapButton("Open location settings", "map_location_settings") {
                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                }
                MapButton("Try again", "map_retry") { retry() }
            }

            current is LocationResult.Found -> {
                val nearby = remember(campsites, current, radiusKm) {
                    NearbyCampsites.within(campsites, current.latitude, current.longitude, radiusKm.toDouble())
                }
                RadiusChips(radiusKm, onRadiusChange)
                Box(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(16.dp)).testTag("nearby_map")) {
                    map(current, radiusKm, nearby, onCampsiteClick)
                }
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        when {
                            loading -> "Loading campsites..."
                            loadError != "" -> loadError
                            else -> NearbyCampsites.countText(nearby.size, radiusKm)
                        },
                        color = Color.White,
                        modifier = Modifier.weight(1f).testTag("nearby_count")
                    )
                    Text(
                        "Find me again",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { retry() }.padding(start = 12.dp).testTag("map_find_again")
                    )
                }
                NearbyList(nearby, NearbyCampsites.withoutLocation(campsites), onCampsiteClick, Modifier.weight(1f))
            }

            else -> MapMessage(LOCATION_NOT_FOUND) { MapButton("Try again", "map_retry") { retry() } }
        }
    }
}

// The radiuses to choose from, in one row that scrolls sideways
@Composable
private fun RadiusChips(radiusKm: Int, onRadiusChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (choice in NearbyCampsites.RADIUS_CHOICES_KM) {
            FilterChip(
                selected = choice == radiusKm,
                onClick = { onRadiusChange(choice) },
                label = { Text("$choice km") },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.White.copy(alpha = 0.18f),
                    labelColor = Color.White,
                    selectedContainerColor = Color.White,
                    selectedLabelColor = AppGreen
                ),
                modifier = Modifier.testTag("radius_$choice")
            )
        }
    }
}

// The campsites inside the radius, nearest first, and how many can't be on the map
@Composable
private fun NearbyList(
    nearby: List<NearbyCampsite>,
    withoutLocation: Int,
    onCampsiteClick: (CampsiteModel) -> Unit,
    modifier: Modifier
) {
    LazyColumn(modifier = modifier.fillMaxWidth().testTag("nearby_list"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(nearby) { found ->
            AdminCard(
                modifier = Modifier.clickable { onCampsiteClick(found.campsite) }.testTag("nearby_${found.campsite.getId()}")
            ) {
                AdminCardTitle(found.campsite.getCampsiteName())
                AdminCardLine(NearbyCampsites.distanceText(found.distanceKm))
                AdminCardLine(found.campsite.getCampsiteLocation())
            }
        }
        if (withoutLocation > 0) {
            item {
                Text(
                    if (withoutLocation == 1) "1 campsite has no map location." else "$withoutLocation campsites have no map location.",
                    color = Color.White,
                    modifier = Modifier.testTag("nearby_without_location")
                )
            }
        }
    }
}

// A message with buttons under it, instead of the map
@Composable
private fun MapMessage(text: String, buttons: @Composable () -> Unit) {
    Spacer(Modifier.height(HeaderGap))
    WhitePanel {
        Text(text, modifier = Modifier.testTag("map_message"))
        buttons()
    }
}

@Composable
private fun MapButton(text: String, tag: String, onClick: () -> Unit) {
    Button(onClick = onClick, colors = greenButtonColors(), modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag(tag)) {
        Text(text)
    }
}

/**
 * The map on CampsiteMapScreen: the entrant in blue, the radius as a circle, and a red
 * pin for each campsite. Pressing a pin shows its name, and pressing the name opens it.
 * Tests and previews get a placeholder (see LocalShowRealMaps).
 *
 * Outstanding issues: needs a Google Maps key in local.properties (see README).
 *
 * @param position where the entrant is
 * @param radiusKm the radius in kilometres
 * @param nearby the campsites inside it
 * @param onOpen called with the campsite whose name is pressed
 */
@Composable
fun NearbyMap(
    position: LocationResult.Found,
    radiusKm: Int,
    nearby: List<NearbyCampsite>,
    onOpen: (CampsiteModel) -> Unit
) {
    if (LocalInspectionMode.current || !LocalShowRealMaps.current) {
        MapPlaceholder(Modifier.fillMaxSize())
        return
    }

    val me = LatLng(position.latitude, position.longitude)
    val cameraPositionState = rememberCameraPositionState { this.position = CameraPosition.fromLatLngZoom(me, 7f) }
    var mapLoaded by remember { mutableStateOf(false) }

    // Zoom so the whole circle fits, whenever the position or the radius changes
    LaunchedEffect(mapLoaded, me, radiusKm) {
        if (mapLoaded) cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(radiusBounds(me, radiusKm), 40), 600)
    }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        uiSettings = MapUiSettings(zoomControlsEnabled = true, mapToolbarEnabled = false),
        onMapLoaded = { mapLoaded = true }
    ) {
        Circle(
            center = me,
            radius = radiusKm * 1000.0,
            fillColor = AppGreen.copy(alpha = 0.12f),
            strokeColor = AppGreen,
            strokeWidth = 4f
        )
        Marker(
            state = rememberUpdatedMarkerState(position = me),
            title = "You are here",
            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
        )
        for (found in nearby) {
            val place = found.campsite.mapPosition() ?: continue
            key(found.campsite.getId()) {
                Marker(
                    state = rememberUpdatedMarkerState(position = place),
                    title = found.campsite.getCampsiteName(),
                    snippet = NearbyCampsites.distanceText(found.distanceKm),
                    onInfoWindowClick = { onOpen(found.campsite) }
                )
            }
        }
    }
}

/**
 * The box around a circle, so the map can zoom to fit it.
 *
 * @param center the middle of the circle
 * @param radiusKm the circle's radius in kilometres
 * @return the box
 */
fun radiusBounds(center: LatLng, radiusKm: Int): LatLngBounds {
    val kmPerDegree = 111.32
    val latitudeSpan = radiusKm / kmPerDegree
    // a degree of longitude gets shorter towards the poles
    val longitudeSpan = radiusKm / (kmPerDegree * cos(Math.toRadians(center.latitude)).coerceAtLeast(0.05))
    return LatLngBounds(
        LatLng(center.latitude - latitudeSpan, center.longitude - longitudeSpan),
        LatLng(center.latitude + latitudeSpan, center.longitude + longitudeSpan)
    )
}
