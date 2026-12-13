package dev.jensh.dynamictrees_srtg.mixin;

import com.snissac.sabletrees.block.OriginalBlockEntity;
import com.snissac.sabletrees.block.NotchedLogBlock;
import dev.jensh.dynamictrees_srtg.BranchCut;
import java.util.List;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="com.snissac.sabletrees.client.DynamicWoodModel",remap=false)
abstract class NotchModel {
    @ModifyArg(method="getQuads",at=@At(value="INVOKE",target="Lcom/snissac/sabletrees/client/DynamicWoodModel;retexture(Ljava/util/List;Lnet/minecraft/world/level/block/state/BlockState;)Ljava/util/List;"),index=1)
    private BlockState useLogSprites(BlockState original) { return BranchCut.timber(original); }

    @Inject(method="getQuads",at=@At("RETURN"),cancellable=true)
    private void fitNotch(BlockState state,Direction face,RandomSource random,ModelData model,RenderType layer,
                          CallbackInfoReturnable<List<BakedQuad>> result) {
        if(state==null || !(state.getBlock() instanceof NotchedLogBlock) || result.getReturnValue().isEmpty()) return;
        double scale=BranchCut.scale(model.get(OriginalBlockEntity.ORIGINAL));
        if(scale==1) return;
        result.setReturnValue(result.getReturnValue().stream().map(q->{
            // Sable caches its retextured quads. Never mutate the shared vertex array.
            int[] vertices=q.getVertices().clone();
            for(int i=0;i<vertices.length;i+=vertices.length/4) {
                for(int off=0;off<=2;off+=2) {
                    float v=Float.intBitsToFloat(vertices[i+off]);
                    vertices[i+off]=Float.floatToRawIntBits((float)BranchCut.center(v,scale));
                }
            }
            return new BakedQuad(vertices,q.getTintIndex(),q.getDirection(),q.getSprite(),q.isShade(),q.hasAmbientOcclusion());
        }).toList());
    }
}
