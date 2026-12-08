package io.github.rickygamer28.silentcrossroads.compat.metalworks;

import io.github.rickygamer28.silentcrossroads.SilentCrossroads;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

/**
 * Metalworks casts for add-on gear parts (ReverieGear's weapons and armor, the Silent Gear: Shuriken blade), so those
 * parts can be cast from molten metal without any other add-on. A cast is registered only when Silent Gear
 * Metalworks, whose casting recipe type the part recipes use, and the part's own mod are installed.
 */
public final class CastItems {
    public static final String SGEAR_METALWORKS = "sgearmetalworks";
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SilentCrossroads.MOD_ID);
    private static final List<DeferredItem<Item>> REGISTERED = new ArrayList<>();

    private CastItems() {}

    public static List<DeferredItem<Item>> casts() {
        return REGISTERED;
    }

    static void register(IEventBus modBus) {
        if (!ModList.get().isLoaded(SGEAR_METALWORKS)) return;
        for (CastData.Entry cast : CastData.CASTS) {
            if (ModList.get().isLoaded(cast.mod())) {
                REGISTERED.add(ITEMS.registerSimpleItem(cast.id()));
            }
        }
        if (!REGISTERED.isEmpty()) {
            SilentCrossroads.LOGGER.info("Silent Crossroads: registered {} casts for add-on gear parts", REGISTERED.size());
        }
        ITEMS.register(modBus);
    }
}
