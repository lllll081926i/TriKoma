package com.maxwai.nclientv3

import android.os.Bundle
import androidx.activity.compose.setContent
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.ui.other.StatusManagerScreen
import com.maxwai.nclientv3.ui.theme.NClientTheme

class StatusManagerActivity : GeneralActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NClientTheme {
                StatusManagerScreen(
                    showBackButton = true,
                    onBack = { finish() }
                )
            }
        }
    }
}
