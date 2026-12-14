package dev.vape.client.mixin;

import dev.vape.client.module.ModuleManager;
import dev.vape.client.module.NameProtect;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    // Name Protect: nametagi nad glowami
    @ModifyVariable(method = "renderLabelIfPresent", at = @At("HEAD"), argsOnly = true, require = 0)
    private Text vape$nameProtectNametag(Text text) {
        if (NameProtect.isActive() && ModuleManager.NAME_PROTECT.nametags.value) {
            return NameProtect.transform(text);
        }
        return text;
    }
}
