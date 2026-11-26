package com.maxwai.nclientv3

import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.maxwai.nclientv3.api.components.Gallery
import com.maxwai.nclientv3.api.components.GenericGallery
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.files.GalleryFolder
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.ui.reader.ZoomReaderScreen
import com.maxwai.nclientv3.ui.theme.NClientTheme

class ZoomActivity : GeneralActivity() {
    companion object {
        private const val VOLUME_SIDE_KEY = "volumeSide"
    }

    private var upPressed = false
    private var downPressed = false
    private var volumeSide = true
    private var pageDeltaTrigger by mutableStateOf(0 to 0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("Settings", 0)
        volumeSide = preferences.getBoolean(VOLUME_SIDE_KEY, true)

        if (Global.isLockScreen()) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        val gallery: GenericGallery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("$packageName.GALLERY", GenericGallery::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra("$packageName.GALLERY")
        } ?: Gallery.emptyGallery()

        val directory: GalleryFolder? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("$packageName.DIRECTORY", GalleryFolder::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra("$packageName.DIRECTORY")
        }

        val initialPageZero = ((intent.extras?.getInt("$packageName.PAGE", 1) ?: 1) - 1).coerceAtLeast(0)

        setContent {
            NClientTheme {
                ZoomReaderScreen(
                    gallery = gallery,
                    directory = directory,
                    initialPageZeroBased = initialPageZero,
                    externalPageDeltaTrigger = pageDeltaTrigger,
                    onBack = { finish() }
                )
            }
        }
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (Global.volumeOverride()) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    upPressed = false
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    downPressed = false
                    return true
                }
            }
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (Global.volumeOverride()) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    upPressed = true
                    pageDeltaTrigger = (if (volumeSide) 1 else -1) to System.nanoTime()
                    if (upPressed && downPressed) flipVolumeSide()
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    downPressed = true
                    pageDeltaTrigger = (if (!volumeSide) 1 else -1) to System.nanoTime()
                    if (upPressed && downPressed) flipVolumeSide()
                    return true
                }
            }
        }
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_PAGE_DOWN -> {
                pageDeltaTrigger = 1 to System.nanoTime()
                return true
            }
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_PAGE_UP -> {
                pageDeltaTrigger = -1 to System.nanoTime()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun flipVolumeSide() {
        volumeSide = !volumeSide
        getSharedPreferences("Settings", 0).edit().putBoolean(VOLUME_SIDE_KEY, volumeSide).apply()
        Toast.makeText(
            this,
            if (volumeSide) R.string.next_page_volume_up else R.string.next_page_volume_down,
            Toast.LENGTH_SHORT
        ).show()
    }
}
