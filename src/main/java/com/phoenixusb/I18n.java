package com.phoenixusb;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Minimal English / Arabic translations. Index 0 = English, 1 = Arabic. */
public final class I18n {
    private static int lang = "ar".equals(Locale.getDefault().getLanguage()) ? 1 : 0;
    private static final Map<String, String[]> M = new HashMap<>();

    private static void p(String key, String en, String ar) {
        M.put(key, new String[]{en, ar});
    }

    static {
        p("app.subtitle", "Multi-boot & single-ISO USB creator", "منشئ فلاشات الإقلاع: عدة ISO أو ISO واحد");
        p("lang", "Language:", "اللغة:");
        p("sec.device", "Device", "الجهاز");
        p("btn.refresh", "Refresh", "تحديث");
        p("sec.mode", "Mode", "الوضع");
        p("mode.multi", "Multiple ISOs (Ventoy)", "عدة ISO (Ventoy)");
        p("mode.single.win", "Single ISO (Rufus)", "ISO واحد (Rufus)");
        p("mode.single.dd", "Single ISO (direct write)", "ISO واحد (كتابة مباشرة)");
        p("opt.installed", "Ventoy is already installed (copy only, no format)", "فينتوي مثبّت مسبقًا (نسخ فقط بدون تهيئة)");
        p("opt.secure", "Secure Boot support", "دعم Secure Boot");
        p("opt.gpt", "GPT partition style", "نمط أقسام GPT");
        p("sec.iso", "ISO files", "ملفات ISO");
        p("btn.add", "Add ISO…", "إضافة ISO…");
        p("btn.remove", "Remove selected", "حذف المحدد");
        p("sec.bg", "Boot menu background", "خلفية قائمة الإقلاع");
        p("bg.image", "Image:", "الصورة:");
        p("bg.res", "Resolution:", "الدقة:");
        p("btn.browse", "Browse…", "استعراض…");
        p("opt.applyBg", "Apply this background when writing", "تطبيق هذه الخلفية عند الكتابة");
        p("btn.applyBgOnly", "Apply background only", "تطبيق الخلفية فقط");
        p("btn.resetBg", "Restore default", "استعادة الافتراضي");
        p("sec.tools", "Tools", "الأدوات");
        p("tools.ventoy", "Ventoy folder:", "مجلد Ventoy:");
        p("tools.rufus", "Rufus (.exe):", "ملف Rufus:");
        p("btn.start", "Start", "ابدأ");
        p("st.ready", "Ready", "جاهز");
        p("st.scanning", "Scanning drives…", "جارٍ البحث عن الأقراص…");
        p("st.installing", "Installing Ventoy…", "جارٍ تثبيت Ventoy…");
        p("st.mount", "Looking for the Ventoy partition…", "جارٍ البحث عن قسم Ventoy…");
        p("st.copying", "Copying", "نسخ");
        p("st.theme", "Applying boot menu background…", "جارٍ تطبيق خلفية قائمة الإقلاع…");
        p("st.resetTheme", "Restoring default boot menu…", "جارٍ استعادة القائمة الافتراضية…");
        p("st.sync", "Flushing data to the drive…", "جارٍ حفظ البيانات على الفلاشة…");
        p("st.writing", "Writing image (you may be asked for a password)…", "جارٍ كتابة الصورة (قد تُطلب كلمة المرور)…");
        p("st.rufusOpened", "Rufus opened, finish the steps in its window", "تم فتح Rufus، أكمل الخطوات من نافذته");
        p("st.done", "Done", "تم");
        p("st.failed", "Failed", "فشلت العملية");
        p("msg.done", "Finished successfully.", "انتهت العملية بنجاح.");
        p("msg.noDrive", "No removable drive found. Plug one in and press Refresh.", "لم أجد فلاشة. وصّل واحدة ثم اضغط تحديث.");
        p("msg.noIso", "Add at least one ISO file first.", "أضف ملف ISO واحدًا على الأقل أولًا.");
        p("msg.oneIso", "Single ISO mode needs exactly one ISO file.", "وضع ISO الواحد يحتاج ملف ISO واحدًا فقط.");
        p("msg.noBg", "Choose a background image first.", "اختر صورة الخلفية أولًا.");
        p("warn.wipe", "ALL data on this device will be erased:\n%s\n\nContinue?", "ستُمسح كل البيانات على هذا الجهاز:\n%s\n\nهل تريد المتابعة؟");
        p("warn.confirm2", "Last check: is this really the right device?\n%s", "تأكيد أخير: هل هذا هو الجهاز الصحيح فعلًا؟\n%s");
        p("err.macInstall", "Ventoy cannot be installed from macOS. Install it from Windows or Linux, then tick \"already installed\" to copy ISOs here.",
                "لا يمكن تثبيت Ventoy من ماك. ثبّته من ويندوز أو لينكس، ثم فعّل خيار \"مثبّت مسبقًا\" لنسخ الـ ISO هنا.");
        p("err.noVentoy", "Ventoy was not found. Download it from github.com/ventoy/Ventoy/releases, extract it, and set the Ventoy folder under Tools.",
                "لم أجد Ventoy. حمّله من github.com/ventoy/Ventoy/releases وفك ضغطه، ثم حدد مجلده في قسم الأدوات.");
        p("err.ventoyFailed", "Ventoy installation failed", "فشل تثبيت Ventoy");
        p("err.noMount", "Could not find the Ventoy partition on the drive.", "لم أجد قسم Ventoy على الفلاشة.");
        p("err.noRufus", "Rufus was not found. Download rufus.exe from rufus.ie and set its path under Tools.",
                "لم أجد Rufus. حمّل rufus.exe من rufus.ie وحدد مساره في قسم الأدوات.");
        p("err.badImage", "Could not read this image. Use PNG, JPG, GIF or BMP.", "تعذر قراءة الصورة. استعمل PNG أو JPG أو GIF أو BMP.");
        p("err.badRes", "Resolution must look like 1920x1080.", "الدقة يجب أن تكون بصيغة 1920x1080.");
        p("err.space", "Not enough free space on the drive for these ISO files.", "لا توجد مساحة كافية على الفلاشة لهذه الملفات.");
        p("err.noPolkit", "pkexec (polkit) was not found. Install polkit, or run the app as root.", "لم أجد pkexec (polkit). ثبّت polkit أو شغّل التطبيق كمسؤول root.");
        p("err.noUdisks", "udisksctl was not found. Install udisks2, or mount the Ventoy partition manually and retry.",
                "لم أجد udisksctl. ثبّت udisks2 أو وصّل قسم Ventoy يدويًا ثم أعد المحاولة.");
        p("err.writeFailed", "Writing the image failed", "فشلت كتابة الصورة");
    }

    private I18n() {
    }

    public static String t(String key) {
        String[] v = M.get(key);
        return v == null ? key : v[lang];
    }

    public static String f(String key, Object... args) {
        return String.format(t(key), args);
    }

    public static void set(int index) {
        lang = index == 1 ? 1 : 0;
    }

    public static int get() {
        return lang;
    }

    public static boolean rtl() {
        return lang == 1;
    }
}
