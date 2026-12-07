package io.github.rickygamer28.silentcrossroads;

import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client only: the config button in the Mods list. Server settings can be edited there while in a world. */
final class ConfigScreen {
    private ConfigScreen() {}

    static void register(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
