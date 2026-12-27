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

/**
 * شاشة «الصلاحيات الخفية»: كل صلاحية كارت لوحده — هي إيه، أخطر حاجة ممكن تحصل،
 * مين واخدها، وزرار يفتح صفحة الصلاحية دي في إعدادات أندرويد.
 * قراءة وعرض بس. التطبيق مش بيغيّر أي إعداد لوحده.
 */
public class HiddenPermsActivity extends Activity {

    private static final int BG_CARD = 0xFF141A23;
    private static final int STROKE_CARD = 0xFF243040;
    private static final int TEXT_MAIN = 0xFFE8EDF2;
    private static final int TEXT_DIM = 0xFF8FA0B3;
    private static final int ACCENT = 0xFF2ED3B7;

    private LinearLayout listContainer;
    private TextView summary;
    private TextView lead;
    private CheckBox showSystem;
    private Button rescan;
    private ScanReport lastReport;
    private boolean busy;
    private boolean rescanOnResume;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hidden);
        listContainer = (LinearLayout) findViewById(R.id.listContainer);
        summary = (TextView) findViewById(R.id.summary);
        lead = (TextView) findViewById(R.id.lead);
        showSystem = (CheckBox) findViewById(R.id.showSystem);
        rescan = (Button) findViewById(R.id.rescan);

        findViewById(R.id.back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        rescan.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startScan();
            }
        });
        showSystem.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (lastReport != null) {
                    render();
                }
            }
        });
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
        HiddenScreen model = HiddenScreen.build(lastReport.hidden, showSystem.isChecked());
        lead.setText(model.lead);
        summary.setText(model.summary);
        listContainer.removeAllViews();
        for (HiddenScreen.Item item : model.items) {
            listContainer.addView(permCard(item));
        }
        listContainer.addView(footerNote(model.footer));
    }

    private View permCard(final HiddenScreen.Item item) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        card.setLayoutParams(lp);
        card.setBackground(cardBackground());
        card.setPadding(dp(14), dp(12), dp(14), dp(12));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(item.perm.title);
        title.setTextColor(TEXT_MAIN);
        title.setTextSize(17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(title);

        TextView tag = new TextView(this);
        tag.setText(item.perm.tag);
        tag.setTextSize(11);
        tag.setTypeface(Typeface.DEFAULT_BOLD);
        tag.setTextColor(Color.parseColor("#0B0F14"));
        tag.setBackground(chipBackground(item.perm.level >= 2 ? 0xFFFF4D5E : 0xFFFF9F45));
        tag.setPadding(dp(8), dp(3), dp(8), dp(3));
        head.addView(tag);
        card.addView(head);

        TextView count = new TextView(this);
        count.setText(item.countText);
        count.setTextColor(ACCENT);
        count.setTextSize(12);
        count.setTypeface(Typeface.DEFAULT_BOLD);
        count.setPadding(0, dp(6), 0, 0);
        card.addView(count);

        TextView what = new TextView(this);
        what.setText(item.perm.what);
        what.setTextColor(0xFFC7D2DE);
        what.setTextSize(13);
        what.setLineSpacing(dp(3), 1f);
        what.setPadding(0, dp(8), 0, 0);
        card.addView(what);

        LinearLayout worstBox = new LinearLayout(this);
        worstBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wlp.topMargin = dp(10);
        worstBox.setLayoutParams(wlp);
        GradientDrawable wbg = new GradientDrawable();
        wbg.setColor(0xFF1E1319);
        wbg.setCornerRadius(dp(10));
        wbg.setStroke(dp(1), 0xFF4A2230);
        worstBox.setBackground(wbg);
        worstBox.setPadding(dp(10), dp(8), dp(10), dp(8));

        TextView worstLabel = new TextView(this);
        worstLabel.setText(R.string.hidden_worst);
        worstLabel.setTextColor(0xFFFF9F45);
        worstLabel.setTextSize(11);
        worstLabel.setTypeface(Typeface.DEFAULT_BOLD);
        worstBox.addView(worstLabel);

        TextView worst = new TextView(this);
        worst.setText(item.perm.worst);
        worst.setTextColor(0xFFE9D6DC);
        worst.setTextSize(13);
        worst.setLineSpacing(dp(3), 1f);
        worst.setPadding(0, dp(4), 0, 0);
        worstBox.addView(worst);
        card.addView(worstBox);

        for (final HiddenApp app : item.apps) {
            card.addView(appRow(app, item.perm));
        }
        if (item.emptyText.length() > 0) {
            TextView empty = new TextView(this);
            empty.setText(item.emptyText);
            empty.setTextColor(0xFF6B7A8C);
            empty.setTextSize(12);
            empty.setPadding(0, dp(10), 0, 0);
            card.addView(empty);
        }
        if (item.declaredText.length() > 0) {
            TextView declared = new TextView(this);
            declared.setText(item.declaredText);
            declared.setTextColor(0xFF6B7A8C);
            declared.setTextSize(11);
            declared.setPadding(0, dp(6), 0, 0);
            card.addView(declared);
        }

        card.addView(openButton(item.perm));
        return card;
    }

    private View appRow(final HiddenApp app, final HiddenCatalog.Entry perm) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        row.setLayoutParams(lp);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF10161E);
        bg.setCornerRadius(dp(10));
        row.setBackground(bg);
        row.setPadding(dp(10), dp(8), dp(10), dp(8));

        TextView label = new TextView(this);
        StringBuilder sb = new StringBuilder("• ");
        sb.append(app.label);
        if (app.system) {
            sb.append(" · تطبيق نظام");
        }
        label.setText(sb.toString());
        label.setTextColor(TEXT_MAIN);
        label.setTextSize(13);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(label);

        TextView pkg = new TextView(this);
        pkg.setText(app.pkg);
        pkg.setTextColor(TEXT_DIM);
        pkg.setTextSize(10);
        pkg.setPadding(0, dp(2), 0, 0);
        row.addView(pkg);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPermission(perm, app.pkg);
            }
        });
        return row;
    }

    private View openButton(final HiddenCatalog.Entry perm) {
        TextView b = new TextView(this);
        b.setText(R.string.hidden_open_settings);
        b.setTextColor(ACCENT);
        b.setTextSize(12);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(12), dp(9), dp(12), dp(9));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x00000000);
        bg.setCornerRadius(dp(20));
        bg.setStroke(dp(1), 0xFF2A6B62);
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        b.setLayoutParams(lp);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPermission(perm, null);
            }
        });
        return b;
    }

    /** بيفتح صفحة الصلاحية نفسها، ولو التطبيق معروف بيفتح صفحته جواها. */
    private void openPermission(HiddenCatalog.Entry perm, String pkg) {
        rescanOnResume = true;
        String action = perm.action;
        if (pkg != null && perm.perAppAction != null) {
            action = perm.perAppAction;
        }
        if (start(action, pkg)) {
            return;
        }
        if (pkg != null && start(perm.action, null)) {
            return;
        }
        if (start(perm.action, pkg)) {
            return;
        }
        if (pkg != null) {
            openAppSettings(pkg);
            return;
        }
        try {
            Intent i = new Intent(Settings.ACTION_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable ignored) {
        }
    }

    private boolean start(String action, String pkg) {
        try {
            Intent i = new Intent(action);
            if (pkg != null) {
                i.setData(Uri.parse("package:" + pkg));
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    private void openAppSettings(String pkg) {
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (lastReport == null || busy) {
            return;
        }
        // رجع من صفحة صلاحية؟ نعيد الفحص عشان القوايم تتحدث
        if (rescanOnResume) {
            rescanOnResume = false;
            startScan();
        }
    }

    private View footerNote(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFF55616F);
        tv.setTextSize(11);
        tv.setLineSpacing(dp(2), 1f);
        tv.setPadding(dp(4), dp(6), dp(4), dp(14));
        return tv;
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

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
