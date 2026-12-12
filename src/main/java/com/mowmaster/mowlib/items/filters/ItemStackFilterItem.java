package com.mowmaster.mowlib.items.filters;

import com.mowmaster.mowlib.filter.FilterData;
import com.mowmaster.mowlib.filter.FilterDirection;
import com.mowmaster.mowlib.transport.TransportType;
import com.mowmaster.mowlib.transport.TransportTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.transfer.resource.Resource;

import java.util.Map;
import java.util.stream.Collectors;

// Matches only exactly the same thing as something in the list, data included (1.20's FilterItemStack, "exact").
// Two items share this class: mowlib:filter_itemstack (INSERT: what goes into the holder) and
// mowlib:filter_itemstack_machine (NEUTRAL: what a machine works on, 1.20's FilterItemStackMachine).
// The machine one also checks a block's STATE: a block listed with the pick-up key is stored with every property of
// the state it was in (vanilla's minecraft:block_state item component: age=7, facing=up...), and a machine asking
// about a block in the world (allowsBlock) only matches it in exactly that state. So a fully grown crop or amethyst
// cluster facing one way can be harvested while the rest are left. A block listed without a state (an item clicked
// onto the filter) matches it in any state.
public class ItemStackFilterItem extends BaseFilterItem
{
    public ItemStackFilterItem(Properties properties)
    {
        this(properties, FilterDirection.INSERT);
    }

    public ItemStackFilterItem(Properties properties, FilterDirection direction)
    {
        super(properties, direction);
    }

    @Override
    protected <R extends Resource> boolean matches(ItemStack filter, TransportType<R> type, R resource, FilterData.Entry entry)
    {
        return listResources(type, entry).contains(resource);
    }

    // ---- Blocks in the world (machines): the listed state, exactly ----

    @Override
    public boolean allowsBlock(ItemStack filter, BlockState state)
    {
        FilterData.Entry entry = getEntry(filter, TransportTypes.ITEMS.get());
        boolean whitelist = !entry.blacklist();
        Item item = state.getBlock().asItem();
        if (item == Items.AIR) return !whitelist;
        boolean matched = false;
        for (ItemStackTemplate template : entry.list())
        {
            ItemStack listed = template.create();
            if (listed.getItem() != item) continue;
            BlockItemStateProperties listedState = listed.get(DataComponents.BLOCK_STATE);
            // apply() sets the listed properties on the state: if nothing changes, the block is in the listed state
            // (every listed property already has the listed value). No state listed: any state.
            if (listedState == null || listedState.isEmpty() || listedState.apply(state).equals(state))
            {
                matched = true;
                break;
            }
        }
        return matched == whitelist;
    }

    // The pick-up / place keys: the machine filter, in items mode, lists the block with its state
    @Override
    protected ItemStack blockEntryAt(ItemStack filter, TransportType<?> mode, Level level, BlockPos pos, Direction face)
    {
        ItemStack entry = super.blockEntryAt(filter, mode, level, pos, face);
        if (entry.isEmpty() || getDirection(filter) != FilterDirection.NEUTRAL || mode != TransportTypes.ITEMS.get()) return entry;
        BlockState state = level.getBlockState(pos);
        BlockItemStateProperties properties = BlockItemStateProperties.EMPTY;
        for (Property<?> property : state.getProperties()) properties = withValue(properties, property, state);
        if (!properties.isEmpty()) entry.set(DataComponents.BLOCK_STATE, properties);
        return entry;
    }

    // with(property, state) wants the property's own type T; a Property<?> from the loop is "some type". Calling a
    // generic method lets Java name that type (T) for the call ("wildcard capture").
    private static <T extends Comparable<T>> BlockItemStateProperties withValue(BlockItemStateProperties properties, Property<T> property, BlockState state)
    {
        return properties.with(property, state);
    }

    // A listed block shows its state: "Wheat Seeds x1 [age=7]"
    @Override
    protected Component describeListEntry(ItemStack entry)
    {
        Component plain = super.describeListEntry(entry);
        BlockItemStateProperties state = entry.get(DataComponents.BLOCK_STATE);
        if (state == null || state.isEmpty()) return plain;
        // Collectors.joining: the map's entries as one string, "age=7,facing=up"
        String properties = state.properties().entrySet().stream().map(Map.Entry::toString).collect(Collectors.joining(","));
        return Component.empty().append(plain).append(" [" + properties + "]");
    }
}
