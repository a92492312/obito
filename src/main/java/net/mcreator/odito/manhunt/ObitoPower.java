package net.mcreator.odito.manhunt;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Очки силы спидраннера (хранятся в персистентном NBT игрока).
 * При переходе в новую стадию выдаётся броня/оружие этой стадии и отправляется уведомление.
 */
public final class ObitoPower {

    private static final String KEY_POWER = "odito_power";
    private static final String KEY_SELECTED = "odito_technique";

    private ObitoPower() {
    }

    public static int get(ServerPlayer player) {
        return root(player).getInt(KEY_POWER);
    }

    public static ObitoStage stage(ServerPlayer player) {
        return ObitoStage.byPower(get(player));
    }

    public static int getSelected(ServerPlayer player) {
        return root(player).getInt(KEY_SELECTED);
    }

    public static void setSelected(ServerPlayer player, int ordinal) {
        CompoundTag tag = root(player);
        tag.putInt(KEY_SELECTED, ordinal);
        save(player, tag);
    }

    public static void add(ServerPlayer player, int amount) {
        setPower(player, get(player) + amount);
    }

    public static void setPower(ServerPlayer player, int value) {
        int before = ObitoStage.byPower(get(player)).ordinal();
        int now = Math.max(0, value);

        CompoundTag tag = root(player);
        tag.putInt(KEY_POWER, now);
        save(player, tag);

        ObitoStage after = ObitoStage.byPower(now);
        if (after.ordinal() > before) {
            ObitoGear.grantUpTo(player, after);
            player.sendSystemMessage(Component.literal(
                    "§5[Обито] §rНовая стадия: §d" + after.title()));
            ObitoStage next = after.next();
            if (next != after) {
                player.sendSystemMessage(Component.literal(
                        "§7До следующей стадии: " + (next.threshold() - now) + " очков силы"));
            }
        }
        ObitoSync.send(player);
    }

    private static CompoundTag root(ServerPlayer player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static void save(ServerPlayer player, CompoundTag tag) {
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, tag);
    }
}
