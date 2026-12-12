package com.maxwai.nclientv3.settings

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import com.maxwai.nclientv3.PINActivity
import com.maxwai.nclientv3.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 全局后台隐私遮罩、多任务伪装（计算器一致化）与后台超时自动重锁管理器。
 * 通过 Application.ActivityLifecycleCallbacks 精确区分“真正切后台”与“应用内/系统弹窗（分享、权限、选文件夹）”，
 * 消除误弹遮罩与跨 Activity 漏保护。
 */
object PrivacyLockManager {
    private const val REAUTH_GRACE_MS = 15_000L

    private val _isAppBackgrounded = MutableStateFlow(false)
    val isAppBackgrounded: StateFlow<Boolean> = _isAppBackgrounded.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _hideMultitask = MutableStateFlow(true)
    val hideMultitask: StateFlow<Boolean> = _hideMultitask.asStateFlow()

    private val _isDisguisedAsCalculator = MutableStateFlow(false)
    val isDisguisedAsCalculator: StateFlow<Boolean> = _isDisguisedAsCalculator.asStateFlow()

    private var startedActivities = 0
    private var lastBackgroundedAtMs = 0L
    private var isChangingConfigurations = false
    private var hasAuthenticatedThisSession = false
    private var initialized = false

    @JvmStatic
    fun init(application: Application) {
        if (initialized) return
        initialized = true
        refreshFromPrefs(application)
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

            override fun onActivityStarted(activity: Activity) {
                if (isChangingConfigurations) {
                    isChangingConfigurations = false
                    return
                }
                val wasBackgrounded = startedActivities == 0
                startedActivities++
                if (wasBackgrounded) {
                    _isAppBackgrounded.value = false
                    if (activity !is PINActivity && shouldReauthenticateOnReturn(activity)) {
                        _isLocked.value = true
                        activity.startActivity(PINActivity.createReauthIntent(activity))
                    }
                }
            }

            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit

            override fun onActivityStopped(activity: Activity) {
                if (activity.isChangingConfigurations) {
                    isChangingConfigurations = true
                    return
                }
                startedActivities = (startedActivities - 1).coerceAtLeast(0)
                if (startedActivities == 0) {
                    lastBackgroundedAtMs = SystemClock.elapsedRealtime()
                    _isAppBackgrounded.value = true
                }
            }

            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    @JvmStatic
    fun refreshFromPrefs(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences("Settings", Context.MODE_PRIVATE)
        _hideMultitask.value = prefs.getBoolean(context.getString(R.string.preference_key_hide_multitasking), true)
        _isDisguisedAsCalculator.value = prefs.getBoolean(context.getString(R.string.preference_key_fake_icon), false)
    }

    @JvmStatic
    fun setHideMultitask(enabled: Boolean) {
        _hideMultitask.value = enabled
    }

    @JvmStatic
    fun setDisguisedAsCalculator(enabled: Boolean) {
        _isDisguisedAsCalculator.value = enabled
    }

    @JvmStatic
    fun onUnlocked() {
        hasAuthenticatedThisSession = true
        _isLocked.value = false
        lastBackgroundedAtMs = 0L
    }

    @JvmStatic
    fun getTaskLabel(context: Context): String {
        return context.getString(
            if (_isDisguisedAsCalculator.value) R.string.app_name_fake_calculator else R.string.app_name
        )
    }

    @JvmStatic
    fun getTaskIconRes(): Int {
        return if (_isDisguisedAsCalculator.value) R.mipmap.ic_launcher_calculator else R.mipmap.ic_launcher
    }

    private fun shouldReauthenticateOnReturn(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences("Settings", Context.MODE_PRIVATE)
        val useCredentials = prefs.getBoolean(context.getString(R.string.preference_key_has_credentials), false)
        if (!useCredentials) return false
        // Cold-starting any exported Deep Link Activity without passing PINActivity first must still authenticate
        if (!hasAuthenticatedThisSession) return true
        if (lastBackgroundedAtMs <= 0L) return false
        return (SystemClock.elapsedRealtime() - lastBackgroundedAtMs) >= REAUTH_GRACE_MS
    }
}
