package com.techscope.privacycheck;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * كتالوج الصلاحيات الخطيرة: الاسم الرسمي للصلاحية -> اسم بالعربي + ليه مهم + وزن الخطورة.
 * ده كود جافا عادي من غير أي حاجة من أندرويد، عشان ينفع يتجرب لوحده.
 */
public final class PermCatalog {

    public static final class Info {
        public final String perm;
        public final String title;
        public final String why;
        public final int weight;
        public final boolean notable;

        Info(String perm, String title, String why, int weight) {
            this.perm = perm;
            this.title = title;
            this.why = why;
            this.weight = weight;
            this.notable = weight >= 25;
        }
    }

    private static final Map<String, Info> MAP = new LinkedHashMap<String, Info>();

    private static void add(String perm, String title, String why, int weight) {
        MAP.put(perm, new Info(perm, title, why, weight));
    }

    static {
        // الموقع
        add("android.permission.ACCESS_FINE_LOCATION", "موقع دقيق",
                "بيعرف مكانك بالظبط. لو معاه كمان موقع في الخلفية يبقى بيتابع تحركاتك.", 30);
        add("android.permission.ACCESS_BACKGROUND_LOCATION", "موقع في الخلفية",
                "بيتابع مكانك وانت مش فاتح التطبيق أصلاً.", 40);
        add("android.permission.ACCESS_COARSE_LOCATION", "موقع تقريبي",
                "بيعرف منطقتك أو الحي اللي انت فيه.", 12);
        // الصوت والصورة
        add("android.permission.RECORD_AUDIO", "ميكروفون",
                "يقدر يفتح الميكروفون ويسجل صوت. لو مش تطبيق مكالمات أو تسجيل، ده مش طبيعي.", 35);
        add("android.permission.CAMERA", "كاميرا",
                "يقدر يفتح الكاميرا ويصوّر من غير ما تاخد بالك.", 30);
        // الرسايل والمكالمات
        add("android.permission.READ_SMS", "قراءة الرسايل",
                "بيقرا كل رسايل SMS، ومنها أكواد التحقق بتاعة البنك والحسابات.", 45);
        add("android.permission.RECEIVE_SMS", "استقبال الرسايل",
                "بيستلم رسايلك أول واحد، ويقدر يقرا أكواد التحقق قبل ما تشوفها.", 45);
        add("android.permission.SEND_SMS", "إرسال رسايل",
                "يقدر يبعت رسايل من رقمك وانت مش عارف.", 45);
        add("android.permission.READ_CALL_LOG", "سجل المكالمات",
                "بيقرا مين اتصل بمين وامتى. ده اللي بيستخدمه تطبيق تسجيل المكالمات.", 45);
        add("android.permission.WRITE_CALL_LOG", "تعديل سجل المكالمات",
                "يقدر يمسح أو يعدّل سجل مكالماتك.", 40);
        add("android.permission.PROCESS_OUTGOING_CALLS", "متابعة المكالمات",
                "بيشوف كل مكالمة بتعملها أول ما تبدأ.", 30);
        add("android.permission.ANSWER_PHONE_CALLS", "الرد على المكالمات",
                "يقدر يرد على المكالمات بدالك.", 25);
        add("android.permission.CALL_PHONE", "اتصال مباشر",
                "بيتصل من غير ما يسألك.", 20);
        // جهات الاتصال والحسابات
        add("android.permission.READ_CONTACTS", "جهات الاتصال",
                "بياخد نسخة من كل أرقامك وأسماء الناس اللي عندك.", 30);
        add("android.permission.WRITE_CONTACTS", "تعديل جهات الاتصال",
                "يقدر يضيف أو يمسح أرقام من دفترك.", 25);
        add("android.permission.GET_ACCOUNTS", "حسابات الجهاز",
                "بيشوف الإيميلات والحسابات المسجلة على الموبايل.", 15);
        // الملفات
        add("android.permission.MANAGE_EXTERNAL_STORAGE", "كل الملفات",
                "وصول لكل ملفاتك: صور، فيديوهات، مستندات، تنزيلات.", 30);
        add("android.permission.READ_EXTERNAL_STORAGE", "قراءة الملفات",
                "بيقرا صورك وملفاتك.", 15);
        add("android.permission.WRITE_EXTERNAL_STORAGE", "كتابة الملفات",
                "يقدر يعدّل أو يمسح ملفات على الموبايل.", 10);
        add("android.permission.READ_MEDIA_IMAGES", "قراءة الصور",
                "بيقرا كل صورك.", 15);
        add("android.permission.READ_MEDIA_VIDEO", "قراءة الفيديوهات",
                "بيقرا كل فيديوهاتك.", 15);
        add("android.permission.READ_MEDIA_AUDIO", "قراءة التسجيلات",
                "بيقرا كل الملفات الصوتية على الموبايل.", 15);
        // بيانات الجهاز
        add("android.permission.READ_PHONE_STATE", "بيانات الخط والجهاز",
                "بيشوف حالة المكالمات وبيانات الشريحة والجهاز.", 15);
        add("android.permission.READ_PHONE_NUMBERS", "رقم الموبايل",
                "بياخد رقم موبايلك.", 12);
        add("android.permission.BODY_SENSORS", "حساسات الجسم",
                "بيقرا نبضك وأي حساسات صحية متوصلة.", 20);
        add("android.permission.ACTIVITY_RECOGNITION", "تتبع الحركة",
                "بيعرف امتى بتمشي وتركب عربية وتنام.", 15);
        add("android.permission.READ_CALENDAR", "قراءة التقويم",
                "بيقرا مواعيدك واجتماعاتك.", 15);
        add("android.permission.WRITE_CALENDAR", "تعديل التقويم",
                "يقدر يضيف أو يمسح مواعيد من التقويم.", 12);
        // قدرات خاصة (مش صلاحيات عادية بس بتتطلب من الإعدادات)
        add("android.permission.SYSTEM_ALERT_WINDOW", "الرسم فوق التطبيقات",
                "بيقدر يحط طبقة فوق أي تطبيق تاني — أسلوب شائع لتسجيل الشاشة أو خداعك.", 25);
        add("android.permission.REQUEST_INSTALL_PACKAGES", "تثبيت تطبيقات",
                "بيقدر ينزّل ويثبّت تطبيقات تانية لوحده.", 25);
        add("android.permission.PACKAGE_USAGE_STATS", "متابعة استخدامك",
                "بيشوف انت بتفتح أنهي تطبيقات وامتى.", 20);
        add("android.permission.QUERY_ALL_PACKAGES", "يشوف كل التطبيقات",
                "بيشوف كل التطبيقات المثبتة على الموبايل.", 5);
        add("android.permission.RECEIVE_BOOT_COMPLETED", "يشتغل لوحده بعد التشغيل",
                "بيرجع يشتغل أول ما الموبايل يتفتح، حتى لو قافله.", 10);
        add("android.permission.FOREGROUND_SERVICE", "خدمة شغالة على الطول",
                "بيشتغل في الخلفية بشكل دايم.", 8);
        add("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", "يلغي توفير البطارية",
                "بيطلب إن النظام ما يقفلوش عشان يفضل شغال في الخلفية.", 12);
    }

    private PermCatalog() {
    }

    /** بيرجع معلومات الصلاحية، أو null لو مش من الصلاحيات اللي بنهتم بيها. */
    public static Info get(String perm) {
        if (perm == null) {
            return null;
        }
        String p = perm.trim();
        if (p.startsWith("android.permission.")) {
            return MAP.get(p);
        }
        return MAP.get("android.permission." + p);
    }

    /**
     * ترتيب الصلاحية بنوعها مش بعددها:
     * 4 = رسايل SMS، 3 = سجل المكالمات، 2 = رسم فوق التطبيقات، 1 = تثبيت تطبيقات،
     * 0 = الباقي (كاميرا/ميكروفون/موقع/جهات اتصال).
     */
    public static int tier(String perm) {
        if (perm == null) {
            return 0;
        }
        String p = perm.trim();
        if (!p.startsWith("android.permission.")) {
            p = "android.permission." + p;
        }
        if (p.equals("android.permission.READ_SMS")
                || p.equals("android.permission.RECEIVE_SMS")
                || p.equals("android.permission.SEND_SMS")) {
            return 4;
        }
        if (p.equals("android.permission.READ_CALL_LOG")
                || p.equals("android.permission.WRITE_CALL_LOG")
                || p.equals("android.permission.PROCESS_OUTGOING_CALLS")
                || p.equals("android.permission.ANSWER_PHONE_CALLS")) {
            return 3;
        }
        if (p.equals("android.permission.SYSTEM_ALERT_WINDOW")) {
            return 2;
        }
        if (p.equals("android.permission.REQUEST_INSTALL_PACKAGES")) {
            return 1;
        }
        return 0;
    }

    public static boolean isDangerous(String perm) {
        return get(perm) != null;
    }

    /** كل الصلاحيات اللي في الكتالوج، مرتبة بالأثقل أول. */
    public static List<Info> all() {
        List<Info> list = new ArrayList<Info>(MAP.values());
        list.sort(new java.util.Comparator<Info>() {
            @Override
            public int compare(Info a, Info b) {
                return b.weight - a.weight;
            }
        });
        return list;
    }
}