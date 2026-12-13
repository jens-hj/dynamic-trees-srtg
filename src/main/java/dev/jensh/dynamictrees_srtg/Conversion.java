package dev.jensh.dynamictrees_srtg;

import com.dtteam.dynamictrees.tree.species.Species;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

final class Conversion {
    static boolean replace(ServerLevel level,BlockPos base, Templates.Match m) {
        Species species=Species.findSpecies(Forest.ID+":"+m.shape().name());
        var branch=species.getFamily().getBranch().orElseThrow();
        Map<BlockPos,Integer> wood=new LinkedHashMap<>();
        Set<BlockPos> leaves=new HashSet<>();
        for(var part:m.shape().parts()) {
            BlockPos p=part.at(m.origin(),m.transform());
            if(!level.hasChunkAt(p)) return false;
            if(!level.getBlockState(p).is(part.block())) continue;
            if(part.radius()>0) wood.put(p,part.radius());
            else leaves.add(p);
        }
        if(!wood.containsKey(base) || wood.containsKey(base.below())) return false;
        // DT traverses face neighbours. Bridge diagonal wood using only free or owned cells.
        Set<BlockPos> linked=new LinkedHashSet<>();
        linked.add(base);
        ArrayDeque<BlockPos> queue=new ArrayDeque<>(linked);
        while(!queue.isEmpty()) {
            var p=queue.remove();
            for(var dir:Direction.values()) {
                var q=p.relative(dir);
                if(wood.containsKey(q) && linked.add(q)) queue.add(q);
            }
            for(var a:Direction.values()) for(var b:Direction.values()) {
                if(a.getAxis()==b.getAxis()) continue;
                var mid=p.relative(a);
                var end=mid.relative(b);
                if(!wood.containsKey(end) || linked.contains(end) || wood.containsKey(mid) ||
                   wood.containsKey(p.relative(b)) || mid.equals(base.below())) continue;
                if(!leaves.contains(mid) && !level.isEmptyBlock(mid)) continue;
                wood.put(mid,Math.min(wood.get(p),wood.get(end)));
                leaves.remove(mid);
                linked.add(mid);
                linked.add(end);
                queue.add(end);
            }
        }
        if(linked.size()!=wood.size()) return false;
        var soil=base.below();
        var original=level.getBlockState(soil);
        if(!species.isAcceptableSoil(original)) {
            if(!(original.getBlock() instanceof dev.terraintool.block.LayerBlock) || !original.getFluidState().isEmpty()) return false;
            level.setBlock(soil,Blocks.DIRT.defaultBlockState(),2);
        }
        if(!species.placeRootyDirtBlock(level,soil,15)) {
            level.setBlock(soil,original,2);
            return false;
        }
        for(var p:linked) level.setBlock(p,branch.getStateForRadius(Math.clamp(wood.get(p),1,8)),2);
        BlockState foliage=species.getLeavesProperties().getDynamicLeavesState(4);
        for(var p:leaves) level.setBlock(p,foliage,2);
        return true;
    }
}
