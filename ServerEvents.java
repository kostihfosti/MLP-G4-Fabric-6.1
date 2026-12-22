package com.ponymod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.UUID;

public class ServerEvents {
    private static final UUID SPEED_ID = UUID.fromString("6f1c2a10-1111-4c5e-9a10-000000000001");
    private static final UUID POWER_ID = UUID.fromString("6f1c2a10-1111-4c5e-9a10-000000000002");

    public static void choose(ServerPlayer p, Net.Choose m) {
        if (p == null || m.type() < 1 || m.type() > 3) return;
        CompoundTag t = PonyData.get(p);
        if (t.getInt("type") != PonyData.NONE) return;
        t.putInt("type", m.type());
        t.putInt("body", m.body());
        t.putInt("mane", m.mane());
        t.putInt("tail", m.tail());
        t.putInt("eyes", m.eyes());
        t.putFloat("stamina", PonyData.maxStamina(t));
        Net.sync(p);
    }

    public static void action(ServerPlayer p, int action) {
        if (p == null || p.isSpectator()) return;
        CompoundTag t = PonyData.get(p);
        int type = t.getInt("type");
        if (type == PonyData.NONE) return;

        if (action >= 0 && action <= 3) {
            int cost = PonyData.cost(t, action);
            if (PonyData.level(t, action) >= PonyData.MAX_LEVEL) return;
            if (!p.isCreative()) {
                if (p.experienceLevel < cost) return;
                p.giveExperienceLevels(-cost);
            }
            t.putInt("up" + action, PonyData.level(t, action) + 1);
        } else if (action == 10) {
            if (type == PonyData.UNICORN) blink(p, t);
            if (type == PonyData.EARTH) stomp(p, t);
            if (type == PonyData.PEGASUS) gust(p, t);
        } else if (action == 11 && type == PonyData.UNICORN) {
            if (p.getHealth() < p.getMaxHealth() && spend(p, t, 40)) {
                p.heal(6 + PonyData.level(t, PonyData.UP_POWER));
                particles(p, 20);
            }
        }
        Net.sync(p);
    }

    private static boolean spend(ServerPlayer p, CompoundTag t, float amount) {
        if (t.getFloat("stamina") < amount) {
            p.displayClientMessage(Component.literal("Не хватает стамины!"), true);
            return false;
        }
        t.putFloat("stamina", t.getFloat("stamina") - amount);
        t.putInt("cooldown", 20);
        return true;
    }

    private static void particles(ServerPlayer p, int count) {
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.END_ROD,
                p.getX(), p.getY() + 1, p.getZ(), count, 0.5, 0.5, 0.5, 0.05);
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.2f);
    }

    private static void blink(ServerPlayer p, CompoundTag t) {
        double range = 8 + 2 * PonyData.level(t, PonyData.UP_POWER);
        Vec3 look = p.getLookAngle();
        // идём вперёд по полблока, пока там свободно
        double best = 0;
        for (double d = 0.5; d <= range; d += 0.5) {
            if (!p.level().noCollision(p, p.getBoundingBox().move(look.scale(d)))) break;
            best = d;
        }
        if (best < 1 || !spend(p, t, 30)) return;
        particles(p, 15);
        Vec3 to = p.position().add(look.scale(best));
        p.teleportTo(to.x, to.y, to.z);
        p.fallDistance = 0;
        particles(p, 15);
    }

    private static void stomp(ServerPlayer p, CompoundTag t) {
        if (!p.onGround() || !spend(p, t, 40)) return;
        float damage = 4 + 2 * PonyData.level(t, PonyData.UP_POWER);
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class,
                p.getBoundingBox().inflate(5), e -> e instanceof Enemy)) {
            e.hurt(p.damageSources().playerAttack(p), damage);
            e.knockback(1.2, p.getX() - e.getX(), p.getZ() - e.getZ());
        }
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.EXPLOSION,
                p.getX(), p.getY(), p.getZ(), 8, 2, 0.1, 2, 0);
        p.level().playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.5f, 1.4f);
    }

    private static void gust(ServerPlayer p, CompoundTag t) {
        if (!spend(p, t, 30)) return;
        Vec3 v = p.getLookAngle().scale(1.2 + 0.2 * PonyData.level(t, PonyData.UP_POWER));
        p.setDeltaMovement(v.x, v.y + 0.3, v.z);
        p.hurtMarked = true;
        particles(p, 15);
    }

    private static void modifier(ServerPlayer p, Attribute attr, UUID id, double value, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) return;
        AttributeModifier old = inst.getModifier(id);
        if (old != null && old.getAmount() == value) return;
        inst.removeModifier(id);
        if (value != 0) inst.addTransientModifier(new AttributeModifier(id, "ponymod", value, op));
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        CompoundTag t = PonyData.get(p);
        int type = t.getInt("type");
        if (type == PonyData.NONE) return;

        int speed = PonyData.level(t, PonyData.UP_SPEED);
        int power = PonyData.level(t, PonyData.UP_POWER);
        boolean earth = type == PonyData.EARTH;
        modifier(p, Attributes.MOVEMENT_SPEED, SPEED_ID, (earth ? 0.15 : 0) + 0.06 * speed, AttributeModifier.Operation.MULTIPLY_TOTAL);
        modifier(p, Attributes.ATTACK_DAMAGE, POWER_ID, earth ? 2 + power : 0, AttributeModifier.Operation.ADDITION);

        float max = PonyData.maxStamina(t);
        float stamina = t.getFloat("stamina");
        float before = stamina;
        boolean free = p.isCreative() || p.isSpectator();
        boolean drained = false;

        if (type == PonyData.PEGASUS && !free) {
            if (p.getAbilities().flying) {
                stamina -= 0.5f * (1 - 0.1f * power);
                drained = true;
            }
            if (stamina <= 0) {
                stamina = 0;
                t.putBoolean("tired", true);
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, false, false));
            } else if (stamina >= max * 0.2f) {
                t.putBoolean("tired", false);
            }
            boolean canFly = !t.getBoolean("tired");
            float flySpeed = 0.035f + 0.007f * speed;
            var a = p.getAbilities();
            if (a.mayfly != canFly || a.getFlyingSpeed() != flySpeed) {
                a.mayfly = canFly;
                if (!canFly) a.flying = false;
                a.setFlyingSpeed(flySpeed);
                p.onUpdateAbilities();
            }
        }
        if (earth && !free && p.isSprinting()) {
            stamina = Math.max(0, stamina - 0.25f);
            drained = true;
            if (stamina == 0) p.setSprinting(false);
        }

        int cooldown = t.getInt("cooldown");
        if (cooldown > 0) t.putInt("cooldown", cooldown - 1);
        else if (!drained) stamina += 0.4f + 0.15f * PonyData.level(t, PonyData.UP_REGEN);

        stamina = Math.min(max, stamina);
        t.putFloat("stamina", stamina);
        if (stamina != before && p.tickCount % 4 == 0 || stamina == max && before != max) Net.sync(p);
    }

    @SubscribeEvent
    public void fall(LivingFallEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && PonyData.get(p).getInt("type") == PonyData.PEGASUS) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Net.sync(p);
    }

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Net.sync(p);
    }

    @SubscribeEvent
    public void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            p.onUpdateAbilities();
            Net.sync(p);
        }
    }

    @SubscribeEvent
    public void tracking(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer target && e.getEntity() instanceof ServerPlayer viewer) {
            Net.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> viewer),
                    new Net.Sync(target.getUUID(), PonyData.get(target).copy()));
        }
    }
}
