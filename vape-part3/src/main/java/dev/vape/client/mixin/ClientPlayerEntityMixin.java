package dev.vape.client.mixin;

import dev.vape.client.module.NoPush;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public class ClientPlayerEntityMixin {
    // No Push: blok nie wypycha Cie z siebie (np. po rzuceniu perly w blok)
    @Inject(method = "pushOutOfBlocks", at = @At("HEAD"), cancellable = true, require = 0)
    private void vape$noBlockPush(double x, double z, CallbackInfo ci) {
        if (NoPush.isActive()) ci.cancel();
    }
}
