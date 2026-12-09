package com.maxwai.nclientv3

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.ui.other.RandomScreen
import com.maxwai.nclientv3.ui.theme.NClientTheme

class RandomActivity : GeneralActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NClientTheme {
                RandomScreen(
                    showBackButton = true,
                    onBack = { finish() },
                    onOpenGallery = { g ->
                        val i = Intent(this, GalleryActivity::class.java).apply {
                            putExtra("$packageName.GALLERY", g)
                        }
                        startActivity(i)
                    },
                    onOpenApiKey = {
                        startActivity(ApiKeyActivity.createIntent(this, autoReturnOnSuccess = true))
                    }
                )
            }
        }
    }
}
