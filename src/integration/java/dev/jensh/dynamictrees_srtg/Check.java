package dev.jensh.dynamictrees_srtg;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import com.dtteam.dynamictrees.tree.species.Species;
import dev.terraintool.block.ModBlocks;

@GameTestHolder(Forest.ID)
@PrefixGameTestTemplate(false)
public class Check {
    @GameTest(template="empty")
    public static void registry(GameTestHelper h) {
        int count=0;
        for(String name: ModBlocks.SAPLINGS.keySet()) {
            if(name.equals("saguaro")) continue;
            var species=Species.findSpecies(Forest.ID+":"+name);
            h.assertTrue(species.hasSeed() && species.getSapling().isPresent() &&
                species.getFamily().getBranch().isPresent() && species.getLeavesBlock().isPresent(),name);
            count++;
        }
        h.assertTrue(count==60,"species count: "+count);
        h.succeed();
    }
    @GameTest(template="empty")
    public static void growth(GameTestHelper h) {
        var level=h.getLevel();
        var pos=h.absolutePos(new net.minecraft.core.BlockPos(4,2,4));
        var s=Species.findSpecies(Forest.ID+":red_oak");
        level.setBlockAndUpdate(pos.below(),net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState());
        h.assertTrue(s.plantSapling(level,pos,true),"plant failed");
        s.getSapling().orElseThrow().performBonemeal(level,level.random,pos,level.getBlockState(pos));
        h.assertTrue(level.getBlockState(pos).is(s.getFamily().getBranch().orElseThrow()),"no branch");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void naturalOak(GameTestHelper h) {
        var level=h.getLevel();
        var pos=h.absolutePos(new net.minecraft.core.BlockPos(4,2,4));
        var shape=Templates.templates.values().stream().flatMap(java.util.Collection::stream)
            .filter(v->v.name().equals("red_oak")).findFirst().orElseThrow();
        for(var part:shape.parts()) level.setBlock(part.at(pos,3),part.block().defaultBlockState(),2);
        var base=pos.below();
        level.setBlock(base.below(),net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(),2);
        var m=Templates.identify(level,base);
        h.assertTrue(m!=null && m.shape().name().equals("red_oak"),"oak match failed");
        h.assertTrue(Conversion.replace(level,base,m),"oak conversion failed");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void layeredGrowth(GameTestHelper h) {
        var level=h.getLevel();
        var pos=h.absolutePos(new net.minecraft.core.BlockPos(4,3,4));
        var ground=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
            net.minecraft.resources.ResourceLocation.parse("terraintool:grass_layer"));
        level.setBlock(pos.below(2),net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(),2);
        for(String name:ModBlocks.SAPLINGS.keySet()) {
            if(name.equals("saguaro")) continue;
            var species=Species.findSpecies(Forest.ID+":"+name);
            for(int y=0;y<4;y++) level.setBlock(pos.above(y),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),2);
            level.setBlock(pos.below(),ground.defaultBlockState(),2);
            h.assertTrue(species.plantSapling(level,pos,true),"plant failed "+name);
            species.getSapling().orElseThrow().performBonemeal(level,level.random,pos,level.getBlockState(pos));
            h.assertTrue(level.getBlockState(pos).is(species.getFamily().getBranch().orElseThrow()),"no branch "+name);
        }
        h.succeed();
    }
    // The local sample contains relative block states only and is never bundled.
    @GameTest(template="empty")
    public static void procedural(GameTestHelper h) throws Exception {
        var path=java.nio.file.Path.of("../build/sample.tsv");
        var level=h.getLevel();
        var pos=h.absolutePos(new net.minecraft.core.BlockPos(4,22,4));
        level.setBlock(pos.below(),net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(),2);
        if(java.nio.file.Files.exists(path)) {
            for(String line:java.nio.file.Files.readAllLines(path)) {
                var parts=line.split(" ");
                var block=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(parts[3]));
                var state=block.defaultBlockState();
                for(int i=4;i<parts.length;i++) {
                    var pair=parts[i].split("=");
                    state=property(state,block.getStateDefinition().getProperty(pair[0]),pair[1]);
                }
                level.setBlock(pos.offset(Integer.parseInt(parts[0]),Integer.parseInt(parts[1]),Integer.parseInt(parts[2])),state,2);
            }
        } else {
            var wood=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("terraintool:oak_branch"));
            var group=Templates.templates.get(wood);
            var leaf=group.getFirst().parts().stream().filter(p->p.radius()==0).findFirst().orElseThrow().block();
            for(int y=0;y<5;y++) level.setBlock(pos.above(y),property(wood.defaultBlockState(),
                wood.getStateDefinition().getProperty("up"),"true"),2);
            for(var d:net.minecraft.core.Direction.Plane.HORIZONTAL)
                level.setBlock(pos.above(4).relative(d),leaf.defaultBlockState(),2);
        }
        var match=NaturalTree.identify(level,pos);
        h.assertTrue(match!=null,"No procedural tree found");
        h.assertTrue(Conversion.replace(level,pos,match),"Failed to convert "+match.shape().name());
        h.succeed();
    }
    private static <T extends Comparable<T>> net.minecraft.world.level.block.state.BlockState property(
        net.minecraft.world.level.block.state.BlockState state,
        net.minecraft.world.level.block.state.properties.Property<T> prop,String value) {
        return state.setValue(prop,prop.getValue(value).orElseThrow());
    }
    @GameTest(template="empty")
    public static void notch(GameTestHelper h) {
        var world=h.getLevel();
        var pos=h.absolutePos(new net.minecraft.core.BlockPos(4,4,4));
        var registry=net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        var oak=registry.get(net.minecraft.resources.ResourceLocation.parse("terraintool:oak_branch"));
        var notch=registry.get(net.minecraft.resources.ResourceLocation.parse("sabletrees:notched_log"));
        if(!notch.defaultBlockState().isAir()) world.setBlock(pos,notch.defaultBlockState(),2);
        for(int i=1;i<=7;i++) {
            var branch=property(oak.defaultBlockState(),oak.getStateDefinition().getProperty("thickness"),""+i);
            h.assertTrue(BranchCut.timber(branch).is(net.minecraft.world.level.block.Blocks.OAK_LOG),"no end grain");
            var shape=BranchCut.fit(net.minecraft.world.phys.shapes.Shapes.block(),BranchCut.scale(branch));
            if(!notch.defaultBlockState().isAir()) {
                var data=(com.snissac.sabletrees.block.OriginalBlockEntity)world.getBlockEntity(pos);
                data.setOriginal(branch);
                shape=world.getBlockState(pos).getShape(world,pos);
                h.assertTrue(world.getBlockState(pos).getCollisionShape(world,pos).bounds().getXsize()==i/8.0,"collision "+i);
            }
            h.assertTrue(shape.bounds().getXsize()==i/8.0 && shape.bounds().getZsize()==i/8.0,"width "+i);
        }
        h.succeed();
    }
}
