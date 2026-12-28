package com.example.botaniasouls;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = BotaniaSouls.MODID, value = Side.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void models(ModelRegistryEvent event) {
        for (Item item : new Item[] {BotaniaSouls.SPAWNER_ITEM, BotaniaSouls.SOUL, BotaniaSouls.AWAKENED_HEART,
                BotaniaSouls.CHAOS_HEART, BotaniaSouls.CHAOS_INGOT, BotaniaSouls.VOID_HEART, BotaniaSouls.VOID_SHARD,
                BotaniaSouls.VOID_INGOT, BotaniaSouls.INFINITY_HEART, BotaniaSouls.INFINITY_SHARD, BotaniaSouls.ESSENCE,
                BotaniaSouls.VOID_ESSENCE}) {
            model(item);
        }
        for (Item item : BotaniaSouls.DRAGON_SOULS) {
            model(item);
        }
        for (Item[] souls : BotaniaSouls.COMPRESSED) {
            for (Item item : souls) {
                model(item);
            }
        }
        BotaniaSouls.SOUL.setTileEntityItemStackRenderer(new SoulRenderer());
        model(BotaniaSouls.ADVANCED_ITEM);
        model(BotaniaSouls.FAIRY_ITEM);
        for (Item item : BotaniaSouls.UPGRADES) {
            model(item);
        }
    }

    private static void model(Item item) {
        ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
    }
}
