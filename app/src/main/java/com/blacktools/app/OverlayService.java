package com.blacktools.app;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.Locale;

public class OverlayService extends Service {
    private WindowManager wm;
    private View bubble, panel;
    private WindowManager.LayoutParams bubbleParams, panelParams;
    private long timerStart = 0;
    private Handler handler = new Handler(Looper.getMainLooper());
    private Runnable ticker;

    @Override public void onCreate() {
        super.onCreate();
        startForeground(7, notification());
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        showBubble();
    }

    private Notification notification() {
        String channel = "black_tools_overlay";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(channel, "BLACK TOOLS", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, channel) : new Notification.Builder(this);
        return b.setContentTitle("BLACK TOOLS работает")
            .setContentText("Плавающая панель инструментов активна")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .build();
    }

    private int overlayType() {
        return Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void showBubble() {
        if (bubble != null) return;
        TextView v = new TextView(this);
        v.setText("BT");
        v.setTextColor(Color.WHITE); v.setTextSize(17); v.setGravity(Gravity.CENTER);
        v.setBackground(round(Color.rgb(210, 20, 42), 100));
        bubble = v;
        bubbleParams = new WindowManager.LayoutParams(58, 58, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        bubbleParams.gravity = Gravity.TOP | Gravity.RIGHT;
        bubbleParams.x = 18; bubbleParams.y = 220;
        v.setOnClickListener(view -> togglePanel());
        v.setOnTouchListener(new View.OnTouchListener() {
            int sx, sy; float tx, ty; boolean moved;
            public boolean onTouch(View view, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    sx = bubbleParams.x; sy = bubbleParams.y; tx = e.getRawX(); ty = e.getRawY(); moved = false; return true;
                }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    int dx = (int)(tx-e.getRawX()), dy = (int)(e.getRawY()-ty);
                    if (Math.abs(dx)+Math.abs(dy)>8) moved = true;
                    bubbleParams.x = Math.max(0, sx+dx); bubbleParams.y = Math.max(0, sy+dy);
                    wm.updateViewLayout(bubble, bubbleParams); return true;
                }
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    if (!moved) togglePanel();
                    return true;
                }
                return true;
            }
        });
        wm.addView(bubble, bubbleParams);
    }

    private android.graphics.drawable.GradientDrawable round(int color, int radius) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius); d.setStroke(2, Color.WHITE); return d;
    }

    private TextView label(String s, int size) {
        TextView t = new TextView(this); t.setText(s); t.setTextColor(Color.WHITE);
        t.setTextSize(size); t.setPadding(12, 9, 12, 9); return t;
    }

    private Button action(String s) {
        Button b = new Button(this); b.setText(s); b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(180, 18, 38)));
        return b;
    }

    private void togglePanel() {
        if (panel != null) { hidePanel(); return; }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL); box.setPadding(14, 12, 14, 12);
        box.setBackground(round(Color.rgb(20,20,24), 24));
        box.addView(label("BLACK TOOLS  •  1.0.0", 20));
        box.addView(label("Игровой помощник", 12));

        EditText amount = new EditText(this);
        amount.setSingleLine(true); amount.setHint("Сумма за одно действие, ₽");
        amount.setHintTextColor(Color.LTGRAY); amount.setTextColor(Color.WHITE);
        amount.setInputType(2); box.addView(amount);

        EditText count = new EditText(this);
        count.setSingleLine(true); count.setHint("Количество действий");
        count.setHintTextColor(Color.LTGRAY); count.setTextColor(Color.WHITE);
        count.setInputType(2); box.addView(count);

        TextView result = label("Расчёт заработка появится здесь.", 14);
        box.addView(result);
        Button calc = action("Рассчитать доход");
        box.addView(calc);
        calc.setOnClickListener(v -> {
            try {
                long a = Long.parseLong(amount.getText().toString());
                long c = Long.parseLong(count.getText().toString());
                result.setText("Итого: " + String.format(Locale.getDefault(), "%,d", a*c) + " ₽");
            } catch (Exception ex) { result.setText("Введи сумму и количество."); }
        });

        TextView timer = label("Таймер сессии: 00:00:00", 14);
        box.addView(timer);
        Button timerButton = action("Старт / сброс таймера");
        box.addView(timerButton);
        timerButton.setOnClickListener(v -> {
            if (ticker != null) {
                handler.removeCallbacks(ticker); ticker = null; timerStart = 0;
                timer.setText("Таймер сессии: 00:00:00");
            } else {
                timerStart = System.currentTimeMillis();
                ticker = new Runnable() {
                    public void run() {
                        long sec = (System.currentTimeMillis()-timerStart)/1000;
                        timer.setText(String.format(Locale.getDefault(), "Таймер сессии: %02d:%02d:%02d", sec/3600, (sec/60)%60, sec%60));
                        handler.postDelayed(this, 1000);
                    }
                };
                handler.post(ticker);
            }
        });

        Button close = action("Свернуть панель");
        box.addView(close); close.setOnClickListener(v -> hidePanel());
        Button stop = action("Остановить BLACK TOOLS");
        box.addView(stop); stop.setOnClickListener(v -> stopSelf());

        panel = box;
        panelParams = new WindowManager.LayoutParams(
            (int)(getResources().getDisplayMetrics().widthPixels*0.86),
            WindowManager.LayoutParams.WRAP_CONTENT, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        panelParams.gravity = Gravity.CENTER;
        wm.addView(panel, panelParams);
    }

    private void hidePanel() {
        if (panel != null) { wm.removeView(panel); panel = null; }
    }

    @Override public void onDestroy() {
        if (ticker != null) handler.removeCallbacks(ticker);
        hidePanel();
        if (bubble != null) { wm.removeView(bubble); bubble = null; }
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
