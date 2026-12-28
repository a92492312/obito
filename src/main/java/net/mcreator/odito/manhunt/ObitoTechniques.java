package net.mcreator.odito.manhunt;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

/**
 * Серверная реализация техник. Все эффекты считаются на сервере,
 * клиент лишь присылает намерение (R — применить, G — сменить).
 */
public final class ObitoTechniques {

    private static final Map<UUID, Map<ObitoTechnique, Long>> READY = new ConcurrentHashMap<>();

    private ObitoTechniques() {
    }

    /** Выбранная техника; если она ещё не открыта — возвращается Сюрикэн. */
    public static ObitoTechnique selected(ServerPlayer player) {
        ObitoTechnique technique = ObitoTechnique.byOrdinal(ObitoPower.getSelected(player));
        return technique.isUnlockedAt(ObitoPower.stage(player)) ? technique : ObitoTechnique.SHURIKEN;
    }

    /** Переключиться на следующую открытую технику. */
    public static void cycle(ServerPlayer player) {
        ObitoStage stage = ObitoPower.stage(player);
        List<ObitoTechnique> unlocked = Arrays.stream(ObitoTechnique.values())
                .filter(t -> t.isUnlockedAt(stage))
                .toList();
        int index = unlocked.indexOf(selected(player));
        ObitoTechnique next = unlocked.get((index + 1) % unlocked.size());
        ObitoPower.setSelected(player, next.ordinal());
        ObitoSync.send(player);
        actionbar(player, "Техника: " + next.title());
    }

    /** Применить выбранную технику (клавиша R). */
    public static void castSelected(ServerPlayer player) {
        if (ManhuntRoles.getRole(player) != ManhuntRoles.SPEEDRUNNER) {
            actionbar(player, "Техники доступны только спидраннеру");
            return;
        }
        cast(player, selected(player));
    }

    public static boolean cast(ServerPlayer player, ObitoTechnique technique) {
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        if (!technique.isUnlockedAt(ObitoPower.stage(player))) {
            actionbar(player, technique.title() + " ещё не открыта");
            return false;
        }

        long now = level.getGameTime();
        Map<ObitoTechnique, Long> ready = READY.computeIfAbsent(player.getUUID(),
                k -> new EnumMap<>(ObitoTechnique.class));
        long readyAt = ready.getOrDefault(technique, 0L);
        if (now < readyAt) {
            actionbar(player, technique.title() + ": откат " + ((readyAt - now) / 20 + 1) + " с");
            return false;
        }
        ready.put(technique, now + technique.cooldownTicks());

        switch (technique) {
            case SHURIKEN -> shuriken(player, level);
            case KATON -> katon(player, level);
            case KAMUI -> kamuiTeleport(player, level);
            case KAMUI_PULL -> kamuiPull(player, level);
            case JUUBI -> juubi(player, level);
            case TSUKUYOMI -> tsukuyomi(player, level);
        }
        return true;
    }

    /** Сюрикэн: бросок по линии взгляда, попадание в первую цель до 24 блоков. */
    private static void shuriken(ServerPlayer player, ServerLevel level) {
        double range = 24.0;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(range));
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);

        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, eye, end, box,
                e -> e instanceof LivingEntity && e != player && e.isAlive() && !e.isSpectator());

        Vec3 tip = end;
        if (hit != null && hit.getEntity() instanceof LivingEntity target) {
            target.hurt(level.damageSources().playerAttack(player), 6.0F);
            tip = hit.getLocation();
            level.sendParticles(ParticleTypes.CRIT, tip.x, tip.y, tip.z, 15, 0.3, 0.3, 0.3, 0.1);
        }
        for (int i = 1; i <= 10; i++) {
            Vec3 point = eye.lerp(tip, i / 10.0);
            level.sendParticles(ParticleTypes.CRIT, point.x, point.y, point.z, 1, 0, 0, 0, 0);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.4F);
    }

    /** Катон: огненный конус перед игроком, поджигает и бьёт цели в 8 блоках. */
    private static void katon(ServerPlayer player, ServerLevel level) {
        double range = 8.0;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);

        AABB area = player.getBoundingBox().inflate(range);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive())) {
            Vec3 to = entity.position().add(0, entity.getBbHeight() * 0.5, 0).subtract(eye);
            double dist = to.length();
            if (dist < 1e-3 || dist > range) {
                continue;
            }
            if (to.normalize().dot(look) < 0.7) {
                continue;
            }
            entity.hurt(level.damageSources().playerAttack(player), 6.0F);
            entity.setSecondsOnFire(6);
        }
        for (int i = 1; i <= 30; i++) {
            Vec3 point = eye.add(look.scale(range * i / 30.0));
            level.sendParticles(ParticleTypes.FLAME, point.x, point.y, point.z, 3, 0.4, 0.4, 0.4, 0.02);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** Камуи: телепорт до 24 блоков по взгляду + кратковременная неуязвимость. */
    private static void kamuiTeleport(ServerPlayer player, ServerLevel level) {
        double range = 24.0;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(range));

        HitResult hit = level.clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 dest = hit.getType() == HitResult.Type.BLOCK
                ? hit.getLocation().subtract(look.scale(0.6))
                : end;

        BlockPos feet = BlockPos.containing(dest);
        for (int i = 0; i < 3 && !level.getBlockState(feet).getCollisionShape(level, feet).isEmpty(); i++) {
            feet = feet.above();
        }

        level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(),
                30, 0.4, 0.8, 0.4, 0.2);
        player.teleportTo(level, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5,
                player.getYRot(), player.getXRot());
        level.sendParticles(ParticleTypes.PORTAL, feet.getX() + 0.5, feet.getY() + 1, feet.getZ() + 0.5,
                30, 0.4, 0.8, 0.4, 0.2);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4, false, false));
        level.playSound(null, feet, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    /** Камуи: притяжение — втягивает врагов в радиусе 10 блоков, замедляет и ранит их. */
    private static void kamuiPull(ServerPlayer player, ServerLevel level) {
        double radius = 10.0;
        AABB area = player.getBoundingBox().inflate(radius);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive())) {
            Vec3 pull = player.position().subtract(entity.position());
            double dist = pull.length();
            if (dist < 1e-3) {
                continue;
            }
            Vec3 dir = pull.normalize().scale(Math.min(1.2, dist * 0.25));
            entity.push(dir.x, 0.2, dir.z);
            entity.hurt(level.damageSources().playerAttack(player), 4.0F);
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
        }
        for (int i = 0; i < 40; i++) {
            double angle = i * Math.PI / 20.0;
            level.sendParticles(ParticleTypes.PORTAL,
                    player.getX() + Math.cos(angle) * radius, player.getY() + 1,
                    player.getZ() + Math.sin(angle) * radius, 1, 0, 0.2, 0, 0.05);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    /** Режим Джуби: 30 секунд силы, скорости, регенерации и сопротивления. */
    private static void juubi(ServerPlayer player, ServerLevel level) {
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1, player.getZ(),
                80, 0.6, 1.0, 0.6, 0.1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 0.6F);
    }

    /** Бесконечное Цукуёми: ослепляет, замедляет и путает всех живых в радиусе 40 блоков. */
    private static void tsukuyomi(ServerPlayer player, ServerLevel level) {
        AABB area = player.getBoundingBox().inflate(40.0);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive())) {
            entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0));
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
            entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
            entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
        }
        level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(),
                300, 20, 5, 20, 0.5);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 1.0F, 0.5F);
        ManhuntRoles.broadcast(player.getServer(), "§5[Обито] §rБесконечное Цукуёми!");
    }

    private static void actionbar(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal("§5[Обито] §r" + text), true);
    }
}
