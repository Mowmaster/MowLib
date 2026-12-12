package com.mowmaster.mowlib.items.filters;

import com.mowmaster.mowlib.filter.FilterData;
import com.mowmaster.mowlib.filter.FilterDirection;
import com.mowmaster.mowlib.transport.TransportType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.resource.Resource;

// Matches the same item (or fluid, ...) as anything in the list, ignoring extra data (1.20's FilterItem, "fuzzy").
// Two items share this class: mowlib:filter_item (INSERT: what goes into the holder) and mowlib:filter_item_machine
// (NEUTRAL: what a machine works on). For blocks in the world a listed block matches in any state (all its growth
// stages, facings...): ITransportFilter#allowsBlock.
public class ItemFilterItem extends BaseFilterItem
{
    public ItemFilterItem(Properties properties)
    {
        this(properties, FilterDirection.INSERT);
    }

    public ItemFilterItem(Properties properties, FilterDirection direction)
    {
        super(properties, direction);
    }

    @Override
    protected <R extends Resource> boolean matches(ItemStack filter, TransportType<R> type, R resource, FilterData.Entry entry)
    {
        // anyMatch: true if the test passes for at least one element of the stream
        return listResources(type, entry).stream().anyMatch(listed -> type.isSameKind(listed, resource));
    }
}
