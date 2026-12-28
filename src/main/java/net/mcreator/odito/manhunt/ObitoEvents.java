package net.mcreator.odito.manhunt;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Условия победы/поражения manhunt, начисление очков силы спидраннеру,
 * а также подгрузка роли и снаряжения при входе/возрождении.
 */
@Mod.EventBusSubscriber(modid = "odito", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ObitoEvents {

    /** Очки силы за событие. */
    private static final int POWER_MOB_KILL = 1;
    private static final int POWER_PLAYER_KILL = 15;
    private static final int POWER_DRAGON_KILL = 50;
    private static final int POWER_SURVIVAL_TICK_INTERVAL = 1200; // раз в минуту
    private static final int POWER_SURVIVAL_REWARD = 2;

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }

        // Очки силы спидраннеру за убийства
        if (ManhuntRoles.isActive()
                && event.getSource().getEntity() instanceof ServerPlayer killer
                && ManhuntRoles.getRole(killer) == ManhuntRoles.SPEEDRUNNER
                && victim != killer) {
            if (victim instanceof EnderDragon) {
                ObitoPower.add(killer, POWER_DRAGON_KILL);
            } else if (victim instanceof Player) {
                ObitoPower.add(killer, POWER_PLAYER_KILL);
            } else {
                ObitoPower.add(killer, POWER_MOB_KILL);
            }
        }

        // Спидраннер погиб -> охотники победили
        if (victim instanceof ServerPlayer sp
                && ManhuntRoles.getRole(sp) == ManhuntRoles.SPEEDRUNNER
                && ManhuntRoles.isActive()) {
            ManhuntRoles.broadcast(sp.getServer(),
                    "§cОхотники победили! Спидраннер " + sp.getName().getString() + " был убит.");
            ManhuntRoles.stop(sp.getServer());
            return;
        }

        // Эндер-дракон повержен -> спидраннер победил
        if (victim instanceof EnderDragon && ManhuntRoles.isActive()) {
            ManhuntRoles.broadcast(victim.getServer(),
                    "§aПобеда спидраннера! Эндер-дракон повержен.");
            ManhuntRoles.stop(victim.getServer());
        }
    }

    /** Щит из шаров: поглощает урон игрока, пока у него есть заряды и щит активен. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && ObitoBalls.absorb(sp)) {
            event.setCanceled(true);
        }
    }

    /** Покадровые эффекты техник (рывки, волны, снаряды, призыв). */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ObitoTasks.tick();
        }
    }

    /** Медленный пассивный рост силы, пока спидраннер жив во время охоты. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.player instanceof ServerPlayer sp)) {
            return;
        }
        if (ManhuntRoles.isActive()
                && ManhuntRoles.getRole(sp) == ManhuntRoles.SPEEDRUNNER
                && sp.tickCount > 0
                && sp.tickCount % POWER_SURVIVAL_TICK_INTERVAL == 0) {
            ObitoPower.add(sp, POWER_SURVIVAL_REWARD);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ManhuntRoles.loadFromNbt(sp);
            ManhuntRoles.syncAll(sp.getServer());
            ObitoSync.send(sp);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ManhuntRoles.loadFromNbt(sp);
            ManhuntRoles.syncAll(sp.getServer());
            if (ManhuntRoles.isActive() && ManhuntRoles.getRole(sp) == ManhuntRoles.SPEEDRUNNER) {
                ObitoGear.grantUpTo(sp, ObitoPower.stage(sp));
            }
            ObitoSync.send(sp);
        }
    }
}
