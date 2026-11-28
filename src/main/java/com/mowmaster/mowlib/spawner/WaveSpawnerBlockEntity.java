package com.mowmaster.mowlib.spawner;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// A wave spawner, like a trial spawner. Its phase is its block's WavePhase.PROPERTY (the block adds it to its state):
//   WAITING   every half second, looks for a player (not creative or spectating) within detectRange() it can see; then
//             starts a wave for everyone near, its tier from them (tierFor: e.g. a player stat)
//   ACTIVE    sends its mobs (pickMob, prepareMob) one at a time, spawnEvery() ticks apart, never more than maxAlive at
//             once, until it has sent waveSize of them; when they're all gone, each player who was near during the fight
//             gets a reward (reward) and it rests. If nobody comes near for giveUp() ticks, it waits again (its mobs stay).
//   COOLDOWN  rests for cooldownTicks(), then waits again
// The defaults: 4 mobs, 2 more for each other player and one more for every two tiers (at most 14); up to 2 at once,
// more at higher tiers and for groups; half an hour's rest. The block ticks it on the server (serverTick).
// Saved as tier, to_spawn, max_alive, next_spawn, cooldown_until, alive, fighters.
public abstract class WaveSpawnerBlockEntity extends BlockEntity
{
    protected int tier;
    private int toSpawn;
    private int maxAlive = 2;
    private long nextSpawn;
    private long cooldownUntil;
    private int idle;
    private final Set<UUID> alive = new HashSet<>();
    private final Set<UUID> fighters = new HashSet<>();

    protected WaveSpawnerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state)
    {
        super(type, pos, state);
    }

    // ---- what the mod gives ----

    // The wave's tier, from the players it woke for
    protected abstract int tierFor(List<ServerPlayer> players);

    // A mob for this wave (null: skip one)
    protected abstract @Nullable EntityType<?> pickMob(ServerLevel level, int tier, RandomSource random);

    // A mob made, placed and finalized, before it's added (buff it, tag it...)
    protected void prepareMob(ServerLevel level, Mob mob, int tier) {}

    // One fighter's reward, out of the top of the spawner (eject helps)
    protected abstract void reward(ServerLevel level, Vec3 top, int tier, RandomSource random);

    protected int waveSize(int tier, int players)
    {
        return Math.min(14, 4 + 2 * (players - 1) + tier / 2);
    }

    protected int maxAlive(int tier, int players)
    {
        return Math.min(5, 2 + tier / 3 + (players - 1) / 2);
    }

    protected double detectRange()
    {
        return 12.0;
    }

    protected double trackRange()
    {
        return 24.0;
    }

    protected int spawnEvery()
    {
        return 40;
    }

    protected int giveUp()
    {
        return 20 * 30;
    }

    protected int spawnRadius()
    {
        return 4;
    }

    protected int cooldownTicks()
    {
        return 20 * 60 * 30;
    }

    // Effects as a wave starts, a mob arrives, a wave is beaten (sounds and smoke by default)
    protected void onWaveStarted(ServerLevel level)
    {
        level.playSound(null, worldPosition, SoundEvents.TRIAL_SPAWNER_DETECT_PLAYER, SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    protected void onMobSpawned(ServerLevel level, Mob mob, BlockPos feet)
    {
        level.sendParticles(ParticleTypes.SMOKE, mob.getX(), feet.getY() + 0.5, mob.getZ(), 8, 0.3, 0.4, 0.3, 0.02);
        level.playSound(null, feet, SoundEvents.TRIAL_SPAWNER_SPAWN_MOB, SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    protected void onWaveBeaten(ServerLevel level, Vec3 top)
    {
        level.playSound(null, worldPosition, SoundEvents.TRIAL_SPAWNER_EJECT_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    // ---- the spawner ----

    public WavePhase phase()
    {
        return getBlockState().getValue(WavePhase.PROPERTY);
    }

    public int tier()
    {
        return tier;
    }

    // Back to waiting at once (to be fought again)
    public void reset(ServerLevel level)
    {
        alive.clear();
        fighters.clear();
        toSpawn = 0;
        idle = 0;
        setPhase(level, WavePhase.WAITING);
    }

    public void serverTick(ServerLevel level, BlockState state)
    {
        long now = level.getGameTime();
        switch (state.getValue(WavePhase.PROPERTY)) {
            case WAITING -> {
                if (now % 10 != 0) return;
                List<ServerPlayer> near = playersNear(level, detectRange(), true);
                if (!near.isEmpty()) start(level, near);
            }
            case ACTIVE -> {
                alive.removeIf(id -> {
                    Entity entity = level.getEntity(id);
                    return !(entity instanceof LivingEntity living) || !living.isAlive();
                });
                List<ServerPlayer> near = playersNear(level, trackRange(), false);
                for (ServerPlayer player : near) fighters.add(player.getUUID());
                idle = near.isEmpty() ? idle + 1 : 0;
                if (idle > giveUp()) {
                    reset(level);
                    return;
                }
                if (toSpawn > 0 && alive.size() < maxAlive && now >= nextSpawn) {
                    if (spawnOne(level, near)) toSpawn--;
                    nextSpawn = now + spawnEvery();
                }
                if (toSpawn <= 0 && alive.isEmpty()) complete(level);
            }
            case COOLDOWN -> {
                if (now >= cooldownUntil) setPhase(level, WavePhase.WAITING);
            }
        }
    }

    // Players (not creative or spectating) within range; seen: only those it has a clear line to
    protected List<ServerPlayer> playersNear(ServerLevel level, double range, boolean seen)
    {
        Vec3 centre = Vec3.atCenterOf(worldPosition);
        List<ServerPlayer> near = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative() || !player.isAlive()) continue;
            if (player.distanceToSqr(centre) > range * range) continue;
            // Seen: a line from their eyes reaches the spawner (as vanilla's trial spawner checks; a line starting inside
            // the spawner would stop at its own cage at once)
            BlockHitResult sight = seen ? level.clip(new ClipContext(player.getEyePosition(), centre, ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE, CollisionContext.empty())) : null;
            if (sight != null && sight.getType() != HitResult.Type.MISS && !sight.getBlockPos().equals(worldPosition)) continue;
            near.add(player);
        }
        return near;
    }

    private void start(ServerLevel level, List<ServerPlayer> players)
    {
        tier = tierFor(players);
        toSpawn = waveSize(tier, players.size());
        maxAlive = maxAlive(tier, players.size());
        fighters.clear();
        for (ServerPlayer player : players) fighters.add(player.getUUID());
        alive.clear();
        idle = 0;
        nextSpawn = level.getGameTime() + 20;
        setPhase(level, WavePhase.ACTIVE);
        onWaveStarted(level);
    }

    // One mob, somewhere clear near the spawner, set on the nearest fighter
    private boolean spawnOne(ServerLevel level, List<ServerPlayer> near)
    {
        RandomSource random = level.getRandom();
        EntityType<?> type = pickMob(level, tier, random);
        if (type == null) return true;
        int radius = spawnRadius();
        for (int attempt = 0; attempt < 12; attempt++) {
            double x = worldPosition.getX() + 0.5 + (random.nextDouble() * 2 - 1) * radius;
            double z = worldPosition.getZ() + 0.5 + (random.nextDouble() * 2 - 1) * radius;
            BlockPos at = BlockPos.containing(x, worldPosition.getY(), z);
            // Stand it on the floor near the spawner's level
            for (int dy = 1; dy >= -1; dy--) {
                BlockPos feet = at.above(dy);
                if (!level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)) continue;
                AABB box = type.getSpawnAABB(x, feet.getY(), z);
                if (!level.noCollision(box)) continue;
                Entity entity = type.create(level, EntitySpawnReason.SPAWNER);
                if (!(entity instanceof Mob mob)) return true;
                mob.snapTo(x, feet.getY(), z, random.nextFloat() * 360.0F, 0.0F);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(feet), EntitySpawnReason.SPAWNER, null);
                mob.setPersistenceRequired();
                prepareMob(level, mob, tier);
                level.addFreshEntityWithPassengers(mob);
                ServerPlayer target = nearest(mob, near);
                if (target != null) mob.setTarget(target);
                alive.add(mob.getUUID());
                onMobSpawned(level, mob, feet);
                return true;
            }
        }
        return false;
    }

    private static @Nullable ServerPlayer nearest(Mob mob, List<ServerPlayer> players)
    {
        ServerPlayer best = null;
        for (ServerPlayer player : players) if (best == null || mob.distanceToSqr(player) < mob.distanceToSqr(best)) best = player;
        return best;
    }

    // The wave is beaten: a reward for each fighter, then a rest
    private void complete(ServerLevel level)
    {
        RandomSource random = level.getRandom();
        int rewards = Math.max(1, fighters.size());
        Vec3 top = Vec3.atBottomCenterOf(worldPosition).add(0, 1.1, 0);
        for (int i = 0; i < rewards; i++) reward(level, top, tier, random);
        onWaveBeaten(level, top);
        alive.clear();
        fighters.clear();
        cooldownUntil = level.getGameTime() + cooldownTicks();
        setPhase(level, WavePhase.COOLDOWN);
    }

    // Tosses a stack up out of at
    public static void eject(ServerLevel level, Vec3 at, ItemStack stack)
    {
        RandomSource random = level.getRandom();
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack);
        item.setDeltaMovement((random.nextDouble() - 0.5) * 0.2, 0.3 + random.nextDouble() * 0.1, (random.nextDouble() - 0.5) * 0.2);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    protected void setPhase(ServerLevel level, WavePhase phase)
    {
        BlockState state = getBlockState();
        if (state.getValue(WavePhase.PROPERTY) != phase) level.setBlock(worldPosition, state.setValue(WavePhase.PROPERTY, phase), Block.UPDATE_ALL);
        setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output)
    {
        super.saveAdditional(output);
        output.putInt("tier", tier);
        output.putInt("to_spawn", toSpawn);
        output.putInt("max_alive", maxAlive);
        output.putLong("next_spawn", nextSpawn);
        output.putLong("cooldown_until", cooldownUntil);
        output.store("alive", UUIDUtil.CODEC.listOf(), List.copyOf(alive));
        output.store("fighters", UUIDUtil.CODEC.listOf(), List.copyOf(fighters));
    }

    @Override
    protected void loadAdditional(ValueInput input)
    {
        super.loadAdditional(input);
        tier = input.getIntOr("tier", 0);
        toSpawn = input.getIntOr("to_spawn", 0);
        maxAlive = input.getIntOr("max_alive", 2);
        nextSpawn = input.getLongOr("next_spawn", 0L);
        cooldownUntil = input.getLongOr("cooldown_until", 0L);
        alive.clear();
        input.read("alive", UUIDUtil.CODEC.listOf()).ifPresent(alive::addAll);
        fighters.clear();
        input.read("fighters", UUIDUtil.CODEC.listOf()).ifPresent(fighters::addAll);
    }
}
