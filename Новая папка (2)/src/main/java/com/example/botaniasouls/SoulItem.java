package com.example.botaniasouls;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.translation.I18n;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/** One item for every mob: the mob id is stored in NBT, so modded mobs work too. */
public class SoulItem extends Item {
    private static final String KEY = "Entity";

    public static boolean hasSoul(ResourceLocation id) {
        EntityEntry entry = ForgeRegistries.ENTITIES.getValue(id);
        return entry != null && EntityLiving.class.isAssignableFrom(entry.getEntityClass());
    }

    public static ItemStack create(String id) {
        ItemStack stack = new ItemStack(BotaniaSouls.SOUL);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString(KEY, id);
        stack.setTagCompound(tag);
        return stack;
    }

    public static String getId(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getString(KEY) : "";
    }

    /** The id a spawner should store for this stack, or an empty string if it is not a soul. */
    public static String soulId(ItemStack stack) {
        if (stack.getItem() == BotaniaSouls.SOUL) {
            String id = getId(stack);
            return hasSoul(new ResourceLocation(id)) ? id : "";
        }
        String name = String.valueOf(stack.getItem().getRegistryName());
        return Dragon.of(name) != null ? name : "";
    }

    /** The soul item for a stored id. */
    public static ItemStack stackFor(String id) {
        if (id.startsWith(BotaniaSouls.MODID + ":")) {
            Item soul = Item.getByNameOrId(id);
            if (soul != null) {
                return new ItemStack(soul);
            }
        }
        return create(id);
    }

    @Override
    @SuppressWarnings("deprecation")
    public String getItemStackDisplayName(ItemStack stack) {
        String mob = EntityList.getTranslationName(new ResourceLocation(getId(stack)));
        return mob == null ? super.getItemStackDisplayName(stack)
                : I18n.translateToLocalFormatted("item.botaniasouls.soul.named",
                        I18n.translateToLocal("entity." + mob + ".name"));
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (!isInCreativeTab(tab)) {
            return;
        }
        for (ResourceLocation id : ForgeRegistries.ENTITIES.getKeys()) {
            if (hasSoul(id)) {
                items.add(create(id.toString()));
            }
        }
    }
}
