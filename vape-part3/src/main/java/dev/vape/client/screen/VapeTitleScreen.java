package dev.vape.client.screen; // zmien na swoj pakiet

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class VapeTitleScreen extends Screen {
    private static final Identifier BG = Identifier.of("vapeclient", "textures/gui/background.png");
    private static final Identifier VAPE_TEXT = Identifier.of("vapeclient", "textures/gui/vape_text.png");
    private static final Identifier LOGO = Identifier.of("vapeclient", "textures/gui/logo.png");

    private static final int BTN_W = 150;
    private static final int BTN_H = 24;
    private static final int GAP = 6;

    // ---- easter eggi: losowy "splash" jak w vanilla + klikniecie logo 7 razy = obrot
    private static final String[] SPLASHES = {"Powered by red!", "Not a virus. Probably.", "Skill issue.", "100% cursed.",
            "AirStuck is love.", "Touch grass!", "Now with more webs!", "Try .party in chat!", "Konami lives on.",
            "Sponsored by coffee.", "Click the logo...", "No refunds.", "Made in Poland.", "Try .help in chat!",
            "Red > everything.", "Glass HUD, anyone?"};
    private String splash;
    private int logoClicks;
    private long spinStart;

    private static String pickSplash() {
        java.time.LocalDate d = java.time.LocalDate.now();
        int m = d.getMonthValue(), day = d.getDayOfMonth();
        if (m == 12 && day >= 24 && day <= 26) return "Merry Christmas!";
        if (m == 1 && day == 1) return "Happy New Year!";
        if (m == 10 && day == 31) return "Spooky season!";
        if (m == 2 && day == 14) return "Love is red.";
        return SPLASHES[new java.util.Random().nextInt(SPLASHES.length)];
    }

    public VapeTitleScreen() {
        super(Text.literal("Vape"));
        this.splash = pickSplash();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int cx = width / 2, logoY = (int) (height * 0.09);
        if (button == 0 && mx >= cx - 32 && mx <= cx + 32 && my >= logoY && my <= logoY + 64) {
            logoClicks++;
            if (logoClicks >= 7) {
                logoClicks = 0;
                spinStart = System.currentTimeMillis();
                splash = "You found me!";
                client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.2f));
            } else if (logoClicks >= 3) {
                splash = (7 - logoClicks) + " more...";
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int y = (int) (height * 0.46);
        int left = cx - BTN_W - GAP / 2;
        int right = cx + GAP / 2;

        addDrawableChild(new NeonButton(left, y, BTN_W, BTN_H, "Singleplayer", "singleplayer", 0,
                b -> client.setScreen(new SelectWorldScreen(this))));
        addDrawableChild(new NeonButton(right, y, BTN_W, BTN_H, "Multiplayer", "multiplayer", 0,
                b -> client.setScreen(new MultiplayerScreen(this))));
        addDrawableChild(new NeonButton(left, y + BTN_H + GAP, BTN_W, BTN_H, "Mods", "mods", 0,
                b -> openMods()));
        addDrawableChild(new NeonButton(right, y + BTN_H + GAP, BTN_W, BTN_H, "Options", "options", 0,
                b -> client.setScreen(new OptionsScreen(this, client.options))));
        addDrawableChild(new NeonButton(left, y + (BTN_H + GAP) * 2, BTN_W * 2 + GAP, BTN_H, "Quit", "quit", 1,
                b -> client.scheduleStop()));

        addDrawableChild(new NeonButton(8, height - 18, 44, 12, "Language", null, 2,
                b -> client.setScreen(new LanguageOptionsScreen(this, client.options, client.getLanguageManager()))));
        addDrawableChild(new NeonButton(60, height - 18, 60, 12, "Accessibility", null, 2,
                b -> client.setScreen(new AccessibilityOptionsScreen(this, client.options))));
    }

    private void openMods() {
        try {
            Class<?> c = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
            Screen s = (Screen) c.getConstructor(Screen.class).newInstance(this);
            client.setScreen(s);
        } catch (Throwable t) {
            // Mod Menu nie jest zainstalowany
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.drawTexture(RenderLayer::getGuiTextured, BG, 0, 0, 0f, 0f, width, height, width, height);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        int cx = width / 2;

        int logoSize = 64;
        int logoY = (int) (height * 0.09);
        float spin = 0f;
        if (spinStart > 0) {
            float st = (System.currentTimeMillis() - spinStart) / 1400f;
            if (st >= 1f) spinStart = 0;
            else spin = 720f * (1f - (1f - st) * (1f - st)); // dwa pelne obroty z wyhamowaniem
        }
        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx, logoY + logoSize / 2f, 0);
        ctx.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(spin));
        ctx.drawTexture(RenderLayer::getGuiTextured, LOGO, -logoSize / 2, -logoSize / 2,
                0f, 0f, logoSize, logoSize, logoSize, logoSize);
        ctx.getMatrices().pop();

        // napis VAPE (tekstura 582x80, rysowana w 194x27)
        ctx.drawTexture(RenderLayer::getGuiTextured, VAPE_TEXT, cx - 97, (int) (height * 0.09) + logoSize + 2,
                0f, 0f, 194, 27, 194, 27);

        // splash: zolty, lekko pulsujacy napis przy logo
        float pulse = 1.0f + 0.06f * (float) Math.sin(System.currentTimeMillis() / 250.0);
        float fit = Math.min(1f, 92f / Math.max(1, textRenderer.getWidth(splash)));
        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx + 78, logoY + logoSize + 6, 0);
        ctx.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-16f));
        ctx.getMatrices().scale(fit * pulse, fit * pulse, 1f);
        ctx.drawCenteredTextWithShadow(textRenderer, splash, 0, 0, 0xFFFFD84A);
        ctx.getMatrices().pop();

        drawUserInfo(ctx);
        drawClock(ctx);

        // plynne wejscie z czerni po zalogowaniu
        if (dev.vape.client.auth.VapeAuth.fadeStart > 0) {
            float a = 1f - (System.currentTimeMillis() - dev.vape.client.auth.VapeAuth.fadeStart) / 700f;
            if (a > 0f) ctx.fill(0, 0, width, height, Math.round(a * 255) << 24);
            else dev.vape.client.auth.VapeAuth.fadeStart = 0;
        }
    }

    private void drawUserInfo(DrawContext ctx) {
        int x = 8, y = 8, size = 20;
        PlayerSkinDrawer.draw(ctx, client.getSkinProvider().getSkinTextures(client.getGameProfile()), x, y, size);

        ctx.drawTextWithShadow(textRenderer, dev.vape.client.module.NameProtect.displayOwn(client.getSession().getUsername()), x + size + 6, y + 2, 0xFFFFFFFF);

        int hour = LocalDateTime.now().getHour();
        String greeting = hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x + size + 6, y + 13, 0);
        ctx.getMatrices().scale(0.7f, 0.7f, 1f);
        ctx.drawText(textRenderer, greeting + ", welcome back", 0, 0, 0xFFF0A9B6, false);
        ctx.getMatrices().pop();
    }

    private void drawClock(DrawContext ctx) {
        LocalDateTime now = LocalDateTime.now();
        String time = now.format(DateTimeFormatter.ofPattern("HH:mm"));
        String date = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH));

        ctx.drawTextWithShadow(textRenderer, time, width - 8 - textRenderer.getWidth(time), 8, 0xFFFFFFFF);

        float s = 0.7f;
        int dw = (int) (textRenderer.getWidth(date) * s);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(width - 8 - dw, 20, 0);
        ctx.getMatrices().scale(s, s, 1f);
        ctx.drawText(textRenderer, date, 0, 0, 0xFFF0A9B6, false);
        ctx.getMatrices().pop();
    }

    private static int lerp(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    // zaokraglony prostokat z pionowym gradientem (top -> bottom)
    private static void rrect(DrawContext c, int x, int y, int w, int h, int r, int top, int bottom) {
        for (int row = 0; row < h; row++) {
            int inset = 0;
            if (row < r) inset = r - (int) Math.round(Math.sqrt(r * r - Math.pow(r - row - 0.5, 2)));
            else if (row >= h - r) inset = r - (int) Math.round(Math.sqrt(r * r - Math.pow(row - (h - r) + 0.5, 2)));
            int col = lerp(top, bottom, row / (float) Math.max(1, h - 1));
            c.fill(x + inset, y + row, x + w - inset, y + row + 1, col);
        }
    }

    private static void rrect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        rrect(c, x, y, w, h, r, color, color);
    }

    private static class NeonButton extends ButtonWidget {
        private final int style; // 0 = zwykly, 1 = Quit (mocniejsza poswiata), 2 = link
        private final Identifier icon;

        NeonButton(int x, int y, int w, int h, String label, String iconName, int style, PressAction action) {
            super(x, y, w, h, Text.literal(label), action, DEFAULT_NARRATION_SUPPLIER);
            this.style = style;
            this.icon = iconName == null ? null : Identifier.of("vapeclient", "textures/gui/icons/" + iconName + ".png");
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            MinecraftClient mc = MinecraftClient.getInstance();
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();

            if (style == 2) {
                int col = isHovered() ? 0xFFFFFFFF : 0xFFF0A9B6;
                ctx.getMatrices().push();
                ctx.getMatrices().translate(x, y + 2, 0);
                ctx.getMatrices().scale(0.75f, 0.75f, 1f);
                ctx.drawText(mc.textRenderer, getMessage(), 0, 0, col, false);
                ctx.getMatrices().pop();
                return;
            }

            boolean quit = style == 1;
            int r = 4;
            // miekka poswiata: przezroczystosc spada plynnie (krzywa gaussa) z odlegloscia od ramki
            float amp = (quit ? 0.7f : 0.5f) + (isHovered() ? 0.15f : 0f);
            float sigma = quit ? 8f : 6f;
            int maxD = 18;
            for (int g = maxD; g >= 1; g--) {
                float tg = amp * (float) Math.exp(-(g * g) / (2 * sigma * sigma));
                float tn = g == maxD ? 0f : amp * (float) Math.exp(-((g + 1) * (g + 1)) / (2 * sigma * sigma));
                float a = 1f - (1f - tg) / (1f - tn);
                int alpha = Math.max(1, Math.round(a * 255));
                rrect(ctx, x - g, y - g, w + g * 2, h + g * 2, r + g, (alpha << 24) | 0xE62E4E);
            }

            int border = isHovered() ? 0xFFFF7D94 : (quit ? 0xFFF5607B : 0xFFE04560);
            rrect(ctx, x, y, w, h, r, border);
            int top = quit ? 0xFF100507 : 0xFF28080E;
            int bottom = quit ? 0xFF0A0304 : 0xFF180408;
            if (isHovered()) { top = 0xFF4A0E19; bottom = 0xFF28070D; }
            rrect(ctx, x + 1, y + 1, w - 2, h - 2, r - 1, top, bottom);

            int tw = mc.textRenderer.getWidth(getMessage());
            int iconSize = 10;
            int total = tw + (icon != null ? iconSize + 5 : 0);
            int cx = x + (w - total) / 2;
            int ty = y + (h - 8) / 2;
            if (icon != null) {
                ctx.drawTexture(RenderLayer::getGuiTextured, icon, cx, y + (h - iconSize) / 2,
                        0f, 0f, iconSize, iconSize, iconSize, iconSize);
                cx += iconSize + 5;
            }
            ctx.drawText(mc.textRenderer, getMessage(), cx, ty, 0xFFFFD2DA, false);
        }
    }
}
