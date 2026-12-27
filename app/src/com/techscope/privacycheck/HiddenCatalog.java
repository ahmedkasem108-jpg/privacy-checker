package com.techscope.privacycheck;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * كتالوج «الصلاحيات الخفية»: كل صلاحية معاها شرح بالبلدي، أخطر حاجة ممكن تحصل،
 * واسم صفحة الإعدادات اللي بتتظبط منها.
 * النصوص هنا كلها من غير أي حاجة من أندرويد عشان تتجرب لوحدها.
 */
public final class HiddenCatalog {

    public static final String ACCESSIBILITY = "accessibility";
    public static final String OVERLAY = "overlay";
    public static final String ADMIN = "admin";
    public static final String NOTIFICATION = "notification";
    public static final String USAGE = "usage";
    public static final String INSTALL = "install";
    public static final String WRITE_SETTINGS = "write_settings";

    public static final class Entry {
        public final String id;
        public final String title;
        public final String what;      // إيه هي بالبلدي
        public final String worst;     // أخطر حاجة ممكن تحصل
        public final String tag;       // الشيب اللي فوق الكارت
        public final int level;        // 2 خطيرة جدًا، 1 مهمة
        public final String action;        // صفحة الصلاحية نفسها
        public final String perAppAction;  // صفحة التطبيق جوه الصلاحية (null = مفيش)

        Entry(String id, String title, String what, String worst, String tag, int level,
              String action, String perAppAction) {
            this.id = id;
            this.title = title;
            this.what = what;
            this.worst = worst;
            this.tag = tag;
            this.level = level;
            this.action = action;
            this.perAppAction = perAppAction;
        }
    }

    private static final Map<String, Entry> MAP = new LinkedHashMap<String, Entry>();

    private static void add(Entry e) {
        MAP.put(e.id, e);
    }

    static {
        add(new Entry(ACCESSIBILITY, "إمكانية الوصول",
                "بيشوف كل حاجة على الشاشة ويقدر يدوس مكانك بدالك. اتعملت لمساعدة أصحاب الإعاقات، "
                        + "بس أكتر صلاحية بتتستخدم في التجسس.",
                "يقرا رسايلك وباسورداتك وأرقام كروتك وهو شايف الشاشة، ويدوس «تأكيد» مكانك — "
                        + "يعني تحويل فلوس من غير ما تعمل حاجة.",
                "الأخطر على الجهاز", 2,
                "android.settings.ACCESSIBILITY_SETTINGS", null));

        add(new Entry(OVERLAY, "ظهور فوق التطبيقات",
                "بيقدر يرسم طبقة فوق أي تطبيق تاني، حتى وانت بتدفع في تطبيق البنك. "
                        + "الصفحة اللي بتشوفها ممكن متكونش هي الصفحة الأصلية.",
                "يحط طبقة شفافة تسجل كل اللي بتكتبه، أو زرار مزيّف فوق زرار الدفع الحقيقي.",
                "خطيرة جدًا", 2,
                "android.settings.action.MANAGE_OVERLAY_PERMISSION",
                "android.settings.action.MANAGE_OVERLAY_PERMISSION"));

        add(new Entry(ADMIN, "مدير الجهاز",
                "صلاحية إدارية بتتاخد مرة واحدة، وبتدي التطبيق حق يتحكم في الموبايل من بره. "
                        + "طبيعية في موبايلات الشغل، ومش طبيعية في تطبيق عادي.",
                "يقفل شاشتك بكلمة سر من عنده، أو يمسح كل بيانات الموبايل — وشيله محتاج خطوات زيادة.",
                "خطيرة جدًا", 2,
                "android.settings.DEVICE_ADMIN_SETTINGS", null));

        add(new Entry(NOTIFICATION, "قراءة الإشعارات",
                "التطبيق يستلم كل إشعار بيظهر على الموبايل، حتى وهو مقفول. "
                        + "والإشعارات فيها رسايل وأكواد وأسماء ناس.",
                "ياخد كود التحقق اللي بييجي في الإشعار قبل ما تشوفه، ويكمّل عملية دفع باسمك.",
                "خطيرة", 1,
                "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS", null));

        add(new Entry(USAGE, "الوصول للاستخدام",
                "بيعرف انت فاتح أنهي تطبيق وامتى، وقد إيه قعدت فيه. مش بيشوف اللي جواه، "
                        + "بس بيرسم صورة ليومك.",
                "يعرف امتى بتفتح البنك وامتى بتسيب الموبايل، ويستنى اللحظة اللي انت فيها مش مركز.",
                "مهمة", 1,
                "android.settings.USAGE_ACCESS_SETTINGS", null));

        add(new Entry(INSTALL, "تثبيت تطبيقات من بره",
                "بيقدر ينزّل ملف تطبيق ويثبته من غير ما تعدي على متجر جوجل. "
                        + "يعني يقدر يركّب حاجة انت مش شايفها.",
                "يثبتلك تطبيق تاني بيجسس عليك، وانت فاكر إنه هو اللي نزّله.",
                "خطيرة", 1,
                "android.settings.MANAGE_UNKNOWN_APP_SOURCES",
                "android.settings.MANAGE_UNKNOWN_APP_SOURCES"));

        add(new Entry(WRITE_SETTINGS, "الكتابة على الإعدادات",
                "بيقدر يغيّر إعدادات النظام بنفسه: سطوع، صوت، وقت، وبعض إعدادات الأمان.",
                "يطفّي حماية أو يغيّر إعداد يخلي جهازك أسهل في الاختراق، وانت مش واخد بالك.",
                "مهمة", 1,
                "android.settings.action.MANAGE_WRITE_SETTINGS",
                "android.settings.action.MANAGE_WRITE_SETTINGS"));
    }

    private HiddenCatalog() {
    }

    /** كل الصلاحيات بترتيب العرض: الأخطر الأول. */
    public static List<Entry> all() {
        return new ArrayList<Entry>(MAP.values());
    }

    public static Entry get(String id) {
        return id == null ? null : MAP.get(id);
    }

    public static int count() {
        return MAP.size();
    }
}
