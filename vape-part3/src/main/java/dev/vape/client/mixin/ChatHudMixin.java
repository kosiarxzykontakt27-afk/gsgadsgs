package dev.vape.client.mixin;

import dev.vape.client.module.ModuleManager;
import dev.vape.client.module.NameProtect;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatHud.class)
public class ChatHudMixin {
    // Name Protect: czat
    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
            at = @At("HEAD"), argsOnly = true, require = 0)
    private Text vape$nameProtectChat(Text message) {
        if (NameProtect.isActive() && ModuleManager.NAME_PROTECT.chat.value) {
            return NameProtect.transform(message);
        }
        return message;
    }
}
