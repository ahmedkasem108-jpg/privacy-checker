package com.techscope.privacycheck;

import java.util.ArrayList;
import java.util.List;

/** نتيجة فحص كاملة للجهاز. */
public final class ScanReport {
    public List<AppFacts> apps = new ArrayList<AppFacts>();
    public List<HiddenApp> hidden = new ArrayList<HiddenApp>();
    public List<Finding> ranked = new ArrayList<Finding>();
    public int installedCount;
    public boolean usageGranted;
    public long scannedAt;

    public static ScanReport build(List<AppFacts> apps, boolean usageGranted) {
        ScanReport r = new ScanReport();
        r.apps = apps;
        r.usageGranted = usageGranted;
        r.scannedAt = System.currentTimeMillis();
        r.ranked = RiskEngine.analyzeAll(apps);
        return r;
    }

    public List<Finding> tier(int tier) {
        List<Finding> out = new ArrayList<Finding>();
        for (Finding f : ranked) {
            if (f.tier == tier) {
                out.add(f);
            }
        }
        RiskEngine.sortByRisk(out);
        return out;
    }

    public List<Finding> accessibility() {
        return tier(RiskEngine.TIER_ACCESSIBILITY);
    }

    public List<Finding> admins() {
        return tier(RiskEngine.TIER_ADMIN);
    }

    public List<Finding> sms() {
        return tier(RiskEngine.TIER_SMS);
    }

    public List<Finding> calls() {
        return tier(RiskEngine.TIER_CALLS);
    }

    public List<Finding> overlay() {
        return tier(RiskEngine.TIER_OVERLAY);
    }

    public List<Finding> installers() {
        return tier(RiskEngine.TIER_INSTALL);
    }

    public List<Finding> low() {
        return tier(RiskEngine.TIER_LOW);
    }

    public List<Finding> background() {
        List<Finding> out = new ArrayList<Finding>();
        for (Finding f : ranked) {
            if (f.recentBackground) {
                out.add(f);
            }
        }
        RiskEngine.sortByRisk(out);
        return out;
    }

    /** عدد التطبيقات اللي في الدرجات المهمة (رسايل / مدير جهاز / إمكانية وصول). */
    public int countAtLeastTier(int minTier) {
        int n = 0;
        for (Finding f : ranked) {
            if (f.tier >= minTier) {
                n++;
            }
        }
        return n;
    }
}