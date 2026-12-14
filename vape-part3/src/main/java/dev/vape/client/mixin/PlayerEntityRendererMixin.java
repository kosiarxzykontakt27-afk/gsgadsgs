package dev.vape.client.mixin;

import dev.vape.client.render.Cosmetics;
import dev.vape.client.render.CosmeticsFeature;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin {
    // dodajemy nasza warstwe (czapki, skrzydla) do renderera graczy
    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    @SuppressWarnings("unchecked")
    private void vape$addCosmetics(EntityRendererFactory.Context context, boolean slim, CallbackInfo ci) {
        ((LivingEntityRendererInvoker) (Object) this).vape$addFeature(
                new CosmeticsFeature((FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel>) (Object) this));
    }

    // zapamietujemy, ktorego gracza rysujemy (potrzebne, zeby wiedziec czy to Ty)
    @Inject(method = "updateRenderState(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V",
            at = @At("HEAD"), require = 0)
    private void vape$trackPlayer(AbstractClientPlayerEntity player, PlayerEntityRenderState state, float tickDelta, CallbackInfo ci) {
        Cosmetics.current = player;
    }
}
