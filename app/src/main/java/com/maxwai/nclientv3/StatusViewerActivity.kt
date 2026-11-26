package com.maxwai.nclientv3

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.ui.other.StatusViewerScreen
import com.maxwai.nclientv3.ui.theme.NClientTheme

class StatusViewerActivity : GeneralActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialName = intent.getStringExtra("$packageName.STATUSNAME")
        setContent {
            NClientTheme {
                StatusViewerScreen(
                    initialStatusName = initialName,
                    showBackButton = true,
                    onBack = { finish() },
                    onManageStatuses = { startActivity(Intent(this, StatusManagerActivity::class.java)) },
                    onOpenGallery = { g ->
                        val i = Intent(this, GalleryActivity::class.java).apply {
                            putExtra("$packageName.GALLERY", g)
                        }
                        startActivity(i)
                    }
                )
            }
        }
    }
}
