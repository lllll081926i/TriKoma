package com.maxwai.nclientv3

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.ui.other.HistoryScreen
import com.maxwai.nclientv3.ui.theme.NClientTheme
import com.maxwai.nclientv3.utility.Utility

class HistoryActivity : GeneralActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NClientTheme {
                HistoryScreen(
                    showBackButton = true,
                    onBack = { finish() },
                    onOpenGalleryById = { gid ->
                        val i = Intent(this, GalleryActivity::class.java).apply {
                            data = Uri.parse("${Utility.getBaseUrl()}g/$gid")
                        }
                        startActivity(i)
                    }
                )
            }
        }
    }
}
