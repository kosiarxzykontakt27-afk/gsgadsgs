package dev.vape.client.mixin;

import dev.vape.client.module.NoPush;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    // No Push: inne byty nie moga Cie odpychac
    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true, require = 0)
    private void vape$noEntityPush(CallbackInfoReturnable<Boolean> cir) {
        if (NoPush.isActive() && (Object) this == MinecraftClient.getInstance().player) {
            cir.setReturnValue(false);
        }
    }
}
