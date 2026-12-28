package net.mcreator.odito.network;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;

import net.mcreator.odito.manhunt.ClientObitoState;

/** Сервер -> клиент: очки силы и номер выбранной техники. */
public class ObitoStateMessage {

    private final int power;
    private final int selected;

    public ObitoStateMessage(int power, int selected) {
        this.power = power;
        this.selected = selected;
    }

    public static void encode(ObitoStateMessage msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.power);
        buf.writeVarInt(msg.selected);
    }

    public static ObitoStateMessage decode(FriendlyByteBuf buf) {
        return new ObitoStateMessage(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(ObitoStateMessage msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientObitoState.update(msg.power, msg.selected);
            }
        });
        context.setPacketHandled(true);
    }
}
