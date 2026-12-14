package dev.vape.client.gui;

import dev.vape.client.VapeClient;
import dev.vape.client.module.Category;
import dev.vape.client.module.Friends;
import dev.vape.client.ui.ClientSettings;
import dev.vape.client.ui.Theme;
import dev.vape.client.module.Config;
import dev.vape.client.module.setting.BoolSetting;
import dev.vape.client.module.setting.ModeSetting;
import dev.vape.client.module.setting.NumberSetting;
import dev.vape.client.module.setting.Setting;
import dev.vape.client.module.setting.TextSetting;
import dev.vape.client.module.Module;
import dev.vape.client.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ClickGuiScreen extends Screen {
    // ---- kolory (paleta Vape) ----
    private static final int PANEL = 0xFF18080B;
    private static final int SIDEBAR = 0xFF140609;
    private static final int CARD = 0xFF2B0C12;
    private static final int CARD_HOVER = 0xFF40111A;
    private static final int BORDER = 0xFF481820;
    private static final int TEXT = 0xFFFFE4E9;
    private static final int MUTED = 0xFFB8808A;
    private static final int OFF = 0xFF50222B;

    // Easter egg: kod Konami (gora gora dol dol lewo prawo lewo prawo B A) odblokowuje motyw Rainbow
    private static final int[] KONAMI = {GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_DOWN,
            GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_B, GLFW.GLFW_KEY_A};
    private int konami = 0;

    private static final Identifier LOGO = Identifier.of("vapeclient", "textures/gui/logo.png");

    private enum Page { HOME, CATEGORY, FRIENDS, SETTINGS }

    private static class Hit {
        final int x, y, w, h;
        final Runnable action;
        final Runnable rightAction;
        Hit(int x, int y, int w, int h, Runnable action) { this(x, y, w, h, action, null); }
        Hit(int x, int y, int w, int h, Runnable action, Runnable right) {
            this.x = x; this.y = y; this.w = w; this.h = h; this.action = action; this.rightAction = right;
        }
        boolean inside(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private final List<Hit> hits = new ArrayList<>();
    private Page page = Page.HOME;
    private Category category = Category.COMBAT;
    private float pageAnim = 1f;
    private String friendInput = "";
    private boolean friendFocused = false;
    private boolean bindingGui = false;     // czekamy na klawisz otwierania GUI
    private int scroll = 0;
    private int maxScroll = 0;

    private Module settingsModule = null;               // modul, ktorego ustawienia sa otwarte
    private Setting editing = null;
    private NumberSetting dragging = null;   // suwak, ktory wlasnie przeciagasz
    private int dragX0, dragW;
    private double lastMouseX;                     // edytowane pole tekstowe
    private final List<Hit> overlayHits = new ArrayList<>();
    private Module binding = null; // modul, ktoremu wlasnie ustawiamy klawisz
    private String search = "";
    private boolean searchFocused = false;

    private final int[] fps = new int[60];
    private int fpsTick = 0;

    private int px, py, pw, ph; // panel
    private static final int SIDE_W = 112;

    public ClickGuiScreen() {
        super(Text.literal("Vape"));
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void tick() {
        if (client != null && fpsTick++ % 5 == 0) {
            System.arraycopy(fps, 1, fps, 0, fps.length - 1);
            fps[fps.length - 1] = client.getCurrentFps();
        }
    }

    // ------------------------------------------------------------------ helpers

    private static int lerp(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static void rrect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        c.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - d * d));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    private static void card(DrawContext c, int x, int y, int w, int h, int fill, int border) {
        rrect(c, x, y, w, h, 4, border);
        rrect(c, x + 1, y + 1, w - 2, h - 2, 3, fill);
    }

    private void glow(DrawContext c, int x, int y, int w, int h, int r, float amp, int rgb) {
        float sigma = 7f;
        int maxD = 16;
        for (int g = maxD; g >= 1; g--) {
            float tg = amp * (float) Math.exp(-(g * g) / (2 * sigma * sigma));
            float tn = g == maxD ? 0f : amp * (float) Math.exp(-((g + 1) * (g + 1)) / (2 * sigma * sigma));
            float a = 1f - (1f - tg) / (1f - tn);
            rrect(c, x - g, y - g, w + g * 2, h + g * 2, r + g, (Math.max(1, Math.round(a * 255)) << 24) | rgb);
        }
    }

    private void text(DrawContext c, String s, int x, int y, float scale, int color) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(scale, scale, 1f);
        c.drawText(textRenderer, s, 0, 0, color, false);
        c.getMatrices().pop();
    }

    private static String keyName(int k) {
        return InputUtil.Type.KEYSYM.createFromCode(k).getLocalizedText().getString().toUpperCase();
    }

    private int textW(String s, float scale) {
        return (int) (textRenderer.getWidth(s) * scale);
    }

    private void toggle(DrawContext c, int x, int y, Module m) {
        m.anim += ((m.isEnabled() ? 1f : 0f) - m.anim) * 0.3f;
        int track = lerp(OFF, Theme.accent(), m.anim);
        rrect(c, x, y, 20, 10, 5, track);
        int kx = x + 1 + Math.round(m.anim * 10);
        rrect(c, kx, y + 1, 8, 8, 4, 0xFFFFFFFF);
    }

    private void icon(DrawContext c, String name, int x, int y, int size, boolean bright) {
        Identifier id = Identifier.of("vapeclient", "textures/gui/ui/" + name + ".png");
        c.drawTexture(RenderLayer::getGuiTextured, id, x, y, 0f, 0f, size, size, size, size);
    }

    private void chip(DrawContext c, String s, int x, int y) {
        int w = textW(s, 0.6f) + 10;
        rrect(c, x, y, w, 11, 5, 0xFF661F2D);
        rrect(c, x + 1, y + 1, w - 2, 9, 4, 0xFF460F1A);
        text(c, s, x + 5, y + 3, 0.6f, 0xFFF0A9B6);
    }

    private int chipW(String s) { return textW(s, 0.6f) + 10; }

    private void donut(DrawContext c, int cx, int cy, int r, float frac) {
        for (int a = 0; a < 360; a++) {
            double rad = Math.toRadians(a - 90);
            int col = a <= frac * 360 ? lerp(Theme.accent(), 0xFFFF9BAC, a / 360f) : OFF;
            for (int t = 0; t < 5; t++) {
                int x = cx + (int) Math.round(Math.cos(rad) * (r - t));
                int y = cy + (int) Math.round(Math.sin(rad) * (r - t));
                c.fill(x, y, x + 1, y + 1, col);
            }
        }
    }

    // ------------------------------------------------------------------ render

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xA0100205);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        hits.clear();
        overlayHits.clear();

        pw = Math.min(520, width - 16);
        ph = Math.min(280, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        glow(ctx, px, py, pw, ph, 8, 0.45f, Theme.glow());
        rrect(ctx, px, py, pw, ph, 8, BORDER);
        rrect(ctx, px + 1, py + 1, pw - 2, ph - 2, 7, PANEL);

        drawSidebar(ctx, mx, my);

        pageAnim += (1f - pageAnim) * 0.2f;
        int cx = px + SIDE_W + 12;
        int cw = pw - SIDE_W - 24;
        int cy = py + 12 + Math.round((1f - pageAnim) * 8f);

        if (!search.isEmpty()) {
            drawHeader(ctx, "Search", ModuleManager.search(search).size() + " results", cx, cy, cw, mx, my);
            drawModules(ctx, ModuleManager.search(search), cx, cy + 34, cw, ph - 46, mx, my);
        } else if (page == Page.HOME) {
            drawHome(ctx, cx, cy, cw, mx, my);
        } else if (page == Page.CATEGORY) {
            List<Module> list = ModuleManager.of(category);
            drawHeader(ctx, category.label,
                    category.subtitle + " \u00B7 " + ModuleManager.active(category) + " of " + list.size() + " active",
                    cx, cy, cw, mx, my);
            drawModules(ctx, list, cx, cy + 34, cw, ph - 46, mx, my);
        } else if (page == Page.FRIENDS) {
            drawFriendsPage(ctx, cx, cy, cw, mx, my);
        } else {
            drawSettingsPage(ctx, cx, cy, cw, mx, my);
        }

        if (settingsModule != null) drawSettingsOverlay(ctx, mx, my);
    }

    // ------------------------------------------------------------------ okno ustawien modulu

    private void drawSettingsOverlay(DrawContext ctx, int mx, int my) {
        Module m = settingsModule;
        int areaX = px + SIDE_W + 2, areaW = pw - SIDE_W - 4;
        ctx.fill(areaX, py + 2, areaX + areaW, py + ph - 2, 0xC0100205);

        int rowH = 22;
        int w = Math.min(260, areaW - 20);
        int visibleSettings = (int) m.settings.stream().filter(st -> !st.hidden).count();
        int h = 30 + visibleSettings * rowH + 8;
        int x = areaX + (areaW - w) / 2;
        int y = py + (ph - h) / 2;

        glow(ctx, x, y, w, h, 6, 0.4f, Theme.glow());
        card(ctx, x, y, w, h, 0xFF240A0F, 0xFF902A3F);
        text(ctx, m.name, x + 10, y + 8, 1.1f, TEXT);
        text(ctx, "Settings", x + 10, y + 19, 0.6f, MUTED);
        overlayHits.add(new Hit(x, y, w, h, () -> {}));

        int ry = y + 30;
        for (Setting s : m.settings) {
            if (s.hidden) continue;
            text(ctx, s.name, x + 10, ry + 6, 0.8f, TEXT);
            int rx = x + w - 10;

            if (s instanceof BoolSetting b) {
                b.anim += ((b.value ? 1f : 0f) - b.anim) * 0.3f;
                rrect(ctx, rx - 20, ry + 3, 20, 10, 5, lerp(OFF, Theme.accent(), b.anim));
                rrect(ctx, rx - 20 + 1 + Math.round(b.anim * 10), ry + 4, 8, 8, 4, 0xFFFFFFFF);
                overlayHits.add(new Hit(rx - 24, ry, 28, 16, () -> b.value = !b.value));
            } else if (s instanceof NumberSetting n) {
                int trackW = 84, trackX = rx - trackW;
                String val = n.display();
                text(ctx, val, trackX - 8 - textW(val, 0.75f), ry + 5, 0.75f, MUTED);
                float frac = (float) ((n.value - n.min) / (n.max - n.min));
                int fillW = Math.round(trackW * frac);
                rrect(ctx, trackX, ry + 7, trackW, 3, 1, OFF);
                rrect(ctx, trackX, ry + 7, Math.max(2, fillW), 3, 1, Theme.accent());
                rrect(ctx, trackX + fillW - 3, ry + 4, 7, 9, 3, 0xFFFFFFFF);
                final int tx0 = trackX, tw0 = trackW;
                overlayHits.add(new Hit(trackX - 4, ry + 1, trackW + 8, 15, () -> {
                    dragging = n;
                    dragX0 = tx0;
                    dragW = tw0;
                    applySlider(lastMouseX);
                }));
            } else if (s instanceof ModeSetting ms) {
                int bw = 110;
                card(ctx, rx - bw, ry + 1, bw, 14, 0xFF180609, BORDER);
                text(ctx, "<", rx - bw + 6, ry + 5, 0.8f, Theme.soft());
                text(ctx, ">", rx - 11, ry + 5, 0.8f, Theme.soft());
                String shown = ms.get();
                text(ctx, shown, rx - bw / 2 - textW(shown, 0.75f) / 2, ry + 5, 0.75f, TEXT);
                overlayHits.add(new Hit(rx - bw, ry + 1, bw / 2, 14, () -> ms.cycle(-1)));
                overlayHits.add(new Hit(rx - bw / 2, ry + 1, bw / 2, 14, () -> ms.cycle(1)));
            } else if (s instanceof TextSetting t) {
                int bw = 100;
                boolean focus = editing == t;
                card(ctx, rx - bw, ry + 1, bw, 14, 0xFF180609, focus ? Theme.accent() : BORDER);
                String shown = t.value + (focus && (System.currentTimeMillis() / 500) % 2 == 0 ? "|" : "");
                text(ctx, shown, rx - bw + 5, ry + 5, 0.75f, TEXT);
                overlayHits.add(new Hit(rx - bw, ry + 1, bw, 14, () -> editing = t));
            }
            ry += rowH;
        }
    }

    // ------------------------------------------------------------------ sidebar

    private void drawSidebar(DrawContext ctx, int mx, int my) {
        int x = px + 1, y = py + 1, w = SIDE_W, h = ph - 2;
        rrect(ctx, x, y, w, h, 7, SIDEBAR);
        ctx.fill(x + w - 8, y, x + w, y + h, SIDEBAR);
        ctx.fill(x + w, y + 6, x + w + 1, y + h - 6, BORDER);

        ctx.drawTexture(RenderLayer::getGuiTextured, LOGO, x + 10, y + 9, 0f, 0f, 20, 20, 20, 20);
        text(ctx, "Vape", x + 36, y + 10, 1.1f, TEXT);
        text(ctx, "Version 1.0.0", x + 36, y + 21, 0.65f, MUTED);

        int iy = y + 38;
        int ix = x + 8, iw = w - 16;

        // HOME - na samej gorze, nad Combat
        iy = sideItem(ctx, "Home", "home", -1, ix, iy, iw, mx, my, page == Page.HOME && search.isEmpty(), () -> {
            page = Page.HOME; search = ""; scroll = 0; pageAnim = 0f;
        });

        // kreska oddzielajaca Home od Combat
        ctx.fill(ix + 2, iy + 2, ix + iw - 2, iy + 3, 0xFF782C3A);
        iy += 7;

        text(ctx, "MODULES", ix + 4, iy, 0.6f, MUTED);
        iy += 10;
        for (Category cat : Category.values()) {
            final Category cc = cat;
            iy = sideItem(ctx, cat.label, cat.icon, ModuleManager.active(cat), ix, iy, iw, mx, my,
                    page == Page.CATEGORY && category == cat && search.isEmpty(), () -> {
                        page = Page.CATEGORY; category = cc; search = ""; scroll = 0; pageAnim = 0f;
                    });
        }

        iy += 3;
        text(ctx, "CLIENT", ix + 4, iy, 0.6f, MUTED);
        iy += 10;
        iy = sideItem(ctx, "Friends", "friends", -1, ix, iy, iw, mx, my, page == Page.FRIENDS && search.isEmpty(), () -> {
            page = Page.FRIENDS; search = ""; pageAnim = 0f;
        });
        sideItem(ctx, "Settings", "settings", -1, ix, iy, iw, mx, my, page == Page.SETTINGS && search.isEmpty(), () -> {
            page = Page.SETTINGS; search = ""; pageAnim = 0f;
        });

        int by = py + ph - 28;
        ctx.fill(ix + 2, by - 4, ix + iw - 2, by - 3, BORDER);
        MinecraftClient mc = MinecraftClient.getInstance();
        PlayerSkinDrawer.draw(ctx, mc.getSkinProvider().getSkinTextures(mc.getGameProfile()), ix + 2, by, 18);
        text(ctx, dev.vape.client.module.NameProtect.displayOwn(mc.getSession().getUsername()), ix + 25, by + 2, 0.8f, TEXT);
        text(ctx, "View profile", ix + 25, by + 12, 0.6f, MUTED);
    }

    private int sideItem(DrawContext ctx, String label, String ico, int count, int x, int y, int w, int mx, int my,
                         boolean active, Runnable action) {
        int h = 14;
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        if (active) {
            rrect(ctx, x, y, w, h, 4, 0xFF5C1523);
            rrect(ctx, x, y + 3, 2, h - 6, 1, Theme.soft());
        } else if (hover) {
            rrect(ctx, x, y, w, h, 4, 0xFF300D14);
        }
        int col = active || hover ? TEXT : MUTED;
        icon(ctx, ico, x + 6, y + 2, 10, active);
        text(ctx, label, x + 21, y + 4, 0.85f, col);
        if (count > 0) {
            String s = String.valueOf(count);
            text(ctx, s, x + w - 6 - textW(s, 0.7f), y + 4, 0.7f, active ? Theme.soft() : MUTED);
        }
        hits.add(new Hit(x, y, w, h, action));
        return y + h + 1;
    }

    // ------------------------------------------------------------------ header (tytul + wyszukiwarka)

    private void drawHeader(DrawContext ctx, String title, String subtitle, int x, int y, int w, int mx, int my) {
        text(ctx, title, x, y, 1.3f, TEXT);
        text(ctx, subtitle, x, y + 15, 0.7f, MUTED);

        int sw = 120, sh = 16;
        int sx = x + w - sw, sy = y + 2;
        card(ctx, sx, sy, sw, sh, 0xFF220A0E, searchFocused ? Theme.accent() : BORDER);
        String shown = search.isEmpty() ? "Search for a module" : search + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "|" : "");
        icon(ctx, "search", sx + 5, sy + 4, 8, false);
        text(ctx, shown, sx + 17, sy + 5, 0.75f, search.isEmpty() ? MUTED : TEXT);
        hits.add(new Hit(sx, sy, sw, sh, () -> searchFocused = true));
    }

    private static String homeSubtitle() {
        java.time.LocalDate d = java.time.LocalDate.now();
        int m = d.getMonthValue(), day = d.getDayOfMonth();
        if (m == 12 && day >= 24 && day <= 26) return "Merry Christmas!";
        if (m == 12 && day == 31) return "Happy New Year's Eve!";
        if (m == 1 && day == 1) return "Happy New Year!";
        if (m == 10 && day == 31) return "Happy Halloween!";
        if (m == 2 && day == 14) return "Love is red.";
        return "Everything at a glance";
    }

    // ------------------------------------------------------------------ strona Home

    private static String dur(long ms) {
        long s = ms / 1000;
        if (s < 60) return s + "s";
        long m = s / 60;
        if (m < 60) return m + "m";
        return (m / 60) + "h " + (m % 60) + "m";
    }

    private void drawHome(DrawContext ctx, int x, int y, int w, int mx, int my) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int hour = LocalDateTime.now().getHour();
        String greet = hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
        drawHeader(ctx, greet + ", " + dev.vape.client.module.NameProtect.displayOwn(mc.getSession().getUsername()), homeSubtitle(), x, y, w, mx, my);

        int act = ModuleManager.active();
        int total = ModuleManager.ALL.size();

        // --- karta gracza + FPS
        int cy = y + 34;
        int ch = 56;
        glow(ctx, x, cy, w, ch, 4, 0.12f, Theme.glow());
        card(ctx, x, cy, w, ch, 0xFF3A0E17, 0xFF68202E);
        PlayerSkinDrawer.draw(ctx, mc.getSkinProvider().getSkinTextures(mc.getGameProfile()), x + 8, cy + 9, 32);
        text(ctx, dev.vape.client.module.NameProtect.displayOwn(mc.getSession().getUsername()), x + 48, cy + 8, 1.1f, TEXT);
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH));
        text(ctx, (mc.isInSingleplayer() ? "Playing singleplayer" : "Playing multiplayer") + " \u00B7 " + date,
                x + 48, cy + 21, 0.65f, MUTED);
        int chx = x + 48;
        String[] chips = {"Session " + dur(System.currentTimeMillis() - VapeClient.SESSION_START),
                act + " modules on", "Profile: Standard"};
        for (String s : chips) {
            chip(ctx, s, chx, cy + 36);
            chx += chipW(s) + 4;
        }

        // wykres FPS (obszar + jasna linia)
        int gx = x + w - 138, gw = 96, gh = 26, gy = cy + ch - 9 - gh;
        int max = 1;
        for (int v : fps) max = Math.max(max, v);
        for (int i = 0; i < fps.length; i++) {
            int bh = Math.max(2, fps[i] * gh / max);
            int bx = gx + i * gw / fps.length;
            int top = gy + gh - bh;
            ctx.fill(bx, top, bx + 2, gy + gh, 0x40E04560);
            ctx.fill(bx, top, bx + 2, top + 1, 0xFFFF9BAC);
        }
        String f = String.valueOf(mc.getCurrentFps());
        text(ctx, f, x + w - 34 - textW(f, 1.6f), cy + 7, 1.6f, TEXT);
        text(ctx, "FPS", x + w - 30, cy + 13, 0.6f, MUTED);

        // --- rzad srodkowy: Modules + Active
        int ry = cy + ch + 8;
        int rh = 92;
        int lw = (w - 8) * 60 / 100;
        int rw = w - 8 - lw;

        card(ctx, x, ry, lw, rh, CARD, BORDER);
        text(ctx, "MODULES", x + 8, ry + 7, 0.6f, MUTED);
        donut(ctx, x + 40, ry + 52, 27, total == 0 ? 0 : act / (float) total);
        String an = String.valueOf(act);
        text(ctx, an, x + 40 - textW(an, 1.5f) / 2, ry + 44, 1.5f, TEXT);
        String of = "of " + total + " active";
        text(ctx, of, x + 40 - textW(of, 0.55f) / 2, ry + 58, 0.55f, MUTED);
        for (int i = 0; i < Category.values().length; i++) {
            final Category cat = Category.values()[i];
            int cxx = x + 82 + (i % 2) * ((lw - 90) / 2);
            int cyy = ry + 17 + (i / 2) * 18;
            icon(ctx, cat.icon, cxx, cyy, 8, false);
            text(ctx, cat.label, cxx + 11, cyy, 0.7f, TEXT);
            text(ctx, ModuleManager.active(cat) + "/" + ModuleManager.of(cat).size(), cxx + 11, cyy + 8, 0.6f, MUTED);
            hits.add(new Hit(cxx, cyy, (lw - 90) / 2 - 4, 16, () -> { page = Page.CATEGORY; category = cat; pageAnim = 0f; }));
        }

        int ax = x + lw + 8;
        card(ctx, ax, ry, rw, rh, CARD, BORDER);
        text(ctx, "ACTIVE", ax + 8, ry + 7, 0.6f, MUTED);
        text(ctx, String.valueOf(act), ax + rw - 8 - textW(String.valueOf(act), 0.6f), ry + 7, 0.6f, MUTED);
        int ly = ry + 19;
        int shown = 0;
        for (Module m : ModuleManager.ALL) {
            if (!m.isEnabled()) continue;
            if (shown++ >= 5) break;
            text(ctx, m.name, ax + 8, ly + 2, 0.75f, TEXT);
            final Module mm = m;
            toggle(ctx, ax + rw - 28, ly, m);
            hits.add(new Hit(ax + rw - 28, ly, 20, 10, mm::toggle));
            ly += 13;
        }
        if (act == 0) text(ctx, "No active modules", ax + 8, ry + 24, 0.7f, MUTED);

        // --- dolny rzad: Config / Friends / HUD
        int by = ry + rh + 8;
        int bh = Math.max(40, py + ph - 12 - by);
        int bw = (w - 16) / 3;

        card(ctx, x, by, bw, bh, CARD, BORDER);
        text(ctx, "CONFIG PROFILE", x + 8, by + 7, 0.6f, MUTED);
        text(ctx, "Standard", x + 8, by + 18, 0.95f, TEXT);
        text(ctx, "1 profile \u00B7 saved automatically", x + 8, by + 29, 0.55f, MUTED);
        text(ctx, "Manage", x + bw - 8 - textW("Manage", 0.65f), by + bh - 11, 0.65f, Theme.soft());

        int fx = x + bw + 8;
        card(ctx, fx, by, bw, bh, CARD, BORDER);
        text(ctx, "FRIENDS", fx + 8, by + 7, 0.6f, MUTED);
        rrect(ctx, fx + 8, by + 18, 14, 14, 3, 0xFF661F2D);
        text(ctx, "+", fx + 13, by + 21, 1.0f, Theme.soft());
        text(ctx, Friends.count() == 0 ? "No friends yet" : Friends.count() + " friends", fx + 28, by + 22, 0.75f, TEXT);
        text(ctx, "View", fx + bw - 8 - textW("View", 0.65f), by + bh - 11, 0.65f, Theme.soft());
        hits.add(new Hit(fx, by, bw, bh, () -> { page = Page.FRIENDS; pageAnim = 0f; }));

        int hx = x + (bw + 8) * 2;
        card(ctx, hx, by, bw, bh, CARD, BORDER);
        text(ctx, "HUD", hx + 8, by + 7, 0.6f, MUTED);
        text(ctx, ModuleManager.active(Category.HUD) + " elements", hx + 8, by + 18, 0.85f, TEXT);
        rrect(ctx, hx + 8, by + 30, 26, 12, 3, 0xFF661F2D);
        rrect(ctx, hx + 11, by + 33, 8, 2, 1, Theme.soft());
        rrect(ctx, hx + 11, by + 37, 14, 2, 1, 0xFFA84A5D);
        text(ctx, "Customize", hx + bw - 8 - textW("Customize", 0.65f), by + bh - 11, 0.65f, Theme.soft());
        hits.add(new Hit(hx, by, bw, bh, () -> { page = Page.CATEGORY; category = Category.HUD; pageAnim = 0f; }));
    }

    // ------------------------------------------------------------------ lista modulow

    private void drawModules(DrawContext ctx, List<Module> list, int x, int y, int w, int h, int mx, int my) {
        int gap = 6;
        int cw = (w - gap) / 2;
        int chh = 34;
        int rows = (list.size() + 1) / 2;
        maxScroll = Math.max(0, rows * (chh + gap) - h);
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        ctx.enableScissor(x - 2, y, x + w + 2, y + h);
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int cxx = x + (i % 2) * (cw + gap);
            int cyy = y + (i / 2) * (chh + gap) - scroll;
            if (cyy + chh < y || cyy > y + h) continue;
            boolean hover = mx >= cxx && mx < cxx + cw && my >= cyy && my < cyy + chh && my >= y && my < y + h;
            card(ctx, cxx, cyy, cw, chh, hover ? CARD_HOVER : (m.isEnabled() ? 0xFF46101B : CARD),
                    m.isEnabled() ? 0xFF902A3F : BORDER);
            text(ctx, m.name, cxx + 9, cyy + 8, 0.95f, TEXT);
            String desc = m.description;
            boolean hasBind = m.key > 0 || binding == m;
            boolean hasSettings = !m.settings.isEmpty();
            int extra = (hasBind ? 28 : 0) + (hasSettings ? 14 : 0);
            while (textW(desc, 0.65f) > cw - 56 - extra && desc.length() > 4) desc = desc.substring(0, desc.length() - 4) + "...";
            text(ctx, desc, cxx + 9, cyy + 21, 0.65f, MUTED);
            if (m.soon) {
                chip(ctx, "Soon", cxx + cw - 12 - chipW("Soon"), cyy + 11);
                continue; // placeholder: nie mozna wlaczyc
            }
            toggle(ctx, cxx + cw - 30, cyy + 12, m);
            if (hasBind) {
                String label = binding == m ? "Press a key..." : "[" + keyName(m.key) + "]";
                chip(ctx, label, cxx + cw - 36 - (hasSettings ? 14 : 0) - chipW(label), cyy + 11);
            }
            final Module mm = m;
            if (my >= y && my < y + h) {
                hits.add(new Hit(cxx, cyy, cw, chh, mm::toggle, () -> binding = mm));
                if (hasSettings) {
                    icon(ctx, "settings", cxx + cw - 44, cyy + 12, 10, false);
                    hits.add(new Hit(cxx + cw - 47, cyy + 8, 16, 18, () -> { settingsModule = mm; editing = null; }));
                }
            } else if (hasSettings) {
                icon(ctx, "settings", cxx + cw - 44, cyy + 12, 10, false);
            }
        }
        ctx.disableScissor();
    }

    // ------------------------------------------------------------------ strona Friends

    private void addFriend() {
        if (Friends.add(friendInput)) {
            friendInput = "";
            Config.save();
        }
    }

    private void drawFriendsPage(DrawContext ctx, int x, int y, int w, int mx, int my) {
        drawHeader(ctx, "Friends", Friends.count() + " friends \u00B7 Auto Trap skips them", x, y, w, mx, my);

        int ry = y + 34;
        card(ctx, x, ry, w, 26, CARD, BORDER);
        int fw = w - 76;
        card(ctx, x + 6, ry + 5, fw, 16, 0xFF180609, friendFocused ? Theme.accent() : BORDER);
        boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
        String shown = friendInput.isEmpty() && !friendFocused ? "Player name..."
                : friendInput + (friendFocused && blink ? "|" : "");
        text(ctx, shown, x + 12, ry + 9, 0.75f, friendInput.isEmpty() ? MUTED : TEXT);
        hits.add(new Hit(x + 6, ry + 5, fw, 16, () -> friendFocused = true));

        int bx = x + w - 64;
        rrect(ctx, bx, ry + 5, 58, 16, 4, Theme.accent());
        text(ctx, "Add", bx + 29 - textW("Add", 0.85f) / 2, ry + 9, 0.85f, 0xFFFFFFFF);
        hits.add(new Hit(bx, ry + 5, 58, 16, this::addFriend));

        int ly = ry + 32;
        if (Friends.count() == 0) {
            text(ctx, "No friends yet - type a name above and press Add.", x + 4, ly + 6, 0.8f, MUTED);
            return;
        }
        for (String name : new ArrayList<>(Friends.list())) {
            if (ly + 20 > py + ph - 10) break;
            card(ctx, x, ly, w, 20, CARD, BORDER);
            rrect(ctx, x + 6, ly + 4, 12, 12, 3, 0xFF661F2D);
            text(ctx, name.substring(0, 1).toUpperCase(), x + 10, ly + 7, 0.75f, Theme.soft());
            text(ctx, name, x + 24, ly + 7, 0.85f, TEXT);
            int rx = x + w - 26;
            boolean hover = mx >= rx && mx < rx + 20 && my >= ly && my < ly + 20;
            text(ctx, "Remove", rx - textW("Remove", 0.7f) + 16, ly + 7, 0.7f, hover ? 0xFFF87171 : MUTED);
            hits.add(new Hit(rx - 40, ly, 60, 20, () -> { Friends.remove(name); Config.save(); }));
            ly += 22;
        }
    }

    // ------------------------------------------------------------------ strona Settings

    private void drawSettingsPage(DrawContext ctx, int x, int y, int w, int mx, int my) {
        drawHeader(ctx, "Settings", "Client preferences", x, y, w, mx, my);

        int ry = y + 34;
        // --- wyglad
        card(ctx, x, ry, w, 50, CARD, BORDER);
        text(ctx, "APPEARANCE", x + 8, ry + 7, 0.6f, MUTED);
        text(ctx, "Accent color", x + 8, ry + 24, 0.85f, TEXT);
        text(ctx, Theme.NAMES[Theme.index], x + 8, ry + 35, 0.6f, MUTED);
        int n = Theme.count();
        for (int i = 0; i < n; i++) {
            final int idx = i;
            int sx = x + w - 10 - (n - i) * 22;
            boolean sel = Theme.index == i;
            rrect(ctx, sx - 2, ry + 18, 20, 20, 6, sel ? 0xFFFFFFFF : BORDER);
            rrect(ctx, sx, ry + 20, 16, 16, 5, Theme.accentAt(i));
            hits.add(new Hit(sx - 2, ry + 18, 20, 20, () -> { Theme.set(idx); Config.save(); }));
        }

        // --- interfejs
        int iy = ry + 56;
        card(ctx, x, iy, w, 98, CARD, BORDER);
        text(ctx, "INTERFACE", x + 8, iy + 7, 0.6f, MUTED);

        text(ctx, "Notifications", x + 8, iy + 21, 0.85f, TEXT);
        text(ctx, "Toast when a module is toggled", x + 8, iy + 31, 0.6f, MUTED);
        boolean on = ClientSettings.notifications;
        rrect(ctx, x + w - 32, iy + 22, 22, 11, 5, on ? Theme.accent() : OFF);
        rrect(ctx, x + w - 32 + (on ? 12 : 1), iy + 23, 9, 9, 4, 0xFFFFFFFF);
        hits.add(new Hit(x + w - 36, iy + 18, 30, 18, () -> { ClientSettings.notifications = !ClientSettings.notifications; Config.save(); }));

        text(ctx, "GUI key", x + 8, iy + 44, 0.85f, TEXT);
        String kn = bindingGui ? "Press a key..." : keyName(ClientSettings.guiKey);
        int kw = Math.max(56, textW(kn, 0.8f) + 14);
        card(ctx, x + w - 10 - kw, iy + 41, kw, 14, 0xFF180609, bindingGui ? Theme.accent() : BORDER);
        text(ctx, kn, x + w - 10 - kw / 2 - textW(kn, 0.8f) / 2, iy + 45, 0.8f, TEXT);
        hits.add(new Hit(x + w - 10 - kw, iy + 41, kw, 14, () -> bindingGui = true));

        text(ctx, "Toggle sounds", x + 8, iy + 80, 0.85f, TEXT);
        boolean snd = ClientSettings.toggleSounds;
        rrect(ctx, x + w - 32, iy + 79, 22, 11, 5, snd ? Theme.accent() : OFF);
        rrect(ctx, x + w - 32 + (snd ? 12 : 1), iy + 80, 9, 9, 4, 0xFFFFFFFF);
        hits.add(new Hit(x + w - 36, iy + 76, 30, 18, () -> { ClientSettings.toggleSounds = !ClientSettings.toggleSounds; Config.save(); }));

        text(ctx, "HUD size", x + 8, iy + 64, 0.85f, TEXT);
        String ps = Math.round(ClientSettings.hudScale * 100) + "%";
        int pr = x + w - 10;
        rrect(ctx, pr - 14, iy + 61, 14, 12, 3, 0xFF661F2D);
        text(ctx, "+", pr - 10, iy + 63, 1.0f, TEXT);
        text(ctx, ps, pr - 14 - 32 - textW(ps, 0.8f) / 2, iy + 64, 0.8f, TEXT);
        rrect(ctx, pr - 14 - 64 - 14, iy + 61, 14, 12, 3, 0xFF661F2D);
        text(ctx, "-", pr - 14 - 64 - 10, iy + 63, 1.0f, TEXT);
        hits.add(new Hit(pr - 14, iy + 61, 14, 12, () -> {
            ClientSettings.hudScale = Math.min(1.5f, Math.round((ClientSettings.hudScale + 0.1f) * 10f) / 10f);
            Config.save();
        }));
        hits.add(new Hit(pr - 14 - 64 - 14, iy + 61, 14, 12, () -> {
            ClientSettings.hudScale = Math.max(0.7f, Math.round((ClientSettings.hudScale - 0.1f) * 10f) / 10f);
            Config.save();
        }));

        // --- o kliencie
        int ay = iy + 104;
        card(ctx, x, ay, w, 40, CARD, BORDER);
        text(ctx, "ABOUT", x + 8, ay + 7, 0.6f, MUTED);
        long working = ModuleManager.ALL.stream().filter(m -> !m.soon).count();
        text(ctx, "Vape Client 1.0.0  \u00B7  Minecraft 1.21.4 (Fabric)", x + 8, ay + 19, 0.8f, TEXT);
        text(ctx, working + " working modules \u00B7 " + (ModuleManager.ALL.size() - working) + " coming soon",
                x + 8, ay + 29, 0.65f, MUTED);
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        lastMouseX = mx;
        searchFocused = false;
        friendFocused = false;
        if (bindingGui) { bindingGui = false; return true; }
        if (binding != null) { binding = null; return true; }
        if (settingsModule != null) {
            editing = null;
            if (button == 0) {
                for (int i = overlayHits.size() - 1; i >= 0; i--) {
                    Hit h = overlayHits.get(i);
                    if (h.inside(mx, my)) {
                        h.action.run();
                        Config.save();
                        return true;
                    }
                }
            }
            settingsModule = null; // klik poza oknem zamyka je
            return true;
        }
        if (button == 0 || button == 1) {
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (h.inside(mx, my)) {
                    if (button == 0) h.action.run();
                    else if (h.rightAction != null) h.rightAction.run();
                    else continue;
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (vAmount * 14)));
        return true;
    }

    private void applySlider(double mx) {
        if (dragging == null || dragW <= 0) return;
        double t = Math.max(0.0, Math.min(1.0, (mx - dragX0) / dragW));
        double v = dragging.min + t * (dragging.max - dragging.min);
        v = Math.round(v / dragging.step) * dragging.step;
        dragging.value = Math.max(dragging.min, Math.min(dragging.max, v));
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging != null) {
            applySlider(mx);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragging != null) {
            dragging = null;
            Config.save();
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (friendFocused) {
            if ((Character.isLetterOrDigit(chr) || chr == '_') && friendInput.length() < 16) friendInput += chr;
            return true;
        }
        if (editing instanceof TextSetting ts) {
            if (chr >= 32 && ts.value.length() < ts.maxLen) ts.value += chr;
            return true;
        }
        if (searchFocused && search.length() < 24 && chr >= 32) {
            search += chr;
            scroll = 0;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (bindingGui) {
            if (keyCode != GLFW.GLFW_KEY_ESCAPE) ClientSettings.guiKey = keyCode;
            bindingGui = false;
            Config.save();
            return true;
        }
        if (friendFocused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !friendInput.isEmpty()) {
                friendInput = friendInput.substring(0, friendInput.length() - 1);
            } else if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                addFriend();
            } else if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                friendFocused = false;
            }
            return true;
        }
        if (editing instanceof TextSetting ts) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !ts.value.isEmpty()) {
                ts.value = ts.value.substring(0, ts.value.length() - 1);
            } else if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_ESCAPE) {
                editing = null;
                Config.save();
            }
            return true;
        }
        if (settingsModule != null && keyCode == GLFW.GLFW_KEY_ESCAPE) {
            settingsModule = null;
            return true;
        }
        if (binding != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_BACKSPACE) binding.key = -1;
            else binding.key = keyCode;
            binding = null;
            return true;
        }
        if (searchFocused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
                search = search.substring(0, search.length() - 1);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_ESCAPE) {
                searchFocused = false;
                return true;
            }
        }
        // Konami
        if (keyCode == KONAMI[konami]) {
            konami++;
            if (konami == KONAMI.length) {
                konami = 0;
                Theme.rainbowUnlocked = true;
                Theme.set(Theme.RAINBOW);
                Config.save();
                dev.vape.client.cmd.Party.start(6);
                dev.vape.client.ui.Notifications.pushText("Secret unlocked!", "Rainbow theme");
                client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(
                        net.minecraft.sound.SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f));
            }
        } else {
            konami = keyCode == KONAMI[0] ? 1 : 0;
        }
        if (keyCode == ClientSettings.guiKey) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        Config.save();
        super.removed();
    }
}
