package dev.jensh.dynamictrees_srtg.mixin;

import com.snissac.sabletrees.block.OriginalBlockEntity;
import dev.jensh.dynamictrees_srtg.BranchCut;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="com.snissac.sabletrees.block.NotchedLogBlock",remap=false)
abstract class NotchShape {
    // The branch radius lives in the block entity, outside the block-state shape cache.
    @ModifyArg(method="<init>",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/BaseEntityBlock;<init>(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)V"),index=0)
    private static BlockBehaviour.Properties dynamicNotch(BlockBehaviour.Properties properties) {
        return properties.dynamicShape();
    }

    @Inject(method={"getShape","getCollisionShape"},at=@At("RETURN"),cancellable=true)
    private void fitNotch(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx,
                          CallbackInfoReturnable<VoxelShape> result) {
        if(world!=null && world.getBlockEntity(pos) instanceof OriginalBlockEntity data) {
            double scale=BranchCut.scale(data.getOriginal());
            if(scale!=1) result.setReturnValue(BranchCut.fit(result.getReturnValue(),scale));
        }
    }
}
