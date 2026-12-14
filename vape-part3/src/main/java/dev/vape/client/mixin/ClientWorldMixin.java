package dev.vape.client.mixin;

import dev.vape.client.module.CustomSky;
import dev.vape.client.module.ModuleManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.class)
public class ClientWorldMixin {
    // Custom Sky: kolor nieba. Obslugujemy oba mozliwe typy zwracane (int RGB albo Vec3d), zeby nie wywalic gry.
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true, require = 0)
    private void vape$skyColor(Vec3d cameraPos, float tickDelta, CallbackInfoReturnable<Object> cir) {
        if (!CustomSky.isActive()) return;
        int rgb = ModuleManager.CUSTOM_SKY.rgb();
        Object current = cir.getReturnValue();
        if (current instanceof Integer) {
            cir.setReturnValue(0xFF000000 | rgb);
        } else if (current instanceof Vec3d) {
            cir.setReturnValue(new Vec3d(((rgb >> 16) & 255) / 255.0, ((rgb >> 8) & 255) / 255.0, (rgb & 255) / 255.0));
        }
    }
}
