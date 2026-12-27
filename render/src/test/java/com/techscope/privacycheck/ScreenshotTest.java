package com.techscope.privacycheck;

import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.AppOpsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowPackageManager;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

/**
 * بيرسم شاشة «الصلاحيات الخفية» بنفس كود التطبيق على محاكي أندرويد (Robolectric)
 * ويحفظها صورة PNG. البيانات جهاز وهمي فيه تطبيقات شايلة الصلاحيات دي.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScreenshotTest {

    private static final String OUT = "/downloads/hidden-screen.png";

    @Test
    public void renderHiddenScreen() throws Exception {
        render(HiddenPermsActivity.class, "/downloads/hidden-screen.png");
    }

    @Test
    public void renderMainScreen() throws Exception {
        render(MainActivity.class, "/downloads/main-screen.png");
    }

    @Test
    public void renderHiddenScreenBottom() throws Exception {
        Context ctx = org.robolectric.RuntimeEnvironment.getApplication();
        seedDevice(ctx);
        ActivityController<HiddenPermsActivity> controller =
                Robolectric.buildActivity(HiddenPermsActivity.class);
        HiddenPermsActivity activity = controller.create().start().resume().visible().get();
        waitForScan(activity);

        View list = activity.findViewById(R.id.listContainer);
        android.view.ViewGroup scroll = (android.view.ViewGroup) list.getParent();
        int w = 1080, h = 2400;
        View root = activity.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        int max = Math.max(0, scroll.getChildAt(0).getHeight() - scroll.getHeight());
        scroll.scrollTo(0, max);
        shadowOf(Looper.getMainLooper()).idle();
        root.layout(0, 0, w, h);
        save(activity, "/downloads/hidden-screen-2.png");
        System.out.println("saved bottom, scrolled " + max);
    }

    /** حالة «ماي واي»: طالب صلاحية الرسايل بس مش واخدها — الشاشة لازم تقول كده صريح. */
    @Test
    public void renderDeclaredNotGrantedCase() throws Exception {
        Context ctx = org.robolectric.RuntimeEnvironment.getApplication();
        ShadowPackageManager spm = shadowOf(ctx.getPackageManager());
        installWithFlags(spm, "com.myway.app", "ماي واي", 10120,
                new String[]{"android.permission.READ_SMS", "android.permission.RECEIVE_SMS",
                        "android.permission.RECORD_AUDIO"},
                new int[]{0, 0, PackageInfo.REQUESTED_PERMISSION_GRANTED});

        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class);
        MainActivity activity = controller.create().start().resume().visible().get();
        waitForScan(activity);
        android.widget.CheckBox rest =
                (android.widget.CheckBox) activity.findViewById(R.id.showRest);
        rest.setChecked(true);
        shadowOf(Looper.getMainLooper()).idle();
        save(activity, "/downloads/myway-case.png");
        View list = activity.findViewById(R.id.listContainer);
        android.view.ViewGroup scroll = (android.view.ViewGroup) list.getParent();
        int max = Math.max(0, scroll.getChildAt(0).getHeight() - scroll.getHeight());
        scroll.scrollTo(0, max);
        shadowOf(Looper.getMainLooper()).idle();
        View root = activity.getWindow().getDecorView();
        root.layout(0, 0, 1080, 2400);
        save(activity, "/downloads/myway-case-2.png");
        System.out.println("saved myway case bottom " + max);
    }

    private void installWithFlags(ShadowPackageManager spm, String pkg, String label, int uid,
                                  String[] perms, int[] flags) {
        PackageInfo pi = new PackageInfo();
        pi.packageName = pkg;
        pi.requestedPermissions = perms;
        pi.requestedPermissionsFlags = flags;
        ApplicationInfo ai = new ApplicationInfo();
        ai.packageName = pkg;
        ai.nonLocalizedLabel = label;
        ai.uid = uid;
        ai.flags = 0;
        ai.enabled = true;
        pi.applicationInfo = ai;
        spm.installPackage(pi);
    }

    private <T extends Activity> void render(Class<T> clazz, String out) throws Exception {
        Context ctx = org.robolectric.RuntimeEnvironment.getApplication();
        seedDevice(ctx);

        ActivityController<T> controller = Robolectric.buildActivity(clazz);
        T activity = controller.create().start().resume().visible().get();

        waitForScan(activity);

        save(activity, out);
        System.out.println("saved " + out);
    }

    private void waitForScan(Activity activity) throws Exception {
        View list = activity.findViewById(R.id.listContainer);
        for (int i = 0; i < 200; i++) {
            shadowOf(Looper.getMainLooper()).idle();
            if (list != null && ((android.view.ViewGroup) list).getChildCount() > 0) {
                break;
            }
            Thread.sleep(25);
        }
        shadowOf(Looper.getMainLooper()).idle();
    }

    private void save(Activity activity, String path) throws Exception {
        int w = 1080;
        int h = 2400;
        View root = activity.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        root.draw(canvas);
        File f = new File(path);
        FileOutputStream out = new FileOutputStream(f);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
    }

    // ---------- جهاز وهمي ----------

    private void seedDevice(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        ShadowPackageManager spm = shadowOf(pm);

        install(spm, "com.qr.scanner.free", "ماسح كود QR", false, 10101,
                new String[]{"android.permission.SYSTEM_ALERT_WINDOW", "android.permission.CAMERA"});
        install(spm, "com.screen.recorder.pro", "مسجل الشاشة", false, 10102,
                new String[]{"android.permission.SYSTEM_ALERT_WINDOW"});
        install(spm, "com.arabic.keyboard", "كيبورد عربي", false, 10103,
                new String[]{"android.permission.RECORD_AUDIO"});
        install(spm, "com.bank.misr", "تطبيق البنك", false, 10104,
                new String[]{"android.permission.RECEIVE_SMS", "android.permission.CAMERA"});
        install(spm, "com.file.manager", "مدير الملفات", false, 10105,
                new String[]{"android.permission.MANAGE_EXTERNAL_STORAGE"});
        install(spm, "com.alt.store", "متجر بديل", false, 10106,
                new String[]{"android.permission.REQUEST_INSTALL_PACKAGES"});
        install(spm, "com.notif.reader", "قارئ الإشعارات", false, 10107,
                new String[]{"android.permission.QUERY_ALL_PACKAGES"});
        install(spm, "com.settings.tweak", "ظابط الإعدادات", false, 10108,
                new String[]{"android.permission.WRITE_SETTINGS"});
        install(spm, "com.android.systemui", "واجهة النظام", true, 1000,
                new String[]{});

        // إمكانية الوصول مفعّلة لتطبيقين
        Settings.Secure.putInt(ctx.getContentResolver(),
                Settings.Secure.ACCESSIBILITY_ENABLED, 1);
        Settings.Secure.putString(ctx.getContentResolver(),
                "enabled_accessibility_services",
                "com.arabic.keyboard/.KeyboardService:com.screen.recorder.pro/.RecordService");

        // قراءة الإشعارات مفعّلة لواحد + واجهة النظام
        Settings.Secure.putString(ctx.getContentResolver(),
                "enabled_notification_listeners",
                "com.notif.reader/.ListenerService:com.android.systemui/.Listener");

        // مدير جهاز
        setAdmins(ctx, "com.bank.misr");

        // صلاحيات خاصة مفعّلة (AppOps)
        AppOpsManager ops = (AppOpsManager) ctx.getSystemService(Context.APP_OPS_SERVICE);
        int[] uids = {10101, 10102, 10103, 10104, 10105, 10106, 10107, 10108, 1000,
                android.os.Process.myUid()};
        String[] names = {"com.qr.scanner.free", "com.screen.recorder.pro", "com.arabic.keyboard",
                "com.bank.misr", "com.file.manager", "com.alt.store", "com.notif.reader",
                "com.settings.tweak", "com.android.systemui", ctx.getPackageName()};
        resetOps(ops, uids, names);
        allowOp(ops, "android:get_usage_stats", android.os.Process.myUid(), ctx.getPackageName());
        allowOp(ops, "android:system_alert_window", 10101, "com.qr.scanner.free");
        allowOp(ops, "android:system_alert_window", 10102, "com.screen.recorder.pro");
        allowOp(ops, "android:get_usage_stats", 10105, "com.file.manager");
        allowOp(ops, "android:request_install_packages", 10106, "com.alt.store");
        allowOp(ops, "android:write_settings", 10108, "com.settings.tweak");
    }

    private void install(ShadowPackageManager spm, String pkg, String label, boolean system,
                         int uid, String[] perms) {
        PackageInfo pi = new PackageInfo();
        pi.packageName = pkg;
        pi.requestedPermissions = perms;
        ApplicationInfo ai = new ApplicationInfo();
        ai.packageName = pkg;
        ai.nonLocalizedLabel = label;
        ai.uid = uid;
        ai.flags = system ? ApplicationInfo.FLAG_SYSTEM : 0;
        ai.enabled = true;
        pi.applicationInfo = ai;
        spm.installPackage(pi);
    }

    private static final String[] SPECIAL_OPS = {
            "android:system_alert_window", "android:get_usage_stats",
            "android:request_install_packages", "android:write_settings"};

    /** كل التطبيقات «مسموح» افتراضيًا في المحاكي، فبنقفل الكل الأول وبعدين نسمح للي إحنا عايزينه. */
    private void resetOps(AppOpsManager ops, int[] uids, String[] pkgs) {
        Object shadowOps = shadowOf(ops);
        for (String op : SPECIAL_OPS) {
            for (int i = 0; i < uids.length; i++) {
                setMode(shadowOps, op, uids[i], pkgs[i], AppOpsManager.MODE_DEFAULT);
            }
        }
    }

    private void allowOp(AppOpsManager ops, String opStr, int uid, String pkg) {
        setMode(shadowOf(ops), opStr, uid, pkg, AppOpsManager.MODE_ALLOWED);
    }

    private void setMode(Object shadowOps, String op, int uid, String pkg, int mode) {
        try {
            Method m = shadowOps.getClass().getMethod(
                    "setMode", String.class, int.class, String.class, int.class);
            m.invoke(shadowOps, op, uid, pkg, mode);
        } catch (Throwable t) {
            System.out.println("appops shadow miss for " + op + ": " + t);
        }
    }

    private void setAdmins(Context ctx, String... pkgs) {
        try {
            Object dpm = ctx.getSystemService(Context.DEVICE_POLICY_SERVICE);
            Object shadow = shadowOf((android.app.admin.DevicePolicyManager) dpm);
            Method m = shadow.getClass().getMethod("setActiveAdmin", ComponentName.class);
            for (String pkg : pkgs) {
                m.invoke(shadow, new ComponentName(pkg, pkg + ".Admin"));
            }
        } catch (Throwable t) {
            System.out.println("dpm shadow miss: " + t);
        }
    }
}
