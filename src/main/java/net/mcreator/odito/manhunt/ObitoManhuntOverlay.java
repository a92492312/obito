package net.mcreator.odito.manhunt;

import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import net.minecraftforge.client.gui.overlay.ForgeGui;

/**
 * HUD режима manhunt:
 *  - Охотник: стрелка на ближайшего спидраннера + дистанция.
 *  - Спидраннер: стадия, очки силы до следующей стадии, выбранная техника,
 *    предупреждение, если охотник близко (пассивный Шаринган).
 */
public final class ObitoManhuntOverlay {

    private static final int COLOR_STAGE = 0x9B5CFF;
    private static final int COLOR_TEXT = 0xFFFFFF;
    private static final int COLOR_TECH = 0x4FA3FF;

    private ObitoManhuntOverlay() {
    }

    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !ClientRoleCache.isActive()) {
            return;
        }

        Player player = mc.player;
        int role = ClientRoleCache.getRole(player.getUUID());
        int cx = width / 2;
        int cy = height / 2;

        if (role == ManhuntRoles.HUNTER) {
            Player target = nearest(player, ManhuntRoles.SPEEDRUNNER);
            if (target != null) {
                double dist = player.distanceTo(target);
                drawArrow(g, player, target, cx, cy, 0x4FA3FF);
                g.drawString(mc.font,
                        "Цель: " + target.getName().getString() + "  " + (int) dist + " блоков",
                        cx - 95, cy - 46, 0x4FA3FF, true);
            }
        } else if (role == ManhuntRoles.SPEEDRUNNER) {
            drawSpeedrunnerHud(g, mc, player, cx, cy);
        }
    }

    private static void drawSpeedrunnerHud(GuiGraphics g, Minecraft mc, Player player, int cx, int cy) {
        int power = ClientObitoState.power();
        ObitoStage stage = ObitoStage.byPower(power);
        ObitoStage next = stage.next();

        g.drawString(mc.font, stage.title(), 6, 6, COLOR_STAGE, true);
        String progress = next == stage
                ? "Сила: " + power + " (максимум)"
                : "Сила: " + power + " / " + next.threshold();
        g.drawString(mc.font, progress, 6, 18, COLOR_TEXT, true);
        g.drawString(mc.font,
                "Техника: " + ClientObitoState.selectedTechnique().title() + "  [R] применить  [G] сменить  [V] щит",
                6, 30, COLOR_TECH, true);

        Player hunter = nearest(player, ManhuntRoles.HUNTER);
        if (hunter != null) {
            double dist = player.distanceTo(hunter);
            int color = dist < 30 ? 0xFF4040 : 0xFFD23B;
            g.drawString(mc.font, "Охотник рядом: " + (int) dist + " блоков", cx - 80, cy - 46, color, true);
        }
    }

    private static Player nearest(Player player, int role) {
        if (player.level() == null) {
            return null;
        }
        Player best = null;
        double bestDist = Double.MAX_VALUE;
        for (Player p : player.level().players()) {
            if (p == player) {
                continue;
            }
            if (ClientRoleCache.getRole(p.getUUID()) == role) {
                double d = player.distanceTo(p);
                if (d < bestDist) {
                    bestDist = d;
                    best = p;
                }
            }
        }
        return best;
    }

    private static void drawArrow(GuiGraphics g, Player player, Player target, int cx, int cy, int color) {
        Vec3 f = player.getLookAngle();
        Vec3 right = new Vec3(-f.z, 0, f.x).normalize();
        Vec3 toTarget = new Vec3(target.getX() - player.getX(), 0, target.getZ() - player.getZ());
        if (toTarget.lengthSqr() < 1e-6) {
            toTarget = new Vec3(f.x, 0, f.z);
        }
        toTarget = toTarget.normalize();
        Vec3 fHoriz = new Vec3(f.x, 0, f.z).normalize();

        double rx = toTarget.dot(right);
        double fc = toTarget.dot(fHoriz);
        double theta = Math.atan2(rx, fc);

        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotation((float) theta));

        g.fill(-2, -2, 2, 12, color);
        g.fill(-6, -6, 6, -2, color);
        g.fill(-4, -10, 4, -6, color);
        g.fill(-2, -14, 2, -10, color);

        g.pose().popPose();
    }
}
