package com.techscope.privacycheck;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** شاشة واحدة: بتعرض نتيجة الفحص. كل المنطق في Scanner و RiskEngine و ScreenModel. */
public class MainActivity extends Activity {

    private static final int BG_CARD = 0xFF141A23;
    private static final int STROKE_CARD = 0xFF243040;
    private static final int TEXT_MAIN = 0xFFE8EDF2;
    private static final int TEXT_DIM = 0xFF8FA0B3;
    private static final int ACCENT = 0xFF2ED3B7;

    private LinearLayout listContainer;
    private TextView summary;
    private Button rescan;
    private CheckBox showSystem;
    private CheckBox showRest;
    private ScanReport lastReport;
    private boolean busy;
    private boolean rescanOnResume;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        listContainer = (LinearLayout) findViewById(R.id.listContainer);
        summary = (TextView) findViewById(R.id.summary);
        rescan = (Button) findViewById(R.id.rescan);
        showSystem = (CheckBox) findViewById(R.id.showSystem);
        showRest = (CheckBox) findViewById(R.id.showRest);

        rescan.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startScan();
            }
        });
        CompoundButton.OnCheckedChangeListener rerender =
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        if (lastReport != null) {
                            render();
                        }
                    }
                };
        showSystem.setOnCheckedChangeListener(rerender);
        showRest.setOnCheckedChangeListener(rerender);
        startScan();
    }

    private void startScan() {
        if (busy) {
            return;
        }
        busy = true;
        rescan.setEnabled(false);
        summary.setText(R.string.scanning);
        listContainer.removeAllViews();
        final android.content.Context appCtx = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final ScanReport report = Scanner.scan(appCtx);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        lastReport = report;
                        busy = false;
                        rescan.setEnabled(true);
                        render();
                    }
                });
            }
        }).start();
    }

    private void render() {
        if (lastReport == null) {
            return;
        }
        ScreenModel model = ScreenModel.build(lastReport, showSystem.isChecked(),
                showRest.isChecked());
        summary.setText(model.summary + "\nآخر فحص: "
                + new SimpleDateFormat("HH:mm", Locale.US).format(new Date(lastReport.scannedAt)));
        listContainer.removeAllViews();
        listContainer.addView(noteCard(model.note));
        listContainer.addView(hiddenCard());

        for (ScreenModel.Section s : model.sections) {
            listContainer.addView(sectionHeader(s));
            if (s.rows.isEmpty()) {
                if (s.emptyText != null && s.emptyText.length() > 0) {
                    listContainer.addView(emptyText(s.emptyText));
                }
            } else {
                for (ScreenModel.Row r : s.rows) {
                    listContainer.addView(rowCard(r));
                }
            }
            if (s.showGrantButton) {
                listContainer.addView(grantButton());
            }
        }
        listContainer.addView(footerNote(model.footer));
    }

    /** كارت «الصلاحيات الخفية» — مدخل الشاشة الجديدة، فوق كل الأقسام. */
    private View hiddenCard() {
        final HiddenScreen hs = HiddenScreen.build(lastReport.hidden, showSystem.isChecked());
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        lp.bottomMargin = dp(4);
        card.setLayoutParams(lp);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF10201E);
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), 0xFF2A6B62);
        card.setBackground(bg);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(R.string.hidden_title);
        title.setTextColor(TEXT_MAIN);
        title.setTextSize(17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(title);

        TextView arrow = new TextView(this);
        arrow.setText("‹");
        arrow.setTextColor(ACCENT);
        arrow.setTextSize(20);
        arrow.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(arrow);
        card.addView(head);

        TextView sub = new TextView(this);
        sub.setText(hs.summary);
        sub.setTextColor(0xFFC7D2DE);
        sub.setTextSize(13);
        sub.setLineSpacing(dp(2), 1f);
        sub.setPadding(0, dp(6), 0, 0);
        card.addView(sub);

        TextView go = new TextView(this);
        go.setText(R.string.hidden_go);
        go.setTextColor(ACCENT);
        go.setTextSize(12);
        go.setTypeface(Typeface.DEFAULT_BOLD);
        go.setPadding(0, dp(8), 0, 0);
        card.addView(go);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, HiddenPermsActivity.class));
            }
        });
        return card;
    }

    private View noteCard(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFFAEBBC9);
        tv.setTextSize(12);
        tv.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(4);
        tv.setLayoutParams(lp);
        tv.setBackground(cardBackground());
        tv.setPadding(dp(12), dp(10), dp(12), dp(10));
        return tv;
    }

    private View sectionHeader(ScreenModel.Section s) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        box.setPadding(0, dp(16), 0, dp(6));

        TextView title = new TextView(this);
        title.setText(s.title);
        title.setTextColor(TEXT_MAIN);
        title.setTextSize(18);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText(s.subtitle);
        sub.setTextColor(TEXT_DIM);
        sub.setTextSize(12);
        sub.setPadding(0, dp(3), 0, 0);
        box.addView(sub);
        return box;
    }

    private View rowCard(final ScreenModel.Row r) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        card.setLayoutParams(lp);
        card.setBackground(cardBackground());
        card.setPadding(dp(14), dp(12), dp(14), dp(10));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView label = new TextView(this);
        label.setText(r.label);
        label.setTextColor(TEXT_MAIN);
        label.setTextSize(16);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(label);

        TextView verdict = new TextView(this);
        verdict.setText(r.verdict);
        verdict.setTextSize(11);
        verdict.setTypeface(Typeface.DEFAULT_BOLD);
        verdict.setTextColor(Color.parseColor("#0B0F14"));
        verdict.setBackground(chipBackground(severityColor(r.severity)));
        verdict.setPadding(dp(8), dp(3), dp(8), dp(3));
        head.addView(verdict);
        card.addView(head);

        TextView pkg = new TextView(this);
        pkg.setText(r.subtitle);
        pkg.setTextColor(TEXT_DIM);
        pkg.setTextSize(11);
        pkg.setPadding(0, dp(2), 0, 0);
        card.addView(pkg);

        if (r.found != null && r.found.length() > 0) {
            TextView found = new TextView(this);
            found.setText(r.found);
            found.setTextColor(ACCENT);
            found.setTextSize(12);
            found.setLineSpacing(dp(2), 1f);
            found.setPadding(0, dp(6), 0, 0);
            card.addView(found);
        }

        if (r.declared != null && r.declared.length() > 0) {
            TextView declared = new TextView(this);
            declared.setText(r.declared);
            declared.setTextColor(0xFF6B7A8C);
            declared.setTextSize(11);
            declared.setLineSpacing(dp(2), 1f);
            declared.setPadding(0, dp(6), 0, 0);
            card.addView(declared);
        }

        List<String> reasons = r.reasons;
        if (reasons != null) {
            for (String reason : reasons) {
                TextView line = new TextView(this);
                line.setText("• " + reason);
                line.setTextColor(0xFFC7D2DE);
                line.setTextSize(13);
                line.setLineSpacing(dp(2), 1f);
                line.setPadding(0, dp(6), 0, 0);
                card.addView(line);
            }
        }

        card.addView(settingsButton(r.pkg));
        return card;
    }

    private View settingsButton(final String pkg) {
        TextView b = new TextView(this);
        b.setText(R.string.open_app_settings);
        b.setTextColor(ACCENT);
        b.setTextSize(12);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x00000000);
        bg.setCornerRadius(dp(20));
        bg.setStroke(dp(1), 0xFF2A6B62);
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openAppSettings(pkg);
            }
        });
        return b;
    }

    private void openAppSettings(String pkg) {
        rescanOnResume = true;
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Throwable ignored) {
            }
        }
    }

    private View emptyText(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFF6B7A8C);
        tv.setTextSize(13);
        tv.setPadding(dp(4), dp(2), dp(4), dp(8));
        return tv;
    }

    private View footerNote(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFF55616F);
        tv.setTextSize(11);
        tv.setPadding(dp(4), dp(14), dp(4), dp(10));
        return tv;
    }

    private View grantButton() {
        Button b = new Button(this);
        b.setText(R.string.usage_grant);
        b.setTextColor(Color.parseColor("#06231D"));
        b.setTextSize(14);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        lp.topMargin = dp(4);
        lp.bottomMargin = dp(6);
        b.setLayoutParams(lp);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openUsageAccessSettings();
            }
        });
        return b;
    }

    private void openUsageAccessSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            try {
                Intent i = new Intent(Settings.ACTION_SETTINGS);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (lastReport == null || busy) {
            return;
        }
        // رجع من إعدادات تطبيق أو من إذن الاستخدام؟ نعيد الفحص عشان القايمة تتحدث
        if (rescanOnResume || lastReport.usageGranted != Scanner.hasUsageAccess(this)) {
            rescanOnResume = false;
            startScan();
        }
    }

    private GradientDrawable cardBackground() {
        GradientDrawable d = new GradientDrawable();
        d.setColor(BG_CARD);
        d.setCornerRadius(dp(14));
        d.setStroke(dp(1), STROKE_CARD);
        return d;
    }

    private GradientDrawable chipBackground(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(20));
        return d;
    }

    private int severityColor(int severity) {
        switch (severity) {
            case RiskEngine.SEV_CRITICAL:
                return 0xFFFF4D5E;
            case RiskEngine.SEV_HIGH:
                return 0xFFFF9F45;
            case RiskEngine.SEV_MEDIUM:
                return 0xFFFFD166;
            default:
                return 0xFF9AA8B7;
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}