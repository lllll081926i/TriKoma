package com.maxwai.nclientv3

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.ui.other.BookmarkScreen
import com.maxwai.nclientv3.ui.theme.NClientTheme

class BookmarkActivity : GeneralActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NClientTheme {
                BookmarkScreen(
                    showBackButton = true,
                    onBack = { finish() },
                    onOpenInspector = { insp ->
                        val i = Intent(this, MainActivity::class.java).apply {
                            putExtra("$packageName.BYBOOKMARK", true)
                            putExtra("$packageName.INSPECTOR", insp)
                        }
                        startActivity(i)
                    }
                )
            }
        }
    }
}
