package dev.vape.client.ui;

/** Kolor przewodni (akcent) GUI i HUD - zmieniany w Settings. Domyslnie czerwony. Motyw "Rainbow" odblokowuje sie sekretnym kodem. */
public final class Theme {
    private Theme() {}

    public static final String[] NAMES = {"Red", "Violet", "Blue", "Pink", "Green", "Orange", "Rainbow"};
    private static final int[] ACCENT = {0xFFE5253B, 0xFF6A45E0, 0xFF3B82F6, 0xFFD946A8, 0xFF22C55E, 0xFFF97316, 0xFFE879F9};
    private static final int[] SOFT = {0xFFFF6B7A, 0xFF8F66E8, 0xFF7DB2FF, 0xFFF27BCB, 0xFF6EE7A0, 0xFFFDBA74, 0xFFF5D0FE};
    private static final int[] GLOW = {0xC4101F, 0x5B2EE6, 0x2563EB, 0xBE185D, 0x16A34A, 0xEA580C, 0x9333EA};
    public static final int RAINBOW = 6;

    public static int index = 0; // 0 = Red (domyslny)
    public static boolean rainbowUnlocked = false;

    /** ile motywow jest dostepnych (Rainbow dopiero po odblokowaniu) */
    public static int count() { return rainbowUnlocked ? NAMES.length : NAMES.length - 1; }

    private static int rainbow(float saturation, float value, float shift) {
        float hue = ((System.currentTimeMillis() % 6000L) / 6000f + shift) % 1f;
        return 0xFF000000 | (java.awt.Color.HSBtoRGB(hue, saturation, value) & 0xFFFFFF);
    }

    public static int accent() { return index == RAINBOW ? rainbow(0.62f, 0.95f, 0f) : ACCENT[index]; }
    public static int soft() { return index == RAINBOW ? rainbow(0.38f, 1.0f, 0.05f) : SOFT[index]; }
    public static int glow() { return index == RAINBOW ? (rainbow(0.85f, 0.85f, 0f) & 0xFFFFFF) : GLOW[index]; }
    public static int accentAt(int i) { return ACCENT[i]; }

    public static void set(int i) {
        i = Math.max(0, Math.min(NAMES.length - 1, i));
        if (i == RAINBOW && !rainbowUnlocked) i = 0;
        index = i;
    }
}
