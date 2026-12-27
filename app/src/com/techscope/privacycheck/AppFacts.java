package com.techscope.privacycheck;

import java.util.ArrayList;
import java.util.List;

/** كل اللي عرفناه عن تطبيق واحد وقت الفحص. */
public final class AppFacts {
    public String pkg = "";
    public String label = "";
    public boolean system;
    public boolean enabled = true;
    public boolean accessibility;
    public boolean deviceAdmin;
    public boolean deviceOwner;
    public boolean recentBackground;
    public int minutesSinceUse = -1;
    public List<String> permissions = new ArrayList<String>();
    /** صلاحيات التطبيق طالبها في الـmanifest بس مش ممنوحة له فعلاً. */
    public List<String> declaredNotGranted = new ArrayList<String>();

    public AppFacts() {
    }

    public AppFacts(String pkg, String label) {
        this.pkg = pkg;
        this.label = label;
    }
}