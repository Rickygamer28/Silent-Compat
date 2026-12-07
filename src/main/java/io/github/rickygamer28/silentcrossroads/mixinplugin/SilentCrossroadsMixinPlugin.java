package io.github.rickygamer28.silentcrossroads.mixinplugin;

import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** Skips the Productive Metalworks mixins when Metalworks isn't installed, instead of logging missing targets. */
public class SilentCrossroadsMixinPlugin implements IMixinConfigPlugin {
    private boolean metalworks;

    @Override
    public void onLoad(String mixinPackage) {
        metalworks = LoadingModList.get().getModFileById("productivemetalworks") != null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return metalworks || !targetClassName.startsWith("cy.jdkdigital.");
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
