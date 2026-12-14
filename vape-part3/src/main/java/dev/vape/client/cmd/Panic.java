package dev.vape.client.cmd;

import dev.vape.client.gui.ClickGuiScreen;
import dev.vape.client.module.Module;
import dev.vape.client.module.ModuleManager;
import dev.vape.client.ui.ClientSettings;
import net.minecraft.client.MinecraftClient;

/**
 * Panic: jeden klawisz (domyslnie End) albo komenda .panic - wylacza wszystkie moduly i chowa HUD.
 * Drugie nacisniecie przywraca HUD (moduly zostaja wylaczone).
 */
public final class Panic {
    private Panic() {}

    public static void run() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (ClientSettings.hudHidden) {
            ClientSettings.hudHidden = false;
            return;
        }
        boolean notes = ClientSettings.notifications, sounds = ClientSettings.toggleSounds;
        ClientSettings.notifications = false;
        ClientSettings.toggleSounds = false;
        for (Module m : ModuleManager.ALL) if (m.isEnabled()) m.setEnabled(false);
        ClientSettings.notifications = notes;
        ClientSettings.toggleSounds = sounds;
        ClientSettings.hudHidden = true;
        if (mc.currentScreen instanceof ClickGuiScreen) mc.setScreen(null);
    }
}
