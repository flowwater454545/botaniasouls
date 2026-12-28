package com.example.botaniasouls;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/** Draws a soul item as a small model of its mob, so modded mobs work too. */
public class SoulRenderer extends TileEntityItemStackRenderer {
    private final Map<String, Entity> cache = new HashMap<>();
    private World world;

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            return;
        }
        if (world != mc.world) {
            cache.clear();
            world = mc.world;
        }
        String id = SoulItem.getId(stack);
        if (!cache.containsKey(id)) {
            Entity created = null;
            try {
                created = EntityList.createEntityByIDFromName(new ResourceLocation(id), world);
            } catch (Exception e) {
                // Some modded mobs cannot be created on the client; they are left blank.
            }
            cache.put(id, created);
        }
        Entity entity = cache.get(id);
        if (entity == null) {
            return;
        }
        float scale = 0.9F / Math.max(0.6F, Math.max(entity.width, entity.height));
        RenderManager manager = mc.getRenderManager();

        GlStateManager.pushMatrix();
        GlStateManager.translate(0.5F, 0.5F - entity.height * scale / 2F, 0.5F);
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.rotate(30F, 0F, 1F, 0F);
        GlStateManager.enableRescaleNormal();
        manager.setRenderShadow(false);
        try {
            manager.renderEntity(entity, 0.0D, 0.0D, 0.0D, 0F, 0F, false);
        } catch (Exception e) {
            cache.put(id, null);
        }
        manager.setRenderShadow(true);
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }
}
