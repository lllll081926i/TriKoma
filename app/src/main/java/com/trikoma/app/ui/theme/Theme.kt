package com.trikoma.app.ui.theme

import android.app.Activity
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trikoma.app.R
import com.trikoma.app.settings.PrivacyLockManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 8dp-grid spacing tokens aligned with Material Design 3 Expressive guidance.
 */
object MdSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
}

/**
 * MD3 Motion tokens (Emphasized & Standard easing + Expressive spring physics).
 */
object NClientMotion {
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    const val DurationShort = 150
    const val DurationMedium = 260
    const val DurationEnter = 320
    const val DurationExit = 180
    const val DurationLong = 420
    const val DurationNavTab = 200
    const val DurationNavPush = 260
    const val DurationNavPop = 220
    const val DurationSharedBounds = 340

    /**
     * Material 3 Expressive 双轨物理弹簧：
     * - Spatial（空间弹簧）：dampingRatio < 1，带恰当弹性过冲，仅用于位移/缩放/尺寸/旋转；
     * - Effects（效果弹簧）：dampingRatio = 1（临界阻尼），零过冲，用于透明度/颜色/遮罩。
     */
    fun <T> fastSpatial() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = 700f
    )

    fun <T> defaultSpatial() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 440f
    )

    fun <T> slowSpatial() = spring<T>(
        dampingRatio = 0.82f,
        stiffness = 280f
    )

    fun <T> fastEffects() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 900f
    )

    fun <T> defaultEffects() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 520f
    )

    fun <T> expressiveSpring() = fastSpatial<T>()

    fun <T> snappySpring() = defaultEffects<T>()

    fun <T> gentleSpring() = defaultSpatial<T>()

    fun <T> enterTween() = tween<T>(
        durationMillis = DurationEnter,
        easing = EmphasizedDecelerate
    )

    fun <T> exitTween() = tween<T>(
        durationMillis = DurationExit,
        easing = EmphasizedAccelerate
    )

    fun <T> quickTween() = tween<T>(
        durationMillis = DurationShort,
        easing = StandardEasing
    )
}

/**
 * 120Hz 零重组卡片触感按压微缩放：
 * 延迟在 `graphicsLayer {}` 绘制阶段读取按压缩放值，不触发布局与重组。
 */
fun Modifier.tactilePressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.972f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = NClientMotion.fastSpatial(),
        label = "tactilePressScale"
    )
    this.graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}

enum class AppThemeMode(val prefValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    BLACK("black");

    companion object {
        fun fromPrefs(context: Context): AppThemeMode {
            val prefs = context.getSharedPreferences("Settings", Context.MODE_PRIVATE)
            val isBlack = prefs.getBoolean(context.getString(R.string.preference_key_black_theme), false)
            if (isBlack) return BLACK
            val saved = prefs.getString(context.getString(R.string.preference_key_theme_select), "system")
            return entries.firstOrNull { it.prefValue == saved } ?: SYSTEM
        }
    }
}

data class ThemeUiConfig(
    val mode: AppThemeMode = AppThemeMode.SYSTEM,
    val dynamicColor: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
)

object ThemeStateHolder {
    private const val KEY_DYNAMIC_COLOR = "dynamic_color_enabled"

    private val _config = MutableStateFlow(ThemeUiConfig())
    val config: StateFlow<ThemeUiConfig> = _config.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences("Settings", Context.MODE_PRIVATE)
        val defaultDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        _config.value = ThemeUiConfig(
            mode = AppThemeMode.fromPrefs(context),
            dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, defaultDynamic)
        )
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        val prefs = context.getSharedPreferences("Settings", Context.MODE_PRIVATE)
        prefs.edit()
            .putString(context.getString(R.string.preference_key_theme_select), mode.prefValue)
            .putBoolean(context.getString(R.string.preference_key_black_theme), mode == AppThemeMode.BLACK)
            .apply()
        _config.value = _config.value.copy(mode = mode)
    }

    fun setDynamicColor(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences("Settings", Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
        _config.value = _config.value.copy(dynamicColor = enabled)
    }
}

// Expressive Crimson/Rose + Slate baseline palette inspired by NClient identity
private val LightColors = lightColorScheme(
    primary = Color(0xFFB3264E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9DF),
    onPrimaryContainer = Color(0xFF3F0016),
    secondary = Color(0xFF75565E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD9E1),
    onSecondaryContainer = Color(0xFF2B151B),
    tertiary = Color(0xFF7A5732),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCBC),
    onTertiaryContainer = Color(0xFF2C1600),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFFF8F7),
    onBackground = Color(0xFF22191B),
    surface = Color(0xFFFFF8F7),
    onSurface = Color(0xFF22191B),
    surfaceVariant = Color(0xFFF3DDE0),
    onSurfaceVariant = Color(0xFF524346),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF0F2),
    surfaceContainer = Color(0xFFFAEAEC),
    surfaceContainerHigh = Color(0xFFF4E4E6),
    surfaceContainerHighest = Color(0xFFEFDFE1),
    outline = Color(0xFF847375),
    outlineVariant = Color(0xFFD6C2C4),
    inverseSurface = Color(0xFF382E30),
    inverseOnSurface = Color(0xFFFFECEE),
    inversePrimary = Color(0xFFFFB2C1)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB2C1),
    onPrimary = Color(0xFF660026),
    primaryContainer = Color(0xFF900D38),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFFE4BDC5),
    onSecondary = Color(0xFF432930),
    secondaryContainer = Color(0xFF5B3F46),
    onSecondaryContainer = Color(0xFFFFD9E1),
    tertiary = Color(0xFFECBE91),
    onTertiary = Color(0xFF462A09),
    tertiaryContainer = Color(0xFF5F401D),
    onTertiaryContainer = Color(0xFFFFDCBC),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF191113),
    onBackground = Color(0xFFEFDFE1),
    surface = Color(0xFF191113),
    onSurface = Color(0xFFEFDFE1),
    surfaceVariant = Color(0xFF524346),
    onSurfaceVariant = Color(0xFFD6C2C4),
    surfaceContainerLowest = Color(0xFF140C0E),
    surfaceContainerLow = Color(0xFF22191B),
    surfaceContainer = Color(0xFF261D1F),
    surfaceContainerHigh = Color(0xFF312829),
    surfaceContainerHighest = Color(0xFF3D3234),
    outline = Color(0xFF9F8C8F),
    outlineVariant = Color(0xFF524346),
    inverseSurface = Color(0xFFEFDFE1),
    inverseOnSurface = Color(0xFF382E30),
    inversePrimary = Color(0xFFB3264E)
)

private fun ColorScheme.toAmoledBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF121214),
    surfaceContainerHigh = Color(0xFF1A1A1E),
    surfaceContainerHighest = Color(0xFF232328)
)

val NClientShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val NClientTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 44.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NClientTheme(
    forceDark: Boolean? = null,
    showPrivacyShield: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val themeConfig by ThemeStateHolder.config.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()

    val isDark = forceDark ?: when (themeConfig.mode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK, AppThemeMode.BLACK -> true
    }

    // Pass targetScheme directly without 9 root animateColorAsState calls so theme switches never trigger 60fps full-app recomposition
    val targetScheme = remember(themeConfig.dynamicColor, themeConfig.mode, isDark, context) {
        val baseScheme = when {
            themeConfig.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            isDark -> DarkColors
            else -> LightColors
        }
        if (isDark && themeConfig.mode == AppThemeMode.BLACK) {
            baseScheme.toAmoledBlack()
        } else {
            baseScheme
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        val targetBgArgb = targetScheme.background.toArgb()
        val isDisguised by PrivacyLockManager.isDisguisedAsCalculator.collectAsStateWithLifecycle()
        LaunchedEffect(isDark, targetBgArgb, isDisguised, view) {
            val activity = view.context as? Activity ?: return@LaunchedEffect
            val window = activity.window ?: return@LaunchedEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
            window.decorView.setBackgroundColor(targetBgArgb)
            val taskLabel = PrivacyLockManager.getTaskLabel(activity)
            val taskIcon = PrivacyLockManager.getTaskIconRes()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val desc = android.app.ActivityManager.TaskDescription.Builder()
                    .setLabel(taskLabel)
                    .setIcon(taskIcon)
                    .setPrimaryColor(targetBgArgb)
                    .setBackgroundColor(targetBgArgb)
                    .build()
                activity.setTaskDescription(desc)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                window.statusBarColor = AndroidColor.TRANSPARENT
                window.navigationBarColor = AndroidColor.TRANSPARENT
            }
        }
    }

    MaterialExpressiveTheme(
        colorScheme = targetScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = NClientShapes,
        typography = NClientTypography
    ) {
        if (!showPrivacyShield) {
            content()
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                com.trikoma.app.ui.components.ImagePolicyProvider(content)
                GlobalPrivacyShieldHost()
            }
        }
    }
}

@Composable
private fun GlobalPrivacyShieldHost() {
    val isAppBackgrounded by PrivacyLockManager.isAppBackgrounded.collectAsStateWithLifecycle()
    val isAppLocked by PrivacyLockManager.isLocked.collectAsStateWithLifecycle()
    val hideMultitaskEnabled by PrivacyLockManager.hideMultitask.collectAsStateWithLifecycle()
    val isDisguised by PrivacyLockManager.isDisguisedAsCalculator.collectAsStateWithLifecycle()
    val visible = isAppLocked || (isAppBackgrounded && hideMultitaskEnabled)

    // 锁定态拦截系统返回键，防止在隐私屏背后误触发页面回退
    BackHandler(enabled = visible) {}

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(NClientMotion.quickTween()),
        exit = fadeOut(NClientMotion.quickTween()),
        modifier = Modifier.fillMaxSize()
    ) {
        val bgBrush = Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surfaceContainerLowest,
                MaterialTheme.colorScheme.background,
                MaterialTheme.colorScheme.surfaceContainerLow
            )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                // Consume all touches so locked/backgrounded content can never be tapped through
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.padding(MdSpacing.xl)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 36.dp, vertical = 32.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isDisguised) Icons.Rounded.Calculate else Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(MdSpacing.md))
                    Text(
                        text = if (isDisguised) stringResource(R.string.app_name_fake_calculator) else stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!isDisguised) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.privacy_shield_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
