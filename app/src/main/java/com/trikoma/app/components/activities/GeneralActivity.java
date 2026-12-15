package com.trikoma.app.components.activities;

import android.app.ActivityManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Display;
import android.view.WindowManager;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.trikoma.app.R;
import com.trikoma.app.settings.Global;
import com.trikoma.app.settings.PrivacyLockManager;
import com.trikoma.app.ui.theme.AppThemeMode;
import com.trikoma.app.ui.theme.ThemeStateHolder;

public abstract class GeneralActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        enableHighRefreshRate();
        syncPrivacyProtectionFlag();
        applyRecentsAppearance();
    }

    /**
     * 主动向系统与高刷屏幕（LTPO / 120Hz / 144Hz）申请当前分辨率下的最高刷新率模式，
     * 避免国产定制 ROM 对未知包名默认锁定 60Hz。
     */
    protected void enableHighRefreshRate() {
        try {
            Display display = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display = getDisplay();
            }
            if (display == null) {
                WindowManager wm = getWindowManager();
                if (wm != null) {
                    @SuppressWarnings("deprecation")
                    Display d = wm.getDefaultDisplay();
                    display = d;
                }
            }
            if (display != null) {
                Display.Mode current = display.getMode();
                Display.Mode[] supported = display.getSupportedModes();
                Display.Mode best = current;
                if (supported != null && current != null) {
                    for (Display.Mode mode : supported) {
                        if (mode.getPhysicalWidth() == current.getPhysicalWidth()
                            && mode.getPhysicalHeight() == current.getPhysicalHeight()
                            && mode.getRefreshRate() > best.getRefreshRate()) {
                            best = mode;
                        }
                    }
                }
                if (best != null) {
                    WindowManager.LayoutParams lp = getWindow().getAttributes();
                    if (lp.preferredDisplayModeId != best.getModeId()
                        || lp.preferredRefreshRate != best.getRefreshRate()) {
                        lp.preferredDisplayModeId = best.getModeId();
                        lp.preferredRefreshRate = best.getRefreshRate();
                        getWindow().setAttributes(lp);
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                getWindow().setFrameRateBoostOnTouchEnabled(true);
            }
        } catch (Throwable ignored) {
        }
    }

    protected void syncPrivacyProtectionFlag() {
        boolean hide = Global.hideMultitask();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+: 使用系统原生 Recents 截图拦截，并避免 FLAG_SECURE 产生丑陋的纯白/蓝色系统占位条
            setRecentsScreenshotEnabled(!hide);
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        } else {
            if (hide) {
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            } else {
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
            }
        }
    }

    /**
     * 同步系统多任务卡片顶栏与背景色到当前 MD3 主题（消除旧版 holo_blue_bright 蓝条与刺眼白底）。
     */
    protected void applyRecentsAppearance() {
        AppThemeMode mode = ThemeStateHolder.INSTANCE.getConfig().getValue().getMode();
        boolean isNight = (getResources().getConfiguration().uiMode
            & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
            == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        boolean dark = mode == AppThemeMode.DARK || mode == AppThemeMode.BLACK || (mode == AppThemeMode.SYSTEM && isNight);

        int bgColor;
        if (mode == AppThemeMode.BLACK) {
            bgColor = Color.BLACK;
        } else if (dark) {
            bgColor = Color.parseColor("#191113");
        } else {
            bgColor = Color.parseColor("#FFF8F7");
        }
        getWindow().getDecorView().setBackgroundColor(bgColor);

        String taskLabel = PrivacyLockManager.getTaskLabel(this);
        int taskIconRes = PrivacyLockManager.getTaskIconRes();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityManager.TaskDescription desc = new ActivityManager.TaskDescription.Builder()
                .setLabel(taskLabel)
                .setIcon(taskIconRes)
                .setPrimaryColor(bgColor)
                .setBackgroundColor(bgColor)
                .build();
            setTaskDescription(desc);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            @SuppressWarnings("deprecation")
            ActivityManager.TaskDescription desc = new ActivityManager.TaskDescription(
                taskLabel,
                taskIconRes,
                bgColor
            );
            setTaskDescription(desc);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        enableHighRefreshRate();
        syncPrivacyProtectionFlag();
        applyRecentsAppearance();
    }
}
