package com.mowmaster.mowlib.paging;

import net.minecraft.world.inventory.tooltip.TooltipComponent;

// The data for a paged item's tooltip picture: every page (empty ones too), the selected one, and how much a page
// holds. PagedStorageInteractions#tooltipImage creates it; on the client, ClientPagedContentsTooltip draws it
// (registered by MowLibClient for every mod). This half is common code because items, which servers load, create it.
// (Moved from Bibliomania's BookTooltip.)
// columns: how many slots a row of the grid has (0: up to 9, like an inventory row; a crafting grid's 3)
public record PagedContentsTooltip(PagedContents contents, int pageCapacity, int columns) implements TooltipComponent
{
    // The usual grid (rows of up to 9)
    public PagedContentsTooltip(PagedContents contents, int pageCapacity)
    {
        this(contents, pageCapacity, 0);
    }
}
