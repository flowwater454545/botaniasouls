package com.example.botaniasouls;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

public class SpawnerContainer extends Container {
    private static final int MACHINE = AdvancedSpawnerTile.SOULS + 3 + AdvancedSpawnerTile.OUTPUTS;
    public final AdvancedSpawnerTile tile;

    public SpawnerContainer(InventoryPlayer player, AdvancedSpawnerTile tile) {
        this.tile = tile;
        for (int i = 0; i < AdvancedSpawnerTile.SOULS; i++) {
            addSlotToContainer(new Filtered(tile.souls, i, 26 + (i % 5) * 18, 18 + (i / 5) * 18) {
                @Override
                public boolean isItemValid(ItemStack stack) {
                    return !SoulItem.soulId(stack).isEmpty();
                }
            });
        }
        for (UpgradeItem.Type type : UpgradeItem.Type.values()) {
            addSlotToContainer(new Filtered(tile.upgrades, type.ordinal(), 134, 18 + type.ordinal() * 18) {
                @Override
                public boolean isItemValid(ItemStack stack) {
                    return stack.getItem() instanceof UpgradeItem && ((UpgradeItem) stack.getItem()).type == type;
                }
            });
        }
        for (int i = 0; i < AdvancedSpawnerTile.OUTPUTS; i++) {
            addSlotToContainer(new Filtered(tile.outputs, i, 8 + (i % 9) * 18, 84 + (i / 9) * 18));
        }
        for (int i = 0; i < 27; i++) {
            addSlotToContainer(new Slot(player, i + 9, 8 + (i % 9) * 18, 150 + (i / 9) * 18));
        }
        for (int i = 0; i < 9; i++) {
            addSlotToContainer(new Slot(player, i, 8 + i * 18, 208));
        }
    }

    /** A machine slot that accepts nothing unless overridden. */
    private static class Filtered extends SlotItemHandler {
        Filtered(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return false;
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !tile.isInvalid() && player.getDistanceSq(tile.getPos()) <= 64.0;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack().copy();
        ItemStack original = stack.copy();
        boolean moved = index < MACHINE
                ? mergeItemStack(stack, MACHINE, inventorySlots.size(), true)
                : mergeItemStack(stack, 0, AdvancedSpawnerTile.SOULS + 3, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        slot.putStack(stack.isEmpty() ? ItemStack.EMPTY : stack);
        return original;
    }

    // Window properties are 16 bit, so mana is sent in two halves.
    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        for (IContainerListener listener : listeners) {
            listener.sendWindowProperty(this, 0, tile.mana >>> 16);
            listener.sendWindowProperty(this, 1, tile.mana & 0xFFFF);
        }
    }

    @Override
    public void updateProgressBar(int id, int value) {
        if (id == 0) {
            tile.mana = (tile.mana & 0xFFFF) | ((value & 0xFFFF) << 16);
        } else if (id == 1) {
            tile.mana = (tile.mana & 0xFFFF0000) | (value & 0xFFFF);
        }
    }
}
