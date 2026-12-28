package com.example.botaniasouls;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

public class SoulSpawnerBlock extends Block {
    public SoulSpawnerBlock() {
        super(Material.IRON);
        setRegistryName(BotaniaSouls.MODID, "soul_spawner");
        setUnlocalizedName(BotaniaSouls.MODID + ".soul_spawner");
        setCreativeTab(BotaniaSouls.TAB);
        setHardness(3.0F);
        setResistance(10.0F);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SoulSpawnerTile();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
            EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (hand != EnumHand.MAIN_HAND || world.isRemote) {
            return true;
        }
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof SoulSpawnerTile)) {
            return false;
        }
        SoulSpawnerTile spawner = (SoulSpawnerTile) tile;
        ItemStack held = player.getHeldItem(hand);
        String id = SoulItem.soulId(held);

        if (!id.isEmpty() && spawner.getSoul().isEmpty()) {
            spawner.setSoul(id);
            if (!player.capabilities.isCreativeMode) {
                held.shrink(1);
            }
        } else if (held.isEmpty() && player.isSneaking() && !spawner.getSoul().isEmpty()) {
            spawnAsEntity(world, pos.up(), SoulItem.stackFor(spawner.getSoul()));
            spawner.setSoul("");
        }

        if (spawner.getSoul().isEmpty()) {
            player.sendStatusMessage(new TextComponentTranslation("message.botaniasouls.empty"), true);
        } else {
            player.sendStatusMessage(new TextComponentString(
                    SoulItem.stackFor(spawner.getSoul()).getDisplayName()
                    + " | " + spawner.getCurrentMana() + " / " + spawner.cost() + " mana"), true);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof SoulSpawnerTile) {
            ((SoulSpawnerTile) tile).dropContents();
        }
        super.breakBlock(world, pos, state);
    }
}
