package dev.vape.client.screen;

import dev.vape.client.auth.VapeAuth;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Ekran logowania na starcie gry: wpisujesz 9-cyfrowy kod. Zly kod = potrzasniecie i czerwone pola.
 * Dobry kod = animacja (pierscienie, iskry, pasek ladowania, wygaszenie) i start Minecrafta (menu glowne Vape).
 */
public class VapeLoginScreen extends Screen {
    private static final Identifier BG = Identifier.of("vapeclient", "textures/gui/background.png");
    private static final Identifier LOGO = Identifier.of("vapeclient", "textures/gui/logo.png");
    private static final Identifier VAPE_TEXT = Identifier.of("vapeclient", "textures/gui/vape_text.png");

    private static final int LEN = 9;
    private static final int ACCENT = 0xFFE04560;
    private static final int ACCENT_SOFT = 0xFFFF7D94;
    private static final int BORDER = 0xFF581F2A;
    private static final int TEXT = 0xFFFFE4E9;
    private static final int MUTED = 0xFFB8808A;
    private static final int RED = 0xFFE04A5A;

    private enum Phase { INPUT, WRONG, SUCCESS }

    private final StringBuilder input = new StringBuilder();
    private Phase phase = Phase.INPUT;
    private long phaseStart;
    private final long openedAt;
    private boolean switched = false;
    private String funny; // easter egg: zabawny komunikat przy znanych "oczywistych" kodach

    public VapeLoginScreen() {
        super(Text.literal("Vape Login"));
        this.openedAt = System.currentTimeMillis();
        this.phaseStart = openedAt;
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    @Override
    public boolean shouldPause() { return false; }

    // ------------------------------------------------------------------ helpers

    private static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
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

    private int textW(String s, float scale) { return (int) (textRenderer.getWidth(s) * scale); }

    private void centered(DrawContext c, String s, int cx, int y, float scale, int color) {
        text(c, s, cx - textW(s, scale) / 2, y, scale, color);
    }

    private static float ease(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }

    private void ring(DrawContext c, int cx, int cy, float radius, int rgb, int alpha) {
        if (alpha <= 0) return;
        int col = (Math.min(255, alpha) << 24) | rgb;
        for (int a = 0; a < 360; a += 2) {
            double rad = Math.toRadians(a);
            int x = cx + (int) Math.round(Math.cos(rad) * radius);
            int y = cy + (int) Math.round(Math.sin(rad) * radius);
            c.fill(x, y, x + 1, y + 1, col);
        }
    }

    private void click(float pitch) {
        client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, pitch));
    }

    // ------------------------------------------------------------------ logika

    private void submit() {
        if (phase != Phase.INPUT) return;
        phaseStart = System.currentTimeMillis();
        if (input.length() == LEN && VapeAuth.check(input.toString())) {
            phase = Phase.SUCCESS;
            client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f));
        } else {
            String in = input.toString();
            funny = switch (in) {
                case "123456789" -> "Wow. Original.";
                case "987654321" -> "Counting down won't help.";
                case "000000000" -> "Nice try.";
                case "111111111" -> "Ones? Really?";
                case "314159265" -> "Pi is not the answer.";
                case "696969696", "420420420" -> "Very funny.";
                default -> in.length() == LEN && in.chars().distinct().count() == 1 ? "Seriously?" : null;
            };
            phase = Phase.WRONG;
            client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_BASS, 0.7f));
        }
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (phase == Phase.INPUT && chr >= '0' && chr <= '9' && input.length() < LEN) {
            input.append(chr);
            click(1.0f + input.length() * 0.05f);
            if (input.length() == LEN) submit();
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (phase == Phase.INPUT) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && input.length() > 0) {
                input.deleteCharAt(input.length() - 1);
                click(0.8f);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                submit();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_V && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0) { // wklejanie
                String clip = client.keyboard.getClipboard();
                if (clip != null) {
                    for (char ch : clip.toCharArray()) {
                        if (ch >= '0' && ch <= '9' && input.length() < LEN) input.append(ch);
                    }
                    if (input.length() == LEN) submit();
                }
                return true;
            }
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) return true; // nie da sie zamknac Escape'em
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    // ------------------------------------------------------------------ render

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.drawTexture(RenderLayer::getGuiTextured, BG, 0, 0, 0f, 0f, width, height, width, height);
        ctx.fill(0, 0, width, height, 0x99100205);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);

        long now = System.currentTimeMillis();
        float t = (now - phaseStart) / 1000f;
        float life = (now - openedAt) / 1000f;
        int cx = width / 2;

        // ---- logo z pulsujaca poswiata
        int logoSize = 64;
        int logoCy = (int) (height * 0.12f) + logoSize / 2;
        float pulse = 0.5f + 0.5f * (float) Math.sin(life * 2.2);
        float successT = phase == Phase.SUCCESS ? ease(t / 0.6f) : 0f;
        float amp = 0.22f + 0.18f * pulse + 0.4f * successT;
        glow(ctx, cx - 26, logoCy - 26, 52, 52, 26, Math.min(0.85f, amp), 0xE62E4E);

        float scale = 1f + 0.18f * successT;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx, logoCy, 0);
        ctx.getMatrices().scale(scale, scale, 1f);
        ctx.drawTexture(RenderLayer::getGuiTextured, LOGO, -logoSize / 2, -logoSize / 2, 0f, 0f,
                logoSize, logoSize, logoSize, logoSize);
        ctx.getMatrices().pop();

        ctx.drawTexture(RenderLayer::getGuiTextured, VAPE_TEXT, cx - 97, logoCy + logoSize / 2 + 2,
                0f, 0f, 194, 27, 194, 27);

        // ---- pola kodu
        int bw = 16, bh = 22, gap = 5;
        int total = LEN * bw + (LEN - 1) * gap;
        int vapeTextBottom = logoCy + logoSize / 2 + 2 + 27;
        int boxY = Math.max((int) (height * 0.6f), vapeTextBottom + 26); // zawsze pod napisem VAPE
        int startX = cx - total / 2;

        int shake = 0;
        if (phase == Phase.WRONG) {
            float decay = Math.max(0f, 1f - t / 0.5f);
            shake = Math.round((float) Math.sin(t * 60f) * 7f * decay);
        }

        centered(ctx, "ENTER ACCESS CODE", cx, boxY - 18, 0.8f, phase == Phase.WRONG ? RED : MUTED);

        for (int i = 0; i < LEN; i++) {
            int x = startX + i * (bw + gap) + shake;
            boolean filled = i < input.length() || phase == Phase.SUCCESS;
            boolean active = phase == Phase.INPUT && i == input.length();

            int border = BORDER;
            float boxGlow = 0f;
            if (phase == Phase.WRONG) {
                float f = Math.max(0f, 1f - t / 0.55f);
                border = lerp(BORDER, RED, f);
                boxGlow = 0.35f * f;
            } else if (phase == Phase.SUCCESS) {
                float lit = t * 14f - i; // fala podswietlenia od lewej do prawej
                float f = Math.max(0f, Math.min(1f, lit));
                border = lerp(BORDER, 0xFFFFC6CF, f);
                boxGlow = 0.4f * f;
            } else if (filled) {
                border = ACCENT_SOFT;
            } else if (active) {
                border = lerp(ACCENT, ACCENT_SOFT, pulse);
                boxGlow = 0.18f;
            }
            if (boxGlow > 0f) glow(ctx, x, boxY, bw, bh, 4, boxGlow, phase == Phase.WRONG ? 0xE04A5A : 0xE62E4E);

            rrect(ctx, x, boxY, bw, bh, 4, border);
            rrect(ctx, x + 1, boxY + 1, bw - 2, bh - 2, 3, 0xFF20070C);

            if (filled) {
                int dot = phase == Phase.SUCCESS ? 0xFFFFFFFF : TEXT;
                rrect(ctx, x + bw / 2 - 2, boxY + bh / 2 - 2, 4, 4, 2, dot);
            } else if (active && (now / 450) % 2 == 0) {
                ctx.fill(x + bw / 2, boxY + 5, x + bw / 2 + 1, boxY + bh - 5, ACCENT_SOFT);
            }
        }

        // ---- teksty pod polami
        int msgY = boxY + bh + 12;
        if (phase == Phase.INPUT) {
            centered(ctx, input.length() == LEN ? "Verifying..." : "Type the 9-digit code  \u00B7  Enter to confirm",
                    cx, msgY, 0.7f, MUTED);
        } else if (phase == Phase.WRONG) {
            centered(ctx, funny != null ? funny : "Wrong code", cx, msgY, 0.9f, RED);
            if (t > 0.55f) { // po potrzasaniu czyscimy pola
                input.setLength(0);
                phase = Phase.INPUT;
                phaseStart = now;
            }
        } else {
            float a = ease(t / 0.5f);
            int col = lerp(0xFF401019, 0xFFFFFFFF, a);
            centered(ctx, "ACCESS GRANTED", cx, msgY, 1.2f, col);

            // pasek ladowania
            float prog = ease((t - 0.3f) / 2.4f);
            int barW = 190, barH = 3, barX = cx - barW / 2, barY = msgY + 22;
            rrect(ctx, barX, barY, barW, barH, 1, 0xFF40141D);
            int fill = Math.max(2, Math.round(barW * prog));
            glow(ctx, barX, barY, fill, barH, 1, 0.3f, 0xE62E4E);
            rrect(ctx, barX, barY, fill, barH, 1, lerp(ACCENT, 0xFFFFC6CF, prog));
            String status = prog < 0.35f ? "Verifying..." : prog < 0.7f ? "Loading modules..." : "Starting Minecraft...";
            centered(ctx, status, cx, barY + 9, 0.7f, MUTED);

            // pierscienie rozchodzace sie od logo
            for (int r = 0; r < 3; r++) {
                float rt = t * 1.1f - r * 0.28f;
                if (rt > 0f && rt < 1f) {
                    ring(ctx, cx, logoCy, 20f + ease(rt) * width * 0.45f, 0xFF7D94, Math.round((1f - rt) * 150));
                }
            }

            // iskry lecace od logo (zloty kat -> rownomierny rozrzut)
            for (int i = 0; i < 36; i++) {
                double ang = i * 2.399963;
                float speed = 30f + (i * 37 % 60);
                float st = Math.max(0f, t - 0.05f);
                float al = Math.max(0f, 1f - st / 1.7f);
                if (al <= 0f) continue;
                int sx = cx + (int) Math.round(Math.cos(ang) * speed * st * 1.6);
                int sy = logoCy + (int) Math.round(Math.sin(ang) * speed * st * 1.6);
                int sz = 1 + (i % 3 == 0 ? 1 : 0);
                ctx.fill(sx, sy, sx + sz, sy + sz, (Math.round(al * 230) << 24) | 0xFFB6C2);
            }

            // wygaszenie do czerni i start gry
            float fade = (t - 3.0f) / 0.5f;
            if (fade > 0f) ctx.fill(0, 0, width, height, (Math.round(Math.min(1f, fade) * 255) << 24));
            if (t >= 3.55f && !switched) {
                switched = true;
                VapeAuth.authenticated = true;
                VapeAuth.fadeStart = System.currentTimeMillis();
                client.setScreen(new VapeTitleScreen());
            }
        }
    }
}
