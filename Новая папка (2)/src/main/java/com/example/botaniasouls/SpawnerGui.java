package com.example.botaniasouls;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Slot;

/** Drawn with plain rectangles, so no background texture is needed. */
public class SpawnerGui extends GuiContainer {
    private final SpawnerContainer container;

    public SpawnerGui(SpawnerContainer container) {
        super(container);
        this.container = container;
        xSize = 176;
        ySize = 232;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, 0xFFC6C6C6);
        for (Slot slot : container.inventorySlots) {
            drawRect(guiLeft + slot.xPos - 1, guiTop + slot.yPos - 1, guiLeft + slot.xPos + 17,
                    guiTop + slot.yPos + 17, 0xFF8B8B8B);
        }
        int width = (int) (160L * container.tile.mana / AdvancedSpawnerTile.MAX_MANA);
        drawRect(guiLeft + 8, guiTop + 72, guiLeft + 168, guiTop + 78, 0xFF373737);
        drawRect(guiLeft + 8, guiTop + 72, guiLeft + 8 + width, guiTop + 78, 0xFF20C8E0);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(I18n.format(container.tile.getBlockType().getUnlocalizedName() + ".name"), 8, 6, 0x404040);
        fontRenderer.drawString(I18n.format("gui.botaniasouls.mana", container.tile.mana), 8, 61, 0x404040);
    }
}
