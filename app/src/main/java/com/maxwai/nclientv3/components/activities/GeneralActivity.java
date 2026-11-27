package com.maxwai.nclientv3.components.activities;

import android.app.ActivityManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.maxwai.nclientv3.R;
import com.maxwai.nclientv3.components.views.CFTokenView;
import com.maxwai.nclientv3.settings.Global;
import com.maxwai.nclientv3.ui.theme.AppThemeMode;
import com.maxwai.nclientv3.ui.theme.ThemeStateHolder;

import java.lang.ref.WeakReference;

public abstract class GeneralActivity extends AppCompatActivity {
    private static WeakReference<GeneralActivity> lastActivity;
    private boolean isFastScrollerApplied = false;
    private CFTokenView tokenView = null;

    public static @Nullable
    CFTokenView getLastCFView() {
        if (lastActivity == null) return null;
        GeneralActivity activity = lastActivity.get();
        if (activity != null) {
            activity.runOnUiThread(activity::inflateWebView);
            return activity.tokenView;
        }
        return null;
    }

    private void inflateWebView() {
        if (tokenView == null) {
            Toast.makeText(this, R.string.fetching_cloudflare_token, Toast.LENGTH_SHORT).show();
            ViewGroup rootView = (ViewGroup) findViewById(android.R.id.content).getRootView();
            ViewGroup v = (ViewGroup) LayoutInflater.from(this).inflate(R.layout.cftoken_layout, rootView, false);
            tokenView = new CFTokenView(v);
            ViewGroup.LayoutParams params = new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            tokenView.setVisibility(View.GONE);
            this.addContentView(v, params);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        syncPrivacyProtectionFlag();
        applyRecentsAppearance();
        Global.initActivity(this);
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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityManager.TaskDescription desc = new ActivityManager.TaskDescription.Builder()
                .setLabel(getString(R.string.app_name))
                .setPrimaryColor(bgColor)
                .setBackgroundColor(bgColor)
                .build();
            setTaskDescription(desc);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            @SuppressWarnings("deprecation")
            ActivityManager.TaskDescription desc = new ActivityManager.TaskDescription(
                getString(R.string.app_name),
                R.mipmap.ic_launcher,
                bgColor
            );
            setTaskDescription(desc);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        syncPrivacyProtectionFlag();
        applyRecentsAppearance();
        lastActivity = new WeakReference<>(this);
        if (!isFastScrollerApplied) {
            isFastScrollerApplied = true;
            Global.applyFastScroller(findViewById(R.id.recycler));
        }
    }
}
