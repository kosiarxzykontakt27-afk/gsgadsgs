package dev.vape.client.cmd;

import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleTypes;

import java.util.Random;

/** Easter egg: komenda .party - fajerwerki i kolorowe nutki wokol Ciebie. */
public final class Party {
    private Party() {}

    private static final Random RANDOM = new Random();
    private static long until;

    public static void start(int seconds) { until = System.currentTimeMillis() + seconds * 1000L; }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || System.currentTimeMillis() > until) return;
        for (int i = 0; i < 4; i++) {
            double a = RANDOM.nextDouble() * Math.PI * 2, r = 0.6 + RANDOM.nextDouble() * 1.4;
            double x = mc.player.getX() + Math.cos(a) * r, z = mc.player.getZ() + Math.sin(a) * r;
            double y = mc.player.getY() + RANDOM.nextDouble() * 2.2;
            if (RANDOM.nextBoolean()) mc.world.addParticle(ParticleTypes.FIREWORK, x, y, z, 0.0, 0.05, 0.0);
            else mc.world.addParticle(ParticleTypes.NOTE, x, y, z, RANDOM.nextDouble(), 0.0, 0.0); // x = kolor nutki
        }
    }
}
