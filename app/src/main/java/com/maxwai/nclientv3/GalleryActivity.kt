package com.maxwai.nclientv3

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.maxwai.nclientv3.api.components.GenericGallery
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.ui.gallery.GalleryDetailScreen
import com.maxwai.nclientv3.ui.gallery.GalleryDetailViewModel
import com.maxwai.nclientv3.ui.navigation.NavTransferCache
import com.maxwai.nclientv3.ui.theme.NClientTheme

class GalleryActivity : GeneralActivity() {
    private val viewModel: GalleryDetailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val gal: GenericGallery? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("$packageName.GALLERY", GenericGallery::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra("$packageName.GALLERY")
        }
        val isLocal = intent.getBooleanExtra("$packageName.ISLOCAL", false)
        val zoom = intent.getIntExtra("$packageName.ZOOM", 0)
        val transferKey = gal?.let { NavTransferCache.putGallery(it) }

        viewModel.load(
            galleryId = gal?.id ?: -1,
            isLocal = isLocal,
            localFolderPath = null,
            transferKey = transferKey,
            deepLinkUri = intent.data
        )

        if (zoom > 0 && gal != null) {
            val zIntent = Intent(this, ZoomActivity::class.java).apply {
                putExtra("$packageName.GALLERY", gal)
                putExtra("$packageName.PAGE", zoom)
            }
            startActivity(zIntent)
        }

        setContent {
            NClientTheme {
                GalleryDetailScreen(
                    viewModel = viewModel,
                    showBackButton = true,
                    onBack = { finish() },
                    onOpenTag = { tag ->
                        val i = Intent(this@GalleryActivity, MainActivity::class.java).apply {
                            putExtra("$packageName.TAG", tag)
                            putExtra("$packageName.ISBYTAG", true)
                        }
                        startActivity(i)
                    },
                    onOpenRelatedGallery = { related ->
                        val i = Intent(this@GalleryActivity, GalleryActivity::class.java).apply {
                            putExtra("$packageName.GALLERY", related)
                        }
                        startActivity(i)
                    },
                    onOpenRelatedLocal = { folder ->
                        val local = com.maxwai.nclientv3.api.local.LocalGallery(folder)
                        val i = Intent(this@GalleryActivity, GalleryActivity::class.java).apply {
                            putExtra("$packageName.GALLERY", local)
                            putExtra("$packageName.ISLOCAL", true)
                        }
                        startActivity(i)
                    },
                    onOpenComments = { id ->
                        val i = Intent(this@GalleryActivity, CommentActivity::class.java).apply {
                            putExtra("$packageName.GALLERYID", id)
                        }
                        startActivity(i)
                    },
                    onOpenApiKey = {
                        startActivity(ApiKeyActivity.createIntent(this@GalleryActivity, autoReturnOnSuccess = true))
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshMeta()
    }
}
