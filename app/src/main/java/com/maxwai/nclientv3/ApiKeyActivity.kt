package com.maxwai.nclientv3

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.ui.settings.ApiKeyScreen
import com.maxwai.nclientv3.ui.theme.NClientTheme

class ApiKeyActivity : GeneralActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val autoReturn = intent.getBooleanExtra(EXTRA_AUTO_RETURN, false)
        setContent {
            NClientTheme {
                ApiKeyScreen(
                    showBackButton = true,
                    autoReturnOnSuccess = autoReturn,
                    onBack = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_AUTO_RETURN = "extra_auto_return_on_success"

        fun createIntent(context: Context, autoReturnOnSuccess: Boolean = false): Intent {
            return Intent(context, ApiKeyActivity::class.java).apply {
                putExtra(EXTRA_AUTO_RETURN, autoReturnOnSuccess)
            }
        }
    }
}
