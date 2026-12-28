package vazkii.botania.api.mana;

public interface IManaReceiver extends IManaBlock {
    boolean isFull();
    void recieveMana(int mana);
    boolean canRecieveManaFromBursts();
}
