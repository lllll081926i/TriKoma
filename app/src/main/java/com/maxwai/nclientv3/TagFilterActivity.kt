package com.maxwai.nclientv3

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.ui.tags.TagFilterScreen
import com.maxwai.nclientv3.ui.theme.NClientTheme

class TagFilterActivity : GeneralActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialTab = resolveTabFromDeepLink(intent?.data?.path)
        setContent {
            NClientTheme {
                TagFilterScreen(
                    initialTabIndex = initialTab,
                    showBackButton = true,
                    onBack = { finish() },
                    onOpenApiKey = { startActivity(ApiKeyActivity.createIntent(this, autoReturnOnSuccess = true)) }
                )
            }
        }
    }

    private fun resolveTabFromDeepLink(path: String?): Int {
        val normalized = path?.lowercase().orEmpty()
        return when {
            normalized.contains("/tags") -> 1
            normalized.contains("/artists") -> 2
            normalized.contains("/characters") -> 3
            normalized.contains("/parodies") -> 4
            normalized.contains("/groups") -> 5
            else -> 0
        }
    }
}
