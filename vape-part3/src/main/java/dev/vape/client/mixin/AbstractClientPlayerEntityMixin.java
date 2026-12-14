package dev.vape.client.mixin;

import dev.vape.client.module.Capes;
import dev.vape.client.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public class AbstractClientPlayerEntityMixin {
    // Capes: podmieniamy peleryne w teksturach skina
    @Inject(method = "getSkinTextures", at = @At("RETURN"), cancellable = true, require = 0)
    private void vape$cape(CallbackInfoReturnable<SkinTextures> cir) {
        Capes capes = ModuleManager.CAPES;
        if (!capes.isEnabled()) return;
        boolean local = (Object) this == MinecraftClient.getInstance().player;
        if (!local && !capes.everyone.value) return;

        SkinTextures o = cir.getReturnValue();
        cir.setReturnValue(new SkinTextures(o.texture(), o.textureUrl(), capes.texture(),
                o.elytraTexture(), o.model(), o.secure()));
    }
}
