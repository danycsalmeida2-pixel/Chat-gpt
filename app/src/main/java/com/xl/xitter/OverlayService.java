package com.xl.xitter;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.SeekBar;

public class OverlayService extends Service {
    private WindowManager wm;
    private View bubble;
    private View panel;
    private WindowManager.LayoutParams bubbleParams;
    private WindowManager.LayoutParams panelParams;
    private final int bg = Color.rgb(11,15,23);
    private final int cyan = Color.rgb(0,229,255);
    private final int orange = Color.rgb(255,107,0);

    @Override public void onCreate() {
        super.onCreate();
        createNotification();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        showBubble();
    }

    private void createNotification() {
        String channel = "xl_xitter_overlay";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(channel, "XL XITTER painel", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, channel) : new Notification.Builder(this);
        b.setContentTitle("XL XITTER ativo")
         .setContentText("O painel flutuante está em execução")
         .setSmallIcon(android.R.drawable.ic_dialog_info);
        startForeground(41, b.build());
    }

    private WindowManager.LayoutParams params(int width, int height, int gravity) {
        int type = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;
        return new WindowManager.LayoutParams(width, height, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT, gravity);
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(14, 10, 14, 10);
        return t;
    }

    private void showBubble() {
        if (bubble != null) return;
        TextView b = text("XL", 15, Color.BLACK);
        b.setGravity(Gravity.CENTER);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setBackgroundColor(cyan);
        bubble = b;
        bubbleParams = params(dp(52), dp(52), Gravity.TOP | Gravity.END);
        bubbleParams.x = dp(14);
        bubbleParams.y = dp(180);
        b.setOnClickListener(v -> togglePanel());
        b.setOnTouchListener(new View.OnTouchListener() {
            float sx, sy; int ox, oy;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    sx=e.getRawX(); sy=e.getRawY(); ox=bubbleParams.x; oy=bubbleParams.y; return false;
                }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    bubbleParams.x = Math.max(0, ox + (int)(sx-e.getRawX()));
                    bubbleParams.y = Math.max(0, oy + (int)(e.getRawY()-sy));
                    wm.updateViewLayout(bubble, bubbleParams); return true;
                }
                return false;
            }
        });
        wm.addView(bubble, bubbleParams);
    }

    private void togglePanel() {
        if (panel != null) { wm.removeView(panel); panel=null; return; }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.setBackgroundColor(bg);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = text("XL XITTER", 17, cyan);
        name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = text("FECHAR ×", 12, orange);
        close.setOnClickListener(v -> { if(panel!=null){wm.removeView(panel);panel=null;} });
        header.addView(close);
        box.addView(header);

        TextView note = text("PAINEL INDEPENDENTE", 10, Color.LTGRAY);
        box.addView(note);

        addSlider(box, "Sensibilidade geral", 0, 200, 100);
        addSlider(box, "Ponto vermelho", 0, 200, 95);
        addSlider(box, "Mira 2x", 0, 200, 90);
        addSlider(box, "Mira 4x", 0, 200, 80);

        TextView hint = text("Ajustes demonstrativos: não alteram configurações do jogo.", 10, Color.LTGRAY);
        box.addView(hint);
        panel = box;
        panelParams = params(dp(280), -2, Gravity.TOP | Gravity.END);
        panelParams.x = dp(12);
        panelParams.y = dp(240);
        wm.addView(panel, panelParams);
    }

    private void addSlider(LinearLayout parent, String label, int min, int max, int initial) {
        TextView title = text(label + "  •  " + initial, 12, Color.WHITE);
        parent.addView(title);
        SeekBar bar = new SeekBar(this);
        bar.setMax(max-min);
        bar.setProgress(initial-min);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(cyan));
        bar.setThumbTintList(android.content.res.ColorStateList.valueOf(orange));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean user) {
                title.setText(label + "  •  " + (p+min));
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        parent.addView(bar);
    }

    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (Build.VERSION.SDK_INT >= 23 && !android.provider.Settings.canDrawOverlays(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        showBubble();
        return START_STICKY;
    }

    @Override public void onDestroy() {
        if (panel != null) { wm.removeView(panel); panel=null; }
        if (bubble != null) { wm.removeView(bubble); bubble=null; }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
