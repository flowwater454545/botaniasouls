package com.example.botaniasouls;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

public class GuiHandler implements IGuiHandler {
    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));
        return tile instanceof AdvancedSpawnerTile
                ? new SpawnerContainer(player.inventory, (AdvancedSpawnerTile) tile) : null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        Object container = getServerGuiElement(id, player, world, x, y, z);
        // The GUI class is only loaded on the client, where this method is called.
        return container == null ? null : new SpawnerGui((SpawnerContainer) container);
    }
}
