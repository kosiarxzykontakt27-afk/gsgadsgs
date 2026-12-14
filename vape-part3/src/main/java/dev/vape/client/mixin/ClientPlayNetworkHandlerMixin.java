package dev.vape.client.mixin;

import dev.vape.client.cmd.Commands;
import dev.vape.client.module.AutoLever;
import dev.vape.client.module.Blink;
import dev.vape.client.module.NoFall;
import dev.vape.client.module.ModuleManager;
import dev.vape.client.module.Velocity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class ClientPlayNetworkHandlerMixin {
    // Auto Lever: reakcja w momencie przyjscia pakietu z nowym blokiem (TAIL = juz na glownym watku)
    @Inject(method = "onBlockUpdate", at = @At("TAIL"), require = 0)
    private void vape$autoLever(BlockUpdateS2CPacket packet, CallbackInfo ci) {
        AutoLever.onBlockUpdate(packet.getPos(), packet.getState());
    }

    // Velocity: po ustawieniu predkosci przez serwer (knockback) skalujemy ja wg ustawien
    @Inject(method = "onEntityVelocityUpdate", at = @At("TAIL"), require = 0)
    private void vape$velocity(EntityVelocityUpdateS2CPacket packet, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Velocity.isActive() || mc.player == null || packet.getEntityId() != mc.player.getId()) return;
        double h = ModuleManager.VELOCITY.horizontal.value / 100.0;
        double v = ModuleManager.VELOCITY.vertical.value / 100.0;
        Vec3d vel = mc.player.getVelocity();
        mc.player.setVelocity(vel.x * h, vel.y * v, vel.z * h);
    }

    // Blink (zatrzymuje pakiety ruchu) i No Fall (zmienia flage onGround)
    @Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true, require = 0)
    private void vape$packets(Packet<?> packet, CallbackInfo ci) {
        if (Blink.isActive() && packet instanceof PlayerMoveC2SPacket) {
            Blink.QUEUE.add(packet);
            ci.cancel();
            return;
        }
        NoFall.modify(packet);
    }

    // Komendy czatowe (.help, .toggle ...) nie wychodza na serwer
    @Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true, require = 0)
    private void vape$commands(String content, CallbackInfo ci) {
        if (Commands.handle(content)) ci.cancel();
    }
}
