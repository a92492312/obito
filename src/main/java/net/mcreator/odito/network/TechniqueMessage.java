package net.mcreator.odito.network;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import net.mcreator.odito.manhunt.ObitoTechniques;

/** Клиент -> сервер: применить технику (R), сменить её (G) или включить щит из шаров (V). */
public class TechniqueMessage {

    public static final int CAST = 0;
    public static final int CYCLE = 1;
    public static final int SHIELD = 2;

    private final int action;

    public TechniqueMessage(int action) {
        this.action = action;
    }

    public static void encode(TechniqueMessage msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.action);
    }

    public static TechniqueMessage decode(FriendlyByteBuf buf) {
        return new TechniqueMessage(buf.readVarInt());
    }

    public static void handle(TechniqueMessage msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        ServerPlayer sender = context.getSender();
        context.enqueueWork(() -> {
            if (sender == null) {
                return;
            }
            if (msg.action == CAST) {
                ObitoTechniques.castSelected(sender);
            } else if (msg.action == CYCLE) {
                ObitoTechniques.cycle(sender);
            } else if (msg.action == SHIELD) {
                ObitoTechniques.toggleShield(sender);
            }
        });
        context.setPacketHandled(true);
    }
}
