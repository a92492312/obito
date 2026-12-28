package net.mcreator.odito.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import net.mcreator.odito.OditoMod;
import net.mcreator.odito.item.KamuiMangekyoItem;
import net.mcreator.odito.network.KamuiTeleportMessage;

public class KamuiKeyBindings {
    public static KeyMapping kamuiTeleportKey;

    public static void init() {
        kamuiTeleportKey = new KeyMapping(
                "key.odito.kamui_teleport.desc",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_T,
                "category.odito"
        );
    }

    /** Вызывается каждый клиентский тик из {@code ObitoClientTick}. */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (kamuiTeleportKey == null || minecraft.player == null) {
            return;
        }
        if (kamuiTeleportKey.consumeClick()) {
            ItemStack stack = minecraft.player.getMainHandItem();
            if (stack.getItem() instanceof KamuiMangekyoItem) {
                OditoMod.PACKET_HANDLER.sendToServer(new KamuiTeleportMessage());
            } else {
                minecraft.player.displayClientMessage(
                        Component.literal("§5[Kamui] §rДержите Камуи Мангэкё в руке для телепорта"), true);
            }
        }
    }
}
