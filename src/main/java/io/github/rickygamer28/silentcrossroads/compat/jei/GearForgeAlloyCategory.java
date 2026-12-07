package io.github.rickygamer28.silentcrossroads.compat.jei;

import io.github.rickygamer28.silentcrossroads.AlloyItems;
import io.github.rickygamer28.silentcrossroads.SilentCrossroads;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Two molten metals (2 ingots each) mixed in the Gear Forge become 2 ingots of molten alloy, cast into alloy ingots.
 */
public class GearForgeAlloyCategory implements IRecipeCategory<AlloyItems.Recipe> {
    public static final RecipeType<AlloyItems.Recipe> TYPE =
            RecipeType.create(SilentCrossroads.MOD_ID, "gear_forge_alloys", AlloyItems.Recipe.class);
    private static final int AMOUNT = 180;
    private static final int WIDTH = 150;
    private static final int HEIGHT = 58;

    private final IDrawable icon;
    private final IDrawable slot;
    private final IDrawable background;

    public GearForgeAlloyCategory(IGuiHelper gui, ItemStack iconStack) {
        this.icon = gui.createDrawableItemStack(iconStack);
        this.slot = gui.getSlotDrawable();
        this.background = gui.createBlankDrawable(WIDTH, HEIGHT);
    }

    @Override
    public RecipeType<AlloyItems.Recipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.silentcrossroads.gear_forge_alloys");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    // No @Override: JEI moved from getBackground to getWidth/getHeight during 1.21, so this works with either
    public int getWidth() {
        return WIDTH;
    }

    public int getHeight() {
        return HEIGHT;
    }

    @SuppressWarnings("unused")
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, AlloyItems.Recipe recipe, IFocusGroup focuses) {
        tagSlot(builder, 4, recipe, recipe.inputA());
        tagSlot(builder, 28, recipe, recipe.inputB());
        fluidSlot(builder, RecipeIngredientRole.OUTPUT, 86, recipe, recipe.output());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 126, 21)
                .setBackground(slot, -1, -1)
                .addItemStack(new ItemStack(BuiltInRegistries.ITEM.get(recipe.ingot()), 2));
    }

    private void tagSlot(IRecipeLayoutBuilder builder, int x, AlloyItems.Recipe recipe,
                         net.minecraft.tags.TagKey<net.minecraft.world.level.material.Fluid> tag) {
        builder.addSlot(RecipeIngredientRole.INPUT, x, 4)
                .setFluidRenderer(AMOUNT, false, 16, 40)
                .addIngredients(NeoForgeTypes.FLUID_STACK,
                        recipe.fluids(tag).stream().map(f -> new FluidStack(f, AMOUNT)).toList());
    }

    private void fluidSlot(IRecipeLayoutBuilder builder, RecipeIngredientRole role, int x, AlloyItems.Recipe recipe,
                           net.minecraft.resources.ResourceLocation id) {
        recipe.fluid(id).ifPresent(fluid -> builder.addSlot(role, x, 4)
                .setFluidRenderer(AMOUNT, false, 16, 40)
                .addIngredient(NeoForgeTypes.FLUID_STACK, new FluidStack(fluid, AMOUNT)));
    }

    @Override
    public void draw(AlloyItems.Recipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        g.drawString(font, "+", 22, 20, 0xFF404040, false);
        g.drawString(font, "→", 56, 20, 0xFF404040, false);
        g.drawString(font, "→", 110, 20, 0xFF404040, false);
        g.drawString(font, Component.literal("1 : 1").withStyle(ChatFormatting.DARK_GRAY), 50, 34, 0xFF404040, false);
    }
}
