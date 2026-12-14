package dev.vape.client.mixin;

import dev.vape.client.module.Jesus;
import net.minecraft.block.BlockState;
import net.minecraft.block.EntityShapeContext;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FluidBlock.class)
public class FluidBlockMixin {
    // Jesus: woda/lawa jest "twarda" dla Ciebie, gdy stoisz nad nia i nie trzymasz shifta
    @Inject(method = "getCollisionShape", at = @At("RETURN"), cancellable = true, require = 0)
    private void vape$jesus(BlockState state, BlockView world, BlockPos pos, ShapeContext context,
                            CallbackInfoReturnable<VoxelShape> cir) {
        if (!Jesus.isActive() || !(context instanceof EntityShapeContext esc)) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || esc.getEntity() != mc.player || mc.player.isSneaking()) return;
        if (state.get(FluidBlock.LEVEL) != 0) return; // tylko zrodlo wody/lawy

        VoxelShape shape = VoxelShapes.cuboid(0.0, 0.0, 0.0, 1.0, 0.9, 1.0);
        if (context.isAbove(shape, pos, true)) cir.setReturnValue(shape);
    }
}
