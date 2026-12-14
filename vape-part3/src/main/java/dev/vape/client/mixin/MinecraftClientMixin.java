package dev.vape.client.mixin; // zmien na swoj pakiet

import dev.vape.client.auth.VapeAuth;
import dev.vape.client.screen.VapeLoginScreen;
import dev.vape.client.screen.VapeTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen vape$replaceTitle(Screen screen) {
        if (screen instanceof TitleScreen) {
            return VapeAuth.authenticated ? new VapeTitleScreen() : new VapeLoginScreen();
        }
        return screen;
    }
}
