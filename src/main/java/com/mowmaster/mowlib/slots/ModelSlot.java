package com.mowmaster.mowlib.slots;

import com.mowmaster.mowlib.util.CBPixelBox;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

// One clickable place on a block's model (ModelSlotInteractions): an area of the model, what may be put there, and
// how things go in and come out.
//   area       where it is on the model, in pixels with the model facing north (turned to the block's facing for clicks)
//   accepts    whether the held stack can go in (right-click)
//   inserter   puts some of the held stack in; returns how many it took (the stack itself isn't changed)
//   contents   what's there now (left-click takes from it, when not empty)
//   extractor  takes up to this many out
//   role       which way automation reaches it (ModelSlotHandler): INPUT from the top (what the block works on),
//              SUPPLY from the sides (what it uses up: paper, containers, crystals), OUTPUT out the bottom; MANUAL not
//              at all (only a player's hand: a template or pattern the block copies)
//   limit      how many it holds at most (hoppers are told this, so they only offer what fits)
public record ModelSlot(CBPixelBox area, Predicate<ItemStack> accepts, Inserter inserter, Supplier<ItemStack> contents, Extractor extractor, Role role, int limit)
{
    public enum Role { INPUT, SUPPLY, OUTPUT, MANUAL }

    // An INPUT slot holding one (a record can have extra constructors, as long as they call the full one with this(...))
    public ModelSlot(CBPixelBox area, Predicate<ItemStack> accepts, Inserter inserter, Supplier<ItemStack> contents, Extractor extractor)
    {
        this(area, accepts, inserter, contents, extractor, Role.INPUT, 1);
    }

    // The same slot, filled from the sides by automation
    public ModelSlot supply()
    {
        return new ModelSlot(area, accepts, inserter, contents, extractor, Role.SUPPLY, limit);
    }

    // The same slot, for players' hands only: no hopper or pipe reaches it
    public ModelSlot manual()
    {
        return new ModelSlot(area, accepts, inserter, contents, extractor, Role.MANUAL, limit);
    }

    @FunctionalInterface
    public interface Inserter
    {
        // player: who's putting it in (null for automation)
        int insert(ItemStack stack, @Nullable Player player);
    }

    @FunctionalInterface
    public interface Extractor
    {
        ItemStack extract(int max);
    }

    // A slot holding one ItemStack (get / set): takes up to limit of an accepted item (only the same item if not
    // empty), gives back what's there. changed runs after anything goes in or out (to save and sync).
    public static ModelSlot ofStack(CBPixelBox area, Predicate<ItemStack> accepts, int limit,
                                      Supplier<ItemStack> get, Consumer<ItemStack> set, Runnable changed)
    {
        Inserter inserter = (stack, player) -> {
            ItemStack held = get.get();
            if (!held.isEmpty() && !ItemStack.isSameItemSameComponents(held, stack)) return 0;
            int room = Math.min(limit, stack.getMaxStackSize()) - held.getCount();
            int moved = Math.min(room, stack.getCount());
            if (moved <= 0) return 0;
            if (held.isEmpty()) set.accept(stack.copyWithCount(moved));
            else held.grow(moved);
            changed.run();
            return moved;
        };
        Extractor extractor = max -> {
            ItemStack held = get.get();
            if (held.isEmpty()) return ItemStack.EMPTY;
            ItemStack taken = held.split(Math.min(max, held.getCount()));
            if (held.isEmpty()) set.accept(ItemStack.EMPTY);
            changed.run();
            return taken;
        };
        return new ModelSlot(area, accepts, inserter, get, extractor, Role.INPUT, limit);
    }

    // A slot that only gives things out (an output)
    public static ModelSlot output(CBPixelBox area, Supplier<ItemStack> get, Consumer<ItemStack> set, Runnable changed)
    {
        ModelSlot slot = ofStack(area, stack -> false, 0, get, set, changed);
        return new ModelSlot(area, slot.accepts(), slot.inserter(), get, slot.extractor(), Role.OUTPUT, 64);
    }
}
