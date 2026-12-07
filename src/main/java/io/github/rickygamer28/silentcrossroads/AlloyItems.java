package io.github.rickygamer28.silentcrossroads;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The Crossroads alloy ingots. Each one is registered only when both mods it is made from are installed, so a pack
 * without them never sees it; its recipe and Silent Gear material need the item and stay off too. The list comes
 * from assets/silentcrossroads/alloys.json, written by tools/alloys.py.
 */
public final class AlloyItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SilentCrossroads.MOD_ID);
    private static final List<DeferredItem<Item>> REGISTERED = new ArrayList<>();

    private AlloyItems() {}

    public static void register(IEventBus modBus) {
        for (JsonElement element : readList()) {
            JsonObject alloy = element.getAsJsonObject();
            boolean allLoaded = true;
            for (JsonElement mod : alloy.getAsJsonArray("mods")) {
                allLoaded &= ModList.get().isLoaded(mod.getAsString());
            }
            if (allLoaded) {
                REGISTERED.add(ITEMS.registerSimpleItem(alloy.get("id").getAsString() + "_ingot"));
            }
        }
        ITEMS.register(modBus);
        modBus.addListener(AlloyItems::onCreativeTab);
    }

    private static JsonArray readList() {
        try (InputStream in = AlloyItems.class.getResourceAsStream("/assets/silentcrossroads/alloys.json")) {
            if (in == null) return new JsonArray();
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray();
        } catch (Exception e) {
            SilentCrossroads.LOGGER.warn("Silent Crossroads could not read its alloy list: {}", e.toString());
            return new JsonArray();
        }
    }

    private static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            for (DeferredItem<Item> item : REGISTERED) event.accept(item);
        }
    }
}
