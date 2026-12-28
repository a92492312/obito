package net.mcreator.odito.manhunt;

/**
 * Техники Обито. Это способности, а не предметы: спидраннер переключает их клавишей G
 * и применяет клавишей R. Каждая техника открывается на своей стадии.
 * Пассивный Шаринган (видно охотников на HUD) доступен всем стадиям и отдельной техникой не является.
 */
public enum ObitoTechnique {
    SHURIKEN("Сюрикэн", ObitoStage.GENIN, 20),
    KATON("Катон: Гокаку но дзюцу", ObitoStage.CHUNIN, 200),
    KAMUI("Камуи: телепорт", ObitoStage.MANGEKYO, 100),
    KAMUI_PULL("Камуи: притяжение", ObitoStage.KAMUI_DIMENSION, 300),
    JUUBI("Режим Джуби", ObitoStage.JUUBI, 2400),
    TSUKUYOMI("Бесконечное Цукуёми", ObitoStage.INFINITE_TSUKUYOMI, 6000);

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
