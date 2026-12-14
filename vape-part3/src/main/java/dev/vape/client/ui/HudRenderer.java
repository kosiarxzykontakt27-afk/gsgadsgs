package dev.vape.client.ui;

import dev.vape.client.module.Category;
import dev.vape.client.module.Friends;
import dev.vape.client.module.Targets;
import dev.vape.client.module.Module;
import dev.vape.client.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.EntityHitResult;
import java.util.Collection;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.GameOptions;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/**
 * HUD klienta w stylu jasnego, fioletowego "szkla":
 *  - jedna karta ze statystykami w lewym gornym rogu (nazwa + FPS, Ping, CPS, XYZ, zegar),
 *  - ArrayList wlaczonych modulow po prawej,
 *  - Keystrokes w lewym dolnym rogu,
 *  - powiadomienia w prawym dolnym rogu.
 * Calosc mozna skalowac (Settings -> HUD size). Wywolywane z HudRenderCallback (VapeClient).
 */
public final class HudRenderer {
    private HudRenderer() {}

    private static final int TEXT = 0xFFFFFFFF;
    private static final int MUTED = 0xFFF7CCD4;

    // ---- CPS
    private static final List<Long> LEFT_CLICKS = new ArrayList<>();
    private static final List<Long> RIGHT_CLICKS = new ArrayList<>();
    private static boolean lastLeft, lastRight;

    // ------------------------------------------------------------------ rysowanie "szkla"

    private static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int al = (int) (((a >>> 24) & 255) * (1 - t) + ((b >>> 24) & 255) * t);
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (al << 24) | (r << 16) | (g << 8) | bl;
    }

    private static int opaque(int c) { return 0xFF000000 | (c & 0xFFFFFF); }

    /** zaokraglony prostokat bez nakladania warstw: obwodka 1px + wypelnienie z gradientem (z alfa) */
    private static void rrectGlass(DrawContext c, int x, int y, int w, int h, int r, int topArgb, int botArgb, int borderArgb) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int row = 0; row < h; row++) {
            int inset = 0;
            if (row < r) inset = r - (int) Math.round(Math.sqrt(r * r - Math.pow(r - row - 0.5, 2)));
            else if (row >= h - r) inset = r - (int) Math.round(Math.sqrt(r * r - Math.pow(row - (h - r) + 0.5, 2)));
            int x0 = x + inset, x1 = x + w - inset;
            if (row == 0 || row == h - 1) {
                c.fill(x0, y + row, x1, y + row + 1, borderArgb);
            } else {
                c.fill(x0, y + row, x0 + 1, y + row + 1, borderArgb);
                c.fill(x1 - 1, y + row, x1, y + row + 1, borderArgb);
                c.fill(x0 + 1, y + row, x1 - 1, y + row + 1, lerp(topArgb, botArgb, row / (float) (h - 1)));
            }
        }
    }

    /** jasne, bardziej przezroczyste szklo: slaba poswiata, delikatna ramka, odblask na gorze */
    private static void glass(DrawContext c, int x, int y, int w, int h, int r, float strength) {
        for (int g = 2; g >= 1; g--) { // bardzo slaba poswiata
            int a = Math.max(2, Math.round(5 * strength / g));
            int col = (a << 24) | Theme.glow();
            rrectGlass(c, x - g, y - g, w + g * 2, h + g * 2, r + g, col, col, col);
        }
        int tint = lerp(opaque(Theme.accent()), 0xFFFFFFFF, 0.38f);
        int top = (0x46 << 24) | (tint & 0xFFFFFF);            // gorna czesc bardzo przezroczysta i jasna
        int bot = (0x7A << 24) | 0x421019;                     // dolna: ciemniejsza dla kontrastu tekstu
        int border = (0x58 << 24) | (Theme.soft() & 0xFFFFFF); // delikatna ramka
        rrectGlass(c, x, y, w, h, r, top, bot, border);
        c.fill(x + r, y + 1, x + w - r, y + 2, 0x3CFFFFFF);    // subtelny odblask
    }

    // ------------------------------------------------------------------ glowna metoda

    public static void render(DrawContext ctx, MinecraftClient mc) {
        if (mc.player == null || mc.options.hudHidden) return;
        TextRenderer tr = mc.textRenderer;
        long now = System.currentTimeMillis();
        pollClicks(mc, now);

        float sc = ClientSettings.hudScale;
        ctx.getMatrices().push();
        ctx.getMatrices().scale(sc, sc, 1f);
        int sw = (int) (ctx.getScaledWindowWidth() / sc);
        int sh = (int) (ctx.getScaledWindowHeight() / sc);

        int cardBottom = drawStatCard(ctx, tr, mc, now);
        if (ModuleManager.EFFECTS_HUD.isEnabled()) drawEffects(ctx, tr, mc, cardBottom + 5);
        if (ModuleManager.RADAR.isEnabled()) drawRadar(ctx, mc, sh);
        if (ModuleManager.ARMOR_HUD.isEnabled()) drawArmor(ctx, tr, mc, sw, sh);
        if (ModuleManager.TARGET_HUD.isEnabled()) drawTarget(ctx, tr, mc, sw, sh, now);
        drawArrayList(ctx, tr, sw);
        drawKeystrokes(ctx, tr, mc, sh);
        drawNotifications(ctx, tr, sw, sh, now);

        ctx.getMatrices().pop();
    }

    // ------------------------------------------------------------------ karta statystyk

    private static int drawStatCard(DrawContext ctx, TextRenderer tr, MinecraftClient mc, long now) {
        List<String[]> rows = new ArrayList<>();
        if (ModuleManager.FPS_HUD.isEnabled()) rows.add(new String[]{"FPS", String.valueOf(mc.getCurrentFps())});
        if (ModuleManager.PING_HUD.isEnabled()) rows.add(new String[]{"Ping", ping(mc) + " ms"});
        if (ModuleManager.CPS_HUD.isEnabled()) rows.add(new String[]{"CPS", cps(LEFT_CLICKS, now) + " | " + cps(RIGHT_CLICKS, now)});
        if (ModuleManager.COORDS_HUD.isEnabled()) {
            rows.add(new String[]{"XYZ", (int) Math.floor(mc.player.getX()) + " " + (int) Math.floor(mc.player.getY())
                    + " " + (int) Math.floor(mc.player.getZ())});
        }
        if (ModuleManager.CLOCK_HUD.isEnabled()) {
            rows.add(new String[]{"Time", LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))});
        }

        boolean header = ModuleManager.WATERMARK.isEnabled();
        if (!header && rows.isEmpty()) return 5;
        String name = ModuleManager.WATERMARK.text.value;

        int labelW = 0, valueW = 0;
        for (String[] r : rows) {
            labelW = Math.max(labelW, tr.getWidth(r[0]));
            valueW = Math.max(valueW, tr.getWidth(r[1]));
        }
        int innerW = rows.isEmpty() ? 0 : labelW + 12 + valueW;
        if (header) innerW = Math.max(innerW, tr.getWidth(name) + 8);
        int w = innerW + 16;
        int headerH = header ? 16 : 0;
        int h = (header ? headerH + (rows.isEmpty() ? 2 : 3) : 5) + rows.size() * 11 + (rows.isEmpty() ? 0 : 3);

        int x = 5, y = 5;
        glass(ctx, x, y, w, h, 6, 1.0f);

        int cy = y + 4;
        if (header) {
            ctx.fill(x + 6, y + 4, x + 8, y + 12, opaque(Theme.soft()));
            ctx.drawText(tr, name, x + 12, y + 4, TEXT, true);
            if (!rows.isEmpty()) ctx.fill(x + 6, y + headerH, x + w - 6, y + headerH + 1, 0x30FFFFFF);
            cy = y + headerH + 3;
        }
        for (String[] r : rows) {
            ctx.drawText(tr, r[0], x + 8, cy, MUTED, true);
            ctx.drawText(tr, r[1], x + w - 8 - tr.getWidth(r[1]), cy, TEXT, true);
            cy += 11;
        }
        return y + h;
    }

    // ------------------------------------------------------------------ ArrayList

    private static void drawArrayList(DrawContext ctx, TextRenderer tr, int sw) {
        if (!ModuleManager.ARRAY_LIST.isEnabled()) return;
        List<Module> active = new ArrayList<>();
        for (Module m : ModuleManager.ALL) {
            if (m.isEnabled() && !m.soon && m.category != Category.HUD) active.add(m);
        }
        active.sort(Comparator.comparingInt((Module m) -> tr.getWidth(m.name)).reversed());

        int ay = 5;
        for (int i = 0; i < active.size(); i++) {
            Module m = active.get(i);
            int w = tr.getWidth(m.name) + 12;
            int x = sw - 5 - w;
            int col = lerp(Theme.soft(), Theme.accent(), active.size() <= 1 ? 0f : i / (float) (active.size() - 1));
            int textCol = lerp(opaque(col), 0xFFFFFFFF, 0.6f); // jasniejszy tekst = lepsza czytelnosc
            rrectGlass(ctx, x, ay, w, 13, 3,
                    (0x40 << 24) | (lerp(opaque(Theme.accent()), 0xFFFFFFFF, 0.38f) & 0xFFFFFF),
                    (0x70 << 24) | 0x421019, (0x30 << 24) | (Theme.soft() & 0xFFFFFF));
            ctx.fill(x + w - 2, ay + 2, x + w, ay + 11, opaque(col));
            ctx.drawText(tr, m.name, x + 5, ay + 3, textCol, true);
            ay += 15;
        }
    }

    // ------------------------------------------------------------------ Keystrokes

    private static void key(DrawContext ctx, TextRenderer tr, String label, int x, int y, int w, int h, boolean down) {
        if (down) {
            rrectGlass(ctx, x, y, w, h, 4,
                    (0xB8 << 24) | (Theme.soft() & 0xFFFFFF), (0xD0 << 24) | (Theme.accent() & 0xFFFFFF),
                    (0xE0 << 24) | 0xFFE6EA);
            ctx.fill(x + 3, y + 1, x + w - 3, y + 2, 0x66FFFFFF);
        } else {
            glass(ctx, x, y, w, h, 4, 0.5f);
        }
        ctx.drawText(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - 8) / 2, TEXT, true);
    }

    private static void drawKeystrokes(DrawContext ctx, TextRenderer tr, MinecraftClient mc, int sh) {
        if (!ModuleManager.KEYSTROKES.isEnabled()) return;
        GameOptions o = mc.options;
        int kx = 6, ky = sh - 68;
        key(ctx, tr, "W", kx + 21, ky, 19, 19, o.forwardKey.isPressed());
        key(ctx, tr, "A", kx, ky + 21, 19, 19, o.leftKey.isPressed());
        key(ctx, tr, "S", kx + 21, ky + 21, 19, 19, o.backKey.isPressed());
        key(ctx, tr, "D", kx + 42, ky + 21, 19, 19, o.rightKey.isPressed());
        key(ctx, tr, "LMB", kx, ky + 42, 30, 19, lastLeft);
        key(ctx, tr, "RMB", kx + 31, ky + 42, 30, 19, lastRight);
    }

    private static int ping(MinecraftClient mc) {
        if (mc.getNetworkHandler() == null) return 0;
        PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        return e == null ? 0 : e.getLatency();
    }

    // ------------------------------------------------------------------ Target HUD

    private static PlayerEntity lastTarget;
    private static long lastTargetTime;
    private static float shownHealth = -1f;

    private static void drawTarget(DrawContext ctx, TextRenderer tr, MinecraftClient mc, int sw, int sh, long now) {
        PlayerEntity t = null;
        if (mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof PlayerEntity pe && pe != mc.player) t = pe;
        if (t == null && ModuleManager.KILL_AURA.isEnabled()) {
            LivingEntity n = Targets.nearest(mc, ModuleManager.KILL_AURA.range.value, true);
            if (n instanceof PlayerEntity pe) t = pe;
        }
        if (t != null) { lastTarget = t; lastTargetTime = now; }
        else if (lastTarget != null && lastTarget.isAlive() && now - lastTargetTime < 2500) t = lastTarget;
        if (t == null) { shownHealth = -1f; return; }

        float hp = t.getHealth(), max = Math.max(1f, t.getMaxHealth());
        shownHealth = shownHealth < 0 ? hp : shownHealth + (hp - shownHealth) * 0.15f;

        int w = 126, h = 38, x = sw / 2 + 24, y = sh / 2 + 14;
        glass(ctx, x, y, w, h, 6, 1.0f);
        if (t instanceof AbstractClientPlayerEntity ap) PlayerSkinDrawer.draw(ctx, ap.getSkinTextures(), x + 6, y + 7, 24);
        ctx.drawText(tr, t.getName().getString(), x + 36, y + 6, TEXT, true);

        int bx = x + 36, by = y + 18, bw = w - 44;
        float ratio = Math.max(0f, Math.min(1f, shownHealth / max));
        ctx.fill(bx, by, bx + bw, by + 4, 0x66000000);
        ctx.fill(bx, by, bx + Math.round(bw * ratio), by + 4, lerp(0xFFF87171, 0xFF4ADE80, ratio));
        ctx.drawText(tr, String.format("%.1f HP \u00B7 %.1fm", hp, mc.player.distanceTo(t)), bx, by + 8, MUTED, true);
    }

    // ------------------------------------------------------------------ pancerz

    private static void drawArmor(DrawContext ctx, TextRenderer tr, MinecraftClient mc, int sw, int sh) {
        ClientPlayerEntity p = mc.player;
        int x0 = sw / 2 - 44, y = sh - 76;
        glass(ctx, x0 - 6, y - 4, 94, 24, 6, 0.6f);
        for (int i = 0; i < 4; i++) {
            ItemStack st = p.getInventory().getArmorStack(3 - i); // hełm, napiersnik, spodnie, buty
            int ix = x0 + i * 22;
            if (st.isEmpty()) {
                ctx.fill(ix + 5, y + 5, ix + 11, y + 11, 0x22FFFFFF);
            } else {
                ctx.drawItem(st, ix, y);
                ctx.drawStackOverlay(tr, st, ix, y);
            }
        }
    }

    // ------------------------------------------------------------------ efekty mikstur

    private static void drawEffects(DrawContext ctx, TextRenderer tr, MinecraftClient mc, int y0) {
        Collection<StatusEffectInstance> effects = mc.player.getStatusEffects();
        int y = y0;
        for (StatusEffectInstance e : effects) {
            String name = e.getEffectType().value().getName().getString() + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "");
            int secs = e.getDuration() / 20;
            String time = e.isInfinite() ? "inf" : (secs / 60) + ":" + String.format("%02d", secs % 60);
            int w = tr.getWidth(name) + tr.getWidth(time) + 22;
            glass(ctx, 5, y, w, 14, 5, 0.6f);
            ctx.drawText(tr, name, 10, y + 3, TEXT, true);
            ctx.drawText(tr, time, 5 + w - 7 - tr.getWidth(time), y + 3, MUTED, true);
            y += 17;
        }
    }

    // ------------------------------------------------------------------ radar

    private static void drawRadar(DrawContext ctx, MinecraftClient mc, int sh) {
        ClientPlayerEntity p = mc.player;
        int size = 80, x = 6, y = sh - 68 - size - 8;
        glass(ctx, x, y, size, size, 6, 0.6f);
        int cx = x + size / 2, cy = y + size / 2;
        ctx.fill(cx, y + 4, cx + 1, y + size - 4, 0x26FFFFFF);
        ctx.fill(x + 4, cy, x + size - 4, cy + 1, 0x26FFFFFF);

        double range = 32.0, scale = (size / 2.0 - 5) / range;
        double psi = Math.toRadians(p.getYaw());
        for (PlayerEntity e : mc.world.getPlayers()) {
            if (e == p) continue;
            double dx = e.getX() - p.getX(), dz = e.getZ() - p.getZ();
            double fwd = dx * -Math.sin(psi) + dz * Math.cos(psi);
            double right = dx * -Math.cos(psi) + dz * -Math.sin(psi);
            double dist = Math.sqrt(fwd * fwd + right * right);
            if (dist > range) { fwd *= range / dist; right *= range / dist; }
            int px = cx + (int) Math.round(right * scale), py = cy - (int) Math.round(fwd * scale);
            int col = Friends.isFriend(e.getName().getString()) ? 0xFF4ADE80 : 0xFFF87171;
            ctx.fill(px - 1, py - 1, px + 2, py + 2, col);
        }
        ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF); // Ty

        // litera N pokazuje polnoc
        double nFwd = -Math.cos(psi), nRight = Math.sin(psi);
        int r = size / 2 - 7;
        ctx.drawText(mc.textRenderer, "N", cx + (int) Math.round(nRight * r) - 2, cy - (int) Math.round(nFwd * r) - 3, 0xFFFFD84A, true);
    }

    // ------------------------------------------------------------------ CPS

    private static void pollClicks(MinecraftClient mc, long now) {
        long window = mc.getWindow().getHandle();
        boolean l = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (l && !lastLeft) LEFT_CLICKS.add(now);
        if (r && !lastRight) RIGHT_CLICKS.add(now);
        lastLeft = l;
        lastRight = r;
    }

    private static int cps(List<Long> clicks, long now) {
        clicks.removeIf(t -> now - t > 1000);
        return clicks.size();
    }

    // ------------------------------------------------------------------ powiadomienia

    private static void drawNotifications(DrawContext ctx, TextRenderer tr, int sw, int sh, long now) {
        Iterator<Notifications.Note> it = Notifications.LIST.iterator();
        while (it.hasNext()) if (now - it.next().time > 2400) it.remove();

        int i = 0;
        for (int n = Notifications.LIST.size() - 1; n >= 0; n--) {
            Notifications.Note note = Notifications.LIST.get(n);
            long age = now - note.time;
            float in = Math.min(1f, age / 260f);
            float out = Math.min(1f, (2400 - age) / 300f);
            float slide = 1f - Math.min(in, out);
            slide = slide * slide;

            int w = 124, h = 24;
            int x = sw - w - 6 + Math.round(slide * (w + 10));
            int y = sh - 48 - i * (h + 4);
            int dot = note.enabled ? 0xFF4ADE80 : 0xFFF87171;

            glass(ctx, x, y, w, h, 6, 0.8f);
            ctx.fill(x + 9, y + 9, x + 13, y + 13, dot);
            ctx.drawText(tr, note.module, x + 18, y + 4, TEXT, true);
            ctx.drawText(tr, note.sub != null ? note.sub : (note.enabled ? "Enabled" : "Disabled"), x + 18, y + 13, MUTED, true);
            i++;
        }
    }
}
