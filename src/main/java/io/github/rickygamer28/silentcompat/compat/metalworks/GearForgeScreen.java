package io.github.rickygamer28.silentcompat.compat.metalworks;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

public class GearForgeScreen extends AbstractContainerScreen<GearForgeMenu> {
    private static final int FOUNDRY_X = 7;
    private static final int BASIN_X = 93;
    private static final int PANEL_Y = 16;
    private static final int PANEL_W = 76;
    private static final int ROW_H = 12;
    private static final int ROWS = GearForgeBlockEntity.MAX_VIEW;

    private final List<Button> pullButtons = new ArrayList<>();
    private final List<Button> returnButtons = new ArrayList<>();
    private Button forgeButton;
    private Button emptyButton;

    public GearForgeScreen(GearForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
    }

    @Override
    protected void init() {
        super.init();
        pullButtons.clear();
        returnButtons.clear();

        for (int i = 0; i < ROWS; i++) {
            final int index = i;
            pullButtons.add(addRenderableWidget(Button.builder(Component.literal("+"), b -> click(GearForgeBlockEntity.BUTTON_PULL + index))
                    .bounds(leftPos + FOUNDRY_X + PANEL_W - 11, topPos + PANEL_Y + 1 + i * ROW_H, 10, 10)
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.silentcompat.gear_forge.pull")))
                    .build()));
            returnButtons.add(addRenderableWidget(Button.builder(Component.literal("-"), b -> click(GearForgeBlockEntity.BUTTON_RETURN + index))
                    .bounds(leftPos + BASIN_X + PANEL_W - 11, topPos + PANEL_Y + 1 + i * ROW_H, 10, 10)
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.silentcompat.gear_forge.return")))
                    .build()));
        }

        forgeButton = addRenderableWidget(Button.builder(Component.translatable("gui.silentcompat.gear_forge.forge"), b -> click(GearForgeBlockEntity.BUTTON_FORGE))
                .bounds(leftPos + 101, topPos + GearForgeMenu.SLOTS_Y - 1, 36, 18)
                .build());
        emptyButton = addRenderableWidget(Button.builder(Component.translatable("gui.silentcompat.gear_forge.empty"), b -> click(GearForgeBlockEntity.BUTTON_DUMP))
                .bounds(leftPos + 139, topPos + GearForgeMenu.SLOTS_Y - 1, 31, 18)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.silentcompat.gear_forge.empty.tooltip")))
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
            int alloyItems = menu.getSlot(GearForgeBlockEntity.SLOT_ALLOY).getItem().getCount();
            boolean enough = forge.getBasin().isEmpty()
                    ? alloyItems >= forge.getRequiredUnits()
                    : forge.getBasinUnitCount() == forge.getRequiredUnits();
            forgeButton.active = forge.getStatus() != GearForgeBlockEntity.STATUS_NOT_FORMED
                    && forge.getRequiredUnits() > 0
                    && enough;
        }
        if (emptyButton != null) {
            emptyButton.active = ready && !forge.getBasin().isEmpty();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        renderFluidTooltips(graphics, mouseX, mouseY);
        renderSlotHints(graphics, mouseX, mouseY);
    }

    /** Explains the empty machine slots when hovered. */
    private void renderSlotHints(GuiGraphics g, int mouseX, int mouseY) {
        if (hoveredSlot == null || hoveredSlot.hasItem() || !menu.getCarried().isEmpty()) return;
        String key = switch (hoveredSlot.index) {
            case GearForgeBlockEntity.SLOT_BLUEPRINT -> "gui.silentcompat.gear_forge.slot.blueprint";
            case GearForgeBlockEntity.SLOT_ALLOY -> "gui.silentcompat.gear_forge.slot.alloy";
            default -> null;
        };
        if (key != null) {
            g.renderTooltip(font, Component.translatable(key), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        // Window
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF555555);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC6C6C6);

        // Panels
        drawInset(g, x + FOUNDRY_X, y + PANEL_Y, PANEL_W, ROWS * ROW_H + 2);
        drawInset(g, x + BASIN_X, y + PANEL_Y, PANEL_W, ROWS * ROW_H + 2);

        // Machine slots
        drawSlot(g, x + GearForgeMenu.ALLOY_X - 1, y + GearForgeMenu.SLOTS_Y - 1);
        drawSlot(g, x + GearForgeMenu.BLUEPRINT_X - 1, y + GearForgeMenu.SLOTS_Y - 1);
        drawSlot(g, x + GearForgeMenu.OUTPUT_X - 1, y + GearForgeMenu.SLOTS_Y - 1);

        // Player inventory slots
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(g, x + 7 + col * 18, y + GearForgeMenu.INVENTORY_Y - 1 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlot(g, x + 7 + col * 18, y + GearForgeMenu.INVENTORY_Y + 57);
        }

        GearForgeBlockEntity forge = menu.getForge();
        drawFluidRows(g, forge.getFoundryView(), forge.getFoundryUnits(), x + FOUNDRY_X, y + PANEL_Y);
        drawFluidRows(g, forge.getBasin(), forge.getBasinUnits(), x + BASIN_X, y + PANEL_Y);
    }

    private void drawFluidRows(GuiGraphics g, List<FluidStack> fluids, List<Integer> units, int panelX, int panelY) {
        for (int i = 0; i < fluids.size() && i < ROWS; i++) {
            FluidStack fluid = fluids.get(i);
            int rowY = panelY + 2 + i * ROW_H;
            drawFluidSwatch(g, fluid, panelX + 2, rowY, 8, 8);

            int unit = i < units.size() ? Math.max(1, units.get(i)) : 1;
            String count = (fluid.getAmount() / unit) + "x ";
            String name = count + fluid.getHoverName().getString();
            String clipped = font.plainSubstrByWidth(name, PANEL_W - 26);
            g.drawString(font, clipped, panelX + 12, rowY, 0xFFFFFFFF, true);
        }
    }

    private void drawFluidSwatch(GuiGraphics g, FluidStack fluid, int x, int y, int w, int h) {
        IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fluid.getFluid());
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ext.getStillTexture(fluid));
        int color = ext.getTintColor(fluid);
        float a = ((color >> 24) & 0xFF) / 255f;
        float r = ((color >> 16) & 0xFF) / 255f;
        float gr = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        g.blit(x, y, 0, w, h, sprite, r, gr, b, a == 0 ? 1f : a);
    }

    private void renderFluidTooltips(GuiGraphics g, int mouseX, int mouseY) {
        GearForgeBlockEntity forge = menu.getForge();
        fluidTooltip(g, forge.getFoundryView(), forge.getFoundryUnits(), leftPos + FOUNDRY_X, mouseX, mouseY);
        fluidTooltip(g, forge.getBasin(), forge.getBasinUnits(), leftPos + BASIN_X, mouseX, mouseY);
    }

    private void fluidTooltip(GuiGraphics g, List<FluidStack> fluids, List<Integer> units, int panelX, int mouseX, int mouseY) {
        for (int i = 0; i < fluids.size() && i < ROWS; i++) {
            int rowY = topPos + PANEL_Y + 1 + i * ROW_H;
            if (mouseX >= panelX && mouseX < panelX + PANEL_W - 12 && mouseY >= rowY && mouseY < rowY + ROW_H) {
                FluidStack fluid = fluids.get(i);
                int unit = i < units.size() ? Math.max(1, units.get(i)) : 1;
                List<Component> lines = new ArrayList<>();
                lines.add(fluid.getHoverName());
                lines.add(Component.translatable("gui.silentcompat.gear_forge.amount", fluid.getAmount(), fluid.getAmount() / unit)
                        .withStyle(ChatFormatting.GRAY));
                g.renderComponentTooltip(font, lines, mouseX, mouseY);
                return;
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, Component.translatable("gui.silentcompat.gear_forge.foundry"), FOUNDRY_X + 1, 6, 0xFF404040, false);
        g.drawString(font, Component.translatable("gui.silentcompat.gear_forge.basin"), BASIN_X + 1, 6, 0xFF404040, false);

        // Arrow between blueprint and output
        g.drawString(font, "→", 55, GearForgeMenu.SLOTS_Y + 4, 0xFF404040, false);

        GearForgeBlockEntity forge = menu.getForge();
        Component status;
        int color;
        switch (forge.getStatus()) {
            case GearForgeBlockEntity.STATUS_READY -> {
                if (forge.getRequiredUnits() > 0) {
                    status = Component.translatable("gui.silentcompat.gear_forge.status.ingots", forge.getBasinUnitCount(), forge.getRequiredUnits());
                    color = forge.getBasinUnitCount() == forge.getRequiredUnits() ? 0xFF2E7D32 : 0xFF404040;
                } else {
                    status = Component.translatable("gui.silentcompat.gear_forge.status.insert_blueprint");
                    color = 0xFF404040;
                }
            }
            case GearForgeBlockEntity.STATUS_NO_FOUNDRY -> {
                status = Component.translatable("gui.silentcompat.gear_forge.status.no_foundry");
                color = 0xFFB71C1C;
            }
            default -> {
                status = Component.translatable("gui.silentcompat.gear_forge.status.not_formed");
                color = 0xFFB71C1C;
            }
        }
        g.drawString(font, status, 8, GearForgeMenu.INVENTORY_Y - 12, color, false);
    }

    private static void drawInset(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF373737);
        g.fill(x + 1, y + 1, x + w, y + h, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF4A4A4A);
    }

    private static void drawSlot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF373737);
        g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }
}
