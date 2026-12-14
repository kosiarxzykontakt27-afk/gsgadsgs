package dev.vape.client.mixin;

import dev.vape.client.module.AirStuck;
import dev.vape.client.module.ESP;
import dev.vape.client.module.Hitboxes;
import dev.vape.client.module.ModuleManager;
import dev.vape.client.module.NoClip;
import dev.vape.client.module.FreeCam;
import dev.vape.client.module.NoPush;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Unique
    private Vec3d vape$velBeforeFluid;

    @Unique
    private boolean vape$isLocalPlayer() {
        return (Object) this == MinecraftClient.getInstance().player;
    }

    // ---- Air Stuck: lokalny gracz nie przesuwa sie wcale
    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void vape$airStuck(MovementType type, Vec3d movement, CallbackInfo ci) {
        if (AirStuck.isActive() && vape$isLocalPlayer()) {
            ((Entity) (Object) this).setVelocity(Vec3d.ZERO);
            ci.cancel();
        }
    }

    // ---- Free Cam: cialo nie rusza sie poziomo ani nie skacze (kamera lata osobno), grawitacja dziala
    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true)
    private Vec3d vape$freeCamBody(Vec3d movement) {
        if (FreeCam.isActive() && vape$isLocalPlayer()) {
            Entity self = (Entity) (Object) this;
            Vec3d v = self.getVelocity();
            self.setVelocity(0, Math.min(v.y, 0), 0);
            return new Vec3d(0, Math.min(movement.y, 0), 0);
        }
        return movement;
    }

    // ---- No Push: prady wody i lawy (zapamietujemy predkosc przed i przywracamy po)
    @Inject(method = "updateMovementInFluid", at = @At("HEAD"), require = 0)
    private void vape$fluidHead(TagKey<Fluid> tag, double speed, CallbackInfoReturnable<Boolean> cir) {
        if (NoPush.isActive() && vape$isLocalPlayer()) {
            vape$velBeforeFluid = ((Entity) (Object) this).getVelocity();
        }
    }

    @Inject(method = "updateMovementInFluid", at = @At("RETURN"), require = 0)
    private void vape$fluidReturn(TagKey<Fluid> tag, double speed, CallbackInfoReturnable<Boolean> cir) {
        if (vape$velBeforeFluid != null) {
            ((Entity) (Object) this).setVelocity(vape$velBeforeFluid);
            vape$velBeforeFluid = null;
        }
    }

    // ---- ESP: inni gracze swieca (kontur przez sciany)
    @Inject(method = "isGlowing", at = @At("HEAD"), cancellable = true, require = 0)
    private void vape$esp(CallbackInfoReturnable<Boolean> cir) {
        if (ESP.isActive() && (Object) this instanceof PlayerEntity && !vape$isLocalPlayer()) {
            cir.setReturnValue(true);
        }
    }

    // ---- Hitboxes: wiekszy margines trafienia innych graczy
    @Inject(method = "getTargetingMargin", at = @At("RETURN"), cancellable = true, require = 0)
    private void vape$hitboxes(CallbackInfoReturnable<Float> cir) {
        if (Hitboxes.isActive() && (Object) this instanceof PlayerEntity && !vape$isLocalPlayer()) {
            cir.setReturnValue(cir.getReturnValue() + (float) ModuleManager.HITBOXES.expand.value);
        }
    }

    // ---- No Clip: kolizje wylaczone dla lokalnego gracza
    @Inject(method = "move", at = @At("HEAD"))
    private void vape$noClip(MovementType type, Vec3d movement, CallbackInfo ci) {
        if (NoClip.isActive() && vape$isLocalPlayer()) {
            ((Entity) (Object) this).noClip = true;
        }
    }
}
