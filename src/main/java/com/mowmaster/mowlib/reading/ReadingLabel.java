package com.mowmaster.mowlib.reading;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

// A block's entry in the reading HUD's small label (by default the top middle) instead of on the paper: its icon and
// name, then rows. Each row: an optional icon, its text, and an optional item after the text (dim: drawn faded, for
// "not now" marks such as a Bestiary's wheat once its animals have been fed).
// Returned by label readers (ReadingRegistry.addLabelReader / IReadableBlock#readLabel: always on the label, e.g. a
// cabinet of drawers showing the hovered drawer's item) and compact readers (addCompactReader / readCompact: used
// while the player has switched the HUD to compact with the compact key, MowLibKeyMappings.READING_COMPACT).
public record ReadingLabel(ItemStack icon, Component name, List<Row> rows)
{
    public ReadingLabel
    {
        rows = List.copyOf(rows);
    }

    public static ReadingLabel of(ItemStack icon, Component name, Row... rows)
    {
        return new ReadingLabel(icon, name, List.of(rows));
    }

    public record Row(ItemStack icon, Component text, ItemStack after, boolean afterDim)
    {
        public static Row text(Component text)
        {
            return new Row(ItemStack.EMPTY, text, ItemStack.EMPTY, false);
        }

        public static Row item(ItemStack icon, Component text)
        {
            return new Row(icon, text, ItemStack.EMPTY, false);
        }

        // The same row with an item after its text (dim: faded)
        public Row withAfter(ItemStack item, boolean dim)
        {
            return new Row(icon, text, item, dim);
        }

        public boolean tall()
        {
            return !icon.isEmpty() || !after.isEmpty();
        }
    }
}
