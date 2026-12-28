package net.mcreator.odito.manhunt;

/**
 * Восемь стадий Обито. Переход между стадиями происходит по накопленной «силе» (очкам),
 * которую спидраннер получает за бои, убийства и выживание.
 * Порядок элементов важен: стадия N открывает техники и снаряжение стадий ≤ N.
 */
public enum ObitoStage {
    GENIN("Стадия 1 — Генин", 0),
    ZETSU("Стадия 2 — Спиральный Зецу", 25),
    TIGER("Стадия 3 — Тигровая маска", 60),
    TOBI("Стадия 4 — Тоби в оранжевой маске", 100),
    PAIN("Стадия 5 — Белая маска и Риннеган", 150),
    NO_MASK("Стадия 6 — Без маски", 200),
    JUUBI("Стадия 7 — Джубито", 260),
    SIX_PATHS("Стадия 8 — Шесть Путей", 340);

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
