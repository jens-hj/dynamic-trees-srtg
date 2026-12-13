package dev.jensh.dynamictrees_srtg;

import com.dtteam.dynamictrees.registry.NeoForgeRegistryHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Forest.ID)
public final class Forest {
    static final String ID = "dynamictrees_srtg";
    public Forest(IEventBus bus, net.neoforged.fml.ModContainer container) {
        NeoForgeRegistryHandler.setup(ID, bus);
        new Woodland(container);
    }
}
