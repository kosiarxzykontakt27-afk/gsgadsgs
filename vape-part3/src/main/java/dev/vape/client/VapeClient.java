package dev.vape.client;

import dev.vape.client.gui.ClickGuiScreen;
import dev.vape.client.ui.ClientSettings;
import dev.vape.client.ui.HudRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import dev.vape.client.module.Module;
import dev.vape.client.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class VapeClient implements ClientModInitializer {
    public static final long SESSION_START = System.currentTimeMillis();
    private static boolean guiKeyDown;
    private static boolean panicKeyDown;

    @Override
    public void onInitializeClient() {
        dev.vape.client.module.Config.load();

        // HUD klienta (watermark, info, ArrayList, keystrokes, powiadomienia)
        HudRenderCallback.EVENT.register((drawContext, tickCounter) ->
                HudRenderer.render(drawContext, net.minecraft.client.MinecraftClient.getInstance()));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // klawisz otwierania GUI (zmieniany w Settings)
            boolean guiDown = InputUtil.isKeyPressed(client.getWindow().getHandle(), ClientSettings.guiKey);
            if (guiDown && !guiKeyDown && client.currentScreen == null) {
                client.setScreen(new ClickGuiScreen());
            }
            guiKeyDown = guiDown;

            // klawisz Panic (End): wylacza wszystko i chowa HUD
            boolean panicDown = InputUtil.isKeyPressed(client.getWindow().getHandle(), org.lwjgl.glfw.GLFW.GLFW_KEY_END);
            if (panicDown && !panicKeyDown) dev.vape.client.cmd.Panic.run();
            panicKeyDown = panicDown;


            // po wyjsciu ze swiata wylaczamy Air Stuck
            if (client.player == null) {
                ModuleManager.AIR_STUCK.setEnabled(false);
                ModuleManager.FREE_CAM.setEnabled(false);
                ModuleManager.NO_PUSH.setEnabled(false);
                return;
            }

            dev.vape.client.module.FreeCam.tick(client);
            if (ModuleManager.FLY.isEnabled()) dev.vape.client.module.Fly.tick(client);
            if (ModuleManager.FAST_PLACE.isEnabled()) dev.vape.client.module.FastPlace.tick(client);
            if (ModuleManager.AUTO_TRAP.isEnabled()) dev.vape.client.module.AutoTrap.tick(client);
            if (ModuleManager.SURROUND.isEnabled()) dev.vape.client.module.Surround.tick(client);
            if (ModuleManager.AUTO_TOTEM.isEnabled()) dev.vape.client.module.AutoTotem.tick(client);
            if (ModuleManager.SCAFFOLD.isEnabled()) dev.vape.client.module.Scaffold.tick(client);
            if (ModuleManager.TRAILS.isEnabled()) dev.vape.client.module.Trails.tick(client);
            dev.vape.client.cmd.Party.tick(client);
            // tick modulow (Aura, Spider, NoClip itd.)
            for (Module m : ModuleManager.ALL) {
                if (m.isEnabled()) m.onTick(client);
            }
            if (ModuleManager.SPEED.isEnabled()) dev.vape.client.module.Speed.tick(client);
            if (ModuleManager.STEP.isEnabled()) dev.vape.client.module.Step.tick(client);
            if (ModuleManager.AUTO_RESPAWN.isEnabled()) dev.vape.client.module.AutoRespawn.tick(client);
            if (ModuleManager.AUTO_SPRINT.isEnabled()) dev.vape.client.module.AutoSprint.tick(client);

            // bindy modulow: klik klawisza przelacza modul (tylko gdy nie ma otwartego ekranu)
            long window = client.getWindow().getHandle();
            for (Module m : ModuleManager.ALL) {
                if (m.key <= 0) continue;
                boolean down = InputUtil.isKeyPressed(window, m.key);
                if (down && !m.keyDown && client.currentScreen == null) {
                    m.toggle();
                }
                m.keyDown = down;
            }
        });
    }
}
