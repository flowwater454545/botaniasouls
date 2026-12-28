package com.example.botaniasouls;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.inventory.EntityEquipmentSlot;

/** Sword enchantment that raises the soul drop chance. */
public class SoulStealerEnchantment extends Enchantment {
    public SoulStealerEnchantment() {
        super(Rarity.RARE, EnumEnchantmentType.WEAPON, new EntityEquipmentSlot[] {EntityEquipmentSlot.MAINHAND});
        setRegistryName(BotaniaSouls.MODID, "soul_stealer");
        setName(BotaniaSouls.MODID + ".soul_stealer");
    }

    @Override
    public int getMaxLevel() {
        return 2;
    }

    @Override
    public int getMinEnchantability(int level) {
        return 15 + (level - 1) * 10;
    }

    @Override
    public int getMaxEnchantability(int level) {
        return getMinEnchantability(level) + 40;
    }
}
