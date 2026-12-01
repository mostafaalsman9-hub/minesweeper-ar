package com.mostafa.minesweeper;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity {
    final boolean ar = Locale.getDefault().getLanguage().equals("ar");
    static final int N = 8, MINES = 10;
    final boolean[][] mine = new boolean[N][N];
    final boolean[][] open = new boolean[N][N];
    final boolean[][] flag = new boolean[N][N];
    final Button[][] cell = new Button[N][N];
    final Random rnd = new Random();
    final Handler h = new Handler();
    TextView info;
    Button modeBtn;
    boolean flagMode, placed, over;
    int opened;
    long startMs;
    SharedPreferences sp;

    final Runnable tick = new Runnable() {
        public void run() {
            if (placed && !over) { updateInfo(); h.postDelayed(this, 500); }
        }
    };

    String t(String en, String a) { return ar ? a : en; }
    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle(t("Minesweeper", "كاشف الألغام"));
        sp = getSharedPreferences("ms", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(8), dp(8), dp(8), dp(8));
        info = new TextView(this);
        info.setTextSize(17);
        info.setGravity(Gravity.CENTER);
        root.addView(info, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        for (int r = 0; r < N; r++) {
            LinearLayout row = new LinearLayout(this);
            for (int c = 0; c < N; c++) {
                final int rr = r, cc = c;
                Button x = new Button(this);
                x.setTextSize(18);
                x.setPadding(0, 0, 0, 0);
                x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tap(rr, cc); } });
                cell[r][c] = x;
                row.addView(x, new LinearLayout.LayoutParams(0, -1, 1));
            }
            grid.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
        }
        root.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout bar = new LinearLayout(this);
        modeBtn = new Button(this);
        modeBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { flagMode = !flagMode; updateMode(); } });
        bar.addView(modeBtn, new LinearLayout.LayoutParams(0, -2, 1));
        Button nw = new Button(this);
        nw.setText(t("New game", "لعبة جديدة"));
        nw.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { start(); } });
        bar.addView(nw, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
        start();
    }

    @Override
    protected void onDestroy() {
        h.removeCallbacks(tick);
        super.onDestroy();
    }

    void updateMode() {
        modeBtn.setText(flagMode ? t("Mode: flag", "الوضع: علم") : t("Mode: reveal", "الوضع: كشف"));
    }

    void start() {
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) { mine[r][c] = false; open[r][c] = false; flag[r][c] = false; }
        placed = false;
        over = false;
        opened = 0;
        flagMode = false;
        updateMode();
        h.removeCallbacks(tick);
        draw();
        updateInfo();
    }

    void place(int sr, int sc) {
        int n = 0;
        while (n < MINES) {
            int r = rnd.nextInt(N), c = rnd.nextInt(N);
            if (mine[r][c]) continue;
            if (Math.abs(r - sr) <= 1 && Math.abs(c - sc) <= 1) continue;
            mine[r][c] = true;
            n++;
        }
        placed = true;
        startMs = System.currentTimeMillis();
        h.postDelayed(tick, 500);
    }

    int around(int r, int c) {
        int n = 0;
        for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
            int rr = r + dr, cc = c + dc;
            if (rr >= 0 && rr < N && cc >= 0 && cc < N && mine[rr][cc]) n++;
        }
        return n;
    }

    void reveal(int r, int c) {
        if (r < 0 || r >= N || c < 0 || c >= N || open[r][c] || flag[r][c]) return;
        open[r][c] = true;
        opened++;
        if (around(r, c) == 0) {
            for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) reveal(r + dr, c + dc);
        }
    }

    void tap(int r, int c) {
        if (over) return;
        if (flagMode) {
            if (!open[r][c]) flag[r][c] = !flag[r][c];
            draw();
            updateInfo();
            return;
        }
        if (flag[r][c] || open[r][c]) return;
        if (!placed) place(r, c);
        if (mine[r][c]) {
            over = true;
            draw();
            info.setText(t("Boom! You hit a mine.", "بوم! دوست على لغم."));
            return;
        }
        reveal(r, c);
        if (opened == N * N - MINES) {
            over = true;
            int secs = (int) ((System.currentTimeMillis() - startMs) / 1000);
            int best = sp.getInt("best", 0);
            String extra = "";
            if (best == 0 || secs < best) { sp.edit().putInt("best", secs).apply(); extra = t("  New best!", "  رقم قياسي!"); }
            draw();
            info.setText(t("You win in ", "كسبت في ") + secs + t(" s!", " ثانية!") + extra);
            return;
        }
        draw();
        updateInfo();
    }

    void updateInfo() {
        if (over) return;
        int flags = 0;
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) if (flag[r][c]) flags++;
        int secs = placed ? (int) ((System.currentTimeMillis() - startMs) / 1000) : 0;
        int best = sp.getInt("best", 0);
        info.setText(t("Mines left: ", "ألغام متبقية: ") + (MINES - flags) + "   " + t("Time: ", "الوقت: ") + secs + "   " + t("Best: ", "الأفضل: ") + (best == 0 ? "-" : String.valueOf(best)));
    }

    void draw() {
        int[] cols = {0, 0xFF1565C0, 0xFF2E7D32, 0xFFC62828, 0xFF4527A0, 0xFF6D4C41, 0xFF00838F, 0xFF000000, 0xFF616161};
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) {
            Button x = cell[r][c];
            if (over && mine[r][c]) {
                x.setText("*");
                x.setTextColor(Color.RED);
            } else if (open[r][c]) {
                int a = around(r, c);
                x.setText(a == 0 ? "" : String.valueOf(a));
                x.setTextColor(cols[a]);
                x.setEnabled(false);
            } else {
                x.setText(flag[r][c] ? "F" : "");
                x.setTextColor(Color.parseColor("#B71C1C"));
                x.setEnabled(true);
            }
            if (!open[r][c]) x.setEnabled(true);
        }
    }
}
