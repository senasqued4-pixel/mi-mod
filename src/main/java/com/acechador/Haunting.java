package com.acechador;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.*;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class Haunting {
    private static final Map<UUID, Integer> COOLDOWN = new HashMap<>();
    private static final Map<UUID, Integer> PENDING = new HashMap<>();

    public static void register() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> { COOLDOWN.clear(); PENDING.clear(); });
        ServerTickEvents.END_SERVER_TICK.register(server ->
                List.copyOf(server.getPlayerList().getPlayers()).forEach(Haunting::tickPlayer));
    }

    private static void tickPlayer(ServerPlayer p) {
        UUID id = p.getUUID();

        Integer scare = PENDING.get(id);
        if (scare != null) {
            if (!p.isAlive()) PENDING.remove(id);
            else if (scare <= 0) { PENDING.remove(id); punish(p); }
            else PENDING.put(id, scare - 1);
            return;
        }
        if (p.isCreative() || p.isSpectator() || !p.isAlive()) return;
        ServerLevel level = p.serverLevel();
        RandomSource r = p.getRandom();

        if (p.isSleeping() && p.getSleepTimer() == 10 && r.nextDouble() < Config.sleepChance && !active(p)) {
            spawnAtWindow(p);
            return;
        }
        int left = COOLDOWN.computeIfAbsent(id, k -> nextCooldown(r));
        if (left > 0) { COOLDOWN.put(id, left - 1); return; }
        COOLDOWN.put(id, nextCooldown(r));
        if (active(p) || r.nextDouble() >= Config.spawnChance) return;

        boolean indoors = !level.canSeeSky(p.blockPosition().above());
        if (indoors && r.nextDouble() < Config.windowChance && spawnAtWindow(p)) return;

        if (r.nextDouble() < Config.ambushChance) spawnAround(p, 4, 7, StalkerEntity.State.AMBUSH);
        else spawnAround(p, 20, 36, r.nextBoolean() ? StalkerEntity.State.OBSERVE : StalkerEntity.State.STALK);
    }

    private static int nextCooldown(RandomSource r) {
        int min = Config.minCooldown;
        int max = Math.max(min, Config.maxCooldown);
        return (min + r.nextInt(max - min + 1)) * 20;
    }

    private static boolean active(ServerPlayer p) {
        return !p.serverLevel().getEntitiesOfClass(StalkerEntity.class, p.getBoundingBox().inflate(96)).isEmpty();
    }

    private static boolean spawnAtWindow(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos center = BlockPos.containing(p.getEyePosition());
        List<BlockPos> windows = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-10, -1, -10), center.offset(10, 2, 10))) {
            BlockState s = level.getBlockState(pos);
            if (s.getBlock() instanceof AbstractGlassBlock || s.getBlock() instanceof StainedGlassPaneBlock || s.is(Blocks.GLASS_PANE)) windows.add(pos.immutable());
        }
        Collections.shuffle(windows);
        for (BlockPos window : windows) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                // El lado exterior queda más lejos del jugador que la ventana
                if (window.relative(d).distSqr(center) <= window.distSqr(center)) continue;
                for (int out = 1; out <= 2; out++) {
                    for (int dy = 0; dy >= -3; dy--) {
                        BlockPos spot = window.relative(d, out).offset(0, dy, 0);
                        if (!level.canSeeSky(spot.above())) continue;
                        if (trySpawn(p, spot, StalkerEntity.State.WINDOW, true)) return true;
                    }
                }
            }
        }
        return false;
    }

    private static void spawnAround(ServerPlayer p, int min, int max, StalkerEntity.State state) {
        ServerLevel level = p.serverLevel();
        RandomSource r = p.getRandom();
        for (int i = 0; i < 40; i++) {
            double angle = r.nextDouble() * Math.PI * 2;
            double dist = min + r.nextDouble() * (max - min);
            BlockPos base = BlockPos.containing(p.getX() + Math.cos(angle) * dist, p.getY(), p.getZ() + Math.sin(angle) * dist);
            if (!level.hasChunkAt(base)) continue;
            for (int dy = 6; dy >= -6; dy--) {
                if (trySpawn(p, base.above(dy), state, false)) return;
            }
        }
    }

    private static boolean trySpawn(ServerPlayer p, BlockPos pos, StalkerEntity.State state, boolean mustSee) {
        ServerLevel level = p.serverLevel();
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return false;
        if (!level.getFluidState(pos).isEmpty()) return false;
        StalkerEntity s = AcechadorMod.STALKER.create(level);
        if (s == null) return false;
        s.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        if (!level.noCollision(s)) return false;
        if (mustSee && !clearView(level, p.getEyePosition(), s.getEyePosition())) return false;
        s.lookAt(p, 360, 360);
        s.begin(p, state);
        level.addFreshEntity(s);
        level.playSound(null, pos, AcechadorMod.AMBIENT, SoundSource.HOSTILE, 1.0F, 0.7F);
        return true;
    }

    /** Línea de visión que atraviesa cristales y otros bloques no opacos. */
    public static boolean clearView(Level level, Vec3 from, Vec3 to) {
        Vec3 delta = to.subtract(from);
        int steps = (int) (delta.length() * 4) + 1;
        for (int i = 1; i < steps; i++) {
            BlockPos pos = BlockPos.containing(from.add(delta.scale((double) i / steps)));
            if (level.getBlockState(pos).canOcclude()) return false;
        }
        return true;
    }

    public static void jumpscare(ServerPlayer p) {
        if (p.isCreative()) return;
        p.stopSleeping();
        PENDING.put(p.getUUID(), 35);
        Network.sendJumpscare(p);
    }

    private static void punish(ServerPlayer p) {
        switch (Config.consequence) {
            case KILL -> p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE);
            case DAMAGE -> p.hurt(p.damageSources().generic(), Config.damage);
            case EFFECTS -> {
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
            }
        }
    }
}
