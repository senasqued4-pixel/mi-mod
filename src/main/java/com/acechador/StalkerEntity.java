package com.acechador;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.UUID;

public class StalkerEntity extends Monster implements GeoEntity {
    public enum State { OBSERVE, STALK, AMBUSH, CHASE, WINDOW }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private State state = State.OBSERVE;
    private UUID victim;
    private int stateTicks = 0;
    private int seenTicks = 0;

    public StalkerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setMaxUpStep(1.0F);
        ((GroundPathNavigation) getNavigation()).setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 96);
    }

    public void begin(ServerPlayer player, State start) {
        victim = player.getUUID();
        setState(start);
    }

    private void setState(State next) {
        state = next;
        stateTicks = 0;
        setAggressive(next == State.CHASE);
        if (next == State.CHASE) playSound(AcechadorMod.CHASE, 2.0F, 1.0F);
    }

    private ServerPlayer victimPlayer() {
        if (victim == null || getServer() == null) return null;
        ServerPlayer p = getServer().getPlayerList().getPlayer(victim);
        return p != null && p.level() == level() && p.isAlive() && !p.isSpectator() ? p : null;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, false));
        goalSelector.addGoal(2, new BehaviorGoal());
    }

    private class BehaviorGoal extends Goal {
        BehaviorGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return victim != null; }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            ServerPlayer p = victimPlayer();
            if (p == null) { discard(); return; }
            stateTicks++;
            getLookControl().setLookAt(p, 60, 60);
            double dist = distanceTo(p);
            boolean seen = isSeenBy(p);
            seenTicks = seen ? seenTicks + 1 : 0;

            switch (state) {
                case OBSERVE -> {
                    getNavigation().stop();
                    if (dist < 8) setState(State.CHASE);
                    else if (seenTicks > 50) { if (random.nextBoolean()) discard(); else setState(State.CHASE); }
                    else if (stateTicks > 300) { if (random.nextBoolean()) discard(); else setState(State.STALK); }
                }
                case STALK -> {
                    if (seen || dist < 14) getNavigation().stop();
                    else if (stateTicks % 10 == 0) getNavigation().moveTo(p, 0.9);
                    if (dist < 7 || seenTicks > 40) setState(State.CHASE);
                    else if (stateTicks > 900) discard();
                }
                case AMBUSH -> {
                    getNavigation().stop();
                    if (stateTicks > 30) { if (random.nextFloat() < 0.5F) setState(State.CHASE); else discard(); }
                }
                case WINDOW -> {
                    getNavigation().stop();
                    if (dist < 2.5) setState(State.CHASE);
                    else if (seenTicks > 60 || stateTicks > 400) discard();
                }
                case CHASE -> {
                    if (stateTicks % 5 == 0) getNavigation().moveTo(p, 1.35);
                    if (stateTicks % 40 == 0) playSound(AcechadorMod.CHASE, 1.5F, 0.8F + random.nextFloat() * 0.3F);
                    if (dist < 1.7 && hasLineOfSight(p)) { Haunting.jumpscare(p); discard(); }
                    else if (dist > 64 || stateTicks > 1200) discard();
                }
            }
        }
    }

    private boolean isSeenBy(Player p) {
        var to = getEyePosition().subtract(p.getEyePosition()).normalize();
        return p.getViewVector(1.0F).dot(to) > 0.92 && Haunting.clearView(level(), p.getEyePosition(), getEyePosition());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (!level().isClientSide && source.getEntity() instanceof Player p && p.getMainHandItem().is(AcechadorMod.WEAPON)) {
            level().playSound(null, blockPosition(), AcechadorMod.AMBIENT, SoundSource.HOSTILE, 1.5F, 1.4F);
            discard();
            return true;
        }
        return false;
    }

    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 4, s -> {
            String name = s.isMoving() ? (isAggressive() ? "run" : "walk") : "idle";
            return s.setAndContinue(RawAnimation.begin().thenLoop(name));
        }));
        controllers.add(new AnimationController<>(this, "attack", 0, s -> {
            if (swinging) return s.setAndContinue(RawAnimation.begin().thenPlay("attack"));
            s.getController().forceAnimationReset();
            return PlayState.STOP;
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
