package dev.vape.client.render;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Prosta fizyka dodatkow: sprezyny z tlumieniem + bezwladnosc.
 * Dla kazdego gracza trzymamy stan, ktory sie aktualizuje raz na klatke (niezaleznie od FPS).
 *  - czapka: przechyla sie przeciwnie do ruchu, "unosi" przy spadaniu, czubek (wizard) sie ugina,
 *  - skrzydla: opadaja gdy stoisz, rozkladaja sie przy spadaniu, zginaja do tylu przy biegu, falowanie pioropuszy,
 *    "zostaja z tylu" przy obrocie.
 */
public final class CosmeticPhysics {
    private CosmeticPhysics() {}

    public static final class Phys {
        public float swayX, swayZ, swayVX, swayVZ;   // przechyl czapki (lewo-prawo / przod-tyl)
        public float lift, liftV;                    // pionowe "unoszenie" czapki
        public float spread, spreadV;                // rozlozenie skrzydel: -1 zlozone/opadniete ... +1 uniesione
        public float yawLag, yawLagV;                // skrzydla zostaja z tylu przy obrocie
        public float phase;                          // faza machania
        public float amp;                            // amplituda machania
        long lastNanos;
        float lastYaw;
        boolean init;
        long lastSeen;
    }

    private static final Map<Integer, Phys> STATES = new HashMap<>();
    private static long lastCleanup;

    private static float spring(float pos, float vel, float target, float k, float c, float dt, float[] out) {
        vel += ((target - pos) * k - vel * c) * dt;
        pos += vel * dt;
        out[0] = vel;
        return pos;
    }

    /** Aktualizuje (raz na klatke) i zwraca stan fizyki gracza. */
    public static Phys update(AbstractClientPlayerEntity p, float strength) {
        long now = System.nanoTime();
        Phys s = STATES.computeIfAbsent(p.getId(), k -> new Phys());
        s.lastSeen = now;

        float dt = s.init ? (now - s.lastNanos) / 1.0e9f : 0.016f;
        if (dt < 0.0005f) return s; // juz policzone w tej klatce (czapka + skrzydla wolaja po kolei)
        dt = Math.min(dt, 0.05f);
        s.lastNanos = now;

        // predkosc w blokach/s (z roznicy pozycji miedzy tickami)
        double vx = (p.getX() - p.prevX) * 20.0;
        double vy = (p.getY() - p.prevY) * 20.0;
        double vz = (p.getZ() - p.prevZ) * 20.0;

        float yaw = p.getBodyYaw();
        double psi = Math.toRadians(yaw);
        float forward = (float) (vx * -Math.sin(psi) + vz * Math.cos(psi));
        float right = (float) (vx * -Math.cos(psi) + vz * -Math.sin(psi));
        float speed = (float) Math.sqrt(vx * vx + vz * vz);

        float[] o = new float[1];

        // ---- czapka (ruch do przodu -> czubek leci do tylu, ruch w prawo -> czubek w lewo)
        float tx = MathHelper.clamp(right * 0.07f, -0.4f, 0.4f) * strength;
        float tz = MathHelper.clamp(forward * 0.07f, -0.4f, 0.4f) * strength;
        s.swayX = spring(s.swayX, s.swayVX, tx, 90f, 8f, dt, o); s.swayVX = o[0];
        s.swayZ = spring(s.swayZ, s.swayVZ, tz, 90f, 8f, dt, o); s.swayVZ = o[0];

        float liftTarget = MathHelper.clamp((float) (-vy * 0.012), -0.12f, 0.2f) * strength;
        s.lift = spring(s.lift, s.liftV, liftTarget, 110f, 9f, dt, o); s.liftV = o[0];

        // ---- skrzydla
        boolean falling = vy < -2.5 && !p.isOnGround();
        float spreadTarget;
        if (p.isSneaking()) spreadTarget = -0.7f;                 // zlozone
        else if (falling) spreadTarget = 1.0f;                   // uniesione przy spadaniu
        else if (speed > 1.0f) spreadTarget = 0.25f + Math.min(speed / 12f, 0.35f); // bieg: lekko do tylu
        else spreadTarget = -0.3f;                               // stoisz: opadaja pod wlasnym ciezarem
        s.spread = spring(s.spread, s.spreadV, spreadTarget * strength, 38f, 7f, dt, o); s.spreadV = o[0];

        float activity = MathHelper.clamp(speed / 6f + (falling ? 0.9f : 0f), 0f, 1.3f);
        s.phase += dt * (2.5f + 7.5f * activity);
        float ampTarget = 0.12f + 0.38f * activity;
        s.amp += (ampTarget - s.amp) * Math.min(1f, dt * 6f);

        // ---- obrot ciala -> skrzydla zostaja w tyle
        float yawRate = s.init ? MathHelper.wrapDegrees(yaw - s.lastYaw) / dt : 0f;
        float lagTarget = MathHelper.clamp(-yawRate * 0.0016f, -0.5f, 0.5f) * strength;
        s.yawLag = spring(s.yawLag, s.yawLagV, lagTarget, 70f, 8f, dt, o); s.yawLagV = o[0];
        s.lastYaw = yaw;

        s.init = true;

        // sprzatanie nieaktywnych stanow co kilka sekund
        if (now - lastCleanup > 5_000_000_000L) {
            lastCleanup = now;
            Iterator<Phys> it = STATES.values().iterator();
            while (it.hasNext()) if (now - it.next().lastSeen > 5_000_000_000L) it.remove();
        }
        return s;
    }
}
