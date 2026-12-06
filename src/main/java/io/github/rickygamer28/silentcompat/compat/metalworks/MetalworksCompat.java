package io.github.rickygamer28.silentcompat.compat.metalworks;

import io.github.rickygamer28.silentcompat.SilentCompat;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * Registers the Gear Forge. Only called when Productive Metalworks is installed.
 */
public final class MetalworksCompat {
    public static final String METALWORKS_ID = "productivemetalworks";

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SilentCompat.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SilentCompat.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SilentCompat.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, SilentCompat.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SilentCompat.MOD_ID);

    private static final Supplier<BlockBehaviour.Properties> BRICK_PROPS = () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_GRAY)
            .requiresCorrectToolForDrops()
            .strength(3.0f, 6.0f)
            .sound(SoundType.NETHER_BRICKS);

    public static final DeferredBlock<Block> GEAR_FORGE_BRICKS = BLOCKS.register("gear_forge_bricks", () -> new Block(BRICK_PROPS.get()));
    public static final DeferredBlock<GearForgeLinkBlock> GEAR_FORGE_LINK = BLOCKS.register("gear_forge_link", () -> new GearForgeLinkBlock(BRICK_PROPS.get()));
    public static final DeferredBlock<GearForgeControllerBlock> GEAR_FORGE_CONTROLLER = BLOCKS.register("gear_forge_controller",
            () -> new GearForgeControllerBlock(BRICK_PROPS.get().lightLevel(state -> state.getValue(GearForgeControllerBlock.FORMED) ? 9 : 0)));

    public static final DeferredItem<BlockItem> GEAR_FORGE_BRICKS_ITEM = ITEMS.registerSimpleBlockItem(GEAR_FORGE_BRICKS);
    public static final DeferredItem<BlockItem> GEAR_FORGE_LINK_ITEM = ITEMS.registerSimpleBlockItem(GEAR_FORGE_LINK);
    public static final DeferredItem<BlockItem> GEAR_FORGE_CONTROLLER_ITEM = ITEMS.registerSimpleBlockItem(GEAR_FORGE_CONTROLLER);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GearForgeBlockEntity>> GEAR_FORGE_BLOCK_ENTITY = BLOCK_ENTITIES.register("gear_forge",
            () -> BlockEntityType.Builder.of(GearForgeBlockEntity::new, GEAR_FORGE_CONTROLLER.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<GearForgeMenu>> GEAR_FORGE_MENU = MENUS.register("gear_forge",
            () -> IMenuTypeExtension.create(GearForgeMenu::fromNetwork));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.silentcompat"))
            .icon(() -> new ItemStack(GEAR_FORGE_CONTROLLER_ITEM.get()))
            .displayItems((params, output) -> {
                output.accept(GEAR_FORGE_CONTROLLER_ITEM.get());
                output.accept(GEAR_FORGE_BRICKS_ITEM.get());
                output.accept(GEAR_FORGE_LINK_ITEM.get());
            })
            .build());

    private MetalworksCompat() {}

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        TABS.register(modBus);

        // Rebuild the fluid -> Silent Gear material table whenever recipes/tags reload
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> MetalMaterialMap.invalidate());

        if (FMLEnvironment.dist.isClient()) {
            GearForgeClient.init(modBus);
        }
    }
}
