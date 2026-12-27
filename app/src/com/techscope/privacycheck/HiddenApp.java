package com.techscope.privacycheck;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * تطبيق واحد وإيه الصلاحيات الخفية اللي معاه.
 * كود جافا عادي من غير أي حاجة من أندرويد، عشان ينفع يتجرب لوحده.
 */
public final class HiddenApp {

    public String pkg = "";
    public String label = "";
    public boolean system;

    /** صلاحيات مفعّلة فعلاً دلوقتي. */
    public final Set<String> hidden = new LinkedHashSet<String>();

    /** صلاحيات التطبيق طالبها بس مش مفعّلة. */
    public final Set<String> declaredOnly = new LinkedHashSet<String>();

    public HiddenApp() {
    }

    public HiddenApp(String pkg, String label, boolean system) {
        this.pkg = pkg;
        this.label = label;
        this.system = system;
    }

    public boolean has(String permId) {
        return hidden.contains(permId);
    }

    public boolean declaredOnly(String permId) {
        return declaredOnly.contains(permId);
    }

    public boolean anyHidden() {
        return !hidden.isEmpty();
    }
}
