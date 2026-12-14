package dev.vape.client.mixin;

import dev.vape.client.module.FullBright;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SimpleOption.class)
public class SimpleOptionMixin<T> {
    // Full Bright: gra widzi gamma = 15 (zapisane ustawienie w options.txt sie nie zmienia)
    @Inject(method = "getValue", at = @At("RETURN"), cancellable = true)
    @SuppressWarnings("unchecked")
    private void vape$fullBright(CallbackInfoReturnable<T> cir) {
        if (!FullBright.isActive()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.options != null && (Object) this == mc.options.getGamma()) {
            cir.setReturnValue((T) (Object) Double.valueOf(15.0));
        }
    }
}
