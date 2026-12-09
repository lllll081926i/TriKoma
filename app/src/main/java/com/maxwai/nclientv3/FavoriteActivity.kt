package com.maxwai.nclientv3

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.ui.favorites.FavoritesScreen
import com.maxwai.nclientv3.ui.theme.NClientTheme

class FavoriteActivity : GeneralActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NClientTheme {
                FavoritesScreen(
                    showBackButton = true,
                    onBack = { finish() },
                    onOpenGallery = { g ->
                        val i = Intent(this, GalleryActivity::class.java).apply {
                            putExtra("$packageName.GALLERY", g)
                        }
                        startActivity(i)
                    },
                    onOpenOnlineFavorites = {
                        val i = Intent(this, MainActivity::class.java).apply {
                            putExtra("$packageName.FAVORITE", true)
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
