package dev.vape.client.mixin;

import dev.vape.client.module.ModuleManager;
import dev.vape.client.module.NameProtect;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerListHud.class)
public class PlayerListHudMixin {
    // Name Protect: lista graczy (TAB)
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true, require = 0)
    private void vape$nameProtectTab(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        if (NameProtect.isActive() && ModuleManager.NAME_PROTECT.tab.value) {
            cir.setReturnValue(NameProtect.transform(cir.getReturnValue()));
        }
    }
}
