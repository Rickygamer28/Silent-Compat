package io.github.rickygamer28.silentcompat.compat.metalworks;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client-only setup. Only loaded on the physical client. */
public final class GearForgeClient {
    private GearForgeClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(GearForgeClient::registerScreens);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(MetalworksCompat.GEAR_FORGE_MENU.get(), GearForgeScreen::new);
    }
}
