package dev.vape.client.mixin;

import dev.vape.client.module.NameProtect;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    // Name Protect: oznaczamy, ze teraz rysowany jest scoreboard (patrz AbstractTeamMixin)
    @Inject(method = "renderScoreboardSidebar", at = @At("HEAD"), require = 0)
    private void vape$sbStart(CallbackInfo ci) {
        NameProtect.context = NameProtect.CTX_SCOREBOARD;
    }

    @Inject(method = "renderScoreboardSidebar", at = @At("RETURN"), require = 0)
    private void vape$sbEnd(CallbackInfo ci) {
        NameProtect.context = NameProtect.CTX_NONE;
    }
}
