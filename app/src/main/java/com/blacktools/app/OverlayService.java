package com.blacktools.app;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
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
    private LinearLayout content;
    private TextView pageTitle;

    private final String[] jobs = {
        "Таксист", "Автобусник", "Дальнобойщик", "Фермер", "Шахтёр",
        "Лесоруб", "Мусоровоз", "Почтальон", "Инкассатор", "Курьер",
        "Электрик", "Строитель"
    };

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
            .setSmallIcon(android.R.drawable.ic_menu_info_details).build();
    }

    private int overlayType() {
        return Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius); d.setStroke(2, Color.rgb(210, 25, 45));
        return d;
    }

    private void showBubble() {
        if (bubble != null) return;
        TextView v = new TextView(this);
        v.setText("BT"); v.setTextColor(Color.WHITE); v.setTextSize(17); v.setGravity(Gravity.CENTER);
        v.setBackground(round(Color.rgb(205, 18, 40), 100));
        bubble = v;
        bubbleParams = new WindowManager.LayoutParams(58, 58, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        bubbleParams.gravity = Gravity.TOP | Gravity.RIGHT;
        bubbleParams.x = 18; bubbleParams.y = 220;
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
                    try { wm.updateViewLayout(bubble, bubbleParams); } catch (Exception ignored) {}
                    return true;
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

    private TextView label(String s, int size) {
        TextView t = new TextView(this); t.setText(s); t.setTextColor(Color.WHITE);
        t.setTextSize(size); t.setPadding(10, 8, 10, 8); return t;
    }

    private Button action(String s) {
        Button b = new Button(this); b.setText(s); b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(180, 18, 38)));
        return b;
    }

    private EditText field(String hint, int inputType) {
        EditText e = new EditText(this); e.setSingleLine(true); e.setHint(hint);
        e.setHintTextColor(Color.LTGRAY); e.setTextColor(Color.WHITE); e.setInputType(inputType);
        e.setPadding(12, 4, 12, 4); return e;
    }

    private void togglePanel() {
        if (panel != null) { hidePanel(); return; }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setPadding(12, 10, 12, 10);
        root.setBackground(round(Color.rgb(18,18,22), 22));
        TextView heading = label("BLACK TOOLS  •  1.0.2", 19);
        heading.setTextColor(Color.rgb(245, 45, 65)); root.addView(heading);
        LinearLayout tabs = new LinearLayout(this); tabs.setOrientation(LinearLayout.HORIZONTAL);
        Button calcTab = action("Калькулятор"), jobsTab = action("Работы"), timerTab = action("Таймер");
        tabs.addView(calcTab, new LinearLayout.LayoutParams(0, -2, 1));
        tabs.addView(jobsTab, new LinearLayout.LayoutParams(0, -2, 1));
        tabs.addView(timerTab, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(tabs);
        pageTitle = label("Калькулятор", 16); root.addView(pageTitle);
        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        calcTab.setOnClickListener(v -> showCalculator());
        jobsTab.setOnClickListener(v -> showJobs());
        timerTab.setOnClickListener(v -> showTimer());
        Button close = action("Свернуть"); root.addView(close); close.setOnClickListener(v -> hidePanel());
        Button stop = action("Остановить BLACK TOOLS"); root.addView(stop); stop.setOnClickListener(v -> stopSelf());
        panel = root;
        panelParams = new WindowManager.LayoutParams(
            (int)(getResources().getDisplayMetrics().widthPixels*0.90),
            (int)(getResources().getDisplayMetrics().heightPixels*0.78),
            overlayType(), WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        panelParams.gravity = Gravity.CENTER;
        wm.addView(panel, panelParams);
        showCalculator();
    }

    private void clearContent(String title) {
        content.removeAllViews(); pageTitle.setText(title);
    }

    private void showCalculator() {
        clearContent("Обычный калькулятор");
        EditText first = field("Первое число", 8194);
        EditText second = field("Второе число", 8194);
        content.addView(first); content.addView(second);
        TextView result = label("Результат: —", 18); content.addView(result);
        String[] ops = {"+", "−", "×", "÷"};
        for (String op : ops) {
            Button b = action(op);
            content.addView(b);
            b.setOnClickListener(v -> {
                try {
                    double a = Double.parseDouble(first.getText().toString().replace(',', '.'));
                    double c = Double.parseDouble(second.getText().toString().replace(',', '.'));
                    double answer;
                    if (op.equals("+")) answer = a+c;
                    else if (op.equals("−")) answer = a-c;
                    else if (op.equals("×")) answer = a*c;
                    else { if (c == 0) { result.setText("На ноль делить нельзя."); return; } answer = a/c; }
                    result.setText("Результат: " + format(answer));
                } catch (Exception ex) { result.setText("Введи оба числа."); }
            });
        }
        Button clear = action("Очистить"); content.addView(clear);
        clear.setOnClickListener(v -> { first.setText(""); second.setText(""); result.setText("Результат: —"); });
    }

    private void showJobs() {
        clearContent("Доход и уровни работ Black Russia");
        content.addView(label("Выбери работу. Уровень доступа и выплаты можно указать по своему серверу: они могут меняться после обновлений.", 13));
        Spinner spinner = new Spinner(this);
        spinner.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, jobs));
        content.addView(spinner);
        EditText level = field("Требуемый уровень персонажа", 2);
        EditText pay = field("Оплата за одно действие (₽)", 2);
        EditText count = field("Количество действий за смену", 2);
        content.addView(level); content.addView(pay); content.addView(count);
        TextView result = label("Укажи параметры работы и нажми «Рассчитать».", 15); content.addView(result);
        android.content.SharedPreferences prefs = getSharedPreferences("job_values", MODE_PRIVATE);
        final String[] current = {jobs[0]};
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(android.widget.AdapterView<?> p) {}
            public void onItemSelected(android.widget.AdapterView<?> p, View v, int pos, long id) {
                saveJob(current[0], level, pay, count, prefs);
                current[0] = jobs[pos];
                level.setText(prefs.getString(current[0]+"_level", ""));
                pay.setText(prefs.getString(current[0]+"_pay", ""));
                count.setText(prefs.getString(current[0]+"_count", ""));
                result.setText("Работа: " + current[0]);
            }
        });
        level.setText(prefs.getString(jobs[0]+"_level", ""));
        pay.setText(prefs.getString(jobs[0]+"_pay", ""));
        count.setText(prefs.getString(jobs[0]+"_count", ""));
        Button calc = action("Рассчитать доход"); content.addView(calc);
        calc.setOnClickListener(v -> {
            try {
                int required = Integer.parseInt(level.getText().toString());
                long income = Long.parseLong(pay.getText().toString());
                long actions = Long.parseLong(count.getText().toString());
                if (required < 1 || income < 0 || actions < 0) throw new NumberFormatException();
                saveJob(current[0], level, pay, count, prefs);
                result.setText("Работа: "+current[0]+"\nНужен уровень: "+required+"\nДоход за смену: "+String.format(Locale.getDefault(), "%,d", income*actions)+" ₽");
            } catch (Exception ex) { result.setText("Заполни уровень, оплату и количество действий числами."); }
        });
        content.addView(label("Список включает основные профессии; если на твоём сервере есть другая работа, напиши её название — добавлю. Значения не подставлены наугад.", 12));
    }

    private void saveJob(String name, EditText level, EditText pay, EditText count, android.content.SharedPreferences prefs) {
        prefs.edit().putString(name+"_level", level.getText().toString())
            .putString(name+"_pay", pay.getText().toString())
            .putString(name+"_count", count.getText().toString()).apply();
    }

    private String format(double value) {
        if (value == (long)value) return String.format(Locale.getDefault(), "%,d", (long)value);
        return String.format(Locale.getDefault(), "%,.2f", value);
    }

    private void showTimer() {
        clearContent("Таймер игровой сессии");
        TextView timer = label("Время: 00:00:00", 20); content.addView(timer);
        Button timerButton = action("Старт / сброс таймера"); content.addView(timerButton);
        timerButton.setOnClickListener(v -> {
            if (ticker != null) {
                handler.removeCallbacks(ticker); ticker = null; timerStart = 0;
                timer.setText("Время: 00:00:00");
                timerButton.setText("Старт таймера");
            } else {
                timerStart = System.currentTimeMillis(); timerButton.setText("Сбросить таймер");
                ticker = new Runnable() {
                    public void run() {
                        long sec = (System.currentTimeMillis()-timerStart)/1000;
                        timer.setText(String.format(Locale.getDefault(), "Время: %02d:%02d:%02d", sec/3600, (sec/60)%60, sec%60));
                        handler.postDelayed(this, 1000);
                    }
                };
                handler.post(ticker);
            }
        });
    }

    private void hidePanel() {
        if (panel != null) { try { wm.removeView(panel); } catch (Exception ignored) {} panel = null; }
    }

    @Override public void onDestroy() {
        if (ticker != null) handler.removeCallbacks(ticker);
        hidePanel();
        if (bubble != null) { try { wm.removeView(bubble); } catch (Exception ignored) {} bubble = null; }
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
