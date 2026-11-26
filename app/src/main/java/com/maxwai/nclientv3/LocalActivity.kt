package com.maxwai.nclientv3

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.ui.downloads.DownloadsScreen
import com.maxwai.nclientv3.ui.theme.NClientTheme

class LocalActivity : GeneralActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NClientTheme {
                DownloadsScreen(
                    showBackButton = true,
                    onBack = { finish() },
                    onOpenLocalGallery = { local ->
                        val i = Intent(this, GalleryActivity::class.java).apply {
                            putExtra("$packageName.GALLERY", local)
                            putExtra("$packageName.ISLOCAL", true)
                        }
                        startActivity(i)
                    }
                )
            }
        }
    }
}
