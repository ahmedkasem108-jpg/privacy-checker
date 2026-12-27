package com.techscope.privacycheck;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * التصنيف بالصلاحية نفسها مش بعدد الصلاحيات.
 * الترتيب: إمكانية الوصول (6) ← مدير جهاز (5) ← رسايل SMS (4) ← سجل المكالمات (3)
 *          ← رسم فوق التطبيقات (2) ← تثبيت تطبيقات (1) ← الباقي زي الكاميرا والميكروفون والموقع (0).
 */
public final class RiskEngine {

    public static final int TIER_LOW = 0;
    public static final int TIER_INSTALL = 1;
    public static final int TIER_OVERLAY = 2;
    public static final int TIER_CALLS = 3;
    public static final int TIER_SMS = 4;
    public static final int TIER_ADMIN = 5;
    public static final int TIER_ACCESSIBILITY = 6;

    public static final int W_ACCESSIBILITY = 100;
    public static final int W_DEVICE_OWNER = 90;
    public static final int W_DEVICE_ADMIN = 80;
    public static final int W_BACKGROUND = 25;
    public static final int PERM_CAP = 90;

    public static final int SEV_LOW = 0;
    public static final int SEV_MEDIUM = 1;
    public static final int SEV_HIGH = 2;
    public static final int SEV_CRITICAL = 3;

    private RiskEngine() {
    }

    /** أعلى درجة موجودة في التطبيق. */
    public static int tier(AppFacts f) {
        if (f.accessibility) {
            return TIER_ACCESSIBILITY;
        }
        if (f.deviceAdmin || f.deviceOwner) {
            return TIER_ADMIN;
        }
        int best = TIER_LOW;
        for (String p : f.permissions) {
            best = Math.max(best, PermCatalog.tier(p));
        }
        return best;
    }

    /** اسم القدرة بالبلدي — ده اللي بيظهر جنب اسم التطبيق. */
    public static String capability(AppFacts f) {
        switch (tier(f)) {
            case TIER_ACCESSIBILITY:
                return "إمكانية الوصول مفعّلة";
            case TIER_ADMIN:
                return f.deviceOwner ? "مالك الجهاز" : "مدير جهاز مسجّل";
            case TIER_SMS:
                return "صلاحية رسائل SMS";
            case TIER_CALLS:
                return "صلاحية سجل المكالمات";
            case TIER_OVERLAY:
                return "صلاحية الرسم فوق التطبيقات";
            case TIER_INSTALL:
                return "صلاحية تثبيت تطبيقات";
            default:
                return "صلاحيات عادية";
        }
    }

    public static int severityForTier(int tier) {
        if (tier >= TIER_CALLS) {
            return SEV_CRITICAL;
        }
        if (tier == TIER_OVERLAY) {
            return SEV_HIGH;
        }
        if (tier == TIER_INSTALL) {
            return SEV_MEDIUM;
        }
        return SEV_LOW;
    }

    /** وزن داخلي للترتيب جوه نفس الدرجة. */
    public static int score(AppFacts f) {
        int s = 0;
        if (f.accessibility) {
            s += W_ACCESSIBILITY;
        }
        if (f.deviceOwner) {
            s += W_DEVICE_OWNER;
        }
        if (f.deviceAdmin) {
            s += W_DEVICE_ADMIN;
        }
        if (f.recentBackground) {
            s += W_BACKGROUND;
        }
        int perm = 0;
        for (String p : f.permissions) {
            PermCatalog.Info info = PermCatalog.get(p);
            if (info != null) {
                perm += info.weight;
            }
        }
        s += Math.min(perm, PERM_CAP);
        return s;
    }

    /** صياغة بالبلدي لعدد الدقايق. */
    public static String minutesPhrase(int minutes) {
        if (minutes <= 0) {
            return "دلوقتي";
        }
        if (minutes == 1) {
            return "قبل دقيقة";
        }
        if (minutes == 2) {
            return "قبل دقيقتين";
        }
        if (minutes <= 10) {
            return "قبل " + minutes + " دقايق";
        }
        return "قبل " + minutes + " دقيقة";
    }

    public static List<PermCatalog.Info> sortedPerms(AppFacts f) {
        List<PermCatalog.Info> list = new ArrayList<PermCatalog.Info>();
        for (String p : f.permissions) {
            PermCatalog.Info info = PermCatalog.get(p);
            if (info != null) {
                list.add(info);
            }
        }
        Collections.sort(list, new Comparator<PermCatalog.Info>() {
            @Override
            public int compare(PermCatalog.Info a, PermCatalog.Info b) {
                int ta = PermCatalog.tier(a.perm);
                int tb = PermCatalog.tier(b.perm);
                if (ta != tb) {
                    return tb - ta;
                }
                return b.weight - a.weight;
            }
        });
        return list;
    }

    /** ليه التطبيق ده مهم — بجمل مفهومة، من غير كلمة «خطير» لوحدها. */
    public static List<String> capabilityReasons(AppFacts f, int limit) {
        List<String> out = new ArrayList<String>();
        if (f.accessibility) {
            out.add("بيقرا كل اللي على الشاشة — رسايل، باسوردات، أرقام كروت — ويقدر يدوس مكانك بدالك.");
        }
        if (f.deviceOwner) {
            out.add("مالك الجهاز: مينفعش تشيله غير بإعادة ضبط المصنع.");
        } else if (f.deviceAdmin) {
            out.add("مدير جهاز: شيله محتاج تلغي تسجيله من «تطبيقات إدارة الجهاز» في إعدادات الأمان الأول.");
        }
        List<String> lowTitles = new ArrayList<String>();
        for (PermCatalog.Info p : sortedPerms(f)) {
            int t = PermCatalog.tier(p.perm);
            if (t >= 1) {
                if (out.size() < limit) {
                    out.add(p.title + ": " + p.why);
                }
            } else if (p.notable) {
                lowTitles.add(p.title);
            }
        }
        if (!lowTitles.isEmpty() && out.size() < limit) {
            out.add("صلاحيات عادية: " + join(lowTitles)
                    + " — دي طبيعية في تطبيقات التواصل والدفع والكاميرا.");
        }
        return limit(out, limit);
    }

    /** ليه ظاهر في قسم «شغالة في الخلفية». */
    public static List<String> backgroundReasons(AppFacts f, int limit) {
        List<String> out = new ArrayList<String>();
        out.add("اتفتح " + minutesPhrase(f.minutesSinceUse)
                + " وقفل — يعني غالبًا لسه شغال في الخلفية بعد ما قفلته.");
        if (tier(f) > TIER_LOW) {
            for (String r : capabilityReasons(f, 1)) {
                out.add("ومعاه كمان: " + r);
            }
        }
        return limit(out, limit);
    }

    public static Finding analyze(AppFacts f) {
        Finding r = new Finding();
        r.pkg = f.pkg;
        r.label = f.label;
        r.system = f.system;
        r.accessibility = f.accessibility;
        r.deviceAdmin = f.deviceAdmin || f.deviceOwner;
        r.recentBackground = f.recentBackground;
        r.minutesSinceUse = f.minutesSinceUse;
        r.score = score(f);
        r.tier = tier(f);
        r.capability = capability(f);
        r.severity = severityForTier(r.tier);
        r.verdict = r.capability;
        for (PermCatalog.Info p : sortedPerms(f)) {
            if (!p.notable) {
                continue;
            }
            r.permTitles.add(p.title);
            r.permReasons.add(p.title + ": " + p.why);
            if (r.chips.size() < 6) {
                r.chips.add(p.title);
            }
        }
        r.reasons = capabilityReasons(f, 3);
        r.found = foundLine(f);
        r.declared = declaredLine(f);
        return r;
    }

    /** أسماء الصلاحيات اللي اتلقطت فعلًا — عشان الكلام يبقى محدد مش تخمين. */
    public static String foundLine(AppFacts f) {
        List<String> parts = new ArrayList<String>();
        if (f.accessibility) {
            parts.add("إمكانية الوصول (Accessibility Service)");
        }
        if (f.deviceOwner) {
            parts.add("مالك الجهاز (Device owner)");
        } else if (f.deviceAdmin) {
            parts.add("مدير جهاز (Device admin)");
        }
        for (PermCatalog.Info p : sortedPerms(f)) {
            if (p.notable) {
                parts.add(p.title + " (" + shortName(p.perm) + ")");
            }
        }
        if (parts.isEmpty()) {
            return "";
        }
        return "اللي لقيناه: " + join(parts);
    }

    /** صلاحيات التطبيق طالبها في الـmanifest بس مش ممنوحة — بنقولها صريحة. */
    public static String declaredLine(AppFacts f) {
        if (f.declaredNotGranted.isEmpty()) {
            return "";
        }
        List<String> parts = new ArrayList<String>();
        for (String p : f.declaredNotGranted) {
            PermCatalog.Info info = PermCatalog.get(p);
            parts.add(info == null ? shortName(p) : info.title + " (" + shortName(p) + ")");
        }
        return "وبيطلب كمان: " + join(parts) + " — بس مش مفعّلة عندك.";
    }

    private static String shortName(String perm) {
        if (perm == null) {
            return "";
        }
        int i = perm.lastIndexOf('.');
        return i >= 0 ? perm.substring(i + 1) : perm;
    }

    public static List<Finding> analyzeAll(List<AppFacts> apps) {
        List<Finding> out = new ArrayList<Finding>();
        for (AppFacts f : apps) {
            Finding r = analyze(f);
            if (r.tier > TIER_LOW || !r.permTitles.isEmpty() || r.recentBackground) {
                out.add(r);
            }
        }
        sortByRisk(out);
        return out;
    }

    /** الترتيب: الدرجة، وبعدها الوزن، وبعدها تطبيقات المستخدم قبل النظام. */
    public static void sortByRisk(List<Finding> list) {
        Collections.sort(list, new Comparator<Finding>() {
            @Override
            public int compare(Finding a, Finding b) {
                if (b.tier != a.tier) {
                    return b.tier - a.tier;
                }
                if (b.score != a.score) {
                    return b.score - a.score;
                }
                if (a.system != b.system) {
                    return a.system ? 1 : -1;
                }
                return a.label.compareToIgnoreCase(b.label);
            }
        });
    }

    private static List<String> limit(List<String> in, int max) {
        if (in.size() <= max) {
            return in;
        }
        return new ArrayList<String>(in.subList(0, max));
    }

    private static String join(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                sb.append("، ");
            }
            sb.append(items.get(i));
        }
        return sb.toString();
    }
}