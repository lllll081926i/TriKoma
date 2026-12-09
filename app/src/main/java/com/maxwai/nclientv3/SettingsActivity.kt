package com.maxwai.nclientv3

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.ui.components.AppUpdateDialogHost
import com.maxwai.nclientv3.ui.settings.SettingsScreen
import com.maxwai.nclientv3.ui.settings.SettingsSection
import com.maxwai.nclientv3.ui.theme.NClientTheme

class SettingsActivity : GeneralActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val typeOrdinal = intent.getIntExtra("$packageName.TYPE", SettingsSection.MAIN.ordinal)
        val section = SettingsSection.entries.getOrElse(typeOrdinal) { SettingsSection.MAIN }

        setContent {
            NClientTheme {
                SettingsScreen(
                    section = section,
                    showBackButton = true,
                    onBack = { finish() },
                    onOpenSubSection = { sub ->
                        val i = Intent(this, SettingsActivity::class.java).apply {
                            putExtra("$packageName.TYPE", sub.ordinal)
                        }
                        startActivity(i)
                    },
                    onOpenApiKey = { startActivity(ApiKeyActivity.createIntent(this, autoReturnOnSuccess = false)) },
                    onOpenStatuses = { startActivity(Intent(this, StatusManagerActivity::class.java)) }
                )
                AppUpdateDialogHost()
            }
        }
    }
}
