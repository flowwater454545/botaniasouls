package com.example.botaniasouls;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootTable;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import vazkii.botania.api.mana.IManaReceiver;

public class SoulSpawnerTile extends TileEntity implements ITickable, IManaReceiver {
    private static final int MAX_MANA = 4_000_000;
    private static final Method LOOT_TABLE = findLootTableMethod();

    private String soul = "";
    private int mana;
    private int timer;
    /** Items that did not fit into the chests yet. */
    private final List<ItemStack> buffer = new ArrayList<>();

    // getLootTable is protected. It is the only method of EntityLiving with no arguments
    // that returns a ResourceLocation, so it is found by shape, not by its obfuscated name.
    private static Method findLootTableMethod() {
        for (Method method : EntityLiving.class.getDeclaredMethods()) {
            if (method.getParameterCount() == 0 && method.getReturnType() == ResourceLocation.class) {
                method.setAccessible(true);
                return method;
            }
        }
        throw new IllegalStateException("getLootTable not found");
    }

    public String getSoul() {
        return soul;
    }

    public void setSoul(String id) {
        soul = id;
        timer = 0;
        markDirty();
    }

    private boolean isBoss() {
        return Dragon.of(soul) != null || soul.equals("minecraft:wither");
    }

    /** Mana per cycle. */
    public int cost() {
        Dragon dragon = Dragon.of(soul);
        if (dragon != null) {
            // Level I costs twice as much, level II four times as much.
            return dragon.mana << Dragon.level(soul);
        }
        return soul.equals("minecraft:wither") ? 100_000 : 500;
    }

    @Override
    public void update() {
        if (world.isRemote || world.getTotalWorldTime() % 10 != 0) {
            return;
        }
        List<IItemHandler> chests = neighbours();
        if (chests.isEmpty()) {
            return;
        }
        if (!buffer.isEmpty()) {
            push(chests);
            return;
        }
        // A redstone signal switches the spawner off.
        if (soul.isEmpty() || world.isBlockPowered(pos) || mana < cost()) {
            return;
        }
        timer += 10;
        // 20 ticks = 1 second: 60 seconds for bosses, 10 for other mobs.
        if (timer < (isBoss() ? 1200 : 200)) {
            return;
        }
        timer = 0;
        // Compressed level I rolls 4 times, level II 16 times.
        List<ItemStack> loot = new ArrayList<>();
        for (int i = 0; i < 1 << (2 * Dragon.level(soul)); i++) {
            List<ItemStack> one = roll((WorldServer) world, pos, soul);
            if (one == null) {
                return;
            }
            loot.addAll(one);
        }
        mana -= cost();
        for (ItemStack stack : loot) {
            if (!stack.isEmpty()) {
                buffer.add(stack);
            }
        }
        push(chests);
    }

    private List<IItemHandler> neighbours() {
        List<IItemHandler> found = new ArrayList<>();
        for (EnumFacing side : EnumFacing.values()) {
            TileEntity tile = world.getTileEntity(pos.offset(side));
            if (tile != null && !(tile instanceof SoulSpawnerTile)) {
                IItemHandler handler = tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side.getOpposite());
                if (handler != null) {
                    found.add(handler);
                }
            }
        }
        return found;
    }

    private void push(List<IItemHandler> chests) {
        for (int i = buffer.size() - 1; i >= 0; i--) {
            ItemStack rest = buffer.get(i);
            for (IItemHandler chest : chests) {
                rest = ItemHandlerHelper.insertItemStacked(chest, rest, false);
                if (rest.isEmpty()) {
                    break;
                }
            }
            if (rest.isEmpty()) {
                buffer.remove(i);
            } else {
                buffer.set(i, rest);
            }
        }
        markDirty();
    }

    /** One roll of the soul's drops, without any multipliers. Returns null for an unusable soul. */
    static List<ItemStack> roll(WorldServer server, BlockPos pos, String soul) {
        List<ItemStack> loot = new ArrayList<>();
        Dragon dragon = Dragon.of(soul);
        if (dragon != null) {
            dragonLoot(dragon, server.rand, loot);
            return loot;
        }
        ResourceLocation id = new ResourceLocation(soul);
        // The mob is only used to read its loot table and is never added to the world.
        Entity entity = EntityList.createEntityByIDFromName(id, server);
        if (!(entity instanceof EntityLiving)) {
            return null;
        }
        if (soul.equals("minecraft:magma_cube")) {
            // Tiny magma cubes drop nothing.
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("Size", 1);
            entity.readFromNBT(tag);
        }
        entity.setPosition(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        ResourceLocation tableId;
        try {
            tableId = (ResourceLocation) LOOT_TABLE.invoke(entity);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        if (tableId != null) {
            FakePlayer player = FakePlayerFactory.getMinecraft(server);
            LootContext context = new LootContext.Builder(server)
                    .withLootedEntity(entity)
                    .withDamageSource(DamageSource.causePlayerDamage(player))
                    .withPlayer(player)
                    .build();
            LootTable table = server.getLootTableManager().getLootTableFromLocation(tableId);
            loot.addAll(table.generateLootForPools(server.rand, context));
        }
        addExtras(soul, server.rand, loot);
        return loot;
    }

    private static void dragonLoot(Dragon dragon, Random random, List<ItemStack> loot) {
        switch (dragon) {
            case ENDER:
                add(loot, "draconicevolution:dragon_heart", 0, 1);
                add(loot, "draconicevolution:draconium_dust", 0, 16 + random.nextInt(17));
                loot.add(new ItemStack(Items.DRAGON_BREATH, 1 + random.nextInt(3)));
                if (random.nextInt(10) == 0) {
                    loot.add(new ItemStack(Items.SKULL, 1, 5));
                }
                if (random.nextInt(100) == 0) {
                    loot.add(new ItemStack(Blocks.DRAGON_EGG));
                }
                break;
            case AWAKENED:
                loot.add(new ItemStack(BotaniaSouls.AWAKENED_HEART, hearts(random)));
                add(loot, "draconicevolution:draconic_ingot", 0, ingots(random));
                add(loot, "draconicevolution:draconic_block", 0, blocks(random));
                break;
            case CHAOS:
                loot.add(new ItemStack(BotaniaSouls.CHAOS_HEART, hearts(random)));
                add(loot, "draconicevolution:chaos_shard", 0, shards(random));
                loot.add(new ItemStack(BotaniaSouls.CHAOS_INGOT, ingots(random)));
                break;
            case VOID:
                loot.add(new ItemStack(BotaniaSouls.VOID_HEART, hearts(random)));
                loot.add(new ItemStack(BotaniaSouls.VOID_SHARD, shards(random)));
                loot.add(new ItemStack(BotaniaSouls.VOID_INGOT, ingots(random)));
                break;
            case INFINITY:
                loot.add(new ItemStack(BotaniaSouls.INFINITY_HEART, hearts(random)));
                loot.add(new ItemStack(BotaniaSouls.INFINITY_SHARD, shards(random)));
                add(loot, "avaritia:resource", 6, ingots(random));
                add(loot, "avaritia:block_resource", 1, blocks(random));
                break;
        }
    }

    private static void add(List<ItemStack> loot, String name, int meta, int count) {
        Item item = Item.getByNameOrId(name);
        if (item != null) {
            loot.add(new ItemStack(item, count, meta));
        }
    }

    /** 1-3: at least 1 is 100%, at least 2 is 30%, 3 is 10%. */
    private static int hearts(Random random) {
        float roll = random.nextFloat();
        return roll < 0.10F ? 3 : roll < 0.30F ? 2 : 1;
    }

    /** 1-5: at least n is 100%, 60%, 35%, 15%, 5%. */
    private static int shards(Random random) {
        float roll = random.nextFloat();
        return roll < 0.05F ? 5 : roll < 0.15F ? 4 : roll < 0.35F ? 3 : roll < 0.60F ? 2 : 1;
    }

    /** 1-64: the chance of at least n is 1 / sqrt(n). */
    private static int ingots(Random random) {
        double roll = 1.0 - random.nextDouble();
        return (int) Math.min(64.0, 1.0 / (roll * roll));
    }

    /** 1-64: the chance of at least n is 1 / n. */
    private static int blocks(Random random) {
        double roll = 1.0 - random.nextDouble();
        return (int) Math.min(64.0, 1.0 / roll);
    }

    /** Drops for mobs whose loot table is empty or misses their main resource. */
    private static void addExtras(String soul, Random random, List<ItemStack> loot) {
        switch (soul) {
            case "minecraft:wither":
                loot.add(new ItemStack(Items.NETHER_STAR));
                break;
            case "minecraft:villager":
                loot.add(new ItemStack(Items.EMERALD));
                break;
            case "minecraft:wolf":
                loot.add(new ItemStack(Items.BONE));
                break;
            case "minecraft:bat":
            case "minecraft:ocelot":
                loot.add(new ItemStack(Items.STRING));
                break;
            case "minecraft:silverfish":
                loot.add(new ItemStack(Items.IRON_NUGGET));
                break;
            case "minecraft:endermite":
                loot.add(new ItemStack(Items.ENDER_PEARL));
                break;
            case "minecraft:vex":
                loot.add(new ItemStack(Items.IRON_INGOT));
                break;
            default:
                break;
        }
    }

    public void dropContents() {
        if (!soul.isEmpty()) {
            Block.spawnAsEntity(world, pos, SoulItem.stackFor(soul));
        }
        for (ItemStack stack : buffer) {
            Block.spawnAsEntity(world, pos, stack);
        }
        buffer.clear();
        soul = "";
    }

    // Botania mana (the spelling "recieve" is Botania's own in 1.12.2)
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
        tag.setString("Soul", soul);
        tag.setInteger("Mana", mana);
        tag.setInteger("Timer", timer);
        NBTTagList items = new NBTTagList();
        for (ItemStack stack : buffer) {
            items.appendTag(stack.writeToNBT(new NBTTagCompound()));
        }
        tag.setTag("Buffer", items);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        soul = tag.getString("Soul");
        mana = tag.getInteger("Mana");
        timer = tag.getInteger("Timer");
        buffer.clear();
        NBTTagList items = tag.getTagList("Buffer", 10);
        for (int i = 0; i < items.tagCount(); i++) {
            buffer.add(new ItemStack(items.getCompoundTagAt(i)));
        }
    }
}
