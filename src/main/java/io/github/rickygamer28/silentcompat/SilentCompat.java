package io.github.rickygamer28.silentcompat;

import io.github.rickygamer28.silentcompat.compat.metalworks.MetalworksCompat;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(SilentCompat.MOD_ID)
public class SilentCompat {
    public static final String MOD_ID = "silentcompat";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** True once the Productive Metalworks content (Gear Forge, molten alloy) is registered. */
    public static volatile boolean metalworksLoaded = false;

    public SilentCompat(IEventBus modBus, ModContainer container) {
        // Everything that touches Productive Metalworks lives in the compat package and is only
        // class-loaded when the mod is present, so Silent Compat still runs without it.
        if (ModList.get().isLoaded(MetalworksCompat.METALWORKS_ID)) {
            LOGGER.info("Productive Metalworks found, enabling the Gear Forge");
            MetalworksCompat.init(modBus);
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
