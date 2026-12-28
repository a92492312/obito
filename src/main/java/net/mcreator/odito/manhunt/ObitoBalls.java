package net.mcreator.odito.manhunt;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Шары Поиска Истины под управлением игрока.
 *  - Заряды: до {@link #MAX_CHARGES} шаров; один восстанавливается каждые {@link #REGEN_TICKS}.
 *  - R: выстрел шара прямо по взгляду (пушка): попадание — 8 урона, взрыв радиусом 3.
 *  - V: щит — шары вращаются вокруг игрока и поглощают урон; каждое поглощение тратит заряд.
 *  - Истощение: при нуле зарядов шары недоступны {@link #LOCK_TICKS} (60 с), затем возвращается 1 шар.
 */
public final class ObitoBalls {

    public static final int MAX_CHARGES = 3;
    /** Восстановление одного шара: 15 секунд. */
    public static final int REGEN_TICKS = 300;
    /** Полное истощение: 60 секунд без шаров. */
    public static final int LOCK_TICKS = 1200;
    /** Щит держится до 10 секунд, если не израсходован раньше. */
    public static final int SHIELD_TICKS = 200;

    private static final double LAUNCH_SPEED = 1.6;
    private static final int LAUNCH_LIFETIME = 60;
    private static final double ORBIT_RADIUS = 1.6;

    private static final class State {
        int charges = MAX_CHARGES;
        long lastRegen;
        long lockedUntil;
        long shieldUntil;
        boolean orbiting;
    }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    private ObitoBalls() {
    }

    /** Обновляет заряды по времени (восстановление и окончание блокировки). */
    private static State refresh(ServerPlayer player) {
        State s = STATES.computeIfAbsent(player.getUUID(), k -> new State());
        long now = player.level().getGameTime();
        if (s.lockedUntil != 0) {
            if (now < s.lockedUntil) {
                return s;
            }
            s.lockedUntil = 0;
            s.charges = 1;
            s.lastRegen = now;
        }
        if (s.charges >= MAX_CHARGES) {
            s.lastRegen = now;
        } else {
            while (s.charges < MAX_CHARGES && now - s.lastRegen >= REGEN_TICKS) {
                s.charges++;
                s.lastRegen += REGEN_TICKS;
            }
            if (s.charges >= MAX_CHARGES) {
                s.lastRegen = now;
            }
        }
        return s;
    }

    /** Тратит один заряд; при нуле — блокировка на 60 секунд и выключение щита. */
    private static void spend(State s, ServerPlayer player, long now) {
        boolean wasFull = s.charges >= MAX_CHARGES;
        s.charges--;
        if (wasFull) {
            s.lastRegen = now;
        }
        if (s.charges <= 0) {
            s.charges = 0;
            s.lockedUntil = now + LOCK_TICKS;
            s.shieldUntil = 0;
            actionbar(player, "Шары истощены: восстановление 60 с");
        }
    }

    /** R: выстрел одного шара по взгляду. Возвращает true, если выстрел состоялся. */
    public static boolean fire(ServerPlayer player, ServerLevel level) {
        State s = refresh(player);
        long now = level.getGameTime();
        if (s.lockedUntil != 0) {
            actionbar(player, "Шары восстанавливаются: " + Math.max(1, (s.lockedUntil - now) / 20) + " с");
            return false;
        }
        if (s.charges <= 0) {
            actionbar(player, "Нет зарядов шаров");
            return false;
        }
        spend(s, player, now);
        launch(player, level);
        if (s.lockedUntil == 0) {
            actionbar(player, "Шар выпущен: " + s.charges + "/" + MAX_CHARGES);
        }
        return true;
    }

    /** V: включить или выключить щит из шаров. */
    public static void toggleShield(ServerPlayer player, ServerLevel level) {
        State s = refresh(player);
        long now = level.getGameTime();
        if (s.lockedUntil != 0) {
            actionbar(player, "Шары восстанавливаются: " + Math.max(1, (s.lockedUntil - now) / 20) + " с");
            return;
        }
        if (now < s.shieldUntil) {
            s.shieldUntil = 0;
            actionbar(player, "Щит снят");
            return;
        }
        if (s.charges <= 0) {
            actionbar(player, "Нет зарядов для щита");
            return;
        }
        s.shieldUntil = now + SHIELD_TICKS;
        actionbar(player, "Щит из шаров: " + s.charges + "/" + MAX_CHARGES);
        if (!s.orbiting) {
            startOrbit(player, s);
        }
    }

    /**
     * Вызывается при получении урона игроком. Если щит активен — поглощает удар (тратит заряд).
     * Возвращает true, если урон нужно отменить.
     */
    public static boolean absorb(ServerPlayer player) {
        if (!STATES.containsKey(player.getUUID())) {
            return false;
        }
        State s = refresh(player);
        ServerLevel level = (ServerLevel) player.level();
        long now = level.getGameTime();
        if (s.shieldUntil == 0 || now >= s.shieldUntil || s.charges <= 0) {
            s.shieldUntil = 0;
            return false;
        }
        spend(s, player, now);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(),
                15, 0.5, 0.8, 0.5, 0.1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.6F);
        return true;
    }

    /** Шары вращаются вокруг игрока, пока щит активен. Число видимых шаров = число зарядов. */
    private static void startOrbit(ServerPlayer player, State s) {
        s.orbiting = true;
        int[] t = {0};
        ObitoTasks.add(() -> {
            t[0]++;
            if (!player.isAlive() || s.shieldUntil == 0 || s.charges <= 0) {
                s.orbiting = false;
                s.shieldUntil = 0;
                return false;
            }
            ServerLevel level = (ServerLevel) player.level();
            if (level.getGameTime() >= s.shieldUntil) {
                s.orbiting = false;
                s.shieldUntil = 0;
                actionbar(player, "Щит закончился");
                return false;
            }
            Vec3 center = player.position().add(0, 1.0, 0);
            for (int k = 0; k < s.charges; k++) {
                double angle = t[0] * 0.2 + k * 2.0 * Math.PI / MAX_CHARGES;
                level.sendParticles(ParticleTypes.DRAGON_BREATH,
                        center.x + Math.cos(angle) * ORBIT_RADIUS,
                        center.y + Math.sin(t[0] * 0.1 + k) * 0.4,
                        center.z + Math.sin(angle) * ORBIT_RADIUS,
                        1, 0, 0, 0, 0);
            }
            return true;
        });
    }

    /** Полёт шара по прямой с проверкой столкновения с врагом или блоком. */
    private static void launch(ServerPlayer player, ServerLevel level) {
        Vec3 dir = player.getViewVector(1.0F);
        Vec3[] pos = {player.getEyePosition().add(dir.scale(1.0))};
        int[] life = {0};
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDER_EYE_LAUNCH, SoundSource.PLAYERS, 1.0F, 0.8F);
        ObitoTasks.add(() -> {
            life[0]++;
            if (!player.isAlive() || life[0] > LAUNCH_LIFETIME) {
                return false;
            }
            pos[0] = pos[0].add(dir.scale(LAUNCH_SPEED));
            Vec3 at = pos[0];
            boolean hitEntity = !level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(at.x - 1, at.y - 1, at.z - 1, at.x + 1, at.y + 1, at.z + 1),
                    x -> x != player && x.isAlive() && !x.isSpectator()).isEmpty();
            BlockPos block = BlockPos.containing(at);
            boolean hitBlock = !level.getBlockState(block).getCollisionShape(level, block).isEmpty();
            if (hitEntity || hitBlock) {
                explode(player, level, at);
                return false;
            }
            level.sendParticles(ParticleTypes.DRAGON_BREATH, at.x, at.y, at.z, 3, 0.1, 0.1, 0.1, 0.0);
            return true;
        });
    }

    /** Взрыв шара: 8 урона в центре, 4 урона по краю радиуса 3, с отбрасыванием. */
    private static void explode(ServerPlayer player, ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.PORTAL, at.x, at.y, at.z, 30, 0.6, 0.6, 0.6, 0.3);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.2F);
        AABB area = new AABB(at.x - 3, at.y - 3, at.z - 3, at.x + 3, at.y + 3, at.z + 3);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area,
                x -> x != player && x.isAlive() && !x.isSpectator())) {
            double dist = victim.position().distanceTo(at);
            victim.hurt(level.damageSources().playerAttack(player), dist <= 1.5 ? 8.0F : 4.0F);
            Vec3 push = victim.position().subtract(at);
            if (push.lengthSqr() > 1e-6) {
                Vec3 n = push.normalize().scale(0.6);
                victim.push(n.x, 0.3, n.z);
            }
        }
    }

    private static void actionbar(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal("§5[Обито] §r" + text), true);
    }
}
