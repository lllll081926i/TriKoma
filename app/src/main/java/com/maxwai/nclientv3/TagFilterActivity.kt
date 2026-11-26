package com.maxwai.nclientv3

import android.os.Bundle
import androidx.activity.compose.setContent
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.ui.tags.TagFilterScreen
import com.maxwai.nclientv3.ui.theme.NClientTheme

class TagFilterActivity : GeneralActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NClientTheme {
                TagFilterScreen(
                    showBackButton = true,
                    onBack = { finish() }
                )
            }
        }
    }
}
