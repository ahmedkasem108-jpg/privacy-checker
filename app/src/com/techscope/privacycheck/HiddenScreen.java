package com.techscope.privacycheck;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * بيبني اللي شاشة «الصلاحيات الخفية» بتعرضه: كل صلاحية وتحت منها التطبيقات اللي واخداها.
 * من غير أي حاجة من أندرويد، عشان ينفع يتجرب لوحده.
 */
public final class HiddenScreen {

    public static final class Item {
        public HiddenCatalog.Entry perm;
        public List<HiddenApp> apps = new ArrayList<HiddenApp>();
        public int systemHidden;
        public int declaredOnly;
        public String countText = "";
        public String emptyText = "";
        public String declaredText = "";
    }

    public String summary = "";
    public String lead = "";
    public List<Item> items = new ArrayList<Item>();
    public String footer = "";
    public boolean showSystem;

    public static HiddenScreen build(List<HiddenApp> apps, boolean showSystem) {
        HiddenScreen m = new HiddenScreen();
        m.showSystem = showSystem;
        m.lead = "دي صلاحيات خطيرة بس مش بتظهر في شاشة الصلاحيات العادية، "
                + "والناس مش بتعرف إنها متاحة. تحت كل واحدة: هي إيه، وأخطر حاجة ممكن تحصل، ومين واخدها.";

        int usedPerms = 0;
        int usedApps = 0;
        List<String> usedPkgs = new ArrayList<String>();

        for (HiddenCatalog.Entry e : HiddenCatalog.all()) {
            Item it = new Item();
            it.perm = e;
            List<HiddenApp> all = new ArrayList<HiddenApp>();
            for (HiddenApp a : apps) {
                if (a.has(e.id)) {
                    all.add(a);
                }
            }
            sortApps(all);
            for (HiddenApp a : all) {
                if (a.system && !showSystem) {
                    it.systemHidden++;
                } else {
                    it.apps.add(a);
                }
                if (!usedPkgs.contains(a.pkg)) {
                    usedPkgs.add(a.pkg);
                }
            }
            if (!all.isEmpty()) {
                usedPerms++;
            }
            for (HiddenApp a : apps) {
                if (a.declaredOnly(e.id)) {
                    it.declaredOnly++;
                }
            }
            it.countText = countText(it.apps.size(), it.systemHidden);
            it.emptyText = emptyText(it.apps.size(), it.systemHidden);
            it.declaredText = it.declaredOnly > 0
                    ? "وفي " + ScreenModel.appCount(it.declaredOnly) + " بيطلبها بس مش مفعّلة عندك."
                    : "";
            m.items.add(it);
        }

        usedApps = usedPkgs.size();
        if (usedPerms == 0) {
            m.summary = "تمام — مفيش تطبيق على جهازك واخد أي واحدة من الصلاحيات دي.";
        } else {
            m.summary = "فيه " + usedPerms + " من " + HiddenCatalog.count()
                    + " صلاحيات شغالة على جهازك، ومعاها "
                    + ScreenModel.appCount(usedApps) + ".";
        }

        m.footer = "التطبيق ده مش بيغيّر أي حاجة لوحده — بيفتحلك صفحة الصلاحية في إعدادات أندرويد "
                + "وانت اللي بتقرر. مفيش نت، مفيش حساب، ومفيش أي حاجة بتتبعت لأي مكان.";
        return m;
    }

    private static String countText(int shown, int systemHidden) {
        if (shown > 0) {
            return ScreenModel.appCount(shown);
        }
        if (systemHidden > 0) {
            return ScreenModel.appCount(systemHidden) + " من النظام";
        }
        return "مفيش";
    }

    private static String emptyText(int shown, int systemHidden) {
        if (shown > 0) {
            return "";
        }
        if (systemHidden > 0) {
            return "مفيش من تطبيقاتك انت، بس فيه " + ScreenModel.appCount(systemHidden)
                    + " من تطبيقات النظام. فعّل «ورّيني تطبيقات النظام» فوق عشان تشوفهم.";
        }
        return "مفيش تطبيق واخد الصلاحية دي على جهازك — وده أحسن.";
    }

    /** تطبيقات المستخدم الأول، وبعدها تطبيقات النظام، وجوه كل مجموعة بالاسم. */
    static void sortApps(List<HiddenApp> list) {
        Collections.sort(list, new Comparator<HiddenApp>() {
            @Override
            public int compare(HiddenApp a, HiddenApp b) {
                if (a.system != b.system) {
                    return a.system ? 1 : -1;
                }
                return a.label.compareToIgnoreCase(b.label);
            }
        });
    }
}
