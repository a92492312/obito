package net.mcreator.odito.manhunt;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import net.mcreator.odito.kamui.KamuiNetworking;

/**
 * Серверная логика режима «Спидраннер против охотников» (manhunt) в тематике Обито.
 * Роль игрока хранится в его персистентном NBT (переживает смерть и перезаход)
 * и дублируется в карте {@link #ROLES} для быстрого доступа на сервере.
 * Клиент получает роли через {@link KamuiNetworking#syncRoles(Map, boolean)}.
 */
public final class ManhuntRoles {

    public static final int NONE = 0;
    public static final int SPEEDRUNNER = 1;
    public static final int HUNTER = 2;

    private static final String KEY = "odito_role";

    /** uuid -> роль (только для игроков, которые когда-либо получали роль). */
    private static final Map<UUID, Integer> ROLES = new ConcurrentHashMap<>();
    private static boolean active = false;

    private ManhuntRoles() {
    }

    public static int getRole(Player player) {
        return ROLES.getOrDefault(player.getUUID(), NONE);
    }

    /** Назначить роль и сразу синхронизировать с клиентами. */
    public static void setRole(ServerPlayer player, int role) {
        ROLES.put(player.getUUID(), role);
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putInt(KEY, role);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        syncAll(player.getServer());
        ObitoSync.send(player);
    }

    /** Прочитать роль из NBT при входе/ресpawn (чтобы переживала перезагрузку сервера). */
    public static void loadFromNbt(ServerPlayer player) {
        int role = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(KEY);
        ROLES.put(player.getUUID(), role);
    }

    public static boolean isActive() {
        return active;
    }

    public static void start(MinecraftServer server) {
        active = true;
        if (server != null) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (getRole(p) == SPEEDRUNNER) {
                    ObitoPower.setPower(p, 0);
                }
            }
        }
        giveKits(server);
        syncAll(server);
        broadcast(server, "§5[Obito] §rОхота началась! Спидраннер — беги, охотники — в погоню.");
        broadcast(server, "§7Правила: спидраннер должен убить Эндер-дракона. Охотники должны убить спидраннера.");
    }

    public static void stop(MinecraftServer server) {
        active = false;
        if (server != null) {
            syncAll(server);
        }
    }

    /** Выдать спидраннеру броню и оружие, открытые его текущей стадией. Охотникам предметов не выдаётся. */
    public static void giveKits(MinecraftServer server) {
        if (server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (getRole(player) == SPEEDRUNNER) {
                ObitoGear.grantUpTo(player, ObitoPower.stage(player));
            }
        }
    }

    /** Ближайший живой спидраннер к указанному игроку (или любой, если from == null). */
    public static ServerPlayer findSpeedrunnerNearest(ServerPlayer from) {
        if (from == null || from.getServer() == null) {
            return null;
        }
        ServerPlayer best = null;
        double bestDist = Double.MAX_VALUE;
        for (ServerPlayer p : from.getServer().getPlayerList().getPlayers()) {
            if (getRole(p) == SPEEDRUNNER && p != from) {
                double d = p.distanceTo(from);
                if (d < bestDist) {
                    bestDist = d;
                    best = p;
                }
            }
        }
        return best;
    }

    public static void syncAll(MinecraftServer server) {
        if (server == null) {
            return;
        }
        KamuiNetworking.syncRoles(new HashMap<>(ROLES), active);
    }

    public static void broadcast(MinecraftServer server, String message) {
        if (server == null) {
            return;
        }
        server.getPlayerList().broadcastSystemMessage(Component.literal(message), false);
    }

    public static void printStatus(CommandSourceStack src) {
        StringBuilder sb = new StringBuilder();
        sb.append("§5[Obito] §rОхота: ").append(active ? "§aАКТИВНА" : "§cнеактивна").append("\n");
        if (src.getServer() != null) {
            for (ServerPlayer p : src.getServer().getPlayerList().getPlayers()) {
                int r = getRole(p);
                String role = r == SPEEDRUNNER ? "§bСпидраннер" : r == HUNTER ? "§cОхотник" : "§7—";
                sb.append("  §f").append(p.getName().getString()).append("§r: ").append(role).append("\n");
            }
        }
        src.sendSystemMessage(Component.literal(sb.toString()));
    }
}
