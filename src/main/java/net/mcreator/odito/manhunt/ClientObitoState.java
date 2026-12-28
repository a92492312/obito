package net.mcreator.odito.manhunt;

/** Клиентское зеркало силы и выбранной техники (заполняется {@code ObitoStateMessage}). */
public final class ClientObitoState {

    private static volatile int power = 0;
    private static volatile int selected = 0;

    private ClientObitoState() {
    }

    public static void update(int newPower, int newSelected) {
        power = newPower;
        selected = newSelected;
    }

    public static int power() {
        return power;
    }

    public static ObitoTechnique selectedTechnique() {
        return ObitoTechnique.byOrdinal(selected);
    }
}
