package com.example.project_halfway

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.project_halfway.ui.theme.Project_halfwayTheme

/**
 * Shows ScanQrScreen in its own screen, opened from the entrant home, and
 * opens CampsiteDetailsActivity for the scanned campsite (US 02.02.01, US 01.12.01).
 *
 * Outstanding issues: none known.
 */
class ScanQrActivity : ComponentActivity() {

    /**
     * Shows the scan screen. The back arrow closes it.
     *
     * @param savedInstanceState saved state from Android (not used)
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Project_halfwayTheme {
                ScanQrScreen(
                    onBackClick = { finish() },
                    onCampsiteFound = { id ->
                        val intent = Intent(this, CampsiteDetailsActivity::class.java)
                        intent.putExtra("campsiteId", id)
                        startActivity(intent)
                    }
                )
            }
        }
    }
}
