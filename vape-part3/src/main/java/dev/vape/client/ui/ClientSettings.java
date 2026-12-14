package dev.vape.client.ui;

import org.lwjgl.glfw.GLFW;

/** Ustawienia calego klienta (zapisywane w configu). */
public final class ClientSettings {
    private ClientSettings() {}

    public static boolean notifications = true;
    public static boolean toggleSounds = true;   // dzwiek przy wlaczaniu/wylaczaniu modulow
    public static boolean hudHidden = false;     // panic: ukrywa caly HUD (nie jest zapisywane)
    public static float hudScale = 1.0f; // rozmiar HUD (0.7 - 1.5)
    public static int guiKey = GLFW.GLFW_KEY_RIGHT_SHIFT;
}
