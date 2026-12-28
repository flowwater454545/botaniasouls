package com.example.botaniasouls;

import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.ISubtypeRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Loaded only when JEI is installed. */
@JEIPlugin
public class SoulsJeiPlugin implements IModPlugin {
    private static final String UID = BotaniaSouls.MODID + ".spawner";
    private IDrawable background;
    private IDrawable slot;

    @Override
    public void registerItemSubtypes(ISubtypeRegistry registry) {
        // Without this JEI treats all mob souls as the same item.
        registry.registerSubtypeInterpreter(BotaniaSouls.SOUL, SoulItem::getId);
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registry) {
        background = registry.getJeiHelpers().getGuiHelper().createBlankDrawable(160, 40);
        slot = registry.getJeiHelpers().getGuiHelper().getSlotDrawable();
        registry.addRecipeCategories(new Category());
    }

    @Override
    public void register(IModRegistry registry) {
        List<Drops> recipes = new ArrayList<>();
        for (Dragon dragon : Dragon.values()) {
            for (int level = 0; level <= 2; level++) {
                recipes.add(new Drops(dragon, level));
            }
        }
        registry.handleRecipes(Drops.class, drops -> drops, UID);
        registry.addRecipes(recipes, UID);
        registry.addRecipeCatalyst(new ItemStack(BotaniaSouls.SPAWNER_ITEM), UID);
        registry.addRecipeCatalyst(new ItemStack(BotaniaSouls.ADVANCED_ITEM), UID);
        registry.addRecipeCatalyst(new ItemStack(BotaniaSouls.FAIRY_ITEM), UID);
        registry.addIngredientInfo(new ItemStack(BotaniaSouls.SPAWNER_ITEM), VanillaTypes.ITEM,
                "jei.botaniasouls.spawner.info");
    }

    private static class Drops implements IRecipeWrapper {
        private final ItemStack soul;
        private final int mana;
        private final List<ItemStack> outputs = new ArrayList<>();
        private final List<String> notes = new ArrayList<>();

        Drops(Dragon dragon, int level) {
            Item item = level > 0 ? BotaniaSouls.COMPRESSED[dragon.ordinal()][level - 1]
                    : dragon == Dragon.ENDER ? null : BotaniaSouls.DRAGON_SOULS[dragon.ordinal() - 1];
            soul = item == null ? SoulItem.create("minecraft:ender_dragon") : new ItemStack(item);
            mana = dragon.mana << level;
            switch (dragon) {
                case ENDER:
                    add("draconicevolution:dragon_heart", 0, "1");
                    add("draconicevolution:draconium_dust", 0, "16-32");
                    add(new ItemStack(Items.DRAGON_BREATH), "1-3");
                    add(new ItemStack(Items.SKULL, 1, 5), "10%");
                    add("minecraft:dragon_egg", 0, "1%");
                    break;
                case AWAKENED:
                    add(new ItemStack(BotaniaSouls.AWAKENED_HEART), "1-3");
                    add("draconicevolution:draconic_ingot", 0, "1-64");
                    add("draconicevolution:draconic_block", 0, "1-64");
                    break;
                case CHAOS:
                    add(new ItemStack(BotaniaSouls.CHAOS_HEART), "1-3");
                    add("draconicevolution:chaos_shard", 0, "1-5");
                    add(new ItemStack(BotaniaSouls.CHAOS_INGOT), "1-64");
                    break;
                case VOID:
                    add(new ItemStack(BotaniaSouls.VOID_HEART), "1-3");
                    add(new ItemStack(BotaniaSouls.VOID_SHARD), "1-5");
                    add(new ItemStack(BotaniaSouls.VOID_INGOT), "1-64");
                    break;
                case INFINITY:
                    add(new ItemStack(BotaniaSouls.INFINITY_HEART), "1-3");
                    add(new ItemStack(BotaniaSouls.INFINITY_SHARD), "1-5");
                    add("avaritia:resource", 6, "1-64");
                    add("avaritia:block_resource", 1, "1-64");
                    break;
            }
            int rolls = 1 << (2 * level);
            if (rolls > 1) {
                for (int i = 0; i < notes.size(); i++) {
                    notes.set(i, notes.get(i) + " x" + rolls);
                }
            }
        }

        private void add(String name, int meta, String note) {
            Item item = Item.getByNameOrId(name);
            if (item != null) {
                add(new ItemStack(item, 1, meta), note);
            }
        }

        private void add(ItemStack stack, String note) {
            outputs.add(stack);
            notes.add(note);
        }

        @Override
        public void getIngredients(IIngredients ingredients) {
            ingredients.setInput(VanillaTypes.ITEM, soul);
            ingredients.setOutputs(VanillaTypes.ITEM, outputs);
        }

        @Override
        public void drawInfo(Minecraft minecraft, int width, int height, int mouseX, int mouseY) {
            minecraft.fontRenderer.drawString(">", 25, 5, 0x404040);
            minecraft.fontRenderer.drawString(I18n.format("jei.botaniasouls.mana", mana), 0, 26, 0x404040);
        }
    }

    private class Category implements IRecipeCategory<Drops> {
        @Override
        public String getUid() {
            return UID;
        }

        @Override
        public String getTitle() {
            return I18n.format("tile.botaniasouls.soul_spawner.name");
        }

        @Override
        public String getModName() {
            return "Botania Souls";
        }

        @Override
        public IDrawable getBackground() {
            return background;
        }

        @Override
        public void setRecipe(IRecipeLayout layout, Drops drops, IIngredients ingredients) {
            IGuiItemStackGroup stacks = layout.getItemStacks();
            stacks.init(0, true, 0, 0);
            stacks.setBackground(0, slot);
            for (int i = 0; i < drops.outputs.size(); i++) {
                stacks.init(i + 1, false, 40 + i * 18, 0);
                stacks.setBackground(i + 1, slot);
            }
            stacks.addTooltipCallback((index, input, stack, tooltip) -> {
                if (!input && index > 0 && index <= drops.notes.size()) {
                    tooltip.add(drops.notes.get(index - 1));
                }
            });
            stacks.set(ingredients);
        }
    }
}
