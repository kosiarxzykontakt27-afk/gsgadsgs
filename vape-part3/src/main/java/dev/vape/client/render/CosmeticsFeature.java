package dev.vape.client.render;

import dev.vape.client.module.Hats;
import dev.vape.client.module.ModuleManager;
import dev.vape.client.module.Wings;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/**
 * Rysuje czapki i skrzydla na modelu gracza (dodawane do PlayerEntityRenderer w PlayerEntityRendererMixin).
 * Geometria jest budowana z reki z kolorowych czworokatow (tekstura to jeden bialy piksel).
 * Ruch (grawitacja, bezwladnosc, sprezyny) liczy CosmeticPhysics.
 * Uklad: po head.rotate / body.rotate os Y jest ODWROCONA (w gore = minus), przod = -Z, tyl = +Z, +X = lewa strona gracza.
 */
public class CosmeticsFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static final Identifier WHITE = Identifier.of("vapeclient", "textures/cosmetics/white.png");

    public CosmeticsFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                       PlayerEntityRenderState state, float yaw, float pitch) {
        if (state.invisible || Cosmetics.current == null) return;
        Hats hats = ModuleManager.HATS;
        Wings wings = ModuleManager.WINGS;
        boolean drawHat = hats.isEnabled() && Cosmetics.applies(hats.everyone.value);
        boolean drawWings = wings.isEnabled() && Cosmetics.applies(wings.everyone.value);
        if (!drawHat && !drawWings) return;

        PlayerEntityModel model = this.getContextModel();
        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE));

        if (drawHat) {
            CosmeticPhysics.Phys ph = CosmeticPhysics.update(Cosmetics.current, (float) hats.physics.value);
            matrices.push();
            model.head.rotate(matrices);
            drawHat(vc, matrices, light, hats.style.get(), hats.color.get(), ph);
            matrices.pop();
        }
        if (drawWings) {
            CosmeticPhysics.Phys ph = CosmeticPhysics.update(Cosmetics.current, (float) wings.physics.value);
            matrices.push();
            model.body.rotate(matrices);
            drawWings(vc, matrices.peek(), light, wings, ph);
            matrices.pop();
        }
    }

    // ------------------------------------------------------------------ prymitywy

    private static int argb(int r, int g, int b) { return 0xFF000000 | (r << 16) | (g << 8) | b; }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return argb(r, g, bl);
    }

    private static void vert(VertexConsumer vc, MatrixStack.Entry e, float x, float y, float z, int color, int light) {
        vc.vertex(e, x, y, z).color(color).texture(0.5f, 0.5f)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, 0f, -1f, 0f);
    }

    private static void quad(VertexConsumer vc, MatrixStack.Entry e, int light,
                             float x1, float y1, float z1, int c1,
                             float x2, float y2, float z2, int c2,
                             float x3, float y3, float z3, int c3,
                             float x4, float y4, float z4, int c4) {
        vert(vc, e, x1, y1, z1, c1, light);
        vert(vc, e, x2, y2, z2, c2, light);
        vert(vc, e, x3, y3, z3, c3, light);
        vert(vc, e, x4, y4, z4, c4, light);
    }

    /** stozek: podstawa (cy) o promieniu r, czubek wyzej o height; czubek mozna przesunac (tipDX, tipDZ) - ugiecie */
    private static void cone(VertexConsumer vc, MatrixStack.Entry e, int light, float cy, float r, float height,
                             int sides, int baseColor, int tipColor, float tipDX, float tipDZ) {
        for (int i = 0; i < sides; i++) {
            double a0 = Math.PI * 2 * i / sides, a1 = Math.PI * 2 * (i + 1) / sides;
            float x0 = (float) Math.cos(a0) * r, z0 = (float) Math.sin(a0) * r;
            float x1 = (float) Math.cos(a1) * r, z1 = (float) Math.sin(a1) * r;
            quad(vc, e, light, x0, cy, z0, baseColor, x1, cy, z1, baseColor,
                    tipDX, cy - height, tipDZ, tipColor, tipDX, cy - height, tipDZ, tipColor);
        }
    }

    private static void disc(VertexConsumer vc, MatrixStack.Entry e, int light, float cy, float r, int sides, int color) {
        for (int i = 0; i < sides; i++) {
            double a0 = Math.PI * 2 * i / sides, a1 = Math.PI * 2 * (i + 1) / sides;
            quad(vc, e, light, 0f, cy, 0f, color,
                    (float) Math.cos(a0) * r, cy, (float) Math.sin(a0) * r, color,
                    (float) Math.cos(a1) * r, cy, (float) Math.sin(a1) * r, color,
                    0f, cy, 0f, color);
        }
    }

    /** plaski pierscien (annulus) na wysokosci cy */
    private static void ring(VertexConsumer vc, MatrixStack.Entry e, int light, float cy, float rIn, float rOut, int sides, int color) {
        for (int i = 0; i < sides; i++) {
            double a0 = Math.PI * 2 * i / sides, a1 = Math.PI * 2 * (i + 1) / sides;
            quad(vc, e, light,
                    (float) Math.cos(a0) * rIn, cy, (float) Math.sin(a0) * rIn, color,
                    (float) Math.cos(a0) * rOut, cy, (float) Math.sin(a0) * rOut, color,
                    (float) Math.cos(a1) * rOut, cy, (float) Math.sin(a1) * rOut, color,
                    (float) Math.cos(a1) * rIn, cy, (float) Math.sin(a1) * rIn, color);
        }
    }

    private static void cylinder(VertexConsumer vc, MatrixStack.Entry e, int light, float yBottom, float yTop,
                                 float r, int sides, int color, boolean cap) {
        for (int i = 0; i < sides; i++) {
            double a0 = Math.PI * 2 * i / sides, a1 = Math.PI * 2 * (i + 1) / sides;
            float x0 = (float) Math.cos(a0) * r, z0 = (float) Math.sin(a0) * r;
            float x1 = (float) Math.cos(a1) * r, z1 = (float) Math.sin(a1) * r;
            quad(vc, e, light, x0, yBottom, z0, color, x1, yBottom, z1, color, x1, yTop, z1, color, x0, yTop, z0, color);
        }
        if (cap) disc(vc, e, light, yTop, r, sides, color);
    }

    // ------------------------------------------------------------------ czapki (z fizyka)

    private static void drawHat(VertexConsumer vc, MatrixStack matrices, int light, String style, String colorName,
                                CosmeticPhysics.Phys ph) {
        int main, dark, accent;
        switch (colorName) {
            case "Black" -> { main = argb(36, 22, 24); dark = argb(18, 10, 11); accent = argb(240, 70, 96); }
            case "Red" -> { main = argb(220, 60, 84); dark = argb(110, 22, 35); accent = argb(255, 200, 204); }
            case "Gold" -> { main = argb(235, 190, 60); dark = argb(160, 115, 25); accent = argb(255, 245, 190); }
            default -> { main = argb(214, 178, 110); dark = argb(150, 112, 62); accent = argb(110, 60, 30); } // Straw
        }
        float top = -0.47f; // gorna powierzchnia glowy (os Y odwrocona)

        // unoszenie przy spadaniu + przechyl wokol podstawy czapki (bezwladnosc)
        matrices.translate(0f, -ph.lift, 0f);
        matrices.translate(0f, top, 0f);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.clamp(ph.swayX * 55f, -25f, 25f)));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(MathHelper.clamp(-ph.swayZ * 55f, -25f, 25f)));
        matrices.translate(0f, -top, 0f);
        MatrixStack.Entry e = matrices.peek();

        switch (style) {
            case "Top Hat" -> {
                disc(vc, e, light, top, 0.52f, 20, dark);
                cylinder(vc, e, light, top, top - 0.55f, 0.28f, 16, main, true);
                cylinder(vc, e, light, top - 0.02f, top - 0.14f, 0.285f, 16, accent, false);
            }
            case "Wizard" -> {
                disc(vc, e, light, top, 0.64f, 20, dark);
                // czubek dodatkowo sie ugina (opada pod grawitacja + ciagnie za ruchem)
                float bendX = ph.swayX * 0.9f;
                float bendZ = ph.swayZ * 0.9f + 0.05f;
                cone(vc, e, light, top, 0.36f, 0.95f, 16, main, dark, bendX, bendZ);
                cylinder(vc, e, light, top - 0.02f, top - 0.12f, 0.365f, 16, accent, false);
            }
            case "Halo" -> {
                // zlota aureola unoszaca sie nad glowa (lekko faluje)
                float bob = (float) Math.sin(System.currentTimeMillis() / 450.0) * 0.02f;
                float hy = top - 0.30f + bob;
                int glow = argb(255, 236, 150);
                ring(vc, e, light, hy, 0.19f, 0.31f, 24, glow);
                ring(vc, e, light, hy - 0.035f, 0.19f, 0.31f, 24, glow);
                cylinder(vc, e, light, hy - 0.035f, hy, 0.31f, 24, mix(glow, argb(255, 255, 255), 0.4f), false);
                cylinder(vc, e, light, hy - 0.035f, hy, 0.19f, 24, argb(210, 170, 70), false);
            }
            case "Horns" -> {
                int hornBase = argb(70, 8, 14), hornTip = argb(235, 40, 60);
                for (int side = -1; side <= 1; side += 2) {
                    matrices.push();
                    matrices.translate(side * 0.24f, top, 0f);
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 22f)); // czubki na zewnatrz
                    cone(vc, matrices.peek(), light, 0f, 0.095f, 0.32f, 10, hornBase, hornTip, 0f, 0f);
                    matrices.pop();
                }
            }
            case "Crown" -> {
                cylinder(vc, e, light, top, top - 0.14f, 0.30f, 20, main, false);
                cylinder(vc, e, light, top - 0.14f, top - 0.16f, 0.305f, 20, dark, false);
                for (int i = 0; i < 5; i++) {
                    double a = Math.PI * 2 * i / 5;
                    matrices.push();
                    matrices.translate((float) Math.cos(a) * 0.30f, top - 0.14f, (float) Math.sin(a) * 0.30f);
                    cone(vc, matrices.peek(), light, 0f, 0.06f, 0.17f, 8, main, accent, 0f, 0f);
                    matrices.pop();
                }
            }
            default -> { // Samurai (kasa)
                cone(vc, e, light, top, 0.66f, 0.24f, 20, dark, main, 0f, 0f);
                disc(vc, e, light, top + 0.02f, 0.66f, 20, dark);
                cone(vc, e, light, top - 0.19f, 0.10f, 0.07f, 10, main, accent, ph.swayX * 0.2f, ph.swayZ * 0.2f);
            }
        }
    }

    // ------------------------------------------------------------------ skrzydla (z fizyka)

    private static void drawWings(VertexConsumer vc, MatrixStack.Entry e, int light, Wings w, CosmeticPhysics.Phys ph) {
        boolean angel = w.style.get().equals("Angel");
        float size = (float) w.size.value;
        float speed = (float) w.flap.value;

        int rootColor = angel ? argb(245, 245, 255) : argb(28, 8, 11);
        int tipColor = angel ? argb(255, 175, 190) : argb(255, 90, 112);
        int feathers = 7;

        for (int side = -1; side <= 1; side += 2) {
            float rx = side * 0.10f, ry = 0.16f, rz = 0.14f;
            for (int k = 0; k < feathers; k++) {
                // rozlozenie: spread > 0 unosi pioropusze, < 0 opuszcza je (grawitacja)
                float phiDeg = 88f - k * 14.5f + ph.spread * 24f;
                float phi = (float) Math.toRadians(phiDeg);
                float len = (1.05f - k * 0.06f) * size;
                // fala machania przechodzi przez kolejne pioropusze (opoznienie fazy)
                float flap = (float) Math.sin(ph.phase * speed - k * 0.5f) * ph.amp * 1.4f + 0.25f + Math.max(0f, ph.spread) * 0.25f;

                float dx = side * (float) Math.cos(phi);
                float dy = -(float) Math.sin(phi);          // w gore = minus
                float tx = rx + dx * len, ty = ry + dy * len;
                float span = Math.abs(tx - rx);
                float tz = rz + (float) Math.sin(flap) * span * 0.9f + side * ph.yawLag * span;
                float px = -dy, py = dx;                    // prostopadle do pioropusza (w plaszczyznie XY)
                float w0 = 0.055f * size, w1 = 0.035f * size;
                float zr = rz + k * 0.002f;

                int c0 = mix(rootColor, tipColor, 0.1f), c1 = mix(rootColor, tipColor, 1.0f);
                quad(vc, e, light,
                        rx + px * w0, ry + py * w0, zr, c0,
                        rx - px * w0, ry - py * w0, zr, c0,
                        tx - px * w1, ty - py * w1, tz, c1,
                        tx + px * w1, ty + py * w1, tz, c1);
            }
        }
    }
}
