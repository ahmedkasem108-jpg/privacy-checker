package com.techscope.privacycheck;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.provider.Settings;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowPackageManager;

/**
 * اختبار الفحص نفسه على جهاز وهمي: التطبيق اللي واخد صلاحية الرسايل،
 * واللي طالبها بس مش واخدها، واللي معاه قراءة إشعارات بس، واللي معاه ولا حاجة.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ScannerTest {

    private static final int GRANTED = PackageInfo.REQUESTED_PERMISSION_GRANTED;

    @Test
    public void permissionsThatAreOnlyDeclaredAreNotReportedAsHeld() {
        Context ctx = RuntimeEnvironment.getApplication();
        ShadowPackageManager spm = shadowOf(ctx.getPackageManager());

        // ١) واخد صلاحية قراءة الرسايل فعلًا
        install(spm, "com.real.sms", "تطبيق رسايل",
                new String[]{"android.permission.READ_SMS"}, new int[]{GRANTED});

        // ٢) طالبها في الـmanifest بس مش ممنوحة (زي «ماي واي»)
        install(spm, "com.myway.app", "ماي واي",
                new String[]{"android.permission.READ_SMS", "android.permission.RECEIVE_SMS"},
                new int[]{0, 0});

        // ٣) معاه قراءة إشعارات بس، ومفيش أي صلاحية خطيرة
        install(spm, "com.notif.only", "قارئ إشعارات", new String[0], new int[0]);
        Settings.Secure.putString(ctx.getContentResolver(),
                "enabled_notification_listeners", "com.notif.only/.ListenerService");

        // ٤) ولا حاجة خالص
        install(spm, "com.clean.app", "تطبيق نضيف", new String[0], new int[0]);

        // المحاكي بيرجّع «مسموح» لكل حاجة افتراضيًا — بنقفل الصلاحيات الخاصة عشان
        // نختبر الحالة الحقيقية: الأربعة دول مش مفعّلين لحد.
        resetSpecialOps(ctx, "com.real.sms", "com.myway.app", "com.notif.only", "com.clean.app");

        ScanReport report = Scanner.scan(ctx);

        Finding sms = find(report, "com.real.sms");
        assertNotNull("التطبيق اللي واخد READ_SMS لازم يظهر", sms);
        assertEquals("صلاحية رسائل SMS", sms.capability);
        assertTrue("لازم يقول اسم الصلاحية: " + sms.found, sms.found.contains("READ_SMS"));
        assertTrue("وبالاسم العربي: " + sms.found, sms.found.contains("قراءة الرسايل"));

        assertNull("اللي طالبها بس مش واخدها مبيظهرش كإنه واخدها", find(report, "com.myway.app"));
        assertNull("قراءة الإشعارات مش صلاحية رسايل", find(report, "com.notif.only"));
        assertNull("تطبيق من غير أي حاجة مبيظهرش", find(report, "com.clean.app"));

        // قارئ الإشعارات بيظهر في مكانه الصح: شاشة الصلاحيات الخفية
        HiddenScreen hidden = HiddenScreen.build(report.hidden, false);
        HiddenScreen.Item notif = null;
        boolean mywayAnywhere = false;
        for (HiddenScreen.Item it : hidden.items) {
            if (it.perm.id.equals(HiddenCatalog.NOTIFICATION)) {
                notif = it;
            }
            for (HiddenApp a : it.apps) {
                if (a.pkg.equals("com.myway.app")) {
                    mywayAnywhere = true;
                }
            }
        }
        assertNotNull(notif);
        assertEquals(1, notif.apps.size());
        assertEquals("com.notif.only", notif.apps.get(0).pkg);
        assertTrue("ماي واي مبيظهرش في الصلاحيات الخفية كمان", !mywayAnywhere);
    }

    private void resetSpecialOps(Context ctx, String... pkgs) {
        android.app.AppOpsManager ops =
                (android.app.AppOpsManager) ctx.getSystemService(Context.APP_OPS_SERVICE);
        Object shadowOps = shadowOf(ops);
        String[] opIds = {"android:system_alert_window", "android:get_usage_stats",
                "android:request_install_packages", "android:write_settings"};
        for (String op : opIds) {
            for (String pkg : pkgs) {
                try {
                    shadowOps.getClass().getMethod("setMode", String.class, int.class,
                            String.class, int.class)
                            .invoke(shadowOps, op, uidOf(pkg), pkg,
                                    android.app.AppOpsManager.MODE_DEFAULT);
                } catch (Throwable t) {
                    throw new RuntimeException(t);
                }
            }
        }
    }

    private static int uidOf(String pkg) {
        return 20000 + pkg.hashCode() % 1000;
    }

    private static Finding find(ScanReport report, String pkg) {
        for (Finding f : report.ranked) {
            if (f.pkg.equals(pkg)) {
                return f;
            }
        }
        return null;
    }

    private void install(ShadowPackageManager spm, String pkg, String label,
                         String[] perms, int[] flags) {
        PackageInfo pi = new PackageInfo();
        pi.packageName = pkg;
        pi.requestedPermissions = perms;
        pi.requestedPermissionsFlags = flags;
        android.content.pm.ApplicationInfo ai = new android.content.pm.ApplicationInfo();
        ai.packageName = pkg;
        ai.nonLocalizedLabel = label;
        ai.uid = uidOf(pkg);
        ai.enabled = true;
        pi.applicationInfo = ai;
        spm.installPackage(pi);
    }
}
