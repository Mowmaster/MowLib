package com.mowmaster.mowlib.filter;

import com.mowmaster.mowlib.transport.TransportType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.resource.Resource;
import com.mowmaster.mowlib.transport.TransportTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.item.ItemResource;

// Implemented by filter items. A block entity holds one filter (see IFilterHolder); its storages ask it about every
// resource going in or out (TransportStorageHost#filterAllows). Each method takes the transport type, so filters
// work with types added by other mods too. (Replaces 1.20's IFilterItem, which had one method per mode.)
// "<R extends Resource>" on a method makes it generic per call: R is ItemResource for items, FluidResource for fluids...
public interface ITransportFilter
{
    FilterDirection getDirection(ItemStack filter);

    // Whether the resource may pass
    <R extends Resource> boolean allows(ItemStack filter, TransportType<R> type, R resource);

    // The most of this resource the holder may store with this filter in it (return capacity for no limit)
    default <R extends Resource> int limit(ItemStack filter, TransportType<R> type, R resource, int capacity)
    {
        return capacity;
    }

    // For a whitelist/blacklist indicator on the holder (the current mode's setting)
    boolean isBlacklist(ItemStack filter);

    // Whether a machine may work on this block in the world (a block breaker, a harvester). By default the block is
    // judged as its item in items mode (any state of it). Filters that care about the state override this: the Exact
    // Item Filter (Machines) matches a listed block only in the state it was listed in (ItemStackFilterItem).
    // A block without an item (fire, a portal) matches nothing: a whitelist refuses it, a blacklist lets it be.
    default boolean allowsBlock(ItemStack filter, BlockState state)
    {
        ItemStack asItem = new ItemStack(state.getBlock());
        if (asItem.isEmpty()) return isBlacklist(filter);
        return allows(filter, TransportTypes.ITEMS.get(), ItemResource.of(asItem));
    }

    // ---- The rules for a filter in a holder, the same wherever it's held (IFilterHolder for blocks, HeldFilters for
    // items). Static: called as ITransportFilter.applies(...), on any stack. ----

    // Whether this stack is a filter that applies to things moving this way: a filter only acts in the direction it's
    // set to (INSERT: what goes in; EXTRACT: what's taken out; NEUTRAL: what a machine works on)
    static boolean applies(ItemStack filter, FilterDirection direction)
    {
        return filter.getItem() instanceof ITransportFilter transportFilter && transportFilter.getDirection(filter) == direction;
    }

    // Whether a resource may move this way past this filter. No filter, or one set to another direction: allowed.
    static <R extends Resource> boolean allowsMoving(ItemStack filter, TransportType<R> type, R resource, FilterDirection direction)
    {
        if (!applies(filter, direction)) return true;
        return ((ITransportFilter) filter.getItem()).allows(filter, type, resource);
    }

    // Whether a machine may work on this block past this filter: only NEUTRAL (machine) filters apply; no filter, or
    // one set to another direction: allowed
    static boolean allowsWorkingOn(ItemStack filter, BlockState state)
    {
        if (!applies(filter, FilterDirection.NEUTRAL)) return true;
        return ((ITransportFilter) filter.getItem()).allowsBlock(filter, state);
    }

    // The most of a resource the holder may store with this filter: only INSERT filters limit it
    static <R extends Resource> int limitStored(ItemStack filter, TransportType<R> type, R resource, int capacity)
    {
        if (!applies(filter, FilterDirection.INSERT)) return capacity;
        return ((ITransportFilter) filter.getItem()).limit(filter, type, resource, capacity);
    }
}
