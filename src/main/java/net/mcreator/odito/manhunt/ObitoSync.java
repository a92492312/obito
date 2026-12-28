package net.mcreator.odito.manhunt;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import net.mcreator.odito.OditoMod;
import net.mcreator.odito.network.ObitoStateMessage;

/** Отправка клиенту его силы и выбранной техники (для HUD). */
public final class ObitoSync {

    private ObitoSync() {
    }

    public static void send(ServerPlayer player) {
        if (player == null) {
            return;
        }
        OditoMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player),
                new ObitoStateMessage(ObitoPower.get(player), ObitoPower.getSelected(player)));
    }
}
