package dev.jensh.dynamictrees_srtg;

import com.snissac.sabletrees.block.OriginalBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import java.util.*;

@EventBusSubscriber(modid=Forest.ID,value=Dist.CLIENT)
public class ClientCheck {
    private static boolean ran;
    @SubscribeEvent
    public static void verify(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        if(ran || mc.getOverlay()!=null || mc.screen==null || !Boolean.getBoolean("srtg.checkNotch")) return;
        ran=true;
        try {
            var registry=BuiltInRegistries.BLOCK;
            var notch=registry.get(ResourceLocation.parse("sabletrees:notched_log")).defaultBlockState();
            var model=mc.getBlockRenderer().getBlockModel(notch);
            var oak=registry.get(ResourceLocation.parse("terraintool:oak_branch"));
            var data=ModelData.builder().with(OriginalBlockEntity.ORIGINAL,oak.defaultBlockState()
                .setValue((IntegerProperty)oak.getStateDefinition().getProperty("thickness"),4)).build();
            var sprites=new HashSet<String>();
            var faces=new ArrayList<>(List.of(Direction.values()));
            faces.add(null);
            float min=1,max=0;
            for(var side:faces) for(var quad:model.getQuads(notch,side,RandomSource.create(0),data,null)) {
                sprites.add(quad.getSprite().contents().name().getPath());
                var a=quad.getVertices();
                for(int i=0;i<a.length;i+=a.length/4) for(int off:new int[]{0,2}) {
                    float v=Float.intBitsToFloat(a[i+off]);
                    min=Math.min(min,v); max=Math.max(max,v);
                }
            }
            System.out.println("Notch model "+model.getClass()+" bounds "+min+" "+max+" textures "+sprites);
            if(Math.abs(min-.25)>.001 || Math.abs(max-.75)>.001 || !sprites.containsAll(
                List.of("block/oak_log","block/stripped_oak_log","block/oak_log_top"))) throw new AssertionError("incorrect notch");
            System.out.println("SRTG notch client check passed");
        } finally { mc.stop(); }
    }
}
