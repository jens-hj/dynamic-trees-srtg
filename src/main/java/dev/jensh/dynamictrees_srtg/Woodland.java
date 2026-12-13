package dev.jensh.dynamictrees_srtg;

import com.dtteam.dynamictrees.tree.species.Species;
import dev.terraintool.block.TreeSaplingBlock;
import dev.terraintool.world.ContinentsChunkGenerator;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.*;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;

final class Woodland {
    private final ModConfigSpec.BooleanValue replace,plant;
    private final Deque<BlockPos> roots=new ArrayDeque<>();
    private int converted,skipped;

    Woodland(ModContainer container) {
        var config=new ModConfigSpec.Builder();
        replace=config.define("replaceWorldgenTrees",true);
        plant=config.define("replaceSrtgSaplingGrowth",true);
        container.registerConfig(ModConfig.Type.COMMON,config.build());
        NeoForge.EVENT_BUS.addListener(this::loaded);
        NeoForge.EVENT_BUS.addListener(this::placed);
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::commands);
        NeoForge.EVENT_BUS.addListener(this::stop);
    }

    private void placed(BlockEvent.EntityPlaceEvent e) {
        if(!plant.get() || !(e.getLevel() instanceof ServerLevel level) ||
           !(e.getPlacedBlock().getBlock() instanceof TreeSaplingBlock sapling) ||
           sapling.species().equals("saguaro")) return;
        var species=Species.findSpecies(Forest.ID+":"+sapling.species());
        var pos=e.getPos().immutable();
        level.getServer().executeIfPossible(()->{
            if(!level.hasChunkAt(pos) || !level.getBlockState(pos).is(sapling)) return;
            if(species.isAcceptableSoil(level,pos.below(),level.getBlockState(pos.below())))
                species.getSapling().ifPresent(s->level.setBlockAndUpdate(pos,s.defaultBlockState()));
        });
    }

    private void loaded(ChunkEvent.Load event) {
        if(!replace.get() || !event.isNewChunk() || !(event.getChunk() instanceof LevelChunk chunk)
            || !(event.getLevel() instanceof ServerLevel level) || level!=level.getServer().overworld()
            || !(level.getChunkSource().getGenerator() instanceof ContinentsChunkGenerator)) return;
        // Only collect candidate coordinates from the new chunk, never request neighbours during load.
        var cp=chunk.getPos();
        var cursor=new BlockPos.MutableBlockPos();
        for(int i=0;i<chunk.getSections().length;i++) {
            var section=chunk.getSection(i);
            if(!section.maybeHas(s->Templates.templates.containsKey(s.getBlock()))) continue;
            for(int x=0;x<16;x++) for(int z=0;z<16;z++) for(int y=0;y<16;y++) {
                if(!Templates.templates.containsKey(section.getBlockState(x,y,z).getBlock())) continue;
                cursor.set(cp.getMinBlockX()+x,(chunk.getSectionYFromSectionIndex(i)<<4)+y,cp.getMinBlockZ()+z);
                var soil=chunk.getBlockState(cursor.below());
                if(soil.isAir() || Templates.templates.containsKey(soil.getBlock()) ||
                   !(soil.is(net.minecraft.tags.BlockTags.DIRT) || soil.is(net.minecraft.tags.BlockTags.SAND)
                    || soil.getBlock() instanceof dev.terraintool.block.LayerBlock)) continue;
                if(roots.size()<8192) roots.add(cursor.immutable());
            }
        }
    }

    private void tick(ServerTickEvent.Post e) {
        var level=e.getServer().overworld();
        long stop=System.nanoTime()+2_000_000;
        int budget=Math.min(16,roots.size());
        while(budget-->0 && System.nanoTime()<stop) {
            var base=roots.remove();
            if(!level.hasChunkAt(base)) {skipped++;continue;}
            if(!level.hasChunksAt(base.offset(-14,0,-14),base.offset(14,0,14))) {
                roots.add(base);
                continue;
            }
            var match=Templates.identify(level,base);
            if(match==null) match=NaturalTree.identify(level,base);
            if(match!=null && Conversion.replace(level,base,match)) converted++;
            else skipped++;
        }
    }

    private void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("srtgtrees").requires(s->s.hasPermission(2)).executes(c->{
            c.getSource().sendSuccess(()->Component.literal("Converted "+converted+" skipped "+skipped+" queued "+roots.size()),false);
            return converted;
        }));
    }

    private void stop(ServerStoppedEvent event) {
        roots.clear(); converted=skipped=0;
    }
}
