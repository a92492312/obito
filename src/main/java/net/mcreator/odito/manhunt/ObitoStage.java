package net.mcreator.odito.manhunt;

/**
 * Стадии Обито. Переход между стадиями происходит по накопленной «силе» (очкам),
 * которую спидраннер получает за бои, убийства и время выживания.
 * Порядок элементов важен: стадия N открывает все техники и броню стадий ≤ N.
 */
public enum ObitoStage {
    GENIN("Стадия 1 — Генин", 0),
    CHUNIN("Стадия 2 — Чунин", 25),
    MANGEKYO("Стадия 3 — Мангэкё Шаринган", 60),
    KAMUI_DIMENSION("Стадия 4 — Измерение Камуи", 120),
    JUUBI("Стадия 5 — Режим Джуби", 200),
    INFINITE_TSUKUYOMI("Стадия 6 — Бесконечное Цукуёми", 300);

    private final String title;
    private final int threshold;

    ObitoStage(String title, int threshold) {
        this.title = title;
        this.threshold = threshold;
    }

    public String title() {
        return title;
    }

    /** Сколько очков силы нужно для входа в стадию. */
    public int threshold() {
        return threshold;
    }

    /** Следующая стадия или эта же, если это максимальная. */
    public ObitoStage next() {
        return ordinal() + 1 < values().length ? values()[ordinal() + 1] : this;
    }

    public static ObitoStage byPower(int power) {
        ObitoStage result = GENIN;
        for (ObitoStage stage : values()) {
            if (power >= stage.threshold) {
                result = stage;
            }
        }
        return result;
    }
}
