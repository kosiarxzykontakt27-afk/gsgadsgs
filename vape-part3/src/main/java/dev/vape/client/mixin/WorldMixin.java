package dev.vape.client.mixin;

import dev.vape.client.module.CleanView;
import dev.vape.client.module.CustomSky;
import dev.vape.client.module.ModuleManager;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public class WorldMixin {
    // Custom Sky: gwiazdy widoczne przez caly dzien
    @Inject(method = "getStarBrightness", at = @At("RETURN"), cancellable = true, require = 0)
    private void vape$stars(float tickDelta, CallbackInfoReturnable<Float> cir) {
        if (CustomSky.isActive() && ModuleManager.CUSTOM_SKY.stars.value) {
            cir.setReturnValue(1.0f);
        }
    }

    // Clean View: brak deszczu i burz
    @Inject(method = "getRainGradient", at = @At("RETURN"), cancellable = true, require = 0)
    private void vape$rain(float delta, CallbackInfoReturnable<Float> cir) {
        if (CleanView.isActive() && ModuleManager.CLEAN_VIEW.noWeather.value) cir.setReturnValue(0.0f);
    }

    @Inject(method = "getThunderGradient", at = @At("RETURN"), cancellable = true, require = 0)
    private void vape$thunder(float delta, CallbackInfoReturnable<Float> cir) {
        if (CleanView.isActive() && ModuleManager.CLEAN_VIEW.noWeather.value) cir.setReturnValue(0.0f);
    }
}
