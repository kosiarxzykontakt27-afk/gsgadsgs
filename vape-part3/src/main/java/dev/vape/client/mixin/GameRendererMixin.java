package dev.vape.client.mixin;

import dev.vape.client.module.CleanView;
import dev.vape.client.module.FreeCam;
import dev.vape.client.module.ModuleManager;
import dev.vape.client.module.Zoom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Shadow
    @Final
    private MinecraftClient client;

    // Free Cam: celownik (cel bicia / stawiania / niszczenia) liczony z pozycji kamery
    @Inject(method = "updateCrosshairTarget", at = @At("TAIL"))
    private void vape$crosshairFromCamera(float tickDelta, CallbackInfo ci) {
        if (!FreeCam.isActive() || client.player == null || client.world == null) return;

        double reach = 4.5;
        Vec3d start = FreeCam.getPos(tickDelta);
        Vec3d look = client.player.getRotationVec(tickDelta);
        Vec3d end = start.add(look.multiply(reach));

        BlockHitResult blockHit = client.world.raycast(new RaycastContext(
                start, end, RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, client.player));

        double blockDist = blockHit.getType() == HitResult.Type.MISS
                ? reach * reach : blockHit.getPos().squaredDistanceTo(start);

        EntityHitResult entityHit = ProjectileUtil.raycast(client.player, start, end,
                new Box(start, end).expand(1.0),
                e -> !e.isSpectator() && e.canHit() && e != client.player,
                blockDist);

        if (entityHit != null) {
            client.crosshairTarget = entityHit;
            client.targetedEntity = entityHit.getEntity();
        } else {
            client.crosshairTarget = blockHit;
            client.targetedEntity = null;
        }
    }

    // Zoom: mniejsze FOV = przyblizenie
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void vape$zoom(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Double> cir) {
        if (Zoom.isActive()) cir.setReturnValue(cir.getReturnValue() / ModuleManager.ZOOM.factor.value);
    }

    // Clean View: bez trzesienia kamery po otrzymaniu obrazen
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void vape$noHurtCam(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (CleanView.isActive() && ModuleManager.CLEAN_VIEW.noHurtCam.value) ci.cancel();
    }
}
