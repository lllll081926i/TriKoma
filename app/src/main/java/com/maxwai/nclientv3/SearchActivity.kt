package com.maxwai.nclientv3

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.ui.search.SearchScreen
import com.maxwai.nclientv3.ui.theme.NClientTheme

class SearchActivity : GeneralActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NClientTheme {
                SearchScreen(
                    onBack = { finish() },
                    onSubmitSearch = { query, advanced, tags, ranges ->
                        val intent = Intent(this@SearchActivity, MainActivity::class.java).apply {
                            putExtra("$packageName.SEARCHMODE", true)
                            putExtra("$packageName.QUERY", query)
                            putExtra("$packageName.ADVANCED", advanced)
                            if (advanced) {
                                putParcelableArrayListExtra("$packageName.TAGS", tags)
                                putExtra("$packageName.RANGES", ranges)
                            }
                        }
                        startActivity(intent)
                        finish()
                    }
                )
            }
        }
    }
}
