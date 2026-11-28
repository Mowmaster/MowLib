package com.mowmaster.mowlib.dungeon;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// One dungeon run: its slot (which region of the dungeon dimension it's built in: DungeonGrid), a run number (never
// reused, unlike slots), the seed it was built from, and its state:
//   OPEN      built, players exploring; its boss wakes when one reaches its arena (Dungeon.spawnBoss)
//   BOSS      the boss is fighting
//   COMPLETE  the boss is beaten (Dungeon.complete)
//   CLOSED    everyone left: the region is free, and gets cleared and rebuilt for the next run that takes its slot
// The builder records what it built: the inside of every room and corridor (interiors: the blocks round them are its
// walls, which can't be broken), where players arrive (spawn, facing spawnYaw), the arena (null: no boss) and where the
// boss wakes, and where the run was entered from (entrance, e.g. a portal block). Blocks players place are noted
// (placed), so they can take them back. The boss, once woken, is remembered (boss).
// A mod extends this with what its runs need, and saves it with its own codec (DungeonData takes it), using these fields.
public abstract class DungeonRun
{
    public enum State implements StringRepresentable
    {
        OPEN, BOSS, COMPLETE, CLOSED;

        public static final Codec<State> CODEC = StringRepresentable.fromEnum(State::values);

        @Override
        public String getSerializedName()
        {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        // Still going on (not won or closed)
        public boolean going()
        {
            return this == OPEN || this == BOSS;
        }
    }

    public final int slot;
    public final long run;
    public final long seed;
    public State state = State.OPEN;
    public long lastOccupied;
    public final List<BoundingBox> interiors = new ArrayList<>();
    public final Set<Long> placed = new HashSet<>();
    public @Nullable UUID boss;
    public @Nullable GlobalPos entrance;
    public BlockPos spawn = BlockPos.ZERO;
    public float spawnYaw;
    public @Nullable BoundingBox arena;
    public BlockPos bossSpawn = BlockPos.ZERO;

    protected DungeonRun(int slot, long run, long seed)
    {
        this.slot = slot;
        this.run = run;
        this.seed = seed;
    }

    public State state()
    {
        return state;
    }

    // Whether pos is in one of its rooms or corridors (not their walls)
    public boolean inside(BlockPos pos)
    {
        for (BoundingBox box : interiors) if (box.isInside(pos)) return true;
        return false;
    }

    // Whether pos is part of the walls, floors or ceilings round its rooms (they can't be broken)
    public boolean isShell(BlockPos pos)
    {
        if (inside(pos)) return false;
        for (BoundingBox box : interiors) if (box.inflatedBy(1).isInside(pos)) return true;
        return false;
    }

    // A fresh build: forgets what was built before (the builder records it again)
    public void clearBuilt()
    {
        interiors.clear();
        placed.clear();
    }
}
