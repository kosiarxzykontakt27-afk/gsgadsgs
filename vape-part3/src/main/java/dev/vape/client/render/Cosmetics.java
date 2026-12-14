package dev.vape.client.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;

/** Pamieta, ktorego gracza renderujemy w tej chwili (ustawiane w PlayerEntityRendererMixin). */
public final class Cosmetics {
    private Cosmetics() {}

    public static AbstractClientPlayerEntity current;

    public static boolean isLocal() {
        return current != null && current == MinecraftClient.getInstance().player;
    }

    /** czy dodatek ma byc narysowany na aktualnym graczu */
    public static boolean applies(boolean everyone) {
        return isLocal() || (everyone && current != null);
    }
}
