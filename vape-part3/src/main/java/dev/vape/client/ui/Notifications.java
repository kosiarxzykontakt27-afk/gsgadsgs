package dev.vape.client.ui;

import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

/** Male powiadomienia w rogu ekranu przy wlaczaniu/wylaczaniu modulow. */
public final class Notifications {
    private Notifications() {}

    public static final class Note {
        public final String module;
        public final boolean enabled;
        public final long time;
        public final String sub; // wlasny podpis (null = Enabled/Disabled)
        Note(String module, boolean enabled, String sub) {
            this.module = module;
            this.enabled = enabled;
            this.sub = sub;
            this.time = System.currentTimeMillis();
        }
    }

    public static final List<Note> LIST = new ArrayList<>();

    public static void push(String module, boolean enabled) {
        if (!ClientSettings.notifications) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == null) return;
        LIST.add(new Note(module, enabled, null));
        while (LIST.size() > 5) LIST.remove(0);
    }

    /** powiadomienie z wlasnym tekstem (np. easter eggi) - pokazuje sie zawsze */
    public static void pushText(String title, String subtitle) {
        LIST.add(new Note(title, true, subtitle));
        while (LIST.size() > 5) LIST.remove(0);
    }
}
