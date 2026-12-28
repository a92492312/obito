package net.mcreator.odito.manhunt;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Условия победы/поражения manhunt, а также подгрузка роли из NBT при входе/ресpawn.
 */
@Mod.EventBusSubscriber(modid = "odito", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ObitoEvents {

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }

        // Спидраннер погиб -> охотники победили
        if (event.getEntity() instanceof ServerPlayer sp
                && ManhuntRoles.getRole(sp) == ManhuntRoles.SPEEDRUNNER
                && ManhuntRoles.isActive()) {
            ManhuntRoles.broadcast(sp.getServer(),
                    "§cОхотники победили! Спидраннер " + sp.getName().getString() + " был убит.");
            ManhuntRoles.stop(sp.getServer());
            return;
        }

        // Эндер-дракон повержен -> спидраннер победил
        if (event.getEntity() instanceof EnderDragon && ManhuntRoles.isActive()) {
            ManhuntRoles.broadcast(event.getEntity().getServer(),
                    "§aПобеда спидраннера! Эндер-дракон повержен.");
            ManhuntRoles.stop(event.getEntity().getServer());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ManhuntRoles.loadFromNbt(sp);
            ManhuntRoles.syncAll(sp.getServer());
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ManhuntRoles.loadFromNbt(sp);
            ManhuntRoles.syncAll(sp.getServer());
        }
    }
}
