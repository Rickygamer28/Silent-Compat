package io.github.rickygamer28.silentcrossroads.trait;

import com.mojang.serialization.Codec;
import io.github.rickygamer28.silentcrossroads.SilentCrossroads;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Data stored on Silent Gear items by our traits. */
public final class ModComponents {
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(SilentCrossroads.MOD_ID);

    /** Forge Energy held by gear with an energy trait. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ENERGY =
            COMPONENTS.registerComponentType("energy",
                    b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Area mining radius picked with sneak + right-click (0 = one block). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> MINE_RADIUS =
            COMPONENTS.registerComponentType("mine_radius",
                    b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** The storage block (ME interface, RS interface, chest...) mined drops are sent to. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> STORAGE_LINK =
            COMPONENTS.registerComponentType("storage_link",
                    b -> b.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));

    private ModComponents() {}

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
    }
}
