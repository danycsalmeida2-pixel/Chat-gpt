package com.xl.xitter;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private int cyan = Color.rgb(0, 229, 255);
    private int orange = Color.rgb(255, 107, 0);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(11,15,23));
        getWindow().setNavigationBarColor(Color.rgb(11,15,23));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(28, 42, 28, 28);
        root.setBackgroundColor(Color.rgb(11,15,23));

        TextView title = new TextView(this);
        title.setText("XL XITTER");
        title.setTextColor(cyan);
        title.setTextSize(30);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView subtitle = new TextView(this);
        subtitle.setText("PAINEL FLUTUANTE");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(13);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.setMargins(0, 8, 0, 36);
        root.addView(subtitle, sp);

        TextView info = new TextView(this);
        info.setText("Ative a permissão do Android para exibir o painel sobre outros aplicativos. O XL XITTER funciona como painel independente e não modifica jogos.");
        info.setTextColor(Color.WHITE);
        info.setTextSize(15);
        info.setGravity(Gravity.CENTER);
        info.setPadding(10, 18, 10, 24);
        root.addView(info, new LinearLayout.LayoutParams(-1, -2));

        Button permission = makeButton("ATIVAR PAINEL FLUTUANTE", cyan);
        permission.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } else {
                startOverlay();
            }
        });
        root.addView(permission, buttonParams());

        Button launch = makeButton("ABRIR PAINEL", orange);
        launch.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } else {
                startOverlay();
            }
        });
        root.addView(launch, buttonParams());

        TextView foot = new TextView(this);
        foot.setText("XL XITTER • versão 1.0\nPainel visual independente");
        foot.setTextColor(Color.GRAY);
        foot.setTextSize(12);
        foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.setMargins(0, 36, 0, 0);
        root.addView(foot, fp);
        setContentView(root);
    }

    private Button makeButton(String text, int color) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.BLACK);
        b.setTextSize(14);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
        return b;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 10, 0, 10);
        return p;
    }

    private void startOverlay() {
        Intent i = new Intent(this, OverlayService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
        else startService(i);
        finish();
    }
}
