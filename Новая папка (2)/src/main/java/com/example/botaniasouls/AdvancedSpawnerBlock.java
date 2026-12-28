package com.example.botaniasouls;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class AdvancedSpawnerBlock extends Block {
    public final int multiplier;

    public AdvancedSpawnerBlock(String name, int multiplier) {
        super(Material.IRON);
        this.multiplier = multiplier;
        setRegistryName(BotaniaSouls.MODID, name);
        setUnlocalizedName(BotaniaSouls.MODID + "." + name);
        setCreativeTab(BotaniaSouls.TAB);
        setHardness(5.0F);
        setResistance(20.0F);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new AdvancedSpawnerTile();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
            EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            player.openGui(BotaniaSouls.instance, 0, world, pos.getX(), pos.getY(), pos.getZ());
        }
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof AdvancedSpawnerTile) {
            ((AdvancedSpawnerTile) tile).dropContents();
        }
        super.breakBlock(world, pos, state);
    }
}
