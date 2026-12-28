package net.mcreator.odito.manhunt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Серверная реализация техник. Все эффекты считаются на сервере,
 * клиент лишь присылает намерение (R — применить, G — сменить).
 * Длительные техники (рывки, волны, снаряды, призыв) работают через {@link ObitoTasks}.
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
            case MOKUTON_CUT -> mokutonCut(player, level);
            case KAMUI -> kamuiTeleport(player, level);
            case KAMUI_PULL -> kamuiPull(player, level);
            case GENJUTSU -> genjutsu(player, level);
            case MOLE -> mole(player, level);
            case IZANAGI -> izanagi(player, level);
            case GEDO_MAZO -> gedoMazo(player, level);
            case WOOD_ROOTS -> woodRoots(player, level);
            case JUUBI -> juubi(player, level);
            case TRUTH_BALLS -> truthBalls(player, level);
            case TSUKUYOMI -> tsukuyomi(player, level);
        }
        return true;
    }

    // ---------------------------------------------------------------- helpers

    /** Ближайшая живая цель на луче от глаз игрока в направлении dir. */
    private static LivingEntity rayTarget(ServerPlayer player, Vec3 dir, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(dir.scale(range));
        AABB box = player.getBoundingBox().expandTowards(dir.scale(range)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, end, box,
                e -> e instanceof LivingEntity && e != player && e.isAlive() && !e.isSpectator());
        return hit != null && hit.getEntity() instanceof LivingEntity living ? living : null;
    }

    /** Поворот вектора вокруг вертикальной оси на deg градусов. */
    private static Vec3 rotateY(Vec3 v, double deg) {
        double r = Math.toRadians(deg);
        return new Vec3(v.x * Math.cos(r) - v.z * Math.sin(r), v.y, v.x * Math.sin(r) + v.z * Math.cos(r))
                .normalize();
    }

    /** Горизонтальная проекция направления (для рывков по земле). */
    private static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    private static Vec3 center(LivingEntity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.5, 0);
    }

    /** Линия частиц от from к to. */
    private static void trail(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particle) {
        for (int i = 1; i <= 10; i++) {
            Vec3 point = from.lerp(to, i / 10.0);
            level.sendParticles(particle, point.x, point.y, point.z, 1, 0, 0, 0, 0);
        }
    }

    /** Ближайший живой LivingEntity (кроме caster) в радиусе range от точки. */
    private static LivingEntity nearestLiving(ServerLevel level, Vec3 point, double range, ServerPlayer caster) {
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        AABB area = new AABB(point.x - range, point.y - range, point.z - range,
                point.x + range, point.y + range, point.z + range);
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, area,
                x -> x != caster && x.isAlive() && !x.isSpectator())) {
            double d = candidate.position().distanceToSqr(point);
            if (d < bestDist) {
                bestDist = d;
                best = candidate;
            }
        }
        return best;
    }

    private static boolean isSolid(ServerLevel level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static void actionbar(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal("§5[Обито] §r" + text), true);
    }

    // ---------------------------------------------------------------- techniques

    /** Сюрикэн: веер из трёх сюрикэнов, каждый бьёт первую цель до 24 блоков. */
    private static void shuriken(ServerPlayer player, ServerLevel level) {
        Vec3 look = player.getViewVector(1.0F);
        Vec3 eye = player.getEyePosition();
        for (double deg : new double[] {-6.0, 0.0, 6.0}) {
            Vec3 dir = rotateY(look, deg);
            LivingEntity target = rayTarget(player, dir, 24.0);
            Vec3 tip = target != null ? center(target) : eye.add(dir.scale(24.0));
            if (target != null) {
                target.hurt(level.damageSources().playerAttack(player), 6.0F);
                level.sendParticles(ParticleTypes.CRIT, tip.x, tip.y, tip.z, 15, 0.3, 0.3, 0.3, 0.1);
            }
            trail(level, eye, tip, ParticleTypes.CRIT);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.4F);
    }

    /**
     * Катон: огненный вал, расширяющийся от игрока тремя волнами.
     * Каждая волна поджигает и ранит только тех, кто оказался на её фронте.
     */
    private static void katon(ServerPlayer player, ServerLevel level) {
        Vec3 origin = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        int[] wave = {0};
        ObitoTasks.add(() -> {
            int w = wave[0]++;
            double range = 4.0 + w * 2.0;
            for (int k = -4; k <= 4; k++) {
                Vec3 pt = origin.add(rotateY(look, k * 10.0).scale(range));
                level.sendParticles(ParticleTypes.FLAME, pt.x, pt.y, pt.z, 4, 0.3, 0.3, 0.3, 0.02);
            }
            AABB area = new AABB(origin.x - range - 1, origin.y - range - 1, origin.z - range - 1,
                    origin.x + range + 1, origin.y + range + 1, origin.z + range + 1);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area,
                    x -> x != player && x.isAlive())) {
                Vec3 to = center(victim).subtract(origin);
                double dist = to.length();
                if (dist < 1e-3 || dist > range || dist < range - 2.0) {
                    continue;
                }
                if (to.normalize().dot(look) < 0.7) {
                    continue;
                }
                victim.hurt(level.damageSources().playerAttack(player), 4.0F);
                victim.setSecondsOnFire(4);
            }
            return wave[0] < 3;
        });
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** Мокутон: режущие ветви — острые побеги растут вперёд по земле и пронзают врагов на линии. */
    private static void mokutonCut(ServerPlayer player, ServerLevel level) {
        Vec3 origin = player.position();
        Vec3 dir = flat(player.getViewVector(1.0F));
        Set<LivingEntity> pierced = new HashSet<>();
        int[] step = {0};
        ObitoTasks.add(() -> {
            step[0]++;
            Vec3 at = origin.add(dir.scale(step[0] * 1.2));
            AABB hitBox = new AABB(at.x - 1.2, origin.y - 0.5, at.z - 1.2,
                    at.x + 1.2, origin.y + 2.5, at.z + 1.2);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, hitBox,
                    x -> x != player && x.isAlive())) {
                if (pierced.add(victim)) {
                    victim.hurt(level.damageSources().playerAttack(player), 8.0F);
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                }
            }
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, origin.y + 0.5, at.z,
                    6, 0.3, 0.6, 0.3, 0.0);
            return step[0] < 6;
        });
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GRASS_BREAK, SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    /** Камуи: телепорт до 24 блоков по взгляду + 5 секунд неосязаемости (проход сквозь блоки, парение). */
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
        for (int i = 0; i < 3 && isSolid(level, feet); i++) {
            feet = feet.above();
        }

        level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(),
                30, 0.4, 0.8, 0.4, 0.2);
        player.teleportTo(level, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5,
                player.getYRot(), player.getXRot());
        level.sendParticles(ParticleTypes.PORTAL, feet.getX() + 0.5, feet.getY() + 1, feet.getZ() + 0.5,
                30, 0.4, 0.8, 0.4, 0.2);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4, false, false));
        level.playSound(null, feet, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.2F);

        // Неосязаемость: 100 тиков проход сквозь блоки, без гравитации (тело «висит» в измерении).
        player.noPhysics = true;
        player.setNoGravity(true);
        int[] t = {0};
        ObitoTasks.add(() -> {
            t[0]++;
            if (!player.isAlive() || t[0] >= 100) {
                player.noPhysics = false;
                player.setNoGravity(false);
                return false;
            }
            player.noPhysics = true;
            if (t[0] % 4 == 0) {
                level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(),
                        3, 0.3, 0.6, 0.3, 0.1);
            }
            return true;
        });
    }

    /**
     * Камуи: поглощение — втягивает врагов в радиусе 10 блоков в измерение Камуи:
     * они парят (левитация), получают урон и три раза подтягиваются к игроку.
     */
    private static void kamuiPull(ServerPlayer player, ServerLevel level) {
        double radius = 10.0;
        List<LivingEntity> captured = new ArrayList<>();
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius), x -> x != player && x.isAlive())) {
            captured.add(victim);
            victim.hurt(level.damageSources().playerAttack(player), 3.0F);
            victim.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 0));
        }
        int[] t = {0};
        ObitoTasks.add(() -> {
            t[0]++;
            if (!player.isAlive() || t[0] > 40) {
                return false;
            }
            for (LivingEntity victim : captured) {
                if (!victim.isAlive()) {
                    continue;
                }
                Vec3 toPlayer = player.position().subtract(victim.position());
                if (toPlayer.length() > 2.0 && t[0] % 10 == 0) {
                    Vec3 pull = toPlayer.normalize().scale(0.6);
                    victim.push(pull.x, 0.05, pull.z);
                }
            }
            if (t[0] % 4 == 0) {
                for (int i = 0; i < 12; i++) {
                    double angle = i * Math.PI / 6.0;
                    level.sendParticles(ParticleTypes.PORTAL,
                            player.getX() + Math.cos(angle) * radius, player.getY() + 1,
                            player.getZ() + Math.sin(angle) * radius, 1, 0, 0.2, 0, 0.05);
                }
            }
            return true;
        });
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    /** Гендзюцу Шарингана: контроль цели по взгляду до 20 блоков — дезориентация и слепота. */
    private static void genjutsu(ServerPlayer player, ServerLevel level) {
        LivingEntity target = rayTarget(player, player.getViewVector(1.0F), 20.0);
        if (target == null) {
            actionbar(player, "Гендзюцу: цель не найдена");
            return;
        }
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
        level.sendParticles(ParticleTypes.ENCHANT, target.getX(), target.getY() + 1, target.getZ(),
                40, 0.5, 0.8, 0.5, 0.5);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ENDERMAN_STARE, SoundSource.PLAYERS, 1.5F, 0.5F);
    }

    /**
     * Крот: игрок уходит под землю и 14 блоков движется по подземному туннелю
     * (1 блок за тик, с осыпью земли), затем выходит на ближайшей поверхности.
     */
    private static void mole(ServerPlayer player, ServerLevel level) {
        Vec3 start = player.position();
        Vec3 dir = flat(player.getViewVector(1.0F));
        int steps = 14;
        double underY = start.y - 1.0;
        int[] step = {0};
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, false, false));
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
        ObitoTasks.add(() -> {
            if (!player.isAlive()) {
                return false;
            }
            if (step[0] < steps) {
                step[0]++;
                Vec3 at = start.add(dir.scale(steps * 1.0 * step[0] / steps));
                player.teleportTo(level, at.x, underY, at.z, player.getYRot(), player.getXRot());
                BlockState soil = level.getBlockState(BlockPos.containing(at.x, underY - 1, at.z));
                if (soil.isAir()) {
                    soil = Blocks.DIRT.defaultBlockState();
                }
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, soil),
                        at.x, underY + 1.0, at.z, 6, 0.3, 0.2, 0.3, 0.05);
                return true;
            }
            Vec3 end = start.add(dir.scale(steps));
            BlockPos top = findSurface(level, BlockPos.containing(end.x, start.y, end.z));
            player.teleportTo(level, top.getX() + 0.5, top.getY(), top.getZ() + 0.5,
                    player.getYRot(), player.getXRot());
            level.sendParticles(ParticleTypes.CLOUD, top.getX() + 0.5, top.getY() + 0.5, top.getZ() + 0.5,
                    25, 0.5, 0.3, 0.5, 0.05);
            return false;
        });
    }

    /** Первая сверху вниз точка с воздухом над твёрдой опорой в окрестности pos. */
    private static BlockPos findSurface(ServerLevel level, BlockPos pos) {
        for (int y = pos.getY() + 3; y >= pos.getY() - 8; y--) {
            BlockPos at = new BlockPos(pos.getX(), y, pos.getZ());
            if (!isSolid(level, at) && !isSolid(level, at.above()) && isSolid(level, at.below())) {
                return at;
            }
        }
        return pos;
    }

    /**
     * Изанаги: 5 секунд неуязвимости и регенерация; ценой — слепота на 10 секунд.
     */
    private static void izanagi(ServerPlayer player, ServerLevel level) {
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 2, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0));
        level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1, player.getZ(),
                40, 0.5, 0.8, 0.5, 0.1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5F, 0.5F);
    }

    /**
     * Призыв Гедо Мазо: статуя-страж (ArmorStand, неуязвима, парит) следует за игроком 30 секунд
     * и каждые 1 с выпускает цепи чакры в ближайшего врага в радиусе 14 блоков.
     */
    private static void gedoMazo(ServerPlayer player, ServerLevel level) {
        ArmorStand statue = EntityType.ARMOR_STAND.create(level);
        if (statue == null) {
            return;
        }
        statue.setNoGravity(true);
        statue.setInvulnerable(true);
        statue.setShowArms(true);
        statue.setCustomName(Component.literal("Гедо Мазо"));
        statue.setCustomNameVisible(true);
        statue.moveTo(player.getX() + 2.0, player.getY() + 3.0, player.getZ(), player.getYRot(), 0);
        level.addFreshEntity(statue);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 1.5F, 0.6F);

        int[] t = {0};
        ObitoTasks.add(() -> {
            t[0]++;
            if (!player.isAlive() || !statue.isAlive() || t[0] > 600) {
                statue.discard();
                return false;
            }
            statue.moveTo(player.getX() + 2.0, player.getY() + 3.0, player.getZ(), player.getYRot(), 0);
            if (t[0] % 20 == 0) {
                Monster enemy = null;
                double bestDist = 14.0 * 14.0;
                for (Monster m : level.getEntitiesOfClass(Monster.class,
                        player.getBoundingBox().inflate(14.0), Monster::isAlive)) {
                    double d = m.distanceToSqr(player);
                    if (d < bestDist) {
                        bestDist = d;
                        enemy = m;
                    }
                }
                if (enemy != null) {
                    trail(level, statue.position().add(0, 2.5, 0), center(enemy), ParticleTypes.ENCHANTED_HIT);
                    enemy.hurt(level.damageSources().playerAttack(player), 3.0F);
                    enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                }
            }
            return true;
        });
    }

    /**
     * Мокутон: подземные корни — корни вырастают из земли в точке удара (до 12 блоков),
     * за 2.5 секунды пять раз опутывают врагов в радиусе 3.5 блока: замедление почти до нуля и урон.
     */
    private static void woodRoots(ServerPlayer player, ServerLevel level) {
        Vec3 look = player.getViewVector(1.0F);
        HitResult hit = level.clip(new ClipContext(player.getEyePosition(),
                player.getEyePosition().add(look.scale(12.0)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 spot = hit.getLocation();
        int[] t = {0};
        ObitoTasks.add(() -> {
            t[0]++;
            if (!player.isAlive()) {
                return false;
            }
            double radius = Math.min(3.5, t[0] * 0.25);
            for (int i = 0; i < 16; i++) {
                double angle = i * Math.PI / 8.0;
                level.sendParticles(ParticleTypes.COMPOSTER,
                        spot.x + Math.cos(angle) * radius, spot.y + 0.2, spot.z + Math.sin(angle) * radius,
                        1, 0.05, 0.1, 0.05, 0.0);
            }
            if (t[0] % 10 == 1) {
                AABB area = new AABB(spot.x - 3.5, spot.y - 1.0, spot.z - 3.5,
                        spot.x + 3.5, spot.y + 3.0, spot.z + 3.5);
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area,
                        x -> x != player && x.isAlive())) {
                    victim.hurt(level.damageSources().playerAttack(player), 2.0F);
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 5));
                }
            }
            return t[0] < 50;
        });
        level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS,
                1.5F, 0.6F);
    }

    /** Режим Джуби: 30 секунд силы, скорости, регенерации, сопротивления и полёта. */
    private static void juubi(ServerPlayer player, ServerLevel level) {
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));

        Abilities abilities = player.getAbilities();
        boolean previousMayFly = abilities.mayfly;
        abilities.mayfly = true;
        player.onUpdateAbilities();
        int[] t = {0};
        ObitoTasks.add(() -> {
            t[0]++;
            if (!player.isAlive() || t[0] >= 600) {
                if (!player.isCreative() && !player.isSpectator()) {
                    abilities.mayfly = previousMayFly;
                    abilities.flying = false;
                }
                player.onUpdateAbilities();
                return false;
            }
            if (t[0] % 5 == 0) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1,
                        player.getZ(), 6, 0.6, 1.0, 0.6, 0.05);
            }
            return true;
        });
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1, player.getZ(),
                80, 0.6, 1.0, 0.6, 0.1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 0.6F);
    }

    /**
     * Шары Поиска Истины: три шара веером. Каждый летит к ближайшей цели (самонаведение),
     * бьёт при касании и исчезает при попадании в блок или через 4 секунды.
     */
    private static void truthBalls(ServerPlayer player, ServerLevel level) {
        Vec3 look = player.getViewVector(1.0F);
        Vec3 eye = player.getEyePosition();
        for (double deg : new double[] {-12.0, 0.0, 12.0}) {
            Vec3[] pos = {eye.add(rotateY(look, deg).scale(1.0))};
            Vec3[] vel = {rotateY(look, deg).scale(1.1)};
            int[] life = {0};
            ObitoTasks.add(() -> {
                life[0]++;
                if (!player.isAlive() || life[0] > 80) {
                    return false;
                }
                LivingEntity target = nearestLiving(level, pos[0], 16.0, player);
                if (target != null) {
                    Vec3 desired = center(target).subtract(pos[0]);
                    if (desired.lengthSqr() > 1e-6) {
                        vel[0] = vel[0].scale(0.7).add(desired.normalize().scale(0.33)).normalize().scale(1.1);
                    }
                }
                pos[0] = pos[0].add(vel[0]);
                if (target != null && center(target).distanceToSqr(pos[0]) < 1.5) {
                    target.hurt(level.damageSources().playerAttack(player), 6.0F);
                    level.sendParticles(ParticleTypes.PORTAL, pos[0].x, pos[0].y, pos[0].z,
                            20, 0.3, 0.3, 0.3, 0.2);
                    return false;
                }
                BlockPos at = BlockPos.containing(pos[0]);
                if (isSolid(level, at)) {
                    level.sendParticles(ParticleTypes.DRAGON_BREATH, pos[0].x, pos[0].y, pos[0].z,
                            10, 0.2, 0.2, 0.2, 0.05);
                    return false;
                }
                level.sendParticles(ParticleTypes.DRAGON_BREATH, pos[0].x, pos[0].y, pos[0].z,
                        2, 0.05, 0.05, 0.05, 0.0);
                return true;
            });
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDER_EYE_LAUNCH, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    /** Бесконечное Цукуёми: ослепляет, замедляет и путает всех живых в радиусе 40 блоков. */
    private static void tsukuyomi(ServerPlayer player, ServerLevel level) {
        AABB area = player.getBoundingBox().inflate(40.0);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area,
                x -> x != player && x.isAlive())) {
            victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0));
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
            victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
        }
        level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(),
                300, 20, 5, 20, 0.5);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 1.0F, 0.5F);
        ManhuntRoles.broadcast(player.getServer(), "§5[Обито] §rБесконечное Цукуёми!");
    }

}
