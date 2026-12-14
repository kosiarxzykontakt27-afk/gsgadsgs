package dev.vape.client.mixin;

import dev.vape.client.module.ModuleManager;
import dev.vape.client.module.Reach;
import dev.vape.client.module.SafeWalk;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public class PlayerEntityMixin {
    // Reach: wiekszy zasieg blokow i bytow dla lokalnego gracza
    @Inject(method = "getBlockInteractionRange", at = @At("RETURN"), cancellable = true, require = 0)
    private void vape$blockReach(CallbackInfoReturnable<Double> cir) {
        if (Reach.isActive() && (Object) this == MinecraftClient.getInstance().player) {
            cir.setReturnValue(Math.max(cir.getReturnValue(), ModuleManager.REACH.blockReach.value));
        }
    }

    @Inject(method = "getEntityInteractionRange", at = @At("RETURN"), cancellable = true, require = 0)
    private void vape$entityReach(CallbackInfoReturnable<Double> cir) {
        if (Reach.isActive() && (Object) this == MinecraftClient.getInstance().player) {
            cir.setReturnValue(Math.max(cir.getReturnValue(), ModuleManager.REACH.entityReach.value));
        }
    }

    // Safe Walk: nie spadasz z krawedzi (jakby trzymac shift)
    @Inject(method = "clipAtLedge", at = @At("RETURN"), cancellable = true, require = 0)
    private void vape$safeWalk(CallbackInfoReturnable<Boolean> cir) {
        if (SafeWalk.isActive() && (Object) this == MinecraftClient.getInstance().player) {
            cir.setReturnValue(true);
        }
    }
}
