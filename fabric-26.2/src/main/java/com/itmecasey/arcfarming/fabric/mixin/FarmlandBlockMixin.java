package com.itmecasey.arcfarming.fabric.mixin;

import com.itmecasey.arcfarming.logic.Fields;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric has no trample event: farmland in a Hydro-Pylon's field does not turn to dirt under an entity. */
@Mixin(FarmlandBlock.class)
public abstract class FarmlandBlockMixin {
    @Inject(method = "turnToDirt", at = @At("HEAD"), cancellable = true)
    private static void arcfarming$keepField(Entity entity, BlockState state, Level level, BlockPos pos, CallbackInfo ci) {
        if (entity != null && level instanceof ServerLevel server && Fields.protects(server, pos)) {
            ci.cancel();
        }
    }
}
