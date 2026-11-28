package com.mowmaster.mowlib.dungeon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.saveddata.SavedData;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;

// Every run a dungeon has had, by slot: a new run takes the lowest closed slot (or a new one), so the dungeon dimension
// reuses its regions. Also the next run number, and entrances waiting to be reset (requestReset: e.g. a run from there
// was won, and the entrance should be fought through again once its chunk loads; takeReset when it does).
// A mod extends it with its run type and registers a SavedDataType for it (its own id and data file):
//   public class MyData extends DungeonData<MyRun> {
//       static final Codec<MyData> CODEC = DungeonData.codec(MyRun.CODEC, MyData::new);
//       static final SavedDataType<MyData> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(MODID, "dungeon"), MyData::new, CODEC);
//       public MyData() { super(MyDungeon.GRID); }
//       private MyData(Stored<MyRun> stored) { super(MyDungeon.GRID, stored); }
//   }
// Saved as "runs", "next_run" and "resets".
public class DungeonData<R extends DungeonRun> extends SavedData
{
    public record Stored<R>(List<R> runs, long nextRun, List<GlobalPos> resets)
    {
        public static <R> Codec<Stored<R>> codec(Codec<R> runCodec)
        {
            return RecordCodecBuilder.create(instance -> instance.group(
                    runCodec.listOf().optionalFieldOf("runs", List.of()).forGetter(Stored<R>::runs),
                    Codec.LONG.optionalFieldOf("next_run", 0L).forGetter(Stored<R>::nextRun),
                    GlobalPos.CODEC.listOf().optionalFieldOf("resets", List.of()).forGetter(Stored<R>::resets)
            ).apply(instance, Stored<R>::new));
        }
    }

    // A codec for a subclass, from its run codec and its constructor from Stored
    public static <R extends DungeonRun, D extends DungeonData<R>> Codec<D> codec(Codec<R> runCodec, Function<Stored<R>, D> make)
    {
        return Stored.codec(runCodec).xmap(make, DungeonData::stored);
    }

    // Makes a new run for a slot and run number
    @FunctionalInterface
    public interface RunFactory<R>
    {
        R make(int slot, long run);
    }

    // A new run, and that slot's last run (for what to clear; null if the slot is new)
    public record NewRun<R>(R run, @Nullable R previous) {}

    private final DungeonGrid grid;
    private final Map<Integer, R> slots = new TreeMap<>();
    private final Set<GlobalPos> resets = new HashSet<>();
    private long nextRun;

    protected DungeonData(DungeonGrid grid)
    {
        this.grid = grid;
    }

    protected DungeonData(DungeonGrid grid, Stored<R> stored)
    {
        this(grid);
        for (R run : stored.runs()) slots.put(run.slot, run);
        nextRun = stored.nextRun();
        resets.addAll(stored.resets());
    }

    public Stored<R> stored()
    {
        return new Stored<>(List.copyOf(slots.values()), nextRun, List.copyOf(resets));
    }

    public DungeonGrid grid()
    {
        return grid;
    }

    // A new run in the lowest free slot. The caller builds it (clearing what previous left).
    public NewRun<R> create(RunFactory<R> factory)
    {
        int slot = 0;
        while (slots.containsKey(slot) && slots.get(slot).state != DungeonRun.State.CLOSED) slot++;
        R previous = slots.get(slot);
        R run = factory.make(slot, nextRun++);
        slots.put(slot, run);
        setDirty();
        return new NewRun<>(run, previous);
    }

    public @Nullable R get(int slot)
    {
        return slots.get(slot);
    }

    // The run whose region holds pos (in the dungeon dimension), if its slot has one
    public @Nullable R at(BlockPos pos)
    {
        int slot = grid.slotAt(pos);
        return slot < 0 ? null : slots.get(slot);
    }

    // The runs not yet closed
    public Collection<R> active()
    {
        List<R> active = new ArrayList<>();
        for (R run : slots.values()) if (run.state != DungeonRun.State.CLOSED) active.add(run);
        return active;
    }

    public void setState(R run, DungeonRun.State state)
    {
        run.state = state;
        setDirty();
    }

    // The entrance at pos is to be reset (fought through again)
    public void requestReset(GlobalPos entrance)
    {
        resets.add(entrance);
        setDirty();
    }

    // Whether the entrance at pos was due to be reset (and forgets it)
    public boolean takeReset(GlobalPos entrance)
    {
        if (!resets.remove(entrance)) return false;
        setDirty();
        return true;
    }
}
