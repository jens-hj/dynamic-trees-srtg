package dev.jensh.dynamictrees_srtg;

import com.google.gson.*;
import dev.terraintool.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.server.level.ServerLevel;
import java.io.*;
import java.util.*;

final class Templates {
    record Part(int x,int y,int z,Block block,int radius) {
        BlockPos at(BlockPos base,int transform) {
            int dx=(transform&1)==0?x:-x, dz=(transform&2)==0?z:-z;
            return (transform&4)==0?base.offset(dx,y,dz):base.offset(dz,y,dx);
        }
    }
    record Shape(String name,List<Part> parts,int woody) {}
    record Match(Shape shape,BlockPos origin,int transform) {}
    static final Map<Block,List<Shape>> templates = load();

    private static Map<Block,List<Shape>> load() {
        Map<Block,List<Shape>> result=new HashMap<>();
        for(String name:ModBlocks.SAPLINGS.keySet()) {
            if(name.equals("saguaro")) continue;
            try(var in=ModBlocks.class.getResourceAsStream("/tree_library/"+name+".json")) {
                if(in==null) throw new IOException("Missing template "+name);
                var tree=JsonParser.parseReader(new InputStreamReader(in)).getAsJsonObject();
                for(var variant:tree.getAsJsonArray("variants")) {
                    var v=variant.getAsJsonObject();
                    var palette=v.getAsJsonArray("palette");
                    var a=v.getAsJsonArray("blocks");
                    List<Part> parts=new ArrayList<>();
                    int woody=0;
                    Block root=null;
                    for(int i=0;i<a.size();i+=4) {
                        String state=palette.get(a.get(i+3).getAsInt()).getAsString();
                        Block block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse(state.split("\\[",2)[0]));
                        int t=state.indexOf("thickness=");
                        int radius=state.contains("_foliage")?0:t<0?8:Character.digit(state.charAt(t+10),10);
                        Part p=new Part(a.get(i).getAsInt(),a.get(i+1).getAsInt(),a.get(i+2).getAsInt(),block,radius);
                        if(p.x==0 && p.y==0 && p.z==0) root=block;
                        if(radius>0) woody++;
                        parts.add(p);
                    }
                    parts.sort(Comparator.comparingInt((Part p)->p.radius==0?1:0).thenComparingInt(p->-p.y));
                    if(root!=null) result.computeIfAbsent(root,k->new ArrayList<>()).add(new Shape(name,parts,woody));
                }
            } catch(IOException e) { throw new UncheckedIOException(e); }
        }
        return result;
    }

    // Require a recognizable crown as well as a matching trunk. A log alone is never sufficient.
    static Match identify(ServerLevel level,BlockPos bottom) {
        var shapes=templates.get(level.getBlockState(bottom).getBlock());
        if(shapes==null) return null;
        Match best=null;
        double high=.89;
        boolean tie=false;
        for(var shape:shapes) for(int offset=0;offset<=1;offset++) for(int rot=0;rot<8;rot++) {
            var origin=bottom.above(offset);
            int hits=0,miss=0,leaves=0;
            for(var p:shape.parts) {
                var pos=p.at(origin,rot);
                if(!level.hasChunkAt(pos)) break;
                if(level.getBlockState(pos).is(p.block)) {
                    hits++;
                    if(p.radius==0) leaves++;
                } else if(++miss>(1-high)*shape.parts.size()+1 || (p.radius>0 && miss>Math.max(1,shape.woody/12))) break;
            }
            double score=(double)hits/shape.parts.size();
            if(leaves<2 || score<high) continue;
            if(score==high && best!=null) {
                if(!shape.name.equals(best.shape.name)) tie=true;
            } else {
                high=score;
                best=new Match(shape,origin,rot);
                tie=false;
            }
        }
        return tie?null:best;
    }
}
