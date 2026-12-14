package dev.vape.client.mixin;

import dev.vape.client.module.FreeCam;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setPos(double x, double y, double z);

    // Free Cam: po standardowym update kamery przestawiamy ja na pozycje wolnej kamery
    @Inject(method = "update", at = @At("TAIL"))
    private void vape$freeCam(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView,
                              float tickDelta, CallbackInfo ci) {
        if (FreeCam.isActive()) {
            Vec3d p = FreeCam.getPos(tickDelta);
            this.setPos(p.x, p.y, p.z);
        }
    }

    // Free Cam: "trzecia osoba", zeby bylo widac wlasna postac (stoi w miejscu)
    @Inject(method = "isThirdPerson", at = @At("HEAD"), cancellable = true)
    private void vape$showBody(CallbackInfoReturnable<Boolean> cir) {
        if (FreeCam.isActive()) cir.setReturnValue(true);
    }
}
