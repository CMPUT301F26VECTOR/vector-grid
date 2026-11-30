package com.example.project_halfway

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat

/** The answer to "where is this phone?" (WOW factor: Map view). */
sealed interface LocationResult {

    /**
     * The phone's position.
     *
     * @property latitude its latitude
     * @property longitude its longitude
     */
    data class Found(val latitude: Double, val longitude: Double) : LocationResult

    /** Location is turned off in the phone's settings. */
    data object TurnedOff : LocationResult

    /** Location is on, but no position came in time. */
    data object NotFound : LocationResult
}

/**
 * Gets the phone's position from Android's own location service (WOW factor: Map view).
 * The position is only given to the caller; it is never saved or sent to Firebase.
 *
 * Outstanding issues: indoors or on a new emulator it can take up to 30 seconds.
 */
object DeviceLocation {

    /** The permissions to ask for. Android lets the entrant allow only the approximate one. */
    val PERMISSIONS = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)

    /**
     * Says whether the app may use the location, precise or approximate.
     *
     * @param context the screen that wants it
     * @return true if either permission is allowed
     */
    fun hasPermission(context: Context): Boolean = PERMISSIONS.any { allowed(context, it) }

    /**
     * Finds the phone's position once. Call it only when hasPermission is true.
     *
     * @param context the screen that wants it
     * @param onResult gets the position or why there is none, on the main thread
     * @return call it to stop looking, for example when the screen closes
     */
    fun find(context: Context, onResult: (LocationResult) -> Unit): () -> Unit {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (!LocationManagerCompat.isLocationEnabled(manager)) {
            onResult(LocationResult.TurnedOff)
            return {}
        }
        val providers = providers(context).filter { it in manager.allProviders && manager.isProviderEnabled(it) }
        val cancel = CancellationSignal()
        tryNext(context, manager, providers, cancel, onResult)
        return { cancel.cancel() }
    }

    // Asks one provider; if it has no position, asks the next one
    @SuppressLint("MissingPermission") // hasPermission is checked, and SecurityException is caught
    private fun tryNext(
        context: Context,
        manager: LocationManager,
        providers: List<String>,
        cancel: CancellationSignal,
        onResult: (LocationResult) -> Unit
    ) {
        if (cancel.isCanceled) return
        val provider = providers.firstOrNull()
        if (provider == null) {
            onResult(lastKnown(context, manager) ?: LocationResult.NotFound)
            return
        }
        try {
            LocationManagerCompat.getCurrentLocation(manager, provider, cancel, ContextCompat.getMainExecutor(context)) { found: Location? ->
                if (cancel.isCanceled) return@getCurrentLocation
                if (found != null) onResult(LocationResult.Found(found.latitude, found.longitude))
                else tryNext(context, manager, providers.drop(1), cancel, onResult)
            }
        } catch (e: SecurityException) {
            tryNext(context, manager, providers.drop(1), cancel, onResult)
        }
    }

    // The newest position any provider remembers, used when none has a fresh one
    @SuppressLint("MissingPermission")
    private fun lastKnown(context: Context, manager: LocationManager): LocationResult? = providers(context)
        .filter { it in manager.allProviders }
        .mapNotNull { try { manager.getLastKnownLocation(it) } catch (e: SecurityException) { null } }
        .maxByOrNull { it.time }
        ?.let { LocationResult.Found(it.latitude, it.longitude) }

    // The best provider first. The satellite one needs the precise permission on older phones.
    private fun providers(context: Context): List<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
        if (allowed(context, Manifest.permission.ACCESS_FINE_LOCATION)) add(LocationManager.GPS_PROVIDER)
    }

    private fun allowed(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
