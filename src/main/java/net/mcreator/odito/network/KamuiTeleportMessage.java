package net.mcreator.odito.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import net.mcreator.odito.item.KamuiMangekyoItem;

import java.util.function.Supplier;

/**
 * Клиент нажимает клавишу телепорта (T) -> шлёт этот пакет на сервер,
 * где вызывается {@link KamuiMangekyoItem#performKamuiTeleport(Player)}.
 */
public class KamuiTeleportMessage {

    public KamuiTeleportMessage() {
    }

    public void encode(FriendlyByteBuf buf) {
    }

    public static KamuiTeleportMessage decode(FriendlyByteBuf buf) {
        return new KamuiTeleportMessage();
    }

    public static void handle(KamuiTeleportMessage msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                KamuiMangekyoItem.performKamuiTeleport(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
