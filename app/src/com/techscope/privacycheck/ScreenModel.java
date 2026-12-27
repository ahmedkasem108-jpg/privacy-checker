package com.techscope.privacycheck;

import java.util.ArrayList;
import java.util.List;

/**
 * بيبني كل اللي الشاشة بتعرضه كنصوص جاهزة، والشاشة بترسمه وبس.
 * التصنيف بالصلاحية نفسها: إمكانية الوصول ← مدير جهاز ← SMS ← رسم فوق التطبيقات ← تثبيت ← الباقي.
 */
public final class ScreenModel {

    private static final int BACKGROUND_CAP = 12;
    private static final int REST_CAP = 40;

    public static final class Row {
        public String pkg = "";
        public String label = "";
        public String subtitle = "";
        public String verdict = "";
        public String chips = "";
        public String found = "";
        public String declared = "";
        public int severity;
        public List<String> reasons = new ArrayList<String>();
    }

    public static final class Section {
        public String title = "";
        public String subtitle = "";
        public String emptyText = "";
        public List<Row> rows = new ArrayList<Row>();
        public boolean showGrantButton;
    }

    public String summary = "";
    public String note = "";
    public List<Section> sections = new ArrayList<Section>();
    public String footer = "";
    public boolean usageGranted;
    public boolean showSystem;
    public boolean showRest;

    static String appCount(int n) {
        if (n == 1) {
            return "تطبيق واحد";
        }
        if (n == 2) {
            return "تطبيقين";
        }
        if (n >= 3 && n <= 10) {
            return n + " تطبيقات";
        }
        return n + " تطبيق";
    }

    public static ScreenModel build(ScanReport report, boolean showSystem, boolean showRest) {
        ScreenModel m = new ScreenModel();
        m.usageGranted = report.usageGranted;
        m.showSystem = showSystem;
        m.showRest = showRest;

        int danger = report.countAtLeastTier(RiskEngine.TIER_CALLS);
        int a11y = report.accessibility().size();
        int admin = report.admins().size();
        int rest = report.low().size();

        StringBuilder sb = new StringBuilder();
        if (danger == 0) {
            sb.append("تمام — مفيش تطبيق بيقرا الشاشة، ولا مدير جهاز، ولا بيقرا رسايلك.");
        } else {
            sb.append("لقينا ").append(appCount(danger))
                    .append(danger <= 2 ? " محتاج مراجعة" : " محتاجين مراجعة")
                    .append(" من ").append(report.installedCount).append(" تطبيق مثبت.");
            if (a11y > 0) {
                sb.append("\nمنهم ").append(appCount(a11y)).append(" بيقرا الشاشة.");
            }
            if (admin > 0) {
                sb.append("\nو").append(appCount(admin)).append(" مدير جهاز.");
            }
        }
        if (rest > 0) {
            sb.append("\nوفيه ").append(appCount(rest))
                    .append(" بكاميرا/ميكروفون/موقع — دي صلاحيات عادية، تحت في «الباقي».");
        }
        m.summary = sb.toString();

        m.note = "الترتيب بالصلاحية نفسها: إمكانية الوصول أخطر حاجة، وبعدها مدير الجهاز، "
                + "وبعدها قراءة الرسايل، وبعدها سجل المكالمات، وبعدها الرسم فوق التطبيقات، وبعدها تثبيت التطبيقات. "
                + "الكاميرا والميكروفون والموقع مش في القايمة الأساسية لأنها عادية في تطبيقات التواصل والدفع.";

        m.sections.add(section("١ · بيقرا الشاشة (إمكانية الوصول)",
                "أخطر حاجة: التطبيق بيشوف كل اللي على الشاشة ويقدر يدوس مكانك.",
                "تمام — مفيش أي تطبيق مفعّل الخدمة دي.",
                report.accessibility(), showSystem, false, false, 0));

        m.sections.add(section("٢ · مدير جهاز",
                "صلاحية إدارية: يقفل الشاشة أو يمسح بيانات الموبايل، وشيله محتاج خطوات زيادة.",
                "تمام — مفيش تطبيق مسجّل مدير جهاز.",
                report.admins(), showSystem, false, false, 0));

        addIfAny(m, section("٣ · بيقرا رسايلك (SMS)",
                "رسايل SMS فيها أكواد التحقق بتاعة البنك والحسابات — دي أخطر حاجة بعد الشاشة.",
                "",
                report.sms(), showSystem, false, false, 0));

        addIfAny(m, section("٤ · بيقرا مكالماتك",
                "بيقرا مين اتصل بمين وامتى — ده اللي تطبيقات تسجيل المكالمات بتستخدمه.",
                "",
                report.calls(), showSystem, false, false, 0));

        addIfAny(m, section("٥ · بيرسم فوق التطبيقات",
                "بيقدر يحط طبقة فوق أي تطبيق تاني — أسلوب بيتستخدم في تسجيل الشاشة وخداعك بأزرار مزيّفة.",
                "",
                report.overlay(), showSystem, false, false, 0));

        addIfAny(m, section("٦ · بيثبّت تطبيقات",
                "بيقدر ينزّل ويثبّت تطبيقات تانية من غير ما تسأله.",
                "",
                report.installers(), showSystem, false, false, 0));

        m.sections.add(section("٧ · شغالة في الخلفية دلوقتي",
                "التطبيقات اللي اتفتحت في آخر ربع ساعة ولسه شغالة بعد ما قفلتها.",
                report.usageGranted
                        ? "تمام — مفيش تطبيق اتفتح في آخر ربع ساعة."
                        : "مش قادر أشوف ده من غير إذن «إحصائيات الاستخدام» من إعدادات أندرويد.",
                report.background(), showSystem, !report.usageGranted, true, BACKGROUND_CAP));

        Section restSection = section("٨ · الباقي (كاميرا / ميكروفون / موقع)",
                "صلاحيات عادية في تطبيقات التواصل والدفع والكاميرا. موجودة هنا عشان تعرف بس، مش عشان تقلق.",
                "",
                report.low(), showSystem, false, false, REST_CAP);
        if (!showRest && !restSection.rows.isEmpty()) {
            int hidden = restSection.rows.size();
            restSection.rows.clear();
            restSection.emptyText = "فيه " + appCount(hidden)
                    + " بكاميرا/ميكروفون/موقع/جهات اتصال. فعّل «ورّيني الباقي» تحت لو عايز تشوفهم.";
        }
        m.sections.add(restSection);

        m.footer = "كل الفحص بيحصل على الموبايل نفسه. التطبيق مالوش إذن إنترنت أصلاً، فمستحيل يبعت أي حاجة.";
        return m;
    }

    private static void addIfAny(ScreenModel m, Section s) {
        if (!s.rows.isEmpty()) {
            m.sections.add(s);
        }
    }

    private static Section section(String title, String subtitle, String empty,
                                   List<Finding> findings, boolean showSystem,
                                   boolean grantButton, boolean backgroundMode, int cap) {
        Section s = new Section();
        s.title = title;
        s.subtitle = subtitle;
        s.emptyText = empty;
        s.showGrantButton = grantButton;
        int hiddenSystem = 0;
        int shown = 0;
        int extra = 0;
        for (Finding f : findings) {
            if (f.system && !showSystem) {
                hiddenSystem++;
                continue;
            }
            if (cap > 0 && shown >= cap) {
                extra++;
                continue;
            }
            s.rows.add(row(f, backgroundMode));
            shown++;
        }
        if (s.rows.isEmpty() && hiddenSystem > 0 && s.emptyText.length() > 0) {
            s.emptyText = "مفيش تطبيق من تطبيقاتك انت، بس فيه " + appCount(hiddenSystem)
                    + " من تطبيقات النظام. فعّل «ورّيني تطبيقات النظام» تحت عشان تشوفهم.";
        } else if (extra > 0) {
            s.subtitle = s.subtitle + " (وفيه " + appCount(extra) + " كمان مش ظاهرين)";
        } else if (hiddenSystem > 0) {
            s.subtitle = s.subtitle + " (وفيه " + appCount(hiddenSystem) + " من تطبيقات النظام مخفي)";
        }
        return s;
    }

    private static Row row(Finding f, boolean backgroundMode) {
        Row r = new Row();
        r.pkg = f.pkg;
        r.label = f.label;
        StringBuilder sub = new StringBuilder(f.pkg);
        if (f.system) {
            sub.append(" · تطبيق نظام");
        }
        r.subtitle = sub.toString();
        r.verdict = f.capability;
        r.severity = f.severity;
        r.reasons = backgroundMode ? f.backgroundReasons : f.reasons;
        if (r.reasons == null || r.reasons.isEmpty()) {
            r.reasons = f.reasons;
        }
        StringBuilder chips = new StringBuilder();
        for (int i = 0; i < f.permTitles.size() && i < 6; i++) {
            if (i > 0) {
                chips.append(" · ");
            }
            chips.append(f.permTitles.get(i));
        }
        r.chips = chips.toString();
        r.found = f.found;
        r.declared = f.declared;
        return r;
    }
}