package com.example.botaniasouls;

import java.util.List;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;

public class UpgradeItem extends Item {
    public enum Type { SPEED, YIELD, MANA }

    /** Cycle length in percent, drop multiplier in percent, mana discount in percent. Index 0 is no upgrade. */
    public static final int[] TIME = {100, 80, 65, 50, 35};
    public static final int[] YIELD = {100, 150, 200, 300, 400};
    public static final int[] DISCOUNT = {0, 15, 30, 45, 60};

    public final Type type;
    public final int level;

    public UpgradeItem(Type type, int level) {
        this.type = type;
        this.level = level;
        setMaxStackSize(16);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void addInformation(ItemStack stack, World world, List<String> tooltip, ITooltipFlag flag) {
        int value = type == Type.SPEED ? TIME[level] : type == Type.YIELD ? YIELD[level] : DISCOUNT[level];
        tooltip.add(I18n.translateToLocalFormatted("tooltip.botaniasouls.upgrade_" + type.name().toLowerCase(java.util.Locale.ROOT), value));
    }
}
