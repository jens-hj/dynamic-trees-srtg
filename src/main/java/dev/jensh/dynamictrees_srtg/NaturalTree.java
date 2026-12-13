package dev.jensh.dynamictrees_srtg;

import dev.terraintool.block.BranchBlock;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import java.util.*;

/** SRTG's landscape trees are procedural, unlike trees grown by its saplings. */
final class NaturalTree {
    private static String property(BlockState s,String key) {
        var prop=s.getBlock().getStateDefinition().getProperty(key);
        return prop==null?"":s.getValue(prop).toString().toLowerCase(Locale.ROOT);
    }

    private static boolean joins(BlockState s,int x,int y,int z) {
        if(Math.abs(x)+Math.abs(y)+Math.abs(z)==1) {
            var dir=Direction.fromDelta(x,y,z);
            return dir!=null && property(s,dir.getName()).equals("true");
        }
        String id=(z<0?"n":z>0?"s":"")+(x<0?"w":x>0?"e":"")+(y<0?"d":y>0?"u":"");
        return id.length()==2 && Arrays.asList(property(s,"diagonal").split("_")).contains(id);
    }

    private static final Map<Block,Map<Block,Map<String,List<Integer>>>> profiles=new HashMap<>();
    private static void index() {
        for(var group:Templates.templates.values()) for(var shape:group) {
            Block wood=null,leaf=null;
            int height=0;
            for(var p:shape.parts()) {
                if(p.block() instanceof BranchBlock) wood=p.block();
                if(p.radius()==0) leaf=p.block();
                height=Math.max(height,p.y()+1);
            }
            if(wood!=null && leaf!=null) profiles.computeIfAbsent(wood,k->new HashMap<>())
                .computeIfAbsent(leaf,k->new TreeMap<>()).computeIfAbsent(shape.name(),k->new ArrayList<>()).add(height);
        }
    }

    static Templates.Match identify(ServerLevel level,BlockPos base) {
        if(profiles.isEmpty()) index();
        Block trunk=level.getBlockState(base).getBlock();
        var types=profiles.get(trunk);
        if(types==null) return null;
        Map<BlockPos,Integer> wood=new LinkedHashMap<>();
        Map<BlockPos,Block> canopy=new LinkedHashMap<>();
        var pending=new ArrayDeque<BlockPos>();
        pending.add(base);
        int height=0;
        while(!pending.isEmpty()) {
            var p=pending.remove();
            if(wood.containsKey(p)) continue;
            if(wood.size()>=768 || p.getY()<base.getY() || p.getY()-base.getY()>80 ||
                Math.abs(p.getX()-base.getX())>20 || Math.abs(p.getZ()-base.getZ())>20) return null;
            var state=level.getBlockState(p);
            height=Math.max(height,p.getY()-base.getY()+1);
            var radius=state.getBlock().getStateDefinition().getProperty("thickness");
            wood.put(p,radius==null?1:Integer.parseInt(property(state,"thickness")));
            for(int x=-1;x<=1;x++) for(int y=-1;y<=1;y++) for(int z=-1;z<=1;z++) {
                int dist=Math.abs(x)+Math.abs(y)+Math.abs(z);
                if(dist==0 || dist>2) continue;
                var q=p.offset(x,y,z);
                if(!level.hasChunkAt(q)) return null;
                var other=level.getBlockState(q);
                if(other.is(trunk) && (joins(state,x,y,z) || joins(other,-x,-y,-z))) pending.add(q);
                if(types.containsKey(other.getBlock()) && !property(other,"persistent").equals("true"))
                    canopy.put(q,other.getBlock());
            }
        }
        if(wood.size()<3 || height<3 || canopy.size()<2) return null;
        Map<Block,Integer> votes=new HashMap<>();
        for(var b:canopy.values()) votes.merge(b,1,Integer::sum);
        var leaf=Collections.max(votes.entrySet(),Map.Entry.comparingByValue()).getKey();
        if(votes.get(leaf)*2<=canopy.size()) return null;
        canopy.values().removeIf(b->b!=leaf);
        pending.addAll(canopy.keySet());
        while(!pending.isEmpty()) {
            if(canopy.size()>4096) return null;
            var p=pending.remove();
            var state=level.getBlockState(p);
            int distance=state.getOptionalValue(BlockStateProperties.DISTANCE).orElse(1);
            if(distance>=5) continue;
            for(var dir:Direction.values()) {
                var q=p.relative(dir);
                if(!level.hasChunkAt(q) || canopy.containsKey(q)) continue;
                var other=level.getBlockState(q);
                if(other.is(leaf) && !other.getOptionalValue(BlockStateProperties.PERSISTENT).orElse(false)
                    && other.getOptionalValue(BlockStateProperties.DISTANCE).orElse(0)>distance) {
                    canopy.put(q,leaf);
                    pending.add(q);
                }
            }
        }
        // Shared materials require a height comparison. Leave exact ties unresolved.
        String name=null;
        double best=Double.MAX_VALUE;
        for(var e:types.get(leaf).entrySet()) {
            double delta=Math.abs(e.getValue().stream().mapToInt(Integer::intValue).average().orElse(0)-height);
            if(delta<best) { best=delta; name=e.getKey(); }
            else if(delta==best) name=null;
        }
        if(name==null) return null;
        var parts=new ArrayList<Templates.Part>();
        wood.forEach((p,r)->parts.add(part(p.subtract(base),trunk,r)));
        canopy.keySet().forEach(p->parts.add(part(p.subtract(base),leaf,0)));
        return new Templates.Match(new Templates.Shape(name,parts,wood.size()),base,0);
    }

    private static Templates.Part part(BlockPos p,Block b,int r) {
        return new Templates.Part(p.getX(),p.getY(),p.getZ(),b,r);
    }
}
