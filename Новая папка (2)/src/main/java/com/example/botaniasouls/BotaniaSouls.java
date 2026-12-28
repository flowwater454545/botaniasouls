package com.example.botaniasouls;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.monster.EntityElderGuardian;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

@Mod(modid = BotaniaSouls.MODID, name = "Botania Souls", version = "2.2.0",
        dependencies = "required-after:botania;required-after:draconicevolution;required-after:avaritia")
@Mod.EventBusSubscriber
public class BotaniaSouls {
    public static final String MODID = "botaniasouls";

    /** Soul drop chances without the enchantment, with level I and with level II. */
    private static final float[] MOB_CHANCE = {0.01F, 0.05F, 0.10F};
    private static final float[] BOSS_CHANCE = {0.15F, 0.30F, 0.35F};

    public static final CreativeTabs TAB = new CreativeTabs(MODID) {
        @Override
        public ItemStack getTabIconItem() {
            return SoulItem.create("minecraft:ender_dragon");
        }
    };

    @Mod.Instance(MODID)
    public static BotaniaSouls instance;

    public static final Block SPAWNER = new SoulSpawnerBlock();
    public static final Item SPAWNER_ITEM = new ItemBlock(SPAWNER).setRegistryName(MODID, "soul_spawner");
    public static final SoulItem SOUL = setup(new SoulItem(), "soul");
    public static final Item[] DRAGON_SOULS = new Item[Dragon.values().length - 1];
    /** Compressed souls: [dragon][0] is level I, [dragon][1] is level II. */
    public static final Item[][] COMPRESSED = new Item[Dragon.values().length][2];
    public static final Item VOID_ESSENCE = item("void_essence");
    public static final Item AWAKENED_HEART = item("awakened_dragon_heart");
    public static final Item CHAOS_HEART = item("chaos_dragon_heart");
    public static final Item CHAOS_INGOT = item("chaos_ingot");
    public static final Item VOID_HEART = item("void_heart");
    public static final Item VOID_SHARD = item("void_shard");
    public static final Item VOID_INGOT = item("void_ingot");
    public static final Item INFINITY_HEART = item("infinity_heart");
    public static final Item INFINITY_SHARD = item("infinity_shard");
    public static final Item ESSENCE = item("draconic_essence");
    public static final Enchantment SOUL_STEALER = new SoulStealerEnchantment();

    public static final Block ADVANCED = new AdvancedSpawnerBlock("advanced_spawner", 2);
    public static final Block FAIRY = new AdvancedSpawnerBlock("fairy_spawner", 5);
    public static final Item ADVANCED_ITEM = new ItemBlock(ADVANCED).setRegistryName(MODID, "advanced_spawner");
    public static final Item FAIRY_ITEM = new ItemBlock(FAIRY).setRegistryName(MODID, "fairy_spawner");
    public static final Item[] UPGRADES = new Item[UpgradeItem.Type.values().length * 4];

    static {
        SOUL.setMaxStackSize(AdvancedSpawnerTile.SOULS_PER_SLOT);
        for (UpgradeItem.Type type : UpgradeItem.Type.values()) {
            for (int level = 1; level <= 4; level++) {
                UPGRADES[type.ordinal() * 4 + level - 1] = setup(new UpgradeItem(type, level),
                        "upgrade_" + type.name().toLowerCase(java.util.Locale.ROOT) + "_" + level);
            }
        }
        // Every dragon except the vanilla one gets its own craftable soul item.
        for (Dragon dragon : Dragon.values()) {
            if (dragon != Dragon.ENDER) {
                DRAGON_SOULS[dragon.ordinal() - 1] = item(dragon.soulName()).setMaxStackSize(AdvancedSpawnerTile.SOULS_PER_SLOT);
            }
            for (int level = 1; level <= 2; level++) {
                COMPRESSED[dragon.ordinal()][level - 1] = item(dragon.soulName() + "_x" + level).setMaxStackSize(AdvancedSpawnerTile.SOULS_PER_SLOT);
            }
        }
    }

    private static <T extends Item> T setup(T item, String name) {
        item.setRegistryName(MODID, name);
        item.setUnlocalizedName(MODID + "." + name);
        item.setCreativeTab(TAB);
        return item;
    }

    private static Item item(String name) {
        return setup(new Item(), name);
    }

    @Mod.EventHandler
    public void init(net.minecraftforge.fml.common.event.FMLInitializationEvent event) {
        net.minecraftforge.fml.common.network.NetworkRegistry.INSTANCE.registerGuiHandler(this, new GuiHandler());
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().registerAll(SPAWNER, ADVANCED, FAIRY);
        GameRegistry.registerTileEntity(AdvancedSpawnerTile.class, new ResourceLocation(MODID, "advanced_spawner"));
        GameRegistry.registerTileEntity(SoulSpawnerTile.class, new ResourceLocation(MODID, "soul_spawner"));
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().registerAll(SPAWNER_ITEM, SOUL, AWAKENED_HEART, CHAOS_HEART, CHAOS_INGOT,
                VOID_HEART, VOID_SHARD, VOID_INGOT, INFINITY_HEART, INFINITY_SHARD, ESSENCE);
        event.getRegistry().registerAll(DRAGON_SOULS);
        event.getRegistry().registerAll(ADVANCED_ITEM, FAIRY_ITEM);
        event.getRegistry().registerAll(UPGRADES);
        event.getRegistry().register(VOID_ESSENCE);
        for (Item[] souls : COMPRESSED) {
            event.getRegistry().registerAll(souls);
        }
    }

    @SubscribeEvent
    public static void registerEnchantments(RegistryEvent.Register<Enchantment> event) {
        event.getRegistry().register(SOUL_STEALER);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        EntityLivingBase mob = event.getEntityLiving();
        if (mob.world.isRemote || mob instanceof EntityDragon) {
            return;
        }
        Entity killer = event.getSource().getTrueSource();
        ResourceLocation id = net.minecraft.entity.EntityList.getKey(mob);
        if (id == null || !SoulItem.hasSoul(id) || !(killer instanceof EntityPlayer) || killer instanceof FakePlayer) {
            return;
        }
        boolean boss = mob instanceof EntityWither || mob instanceof EntityElderGuardian
                || Dragon.of(id.toString()) != null;
        if (mob.getRNG().nextFloat() < chance((EntityPlayer) killer, boss)) {
            mob.entityDropItem(SoulItem.create(id.toString()), 0.0F);
        }
    }

    // The Ender Dragon never fires a death event, so its death animation is watched instead.
    @SubscribeEvent
    public static void onDragonTick(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityDragon)) {
            return;
        }
        EntityDragon dragon = (EntityDragon) event.getEntityLiving();
        if (dragon.world.isRemote || dragon.deathTicks != 1) {
            return;
        }
        // Handed to the nearest player so it cannot fall into the portal or the void.
        EntityPlayer player = dragon.world.getClosestPlayerToEntity(dragon, -1.0D);
        if (player != null && dragon.getRNG().nextFloat() < chance(player, true)) {
            ItemStack soul = SoulItem.create("minecraft:ender_dragon");
            if (!player.inventory.addItemStackToInventory(soul)) {
                player.dropItem(soul, false);
            }
        }
    }

    private static float chance(EntityPlayer player, boolean boss) {
        int level = EnchantmentHelper.getEnchantmentLevel(SOUL_STEALER, player.getHeldItemMainhand());
        float[] table = boss ? BOSS_CHANCE : MOB_CHANCE;
        return table[Math.min(level, table.length - 1)];
    }
}
