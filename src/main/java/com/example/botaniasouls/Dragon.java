package com.example.botaniasouls;

/** The dragons, with the mana price of one cycle. */
public enum Dragon {
    ENDER(100_000), AWAKENED(200_000), CHAOS(300_000), VOID(500_000), INFINITY(1_000_000);

    public final int mana;

    Dragon(int mana) {
        this.mana = mana;
    }

    public String soulName() {
        return name().toLowerCase(java.util.Locale.ROOT) + "_dragon_soul";
    }

    /** Compression level of a soul id: 0, 1 or 2. */
    public static int level(String id) {
        return id.endsWith("_x2") ? 2 : id.endsWith("_x1") ? 1 : 0;
    }

    /** The dragon behind a stored soul id, or null for an ordinary mob. */
    public static Dragon of(String id) {
        if (id.equals("minecraft:ender_dragon")) {
            return ENDER;
        }
        if (id.equals("draconicevolution:chaosguardian")) {
            return CHAOS;
        }
        String base = level(id) == 0 ? id : id.substring(0, id.length() - 3);
        for (Dragon dragon : values()) {
            if (base.equals(BotaniaSouls.MODID + ":" + dragon.soulName())) {
                return dragon;
            }
        }
        return null;
    }
}
