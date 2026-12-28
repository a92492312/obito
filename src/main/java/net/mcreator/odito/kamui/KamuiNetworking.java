package net.mcreator.odito.kamui;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import net.mcreator.odito.manhunt.ClientRoleCache;

public class KamuiNetworking {

    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("odito", "kamui_styles"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        CHANNEL.messageBuilder(KamuiStylePacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(KamuiStylePacket::encode)
                .decoder(KamuiStylePacket::decode)
                .consumerMainThread(KamuiStylePacket::handle)
                .add();

        CHANNEL.messageBuilder(RoleSyncPacket.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RoleSyncPacket::encode)
                .decoder(RoleSyncPacket::decode)
                .consumerMainThread(RoleSyncPacket::handle)
                .add();
    }

    /** Разослать стиль глаз игрока ему самому и всем, кто его видит. */
    public static void sync(Player player) {
        if (player.level().isClientSide) {
            return;
        }
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new KamuiStylePacket(player.getUUID(), KamuiData.getEyeStyle(player)));
    }

    /** Разослать всем клиентам карту ролей manhunt + флаг активности. */
    public static void syncRoles(Map<UUID, Integer> roles, boolean active) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), new RoleSyncPacket(roles, active));
    }

    public static class KamuiStylePacket {
        public final UUID uuid;
        public final int style;

        public KamuiStylePacket(UUID uuid, int style) {
            this.uuid = uuid;
            this.style = style;
        }

        public static void encode(KamuiStylePacket msg, FriendlyByteBuf buf) {
            buf.writeUUID(msg.uuid);
            buf.writeVarInt(msg.style);
        }

        public static KamuiStylePacket decode(FriendlyByteBuf buf) {
            return new KamuiStylePacket(buf.readUUID(), buf.readVarInt());
        }

        public static void handle(KamuiStylePacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() ->
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                            KamuiClientPacketHandler.handle(msg.uuid, msg.style)));
        }
    }

    public static class RoleSyncPacket {
        public final Map<UUID, Integer> roles;
        public final boolean active;

        public RoleSyncPacket(Map<UUID, Integer> roles, boolean active) {
            this.roles = roles;
            this.active = active;
        }

        public static void encode(RoleSyncPacket msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.active);
            buf.writeVarInt(msg.roles.size());
            msg.roles.forEach((uuid, role) -> {
                buf.writeUUID(uuid);
                buf.writeVarInt(role);
            });
        }

        public static RoleSyncPacket decode(FriendlyByteBuf buf) {
            boolean active = buf.readBoolean();
            int count = buf.readVarInt();
            Map<UUID, Integer> roles = new HashMap<>();
            for (int i = 0; i < count; i++) {
                roles.put(buf.readUUID(), buf.readVarInt());
            }
            return new RoleSyncPacket(roles, active);
        }

        public static void handle(RoleSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() ->
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                            ClientRoleCache.setRoles(msg.roles, msg.active)));
            ctx.get().setPacketHandled(true);
        }
    }
}
