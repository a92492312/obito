package net.mcreator.odito.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import net.mcreator.odito.OditoMod;
import net.mcreator.odito.manhunt.ClientRoleCache;
import net.mcreator.odito.manhunt.ManhuntRoles;
import net.mcreator.odito.network.TechniqueMessage;

/** R — применить выбранную технику, G — переключить технику. */
public class TechniqueKeyBindings {

    public static KeyMapping castKey;
    public static KeyMapping nextKey;
    public static KeyMapping shieldKey;

    public static void init() {
        castKey = new KeyMapping("key.odito.cast_technique", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_R, "category.odito");
        nextKey = new KeyMapping("key.odito.next_technique", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_G, "category.odito");
        shieldKey = new KeyMapping("key.odito.balls_shield", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_V, "category.odito");
    }

    /** Вызывается каждый клиентский тик из {@code ObitoClientTick}. */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (castKey == null || nextKey == null || shieldKey == null || minecraft.player == null) {
            return;
        }
        while (castKey.consumeClick()) {
            send(minecraft, TechniqueMessage.CAST);
        }
        while (nextKey.consumeClick()) {
            send(minecraft, TechniqueMessage.CYCLE);
        }
        while (shieldKey.consumeClick()) {
            send(minecraft, TechniqueMessage.SHIELD);
        }
    }

    private static void send(Minecraft minecraft, int action) {
        if (ClientRoleCache.getRole(minecraft.player.getUUID()) != ManhuntRoles.SPEEDRUNNER) {
            minecraft.player.displayClientMessage(
                    Component.literal("§5[Обито] §rТехники доступны только спидраннеру"), true);
            return;
        }
        OditoMod.PACKET_HANDLER.sendToServer(new TechniqueMessage(action));
    }
}
