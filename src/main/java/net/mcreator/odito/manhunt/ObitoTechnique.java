package net.mcreator.odito.manhunt;

/**
 * Техники Обито. Это способности, а не предметы: спидраннер переключает их клавишей G
 * и применяет клавишей R. Каждая техника открывается на своей стадии.
 * Пассивный Шаринган (видно охотников на HUD) отдельной техникой не является.
 */
public enum ObitoTechnique {
    SHURIKEN("Сюрикэн", ObitoStage.GENIN, 20),
    KATON("Катон: Гокаку но дзюцу", ObitoStage.GENIN, 200),
    MOKUTON_CUT("Мокутон: режущие ветви", ObitoStage.ZETSU, 300),
    KAMUI("Камуи: телепорт и неосязаемость", ObitoStage.ZETSU, 100),
    KAMUI_PULL("Камуи: поглощение", ObitoStage.TIGER, 300),
    GENJUTSU("Гендзюцу Шарингана", ObitoStage.TIGER, 400),
    MOLE("Крот: перемещение под землёй", ObitoStage.TOBI, 160),
    IZANAGI("Изанаги", ObitoStage.TOBI, 3600),
    GEDO_MAZO("Призыв Гедо Мазо", ObitoStage.PAIN, 2400),
    WOOD_ROOTS("Мокутон: подземные корни", ObitoStage.NO_MASK, 200),
    JUUBI("Режим Джуби", ObitoStage.JUUBI, 2400),
    TRUTH_BALLS("Шары Поиска Истины", ObitoStage.JUUBI, 400),
    TSUKUYOMI("Бесконечное Цукуёми", ObitoStage.SIX_PATHS, 6000);

    private final String title;
    private final ObitoStage requiredStage;
    private final int cooldownTicks;

    ObitoTechnique(String title, ObitoStage requiredStage, int cooldownTicks) {
        this.title = title;
        this.requiredStage = requiredStage;
        this.cooldownTicks = cooldownTicks;
    }

    public String title() {
        return title;
    }

    public ObitoStage requiredStage() {
        return requiredStage;
    }

    public int cooldownTicks() {
        return cooldownTicks;
    }

    public boolean isUnlockedAt(ObitoStage stage) {
        return stage.ordinal() >= requiredStage.ordinal();
    }

    public static ObitoTechnique byOrdinal(int index) {
        ObitoTechnique[] all = values();
        return all[Math.max(0, Math.min(index, all.length - 1))];
    }
}
