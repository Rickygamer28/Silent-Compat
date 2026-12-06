package io.github.rickygamer28.silentcompat.compat.metalworks;

import io.github.rickygamer28.silentcompat.SilentCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

public class GearForgeScreen extends AbstractContainerScreen<GearForgeMenu> {
    private static final ResourceLocation TEXTURE = SilentCompat.id("textures/gui/gear_forge.png");

    // Layout (matches tools/make_textures.py)
    private static final int FOUNDRY_X = 7, FOUNDRY_W = 88;
    private static final int GAUGE_X = 99, GAUGE_W = 20;
    private static final int BASIN_X = 123, BASIN_W = 46;
    private static final int PANEL_Y = 17, PANEL_H = 86;
    private static final int ROW_H = 12;
    private static final int ROWS = GearForgeBlockEntity.MAX_VIEW;

    private static final int TEXT = 0xFF404040;
    private static final int RED = 0xFFA4262C;
    private static final int GREEN = 0xFF2E6B1F;

    private final List<Button> pullButtons = new ArrayList<>();
    private final List<Button> returnButtons = new ArrayList<>();
    private Button forgeButton;
    private Button emptyButton;

    public GearForgeScreen(GearForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.inventoryLabelY = GearForgeMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        pullButtons.clear();
        returnButtons.clear();

        for (int i = 0; i < ROWS; i++) {
            final int index = i;
            int rowY = topPos + PANEL_Y + 1 + i * ROW_H;
            pullButtons.add(addRenderableWidget(Button.builder(Component.literal("+"),
                            b -> click((Screen.hasShiftDown() ? GearForgeBlockEntity.BUTTON_PULL_ALL : GearForgeBlockEntity.BUTTON_PULL) + index))
                    .bounds(leftPos + FOUNDRY_X + FOUNDRY_W - 12, rowY, 11, 11)
                    .tooltip(Tooltip.create(Component.translatable("gui.silentcompat.gear_forge.pull")))
                    .build()));
            returnButtons.add(addRenderableWidget(Button.builder(Component.literal("-"),
                            b -> click((Screen.hasShiftDown() ? GearForgeBlockEntity.BUTTON_RETURN_ALL : GearForgeBlockEntity.BUTTON_RETURN) + index))
                    .bounds(leftPos + BASIN_X + BASIN_W - 12, rowY, 11, 11)
                    .tooltip(Tooltip.create(Component.translatable("gui.silentcompat.gear_forge.return")))
                    .build()));
        }

        forgeButton = addRenderableWidget(Button.builder(Component.translatable("gui.silentcompat.gear_forge.forge"), b -> click(GearForgeBlockEntity.BUTTON_FORGE))
                .bounds(leftPos + 105, topPos + GearForgeMenu.SLOTS_Y - 1, 38, 18)
                .build());
        emptyButton = addRenderableWidget(Button.builder(Component.literal("↺"), b -> click(GearForgeBlockEntity.BUTTON_DUMP))
                .bounds(leftPos + 147, topPos + GearForgeMenu.SLOTS_Y - 1, 22, 18)
                .tooltip(Tooltip.create(Component.translatable("gui.silentcompat.gear_forge.empty.tooltip")))
                .build());
        updateButtons();
    }

    private void click(int id) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameMode != null) {
            mc.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        GearForgeBlockEntity forge = menu.getForge();
        boolean ready = forge.getStatus() == GearForgeBlockEntity.STATUS_READY;
        for (int i = 0; i < pullButtons.size(); i++) {
            pullButtons.get(i).visible = i < forge.getFoundryView().size();
            pullButtons.get(i).active = ready;
        }
        for (int i = 0; i < returnButtons.size(); i++) {
            returnButtons.get(i).visible = i < forge.getBasin().size();
            returnButtons.get(i).active = ready;
        }
        if (forgeButton != null) {
            // Always clickable once built: the forge explains in the status line if something is missing
            forgeButton.active = forge.getStatus() != GearForgeBlockEntity.STATUS_NOT_FORMED;
            forgeButton.setTooltip(Tooltip.create(forgeHint(forge)));
            boolean hasBlueprint = menu.getSlot(GearForgeBlockEntity.SLOT_BLUEPRINT).hasItem();
            forgeButton.setMessage(Component.translatable(hasBlueprint ? "gui.silentcompat.gear_forge.forge" : "gui.silentcompat.gear_forge.mix"));
        }
        if (emptyButton != null) {
            emptyButton.active = ready && !forge.getBasin().isEmpty();
        }
    }

    /** What pressing Forge will do right now. */
    private Component forgeHint(GearForgeBlockEntity forge) {
        boolean hasBlueprint = menu.getSlot(GearForgeBlockEntity.SLOT_BLUEPRINT).hasItem();
        if (!hasBlueprint) {
            return Component.translatable(canMix(forge)
                    ? "gui.silentcompat.gear_forge.hint.mix"
                    : "gui.silentcompat.gear_forge.hint.need_blueprint");
        }
        return Component.translatable("gui.silentcompat.gear_forge.hint.part");
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        renderPanelTooltips(graphics, mouseX, mouseY);
        renderSlotHints(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        GearForgeBlockEntity forge = menu.getForge();
        drawRows(g, forge.getFoundryView(), leftPos + FOUNDRY_X, FOUNDRY_W);
        drawRows(g, forge.getBasin(), leftPos + BASIN_X, BASIN_W);
        drawGauge(g, forge);

        // Arrow lights up when Forge has something to do
        if (canProbablyForge(forge)) {
            g.blit(TEXTURE, leftPos + 51, topPos + 106, 180, 90, 21, 17);
        }
    }

    private boolean canProbablyForge(GearForgeBlockEntity forge) {
        if (forge.getStatus() == GearForgeBlockEntity.STATUS_NOT_FORMED) return false;
        boolean hasBlueprint = menu.getSlot(GearForgeBlockEntity.SLOT_BLUEPRINT).hasItem();
        if (!hasBlueprint) return canMix(forge);
        if (forge.getRequiredUnits() <= 0) return false;
        if (forge.getBasin().isEmpty()) {
            return menu.getSlot(GearForgeBlockEntity.SLOT_ALLOY).getItem().getCount() >= forge.getRequiredUnits();
        }
        return forge.getBasinUnitCount() == forge.getRequiredUnits();
    }

    /** Two or more plain metals in the basin: Mix will make molten alloy. */
    private static boolean canMix(GearForgeBlockEntity forge) {
        if (forge.getBasinMetalCount() < 2) return false;
        for (MetalStack metal : forge.getBasin()) {
            if (MoltenAlloy.is(metal.fluid)) return false;
        }
        return true;
    }

    private void drawRows(GuiGraphics g, List<MetalStack> metals, int panelX, int panelW) {
        boolean wide = panelW > 60;
        for (int i = 0; i < metals.size() && i < ROWS; i++) {
            MetalStack metal = metals.get(i);
            int rowY = topPos + PANEL_Y + 2 + i * ROW_H;
            drawFluid(g, metal.fluid, panelX + 2, rowY, 9, 9);

            String count = metal.ingots() + "x";
            int textX = panelX + 13;
            int maxTextW = panelW - 13 - 14;
            if (wide) {
                // "Iron       3x"
                int countW = font.width(count);
                String name = font.plainSubstrByWidth(metal.name.getString(), maxTextW - countW - 3);
                g.drawString(font, name, textX, rowY + 1, 0xFFFFFFFF, true);
                g.drawString(font, count, panelX + panelW - 14 - countW, rowY + 1, 0xFFE0E0E0, true);
            } else {
                g.drawString(font, font.plainSubstrByWidth(count, maxTextW), textX, rowY + 1, 0xFFFFFFFF, true);
            }
        }
    }

    /** The basin as a little tank: each metal stacked in proportion, ticks for each ingot needed. */
    private void drawGauge(GuiGraphics g, GearForgeBlockEntity forge) {
        int x = leftPos + GAUGE_X + 1;
        int y = topPos + PANEL_Y + 1;
        int w = GAUGE_W - 2;
        int h = PANEL_H - 2;

        int capacity = forge.getRequiredUnits() > 0 ? forge.getRequiredUnits() : GearForgeBlockEntity.MAX_UNITS;
        capacity = Math.max(capacity, forge.getBasinUnitCount());

        int bottom = y + h;
        for (MetalStack metal : forge.getBasin()) {
            int ingots = metal.ingots();
            int px = Math.max(1, Math.round((float) ingots / capacity * h));
            drawFluid(g, metal.fluid, x, bottom - px, w, px);
            bottom -= px;
        }

        // One tick per ingot (up to a readable amount)
        if (capacity <= 16) {
            for (int i = 1; i < capacity; i++) {
                int ty = y + h - Math.round((float) i / capacity * h);
                g.fill(x, ty, x + 3, ty + 1, 0xA0FFFFFF);
                g.fill(x + w - 3, ty, x + w, ty + 1, 0xA0FFFFFF);
            }
        }
    }

    private void drawFluid(GuiGraphics g, FluidStack fluid, int x, int y, int w, int h) {
        if (fluid.isEmpty() || w <= 0 || h <= 0) return;
        IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fluid.getFluid());
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ext.getStillTexture(fluid));
        int color = ext.getTintColor(fluid);
        float a = ((color >> 24) & 0xFF) / 255f;
        float r = ((color >> 16) & 0xFF) / 255f;
        float gr = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        if (a == 0) a = 1f;
        // Tile the 16x16 sprite so tall areas don't look stretched
        for (int ty = 0; ty < h; ty += 16) {
            for (int tx = 0; tx < w; tx += 16) {
                int tw = Math.min(16, w - tx);
                int th = Math.min(16, h - ty);
                g.enableScissor(x + tx, y + ty, x + tx + tw, y + ty + th);
                g.blit(x + tx, y + ty, 0, 16, 16, sprite, r, gr, b, a);
                g.disableScissor();
            }
        }
    }

    private void renderPanelTooltips(GuiGraphics g, int mouseX, int mouseY) {
        GearForgeBlockEntity forge = menu.getForge();
        if (rowTooltip(g, forge.getFoundryView(), leftPos + FOUNDRY_X, FOUNDRY_W, mouseX, mouseY,
                "gui.silentcompat.gear_forge.pull.hint")) return;
        if (rowTooltip(g, forge.getBasin(), leftPos + BASIN_X, BASIN_W, mouseX, mouseY,
                "gui.silentcompat.gear_forge.return.hint")) return;

        // Gauge: the mix as percentages
        int gx = leftPos + GAUGE_X, gy = topPos + PANEL_Y;
        if (mouseX >= gx && mouseX < gx + GAUGE_W && mouseY >= gy && mouseY < gy + PANEL_H) {
            List<Component> lines = new ArrayList<>();
            int total = forge.getBasinUnitCount();
            lines.add(Component.translatable("gui.silentcompat.gear_forge.basin.total", total,
                    forge.getRequiredUnits() > 0 ? forge.getRequiredUnits() : GearForgeBlockEntity.MAX_UNITS));
            for (MetalStack metal : forge.getBasin()) {
                int pct = total > 0 ? Math.round(100f * metal.ingots() / total) : 0;
                lines.add(Component.literal(pct + "% ").append(metal.name).withStyle(ChatFormatting.GRAY));
            }
            if (canMix(forge)) {
                lines.add(Component.translatable("gui.silentcompat.gear_forge.basin.alloy").withStyle(ChatFormatting.GOLD));
            }
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    private boolean rowTooltip(GuiGraphics g, List<MetalStack> metals, int panelX, int panelW, int mouseX, int mouseY, String hintKey) {
        for (int i = 0; i < metals.size() && i < ROWS; i++) {
            int rowY = topPos + PANEL_Y + 1 + i * ROW_H;
            if (mouseX >= panelX && mouseX < panelX + panelW - 13 && mouseY >= rowY && mouseY < rowY + ROW_H) {
                MetalStack metal = metals.get(i);
                List<Component> lines = new ArrayList<>();
                lines.add(metal.name);
                if (MoltenAlloy.is(metal.fluid)) {
                    lines.add(Component.translatable("gui.silentcompat.gear_forge.ratio", MoltenAlloy.ratio(metal.fluid)).withStyle(ChatFormatting.GOLD));
                }
                lines.add(Component.translatable("gui.silentcompat.gear_forge.amount", metal.ingots(), metal.fluid.getAmount())
                        .withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable(hintKey).withStyle(ChatFormatting.DARK_GRAY));
                g.renderComponentTooltip(font, lines, mouseX, mouseY);
                return true;
            }
        }
        return false;
    }

    /** Explains the empty machine slots when hovered. */
    private void renderSlotHints(GuiGraphics g, int mouseX, int mouseY) {
        if (hoveredSlot == null || hoveredSlot.hasItem() || !menu.getCarried().isEmpty()) return;
        String key = switch (hoveredSlot.index) {
            case GearForgeBlockEntity.SLOT_BLUEPRINT -> "gui.silentcompat.gear_forge.slot.blueprint";
            case GearForgeBlockEntity.SLOT_ALLOY -> "gui.silentcompat.gear_forge.slot.alloy";
            case GearForgeBlockEntity.SLOT_OUTPUT -> "gui.silentcompat.gear_forge.slot.output";
            default -> null;
        };
        if (key != null) {
            g.renderTooltip(font, Component.translatable(key), mouseX, mouseY);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, Component.translatable("gui.silentcompat.gear_forge.foundry"), FOUNDRY_X + 1, 6, TEXT, false);
        g.drawString(font, Component.translatable("gui.silentcompat.gear_forge.basin"), GAUGE_X, 6, TEXT, false);

        GearForgeBlockEntity forge = menu.getForge();
        Component status;
        int color;

        long now = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0;
        boolean freshMessage = now - forge.getMessageTime() < 100 && !forge.getMessage().getString().isEmpty();

        if (forge.getStatus() == GearForgeBlockEntity.STATUS_NOT_FORMED) {
            status = Component.translatable("gui.silentcompat.gear_forge.status.not_formed");
            color = RED;
        } else if (freshMessage) {
            status = forge.getMessage();
            color = forge.isMessageError() ? RED : GREEN;
        } else if (forge.getStatus() == GearForgeBlockEntity.STATUS_NO_FOUNDRY) {
            status = Component.translatable("gui.silentcompat.gear_forge.status.no_foundry");
            color = RED;
        } else if (menu.getSlot(GearForgeBlockEntity.SLOT_BLUEPRINT).hasItem()) {
            if (forge.getRequiredUnits() <= 0) {
                status = Component.translatable("gui.silentcompat.gear_forge.status.bad_blueprint");
                color = RED;
            } else if (forge.getBasin().isEmpty() && menu.getSlot(GearForgeBlockEntity.SLOT_ALLOY).hasItem()) {
                status = Component.translatable("gui.silentcompat.gear_forge.status.items",
                        menu.getSlot(GearForgeBlockEntity.SLOT_ALLOY).getItem().getCount(), forge.getRequiredUnits());
                color = canProbablyForge(forge) ? GREEN : TEXT;
            } else {
                status = Component.translatable("gui.silentcompat.gear_forge.status.ingots", forge.getBasinUnitCount(), forge.getRequiredUnits());
                color = canProbablyForge(forge) ? GREEN : TEXT;
            }
        } else if (canMix(forge)) {
            status = Component.translatable("gui.silentcompat.gear_forge.status.mix_ready", forge.getBasinUnitCount());
            color = GREEN;
        } else if (forge.getBasinMetalCount() == 1 && MoltenAlloy.is(forge.getBasin().getFirst().fluid)) {
            status = Component.translatable("gui.silentcompat.gear_forge.status.alloy_in_basin");
            color = TEXT;
        } else if (forge.getBasinMetalCount() == 1) {
            status = Component.translatable("gui.silentcompat.gear_forge.status.one_metal");
            color = TEXT;
        } else {
            status = Component.translatable("gui.silentcompat.gear_forge.status.start");
            color = TEXT;
        }

        g.drawString(font, font.plainSubstrByWidth(status.getString(), imageWidth - 16), 8, GearForgeMenu.INVENTORY_Y - 11, color, false);
    }
}
