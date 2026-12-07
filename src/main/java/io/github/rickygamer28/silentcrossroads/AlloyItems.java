package io.github.rickygamer28.silentcrossroads;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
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
    private static final List<Recipe> RECIPES = new ArrayList<>();

    /**
     * How the Gear Forge makes an alloy: equal amounts of the two input fluids (Productive Metalworks Foundry metals)
     * become half as much of the output fluid, which casts into the ingot.
     */
    public record Recipe(String id, net.minecraft.tags.TagKey<net.minecraft.world.level.material.Fluid> inputA,
                         net.minecraft.tags.TagKey<net.minecraft.world.level.material.Fluid> inputB,
                         ResourceLocation output, ResourceLocation ingot) {
        public List<net.minecraft.world.level.material.Fluid> fluids(
                net.minecraft.tags.TagKey<net.minecraft.world.level.material.Fluid> tag) {
            List<net.minecraft.world.level.material.Fluid> out = new ArrayList<>();
            for (var holder : net.minecraft.core.registries.BuiltInRegistries.FLUID.getTagOrEmpty(tag)) {
                var fluid = holder.value();
                if (fluid.isSource(fluid.defaultFluidState())) out.add(fluid);
            }
            return out;
        }

        public java.util.Optional<net.minecraft.world.level.material.Fluid> fluid(ResourceLocation rl) {
            return net.minecraft.core.registries.BuiltInRegistries.FLUID.getOptional(rl)
                    .filter(f -> f != net.minecraft.world.level.material.Fluids.EMPTY);
        }

        public boolean available() {
            return !fluids(inputA).isEmpty() && !fluids(inputB).isEmpty() && fluid(output).isPresent()
                    && net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(ingot);
        }
    }

    /** The alloys whose mods are all installed. */
    public static List<Recipe> recipes() {
        return RECIPES;
    }

    private AlloyItems() {}

    public static void register(IEventBus modBus) {
        for (JsonElement element : readList()) {
            JsonObject alloy = element.getAsJsonObject();
            boolean allLoaded = true;
            for (JsonElement mod : alloy.getAsJsonArray("mods")) {
                allLoaded &= ModList.get().isLoaded(mod.getAsString());
            }
            if (allLoaded) {
                String id = alloy.get("id").getAsString();
                REGISTERED.add(ITEMS.registerSimpleItem(id + "_ingot"));
                if (alloy.has("inputs")) {
                    JsonArray in = alloy.getAsJsonArray("inputs");
                    RECIPES.add(new Recipe(id, fluidTag(in.get(0).getAsString()), fluidTag(in.get(1).getAsString()),
                            ResourceLocation.parse(alloy.get("output").getAsString()),
                            ResourceLocation.fromNamespaceAndPath(SilentCrossroads.MOD_ID, id + "_ingot")));
                }
            }
        }
        ITEMS.register(modBus);
        modBus.addListener(AlloyItems::onCreativeTab);
    }

    private static net.minecraft.tags.TagKey<net.minecraft.world.level.material.Fluid> fluidTag(String id) {
        return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.FLUID, ResourceLocation.parse(id));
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
