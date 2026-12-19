package com.blacktools.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;

public class MainActivity extends Activity {
    private static final int REQUEST_OVERLAY = 410;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        showHome();
    }

    private TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setPadding(18, 14, 18, 14);
        return t;
    }

    private Button button(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(190, 20, 38)));
        return b;
    }

    private boolean hasOverlayPermission() {
        return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this);
    }

    private void requestOverlayPermission() {
        if (hasOverlayPermission()) {
            startOverlay();
            return;
        }
        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
        startActivityForResult(intent, REQUEST_OVERLAY);
    }

    private void showHome() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setPadding(22, 36, 22, 24);
        layout.setBackgroundColor(Color.rgb(14, 14, 17));

        TextView title = text("BLACK TOOLS", 30);
        title.setTextColor(Color.rgb(235, 35, 55));
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        TextView subtitle = text("ANDROID GAMING COMPANION  •  v1.0.2", 12);
        subtitle.setGravity(Gravity.CENTER);
        layout.addView(subtitle);

        layout.addView(text("Плавающая панель с полезными инструментами. Приложение не изменяет Black Russia и не взаимодействует с её памятью.", 16));

        Button permission = button("1. Разрешить показ поверх приложений");
        layout.addView(permission);
        permission.setOnClickListener(v -> requestOverlayPermission());

        Button start = button("2. Запустить BLACK TOOLS");
        layout.addView(start);
        start.setOnClickListener(v -> requestOverlayPermission());

        layout.addView(text("После разрешения появится красная кнопка BT поверх экрана. Нажми её, чтобы открыть панель. Для завершения используй «Остановить BLACK TOOLS».", 14));
        setContentView(layout);
    }

    private void startOverlay() {
        if (!hasOverlayPermission()) {
            showHome();
            return;
        }
        Intent service = new Intent(this, OverlayService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(service);
        else startService(service);
        finish();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_OVERLAY) {
            if (hasOverlayPermission()) startOverlay();
            else showHome();
        }
    }
}
