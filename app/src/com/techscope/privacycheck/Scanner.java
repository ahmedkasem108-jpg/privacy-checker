package com.techscope.privacycheck;

import android.app.AppOpsManager;
import android.app.admin.DevicePolicyManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Process;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** بيقرا إعدادات الجهاز ويرجّع كل الحقائق. قراءة بس — مفيش أي تعديل على أي حاجة. */
public final class Scanner {

    public static final int WINDOW_MINUTES = 15;

    private Scanner() {
    }

    public static ScanReport scan(Context ctx) {
        PackageManager pm = ctx.getPackageManager();

        Set<String> a11y = enabledAccessibilityPackages(ctx);
        Set<String> notif = notificationListenerPackages(ctx);
        AppOpsManager ops = (AppOpsManager) ctx.getSystemService(Context.APP_OPS_SERVICE);
        List<HiddenApp> hidden = new ArrayList<HiddenApp>();
        DevicePolicyManager dpm =
                (DevicePolicyManager) ctx.getSystemService(Context.DEVICE_POLICY_SERVICE);
        Set<String> admins = activeAdminPackages(dpm);

        boolean usageGranted = hasUsageAccess(ctx);
        Map<String, Integer> background = new HashMap<String, Integer>();
        if (usageGranted) {
            background = recentBackground(ctx, WINDOW_MINUTES);
        }

        List<AppFacts> facts = new ArrayList<AppFacts>();
        int installed = 0;
        String self = ctx.getPackageName();
        try {
            List<PackageInfo> packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS);
            installed = packages.size();
            for (PackageInfo pi : packages) {
                if (pi == null || pi.applicationInfo == null || pi.packageName == null) {
                    continue;
                }
                if (pi.packageName.equals(self)) {
                    continue;
                }
                ApplicationInfo ai = pi.applicationInfo;
                AppFacts f = new AppFacts();
                f.pkg = pi.packageName;
                f.label = safeLabel(pm, ai);
                f.system = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0
                        || (ai.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
                f.enabled = ai.enabled;
                if (ai.enabled) {
                    HiddenApp h = hiddenFacts(ops, pi, ai, f.label, f.system, a11y, admins, notif);
                    if (h.anyHidden() || !h.declaredOnly.isEmpty()) {
                        hidden.add(h);
                    }
                }
                f.accessibility = a11y.contains(pi.packageName);
                f.deviceAdmin = admins.contains(pi.packageName);
                f.deviceOwner = isDeviceOwner(dpm, pi.packageName);
                Integer mins = background.get(pi.packageName);
                f.recentBackground = mins != null;
                f.minutesSinceUse = mins == null ? -1 : mins.intValue();
                if (pi.requestedPermissions != null) {
                    for (int i = 0; i < pi.requestedPermissions.length; i++) {
                        String p = pi.requestedPermissions[i];
                        if (!PermCatalog.isDangerous(p)) {
                            continue;
                        }
                        // المهم: «طالبها في الـmanifest» مش معناها «واخدها».
                        // بنعدي اللي ممنوح فعلاً بس، والباقي بنسيبه في قايمة «طالبها».
                        if (granted(pm, pi, i, p)) {
                            f.permissions.add(p);
                        } else {
                            f.declaredNotGranted.add(p);
                        }
                    }
                }
                boolean interesting = f.accessibility || f.deviceAdmin || f.recentBackground
                        || !f.permissions.isEmpty();
                if (!interesting) {
                    continue;
                }
                if (!f.enabled && !f.accessibility && !f.deviceAdmin) {
                    continue;   // تطبيق مقفول ومش بيعمل حاجة دلوقتي
                }
                facts.add(f);            }
        } catch (Throwable ignored) {
            // لو حصل خطأ في قراءة القائمة، بنكمّل باللي معانا
        }

        ScanReport report = ScanReport.build(facts, usageGranted);
        report.installedCount = installed;
        report.hidden = hidden;
        return report;
    }

    /**
     * الصلاحيات الخفية اللي مع التطبيق ده: إمكانية الوصول، مدير الجهاز، قراءة الإشعارات،
     * والصلاحيات الخاصة اللي بتتفعّل من صفحة لوحدها (الرسم فوق التطبيقات، الاستخدام،
     * تثبيت تطبيقات، الكتابة على الإعدادات).
     */
    private static HiddenApp hiddenFacts(AppOpsManager ops, PackageInfo pi, ApplicationInfo ai,
                                         String label, boolean system,
                                         Set<String> a11y, Set<String> admins, Set<String> notif) {
        HiddenApp h = new HiddenApp(pi.packageName, label, system);
        Set<String> declared = new HashSet<String>();
        if (pi.requestedPermissions != null) {
            for (String p : pi.requestedPermissions) {
                if (p != null) {
                    declared.add(p);
                }
            }
        }
        if (a11y.contains(pi.packageName)) {
            h.hidden.add(HiddenCatalog.ACCESSIBILITY);
        }
        if (admins.contains(pi.packageName)) {
            h.hidden.add(HiddenCatalog.ADMIN);
        }
        if (notif.contains(pi.packageName)) {
            h.hidden.add(HiddenCatalog.NOTIFICATION);
        }
        special(ops, ai.uid, pi.packageName, declared,
                "android.permission.SYSTEM_ALERT_WINDOW",
                AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, HiddenCatalog.OVERLAY, h);
        special(ops, ai.uid, pi.packageName, declared,
                "android.permission.PACKAGE_USAGE_STATS",
                AppOpsManager.OPSTR_GET_USAGE_STATS, HiddenCatalog.USAGE, h);
        special(ops, ai.uid, pi.packageName, declared,
                "android.permission.REQUEST_INSTALL_PACKAGES",
                "android:request_install_packages", HiddenCatalog.INSTALL, h);
        special(ops, ai.uid, pi.packageName, declared,
                "android.permission.WRITE_SETTINGS",
                AppOpsManager.OPSTR_WRITE_SETTINGS, HiddenCatalog.WRITE_SETTINGS, h);
        return h;
    }

    /** مفعّلة فعلاً؟ لو لأ وطالبها بس، بنسجّلها «طالبها». */
    private static void special(AppOpsManager ops, int uid, String pkg, Set<String> declared,
                                String permission, String op, String permId, HiddenApp h) {
        if (appOpAllowed(ops, op, uid, pkg)) {
            h.hidden.add(permId);
        } else if (declared.contains(permission)) {
            h.declaredOnly.add(permId);
        }
    }

    private static boolean appOpAllowed(AppOpsManager ops, String op, int uid, String pkg) {
        if (ops == null) {
            return false;
        }
        try {
            int mode;
            if (Build.VERSION.SDK_INT >= 29) {
                mode = ops.unsafeCheckOpNoThrow(op, uid, pkg);
            } else {
                mode = ops.checkOpNoThrow(op, uid, pkg);
            }
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Throwable t) {
            return false;
        }
    }

    /** التطبيقات اللي مفعّل عندها خدمة قراءة الإشعارات. */
    public static Set<String> notificationListenerPackages(Context ctx) {
        Set<String> out = new HashSet<String>();
        try {
            String list = Settings.Secure.getString(ctx.getContentResolver(),
                    "enabled_notification_listeners");
            if (list == null) {
                return out;
            }
            for (String part : list.split(":")) {
                String p = part.trim();
                int slash = p.indexOf('/');
                if (slash > 0) {
                    p = p.substring(0, slash);
                }
                if (p.length() > 0) {
                    out.add(p);
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /**
     * هل التطبيق واخد الصلاحية دي فعلاً؟ بنقرا الـflag اللي جاي مع getInstalledPackages(GET_PERMISSIONS)،
     * ولو مش موجود بنسأل الـPackageManager مباشرة.
     */
    private static boolean granted(PackageManager pm, PackageInfo pi, int index, String perm) {
        try {
            if (pi.requestedPermissionsFlags != null
                    && index < pi.requestedPermissionsFlags.length) {
                return (pi.requestedPermissionsFlags[index]
                        & PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0;
            }
        } catch (Throwable ignored) {
        }
        try {
            return pm.checkPermission(perm, pi.packageName) == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    private static String safeLabel(PackageManager pm, ApplicationInfo ai) {
        try {
            CharSequence cs = pm.getApplicationLabel(ai);
            if (cs != null && cs.length() > 0) {
                return cs.toString();
            }
        } catch (Throwable ignored) {
        }
        return ai.packageName;
    }

    private static boolean isDeviceOwner(DevicePolicyManager dpm, String pkg) {
        if (dpm == null) {
            return false;
        }
        try {
            return dpm.isDeviceOwnerApp(pkg);
        } catch (Throwable t) {
            return false;
        }
    }

    /** التطبيقات اللي عندها خدمة إمكانية الوصول مفعّلة فعلاً دلوقتي. */
    public static Set<String> enabledAccessibilityPackages(Context ctx) {
        Set<String> out = new HashSet<String>();
        try {
            int on = Settings.Secure.getInt(ctx.getContentResolver(),
                    Settings.Secure.ACCESSIBILITY_ENABLED, 0);
            if (on != 1) {
                return out;
            }
            String list = Settings.Secure.getString(ctx.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (list == null) {
                return out;
            }
            for (String part : list.split(":")) {
                String p = part.trim();
                int slash = p.indexOf('/');
                if (slash > 0) {
                    p = p.substring(0, slash);
                }
                if (p.length() > 0) {
                    out.add(p);
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /** التطبيقات المسجّلة «مدير جهاز». */
    public static Set<String> activeAdminPackages(DevicePolicyManager dpm) {
        Set<String> out = new HashSet<String>();
        if (dpm == null) {
            return out;
        }
        try {
            // من أندرويد ١٣ الدالة بترجع List، وقبل كده بترجع Array — بنتعامل مع الاتنين
            Object raw = DevicePolicyManager.class.getMethod("getActiveAdmins").invoke(dpm);
            if (raw instanceof ComponentName[]) {
                for (ComponentName cn : (ComponentName[]) raw) {
                    if (cn != null) {
                        out.add(cn.getPackageName());
                    }
                }
            } else if (raw instanceof List) {
                for (Object o : (List<?>) raw) {
                    if (o instanceof ComponentName) {
                        out.add(((ComponentName) o).getPackageName());
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /** هل التطبيق عنده إذن «إحصائيات الاستخدام»؟ */
    public static boolean hasUsageAccess(Context ctx) {
        try {
            AppOpsManager ops = (AppOpsManager) ctx.getSystemService(Context.APP_OPS_SERVICE);
            if (ops == null) {
                return false;
            }
            int mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(), ctx.getPackageName());
            if (mode == AppOpsManager.MODE_ALLOWED) {
                return true;
            }
            if (mode == AppOpsManager.MODE_DEFAULT) {
                return ctx.checkCallingOrSelfPermission(
                        "android.permission.PACKAGE_USAGE_STATS")
                        == PackageManager.PERMISSION_GRANTED;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /**
     * التطبيقات اللي اتفتحت في آخر فترة وقفلت (يعني غالبًا شغالة في الخلفية).
     * أندرويد مابيديش قائمة «الشغال دلوقتي» لأي تطبيق عادي، فدي أقرب حاجة مسموحة.
     */
    public static Map<String, Integer> recentBackground(Context ctx, int minutes) {
        Map<String, Integer> out = new HashMap<String, Integer>();
        try {
            UsageStatsManager usm =
                    (UsageStatsManager) ctx.getSystemService(Context.USAGE_STATS_SERVICE);
            if (usm == null) {
                return out;
            }
            long now = System.currentTimeMillis();
            long begin = now - (minutes * 60000L);
            UsageEvents events = usm.queryEvents(begin, now);
            if (events == null) {
                return out;
            }
            UsageEvents.Event e = new UsageEvents.Event();
            Map<String, Integer> lastType = new HashMap<String, Integer>();
            Map<String, Long> lastTs = new HashMap<String, Long>();
            while (events.hasNextEvent()) {
                events.getNextEvent(e);
                int type = e.getEventType();
                if (type != UsageEvents.Event.ACTIVITY_RESUMED
                        && type != UsageEvents.Event.ACTIVITY_PAUSED
                        && type != UsageEvents.Event.ACTIVITY_STOPPED) {
                    continue;
                }
                String pkg = e.getPackageName();
                if (pkg == null) {
                    continue;
                }
                lastType.put(pkg, Integer.valueOf(type));
                lastTs.put(pkg, Long.valueOf(e.getTimeStamp()));
            }
            for (Map.Entry<String, Integer> en : lastType.entrySet()) {
                int type = en.getValue().intValue();
                if (type == UsageEvents.Event.ACTIVITY_PAUSED
                        || type == UsageEvents.Event.ACTIVITY_STOPPED) {
                    Long ts = lastTs.get(en.getKey());
                    if (ts == null) {
                        continue;
                    }
                    int mins = (int) ((now - ts.longValue()) / 60000L);
                    out.put(en.getKey(), Integer.valueOf(mins));
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }
}