package com.maxwai.nclientv3

import android.os.Bundle
import androidx.activity.compose.setContent
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.ui.comments.CommentScreen
import com.maxwai.nclientv3.ui.theme.NClientTheme

class CommentActivity : GeneralActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val galleryId = intent.getIntExtra("$packageName.GALLERYID", -1)
        if (galleryId == -1) {
            finish()
            return
        }
        setContent {
            NClientTheme {
                CommentScreen(
                    galleryId = galleryId,
                    showBackButton = true,
                    onBack = { finish() },
                    onOpenApiKey = {
                        startActivity(ApiKeyActivity.createIntent(this, autoReturnOnSuccess = true))
                    }
                )
            }
        }
    }
}
