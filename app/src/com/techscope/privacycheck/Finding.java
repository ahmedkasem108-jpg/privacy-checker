package com.techscope.privacycheck;

import java.util.ArrayList;
import java.util.List;

/** نتيجة تحليل تطبيق واحد: درجة الخطورة + ليه. */
public final class Finding {
    public String pkg = "";
    public String label = "";
    public boolean system;
    public int score;
    public int severity;            // 0 منخفض .. 3 عالي جدًا
    public int tier;                // 6 إمكانية وصول .. 0 الباقي
    public String capability = "";  // اسم القدرة بالبلدي: بيقرا الشاشة / مدير جهاز ...
    public String verdict = "";
    public boolean accessibility;
    public boolean deviceAdmin;
    public boolean recentBackground;
    public int minutesSinceUse = -1;
    public List<String> permTitles = new ArrayList<String>();
    public List<String> chips = new ArrayList<String>();
    public List<String> reasons = new ArrayList<String>();
    public List<String> permReasons = new ArrayList<String>();
    /** «اللي لقيناه»: أسماء الصلاحيات الحقيقية اللي اتلقطت، بالعربي والكود. */
    public String found = "";
    /** صلاحيات طالبها بس مش مفعّلة. */
    public String declared = "";
    public List<String> backgroundReasons = new ArrayList<String>();
}