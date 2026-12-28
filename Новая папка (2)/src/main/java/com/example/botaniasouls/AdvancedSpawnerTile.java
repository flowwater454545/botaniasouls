package com.example.botaniasouls;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import vazkii.botania.api.mana.IManaReceiver;

public class AdvancedSpawnerTile extends TileEntity implements ITickable, IManaReceiver {
    public static final int SOULS = 10;
    public static final int SOULS_PER_SLOT = 15;
    public static final int OUTPUTS = 27;
    public static final int MAX_MANA = 10_000_000;
    /** Loot is rolled at most this many times per slot, then counts are scaled up, to avoid lag. */
    private static final int MAX_SAMPLES = 8;

    public final ItemStackHandler souls = handler(SOULS);
    public final ItemStackHandler upgrades = handler(3);
    public final ItemStackHandler outputs = handler(OUTPUTS);
    public int mana;
    private final int[] timers = new int[SOULS];
    /** Drops waiting for a free output slot. */
    private final List<Pending> pending = new ArrayList<>();
    private final IItemHandler extractOnly = new ExtractOnly();

    private static class Pending {
        final ItemStack item;
        long count;

        Pending(ItemStack item, long count) {
            this.item = item;
            this.count = count;
        }
    }

    private ItemStackHandler handler(int size) {
        return new ItemStackHandler(size) {
            @Override
            protected void onContentsChanged(int slot) {
                markDirty();
            }

            @Override
            public int getSlotLimit(int slot) {
                return size == 3 ? 1 : size == SOULS ? SOULS_PER_SLOT : 64;
            }
        };
    }

    private int upgradeLevel(UpgradeItem.Type type) {
        ItemStack stack = upgrades.getStackInSlot(type.ordinal());
        return stack.getItem() instanceof UpgradeItem ? ((UpgradeItem) stack.getItem()).level : 0;
    }

    @Override
    public void update() {
        if (world.isRemote || world.getTotalWorldTime() % 10 != 0) {
            return;
        }
        export();
        if (!pending.isEmpty() || world.isBlockPowered(pos)
                || !(world.getBlockState(pos).getBlock() instanceof AdvancedSpawnerBlock)) {
            return;
        }
        int multiplier = ((AdvancedSpawnerBlock) world.getBlockState(pos).getBlock()).multiplier;
        for (int slot = 0; slot < SOULS; slot++) {
            ItemStack stack = souls.getStackInSlot(slot);
            String soul = stack.isEmpty() ? "" : SoulItem.soulId(stack);
            if (soul.isEmpty()) {
                timers[slot] = 0;
                continue;
            }
            Dragon dragon = Dragon.of(soul);
            boolean boss = dragon != null || soul.equals("minecraft:wither");
            long unit = dragon != null ? (long) dragon.mana << Dragon.level(soul) : boss ? 100_000 : 500;
            unit = unit * (100 - UpgradeItem.DISCOUNT[upgradeLevel(UpgradeItem.Type.MANA)]) / 100;
            // Only as many souls work as there is mana for.
            int active = (int) Math.min(stack.getCount(), mana / unit);
            if (active == 0) {
                continue;
            }
            timers[slot] += 10;
            if (timers[slot] < (boss ? 1200 : 200) * UpgradeItem.TIME[upgradeLevel(UpgradeItem.Type.SPEED)] / 100) {
                continue;
            }
            timers[slot] = 0;
            long rolls = (long) active * multiplier * (1 << (2 * Dragon.level(soul)))
                    * UpgradeItem.YIELD[upgradeLevel(UpgradeItem.Type.YIELD)] / 100;
            if (produce((WorldServer) world, soul, rolls)) {
                mana -= (int) (unit * active);
                markDirty();
            }
        }
        export();
    }

    private boolean produce(WorldServer server, String soul, long rolls) {
        int samples = (int) Math.min(rolls, MAX_SAMPLES);
        for (int i = 0; i < samples; i++) {
            List<ItemStack> loot = SoulSpawnerTile.roll(server, pos, soul);
            if (loot == null) {
                return false;
            }
            // Spread the remainder so that the total is exactly "rolls" times.
            long times = rolls / samples + (i < rolls % samples ? 1 : 0);
            for (ItemStack stack : loot) {
                if (!stack.isEmpty()) {
                    queue(stack, stack.getCount() * times);
                }
            }
        }
        return true;
    }

    private void queue(ItemStack stack, long count) {
        for (Pending entry : pending) {
            if (ItemHandlerHelper.canItemStacksStack(entry.item, stack)) {
                entry.count += count;
                return;
            }
        }
        pending.add(new Pending(ItemHandlerHelper.copyStackWithSize(stack, 1), count));
    }

    /** Moves drops into the output slots and on into adjacent chests. */
    private void export() {
        List<IItemHandler> chests = new ArrayList<>();
        for (EnumFacing side : EnumFacing.values()) {
            TileEntity tile = world.getTileEntity(pos.offset(side));
            if (tile != null && !(tile instanceof AdvancedSpawnerTile)) {
                IItemHandler chest = tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side.getOpposite());
                if (chest != null) {
                    chests.add(chest);
                }
            }
        }
        // A few passes, so that large amounts do not wait for many cycles.
        for (int pass = 0; pass < 4; pass++) {
            fillOutputs();
            boolean moved = false;
            for (int slot = 0; slot < OUTPUTS; slot++) {
                ItemStack rest = outputs.getStackInSlot(slot);
                if (rest.isEmpty()) {
                    continue;
                }
                int before = rest.getCount();
                for (IItemHandler chest : chests) {
                    rest = ItemHandlerHelper.insertItemStacked(chest, rest, false);
                    if (rest.isEmpty()) {
                        break;
                    }
                }
                if (rest.getCount() != before || rest.isEmpty()) {
                    outputs.setStackInSlot(slot, rest);
                    moved = true;
                }
            }
            if (!moved) {
                break;
            }
        }
        fillOutputs();
    }

    private void fillOutputs() {
        for (int i = pending.size() - 1; i >= 0; i--) {
            Pending entry = pending.get(i);
            while (entry.count > 0) {
                int size = (int) Math.min(entry.count, entry.item.getMaxStackSize());
                ItemStack rest = ItemHandlerHelper.insertItemStacked(outputs,
                        ItemHandlerHelper.copyStackWithSize(entry.item, size), false);
                entry.count -= size - rest.getCount();
                if (!rest.isEmpty()) {
                    break;
                }
            }
            if (entry.count <= 0) {
                pending.remove(i);
            }
        }
        markDirty();
    }

    public void dropContents() {
        for (ItemStackHandler handler : new ItemStackHandler[] {souls, upgrades, outputs}) {
            for (int i = 0; i < handler.getSlots(); i++) {
                if (!handler.getStackInSlot(i).isEmpty()) {
                    Block.spawnAsEntity(world, pos, handler.getStackInSlot(i));
                }
            }
        }
        // Waiting drops are limited to 64 stacks, more item entities would lag the game.
        int stacks = 0;
        for (Pending entry : pending) {
            while (entry.count > 0 && stacks++ < 64) {
                int size = (int) Math.min(entry.count, entry.item.getMaxStackSize());
                Block.spawnAsEntity(world, pos, ItemHandlerHelper.copyStackWithSize(entry.item, size));
                entry.count -= size;
            }
        }
        pending.clear();
    }

    // Hoppers and pipes can only take drops out.
    private class ExtractOnly implements IItemHandler {
        @Override
        public int getSlots() {
            return OUTPUTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return outputs.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return outputs.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }
    }

    @Override
    public boolean hasCapability(Capability<?> capability, EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
                ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(extractOnly)
                : super.getCapability(capability, side);
    }

    @Override
    public int getCurrentMana() {
        return mana;
    }

    @Override
    public boolean isFull() {
        return mana >= MAX_MANA;
    }

    @Override
    public void recieveMana(int amount) {
        mana = Math.max(0, Math.min(MAX_MANA, mana + amount));
        markDirty();
    }

    @Override
    public boolean canRecieveManaFromBursts() {
        return true;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Souls", souls.serializeNBT());
        tag.setTag("Upgrades", upgrades.serializeNBT());
        tag.setTag("Outputs", outputs.serializeNBT());
        tag.setInteger("Mana", mana);
        tag.setIntArray("Timers", timers);
        NBTTagList list = new NBTTagList();
        for (Pending entry : pending) {
            NBTTagCompound item = entry.item.writeToNBT(new NBTTagCompound());
            item.setLong("Num", entry.count);
            list.appendTag(item);
        }
        tag.setTag("Pending", list);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        souls.deserializeNBT(tag.getCompoundTag("Souls"));
        upgrades.deserializeNBT(tag.getCompoundTag("Upgrades"));
        outputs.deserializeNBT(tag.getCompoundTag("Outputs"));
        mana = tag.getInteger("Mana");
        int[] saved = tag.getIntArray("Timers");
        System.arraycopy(saved, 0, timers, 0, Math.min(saved.length, SOULS));
        pending.clear();
        NBTTagList list = tag.getTagList("Pending", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound item = list.getCompoundTagAt(i);
            pending.add(new Pending(new ItemStack(item), item.getLong("Num")));
        }
    }
}
