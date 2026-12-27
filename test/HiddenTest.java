package com.techscope.privacycheck;

import java.util.ArrayList;
import java.util.List;

/**
 * اختبار على الجافا العادية (من غير أندرويد): بيبني أجهزة وهمية ويتأكد إن شاشة
 * «الصلاحيات الخفية» بتعرض اللي المفروض تعرضه، وإن الشاشة القديمة لسه زي ما هي.
 */
public final class HiddenTest {

    static int checks = 0;
    static int failures = 0;

    static void check(boolean cond, String what) {
        checks++;
        if (!cond) {
            failures++;
            System.out.println("FAIL: " + what);
        }
    }

    static void eq(Object a, Object b, String what) {
        check(a == null ? b == null : a.equals(b), what + " (طلع: " + a + "، المتوقع: " + b + ")");
    }

    static AppFacts app(String pkg, String label, String... perms) {
        AppFacts f = new AppFacts(pkg, label);
        for (String p : perms) {
            f.permissions.add(p);
        }
        return f;
    }

    static HiddenApp hidden(String pkg, String label, boolean system, String... ids) {
        HiddenApp h = new HiddenApp(pkg, label, system);
        for (String id : ids) {
            h.hidden.add(id);
        }
        return h;
    }

    static HiddenScreen.Item item(HiddenScreen m, String id) {
        for (HiddenScreen.Item it : m.items) {
            if (it.perm.id.equals(id)) {
                return it;
            }
        }
        return null;
    }

    public static void main(String[] args) {
        declaredOnly();
        catalog();
        hiddenScreen();
        oldScreen();
        System.out.println("\nchecks=" + checks + " failures=" + failures);
        if (failures > 0) {
            System.exit(1);
        }
    }

    /** تطبيق طالب صلاحية في الـmanifest بس مش ممنوحة — مينفعش يظهر بتصنيف «واخدها». */
    static void declaredOnly() {
        List<AppFacts> apps = new ArrayList<AppFacts>();
        AppFacts myway = app("com.myway.app", "ماي واي");
        myway.declaredNotGranted.add("android.permission.READ_SMS");
        myway.declaredNotGranted.add("android.permission.RECEIVE_SMS");
        apps.add(myway);
        ScanReport report = ScanReport.build(apps, true);
        eq(report.ranked.size(), 0, "تطبيق طالب بس مش واخد: مبيظهرش في القايمة خالص");

        AppFacts mixed = app("com.example.mixed", "مختلط");
        mixed.accessibility = true;
        mixed.declaredNotGranted.add("android.permission.READ_SMS");
        List<AppFacts> apps2 = new ArrayList<AppFacts>();
        apps2.add(mixed);
        ScanReport r2 = ScanReport.build(apps2, true);
        eq(r2.ranked.size(), 1, "التطبيق المختلط ظاهر");
        eq(r2.ranked.get(0).capability, "إمكانية الوصول مفعّلة",
                "تصنيفه بإمكانية الوصول مش بالرسايل");
        check(r2.ranked.get(0).declared.contains("READ_SMS"),
                "وبيقول إنه طالب SMS بس مش مفعّلة: " + r2.ranked.get(0).declared);
        check(r2.ranked.get(0).declared.contains("مش مفعّلة"), "وبصيغة واضحة");
        ScreenModel m = ScreenModel.build(r2, false, false);
        check(m.sections.get(0).rows.get(0).declared.contains("READ_SMS"),
                "السطر بيوصل للشاشة");
    }

    static void catalog() {
        eq(HiddenCatalog.count(), 7, "٧ صلاحيات خفية في الكتالوج");
        List<HiddenCatalog.Entry> all = HiddenCatalog.all();
        eq(all.get(0).id, HiddenCatalog.ACCESSIBILITY, "إمكانية الوصول الأول (الأخطر)");
        eq(all.get(1).id, HiddenCatalog.OVERLAY, "الرسم فوق التطبيقات التاني");
        eq(all.get(2).id, HiddenCatalog.ADMIN, "مدير الجهاز التالت");
        java.util.Set<String> ids = new java.util.HashSet<String>();
        for (HiddenCatalog.Entry e : all) {
            ids.add(e.id);
            check(e.title != null && e.title.length() > 2, "اسم الصلاحية " + e.id);
            check(e.what != null && e.what.length() > 30, "شرح «إيه هي» لـ " + e.id);
            check(e.worst != null && e.worst.length() > 20, "«أخطر حاجة» لـ " + e.id);
            check(e.action != null && e.action.startsWith("android.settings."),
                    "صفحة الإعدادات لـ " + e.id);
            check(e.tag != null && e.tag.length() > 0, "الشيب لـ " + e.id);
        }
        eq(ids.size(), 7, "مفيش تكرار في المعرّفات");
        check(HiddenCatalog.get(HiddenCatalog.NOTIFICATION) != null, "قراءة الإشعارات موجودة");
        check(HiddenCatalog.get(HiddenCatalog.WRITE_SETTINGS) != null, "الكتابة على الإعدادات موجودة");
        check(HiddenCatalog.get(HiddenCatalog.USAGE) != null, "الوصول للاستخدام موجود");
        check(HiddenCatalog.get(HiddenCatalog.INSTALL) != null, "تثبيت التطبيقات موجود");
        eq(HiddenCatalog.get(HiddenCatalog.ACCESSIBILITY).level, 2, "إمكانية الوصول أعلى درجة");
    }

    static void hiddenScreen() {
        List<HiddenApp> apps = new ArrayList<HiddenApp>();
        apps.add(hidden("com.evil.spy", "سباي", false, HiddenCatalog.ACCESSIBILITY,
                HiddenCatalog.OVERLAY, HiddenCatalog.NOTIFICATION));
        apps.add(hidden("com.bank.sms", "بنك", false, HiddenCatalog.OVERLAY));
        apps.add(hidden("com.corp.mdm", "إدارة الشركة", false, HiddenCatalog.ADMIN));
        apps.add(hidden("com.example.tracker", "تطبيق استخدام", false, HiddenCatalog.USAGE));
        apps.add(hidden("com.store.app", "متجر", false, HiddenCatalog.INSTALL));
        apps.add(hidden("com.settings.tweak", "ظبط الإعدادات", false, HiddenCatalog.WRITE_SETTINGS));
        apps.add(hidden("com.android.systemui", "واجهة النظام", true, HiddenCatalog.NOTIFICATION));
        HiddenApp declared = new HiddenApp("com.example.wants", "طالبها", false);
        declared.declaredOnly.add(HiddenCatalog.OVERLAY);
        apps.add(declared);

        HiddenScreen m = HiddenScreen.build(apps, false);
        eq(m.items.size(), 7, "٧ كروت في الشاشة");
        eq(item(m, HiddenCatalog.ACCESSIBILITY).apps.size(), 1, "كارت إمكانية الوصول فيه تطبيق واحد");
        eq(item(m, HiddenCatalog.ACCESSIBILITY).apps.get(0).pkg, "com.evil.spy", "التطبيق الصح");
        eq(item(m, HiddenCatalog.ACCESSIBILITY).countText, "تطبيق واحد", "نص العدد");
        eq(item(m, HiddenCatalog.OVERLAY).apps.size(), 2, "الرسم فوق التطبيقات فيه تطبيقين");
        eq(item(m, HiddenCatalog.OVERLAY).countText, "تطبيقين", "عدد الرسم");
        eq(item(m, HiddenCatalog.OVERLAY).declaredOnly, 1, "واحد طالبها بس مش مفعّلة");
        check(item(m, HiddenCatalog.OVERLAY).declaredText.contains("بيطلبها"),
                "بيقول إن فيه تطبيق طالبها بس");
        eq(item(m, HiddenCatalog.USAGE).apps.get(0).pkg, "com.example.tracker", "الوصول للاستخدام");
        eq(item(m, HiddenCatalog.WRITE_SETTINGS).apps.get(0).pkg, "com.settings.tweak",
                "الكتابة على الإعدادات");
        // تطبيق النظام مخفي افتراضيًا
        eq(item(m, HiddenCatalog.NOTIFICATION).apps.size(), 1, "الإشعارات: تطبيق واحد ظاهر");
        eq(item(m, HiddenCatalog.NOTIFICATION).systemHidden, 1, "وتطبيق نظام مخفي");
        eq(item(m, HiddenCatalog.NOTIFICATION).countText, "تطبيق واحد", "العدد في الإشعارات");
        // مفيش تطبيق خالص
        eq(item(m, HiddenCatalog.ADMIN).apps.size(), 1, "مدير الجهاز فيه واحد");
        check(m.summary.contains("7 من 7"), "الملخص بيقول ٧ من ٧: " + m.summary);
        check(m.summary.contains("تطبيقات") || m.summary.contains("تطبيق"),
                "الملخص فيه عدد التطبيقات: " + m.summary);
        check(m.footer.contains("مفيش نت"), "الفوتر بيقول إن مفيش نت");
        check(m.lead.length() > 20, "فيه سطر تعريفي فوق");

        // مع تطبيقات النظام
        HiddenScreen m2 = HiddenScreen.build(apps, true);
        eq(item(m2, HiddenCatalog.NOTIFICATION).apps.size(), 2, "مع النظام: تطبيقين في الإشعارات");
        eq(item(m2, HiddenCatalog.NOTIFICATION).systemHidden, 0, "ومفيش مخفي");

        // جهاز نضيف
        HiddenScreen clean = HiddenScreen.build(new ArrayList<HiddenApp>(), false);
        check(clean.summary.contains("مفيش"), "جهاز نضيف: الملخص بيقول مفيش: " + clean.summary);
        eq(clean.items.size(), 7, "وبيفضل يعرض الـ٧ كروت");
        check(clean.items.get(0).emptyText.contains("أحسن"), "ونص فاضي مطمّن");
        eq(clean.items.get(0).countText, "مفيش", "والعدد مفيش");

        // جهاز فيه تطبيقات النظام بس
        List<HiddenApp> sysOnly = new ArrayList<HiddenApp>();
        sysOnly.add(hidden("com.android.systemui", "واجهة النظام", true, HiddenCatalog.OVERLAY));
        HiddenScreen m3 = HiddenScreen.build(sysOnly, false);
        check(item(m3, HiddenCatalog.OVERLAY).emptyText.contains("تطبيقات النظام"),
                "بيقول إن اللي واخدها تطبيق نظام");
        eq(item(m3, HiddenCatalog.OVERLAY).countText, "تطبيق واحد من النظام", "نص العدد للنظام");
    }

    static ScreenModel.Section sectionWith(ScreenModel m, String part) {
        for (ScreenModel.Section s : m.sections) {
            if (s.title.contains(part)) {
                return s;
            }
        }
        return null;
    }

    static void oldScreen() {
        // الكتالوج القديم لسه شغال
        eq(PermCatalog.tier("android.permission.READ_SMS"), 4, "SMS أعلى درجة قديمة");
        eq(PermCatalog.tier("android.permission.READ_CALL_LOG"), 3, "سجل المكالمات");
        eq(PermCatalog.tier("android.permission.SYSTEM_ALERT_WINDOW"), 2, "الرسم فوق التطبيقات");
        eq(PermCatalog.tier("android.permission.REQUEST_INSTALL_PACKAGES"), 1, "تثبيت التطبيقات");
        eq(PermCatalog.tier("android.permission.CAMERA"), 0, "الكاميرا عادية");
        check(PermCatalog.get("android.permission.READ_SMS").notable, "SMS بيتعرض في الشيبس");
        check(!PermCatalog.get("android.permission.READ_MEDIA_VIDEO").notable,
                "قراءة الفيديوهات مش في الشيبس");

        List<AppFacts> apps = new ArrayList<AppFacts>();
        AppFacts spy = app("com.evil.spy", "سباي", "android.permission.READ_SMS");
        spy.accessibility = true;
        apps.add(spy);
        AppFacts bank = app("com.bank.sms", "بنك", "android.permission.RECEIVE_SMS");
        apps.add(bank);
        AppFacts rec = app("com.example.callrec", "مسجل المكالمات",
                "android.permission.READ_CALL_LOG", "android.permission.RECORD_AUDIO");
        apps.add(rec);
        AppFacts overlay = app("com.overlay.app", "طبقة", "android.permission.SYSTEM_ALERT_WINDOW");
        apps.add(overlay);
        AppFacts cam = app("com.cam.app", "كاميرا", "android.permission.CAMERA");
        apps.add(cam);

        ScanReport report = ScanReport.build(apps, true);
        report.installedCount = 142;
        eq(report.ranked.get(0).capability, "إمكانية الوصول مفعّلة", "الأول إمكانية الوصول");
        eq(report.ranked.get(1).capability, "صلاحية رسائل SMS", "وبعده الرسايل");
        eq(report.ranked.get(2).capability, "صلاحية سجل المكالمات", "وبعده سجل المكالمات");
        check(report.ranked.get(1).found.contains("RECEIVE_SMS"),
                "الكارت بيقول اسم الصلاحية بالكود: " + report.ranked.get(1).found);
        check(report.ranked.get(1).found.contains("استقبال الرسايل"), "وبالاسم العربي كمان");
        check(report.ranked.get(0).found.contains("Accessibility"),
                "إمكانية الوصول مكتوبة صريحة: " + report.ranked.get(0).found);
        eq(report.calls().size(), 1, "قسم المكالمات فيه واحد");
        eq(report.overlay().size(), 1, "قسم الرسم فيه واحد");
        eq(report.countAtLeastTier(RiskEngine.TIER_CALLS), 3, "٣ تطبيقات خطيرة");

        ScreenModel m = ScreenModel.build(report, false, false);
        eq(m.sections.size(), 7, "٧ أقسام ظاهرة (اللي فاضي بيتشال) — طلع " + m.sections.size());
        check(sectionWith(m, "مكالماتك") != null, "فيه قسم «بيقرا مكالماتك»");
        eq(sectionWith(m, "مكالماتك").rows.size(), 1, "قسم المكالمات فيه صف واحد");
        check(sectionWith(m, "فوق التطبيقات") != null, "فيه قسم الرسم فوق التطبيقات");
        check(sectionWith(m, "الخلفية") != null, "فيه قسم الخلفية");
        check(sectionWith(m, "الباقي") != null, "فيه قسم «الباقي»");
        check(sectionWith(m, "الباقي").rows.isEmpty(), "«الباقي» مقفول افتراضيًا");
        check(m.sections.get(0).title.contains("إمكانية الوصول"), "الأول إمكانية الوصول");
        check(m.summary.contains("142"), "الملخص فيه عدد التطبيقات المثبتة");
    }
}
