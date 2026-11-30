package com.example.project_halfway

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.project_halfway.ui.theme.Project_halfwayTheme

/**
 * Opens the "My Reservations & Entries" screen (MyEntriesScreen). Started by
 * the "My Reservations & Entries" card on the entrant home screen. The back
 * arrow closes it. A win's notification opens it on the Lottery tab (US 01.03.01).
 *
 * Used for US 01.02.01, US 01.02.02 and US 01.03.01.
 *
 * Outstanding issues: None known.
 *
 *
 * **AI assistance (Parneet Kaur):** part of this code was written with Claude; Parneet tested it and checked that it works.
 *
 * Anthropic. (2026). *Claude* (Claude Opus 5.5) [Large language model]. https://claude.ai
 */

class MyEntriesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Project_halfwayTheme {
                MyEntriesScreen(
                    onBackClick = { finish() },
                    startTab = intent.getIntExtra(EXTRA_TAB, WAITLISTED_TAB),
                    offerLotteryId = intent.getStringExtra(EXTRA_LOTTERY_ID) ?: ""
                )
            }
        }
    }

    /** Which tab to open, and how to open a win's offer. */
    companion object {
        private const val EXTRA_TAB = "tab"
        private const val EXTRA_LOTTERY_ID = "lotteryId"

        /** The position of the Waitlisted tab, which opens first. */
        const val WAITLISTED_TAB = 1

        /** The position of the Lottery tab, where offers are. */
        const val LOTTERY_TAB = 2

        /**
         * Makes the intent that opens a win's offer on the Lottery tab (US 01.03.01).
         *
         * @param context the app context
         * @param lotteryId the lottery that was won, or "" if not known
         * @return the intent
         */
        fun offerIntent(context: Context, lotteryId: String): Intent {
            return Intent(context, MyEntriesActivity::class.java)
                .putExtra(EXTRA_TAB, LOTTERY_TAB)
                .putExtra(EXTRA_LOTTERY_ID, lotteryId)
        }
    }
}
