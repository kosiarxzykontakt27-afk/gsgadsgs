package dev.vape.client.mixin;

import dev.vape.client.module.ModuleManager;
import dev.vape.client.module.NameProtect;
import net.minecraft.scoreboard.AbstractTeam;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractTeam.class)
public class AbstractTeamMixin {
    // Name Protect: linie scoreboardu (prefix + nick + suffix)
    @Inject(method = "decorateName(Lnet/minecraft/scoreboard/AbstractTeam;Lnet/minecraft/text/Text;)Lnet/minecraft/text/MutableText;",
            at = @At("RETURN"), cancellable = true, require = 0)
    private static void vape$nameProtectScoreboard(AbstractTeam team, Text name, CallbackInfoReturnable<MutableText> cir) {
        if (NameProtect.isActive() && NameProtect.context == NameProtect.CTX_SCOREBOARD
                && ModuleManager.NAME_PROTECT.scoreboard.value) {
            cir.setReturnValue(Text.empty().append(NameProtect.transform(cir.getReturnValue())));
        }
    }
}
