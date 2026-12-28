package com.example.botaniasouls;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

public class SpawnerGui extends GuiContainer {
    private static final ResourceLocation BACKGROUND =
            new ResourceLocation(BotaniaSouls.MODID, "textures/gui/spawner.png");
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
        GlStateManager.color(1F, 1F, 1F, 1F);
        mc.getTextureManager().bindTexture(BACKGROUND);
        drawScaledCustomSizeModalRect(guiLeft, guiTop, 0, 0, 352, 464, xSize, ySize, 512, 512);

        // Mana bar with a light wave running along it.
        int width = (int) (160L * container.tile.mana / AdvancedSpawnerTile.MAX_MANA);
        long time = Minecraft.getSystemTime() / 40L;
        for (int x = 0; x < width; x++) {
            int wave = (int) (70 + 60 * Math.sin((x - time) / 6.0));
            int color = 0xFF000000 | (wave / 3 << 16) | (130 + wave << 8) | 0xF0;
            drawRect(guiLeft + 8 + x, guiTop + 72, guiLeft + 9 + x, guiTop + 78, color);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(I18n.format(container.tile.getBlockType().getTranslationKey() + ".name"), 8, 6, 0xFFE9A0);
        fontRenderer.drawString(I18n.format("gui.botaniasouls.mana", container.tile.mana), 8, 61, 0x8FE8F5);
    }
}
