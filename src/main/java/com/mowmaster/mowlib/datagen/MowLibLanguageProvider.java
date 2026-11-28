package com.mowmaster.mowlib.datagen;

import com.mowmaster.mowlib.MowLibReferences;
import com.mowmaster.mowlib.filter.FilterDirection;
import com.mowmaster.mowlib.registry.MowLibItems;
import com.mowmaster.mowlib.workcard.WorkCardType;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

// Every English string MowLib uses. This is the only source of en_us.json: there must be no hand-written
// src/main/resources/assets/mowlib/lang/en_us.json as well, or the build finds two files at the same path.
// Strings that are followed by a value in code (a mode name, a list type...) end in ": ".
public class MowLibLanguageProvider extends LanguageProvider
{
    private static final String MODID = MowLibReferences.MODID;

    public MowLibLanguageProvider(PackOutput output)
    {
        super(output, MODID, "en_us");
    }

    @Override
    protected void addTranslations()
    {
        add("itemGroup." + MODID, "MowLib");

        // ---- Linking (link/LinkingToolItem, link/LinkResult) ----
        add("message." + MODID + ".link.added_send", "Linked: the saved block sends to this one");
        add("message." + MODID + ".link.added_receive", "Linked: this block sends to the saved one");
        add("message." + MODID + ".link.removed", "Link removed");
        add("message." + MODID + ".link.out_of_range", "Linking failed: out of range");
        add("message." + MODID + ".link.self", "A block can't link to itself");
        add("message." + MODID + ".link.full", "Linking failed: no room for more links");
        add("message." + MODID + ".link.not_linkable", "That block can't be linked");
        add("message." + MODID + ".link.saved_once", "Saved for one link: %s, %s, %s");
        add("message." + MODID + ".link.saved_sticky", "Saved for many links: %s, %s, %s");
        add("message." + MODID + ".link.cleared", "Saved position cleared");
        add("message." + MODID + ".link.mode_send", "%s: Send To");
        add("message." + MODID + ".link.mode_receive", "%s: Receive From");
        add("tooltip." + MODID + ".link.mode_send", "Mode: Send To (the saved block sends to the one you click)");
        add("tooltip." + MODID + ".link.mode_receive", "Mode: Receive From (the block you click sends to the saved one)");
        add("tooltip." + MODID + ".link.selected", "Saved for one link: %s, %s, %s");
        add("tooltip." + MODID + ".link.selected_sticky", "Saved for many links: %s, %s, %s");
        add("tooltip." + MODID + ".link.unselected", "Nothing saved");
        add("tooltip." + MODID + ".link.howto", "Right-click: save / link. Sneak + right-click: save for many links (again or in the air: clear). %s: switch mode");

        // ---- Colour picker and custom dye (items/CBColorPickerItem) ----
        addItem(MowLibItems.COLOR_PICKER, "Color Picker");
        addItem(MowLibItems.CUSTOM_DYE, "Custom Dye");
        add("message." + MODID + ".color_picker.picked", "Picked color %s");
        add("message." + MODID + ".color_picker.none", "This block has no color to pick");
        add("message." + MODID + ".color_picker.cleared", "Color cleared");
        // A Custom Dye crafted from a picker that knows its block: "Diamond Block Dye" (recipes/CBPickedDyeRecipe)
        add("item." + MODID + ".custom_dye.from_block", "%s Dye");

        // ---- Color Palette (palette/, client/ClientColorPaletteTooltip) ----
        addItem(MowLibItems.COLOR_PALETTE, "Color Palette");
        add("tooltip." + MODID + ".palette.selected", "Selected: %s");
        add("tooltip." + MODID + ".palette.empty", "No dyes");

        // ---- Page keys (client/MowLibKeyMappings) and the paged storage tooltip (client/ClientPagedContentsTooltip) ----
        add("key.category." + MODID + ".mowlib", "MowLib");
        add("key." + MODID + ".page_next", "Next Page");
        add("key." + MODID + ".page_previous", "Previous Page");
        add("tooltip." + MODID + ".paged.fullness", "Holds %1$s / %2$s");
        // How pages are worded everywhere: the tooltip, the message over the hotbar, the reading HUD (paging/PageText)
        add("page." + MODID + ".page", "Page %1$s/%2$s");
        add("page." + MODID + ".contents", "Page %1$s/%2$s: %3$s");
        add("page." + MODID + ".stack", "%1$s %2$s");
        add("page." + MODID + ".empty", "Empty");

        // ---- Transport types (TransportType#getName: transport_type.<namespace>.<path>) ----
        add("transport_type." + MODID + ".items", "Items");
        add("transport_type." + MODID + ".fluids", "Fluids");
        add("transport_type." + MODID + ".energy", "Energy");
        add("transport_type." + MODID + ".experience", "Experience");

        // ---- Tools (MowLibToolItem shows item.mowlib.<id>.tooltip) ----
        addItem(MowLibItems.TOOL_FILTER, "Filter Tool");
        add(MowLibItems.TOOL_FILTER.get().getDescriptionId() + ".tooltip", "Offhand + left-click a machine to take its filter out");
        addItem(MowLibItems.TOOL_WORK, "Work Card Tool");
        add(MowLibItems.TOOL_WORK.get().getDescriptionId() + ".tooltip", "Offhand + left-click a machine to take its work card out");
        add(MODID + ".tool_filter_missing", "There is no filter to remove");

        // ---- Filters (items/filters) ----
        addItem(MowLibItems.FILTER_BASE, "Blank Filter");
        add(MowLibItems.FILTER_BASE.get().getDescriptionId() + ".tooltip", "Press %s while holding it to pick a filter");
        add("picker." + MODID + ".filters", "Pick a filter");
        addItem(MowLibItems.FILTER_ITEM, "Item Filter");
        addItem(MowLibItems.FILTER_ITEMSTACK, "Exact Item Filter");
        addItem(MowLibItems.FILTER_MOD, "Mod Filter");
        addItem(MowLibItems.FILTER_RESTRICTED, "Restricted Filter");
        addItem(MowLibItems.FILTER_DURABILITY, "Durability Filter");
        addItem(MowLibItems.FILTER_ENCHANTED, "Enchanted Filter");
        addItem(MowLibItems.FILTER_ENCHANTED_COUNT, "Enchantment Count Filter");
        addItem(MowLibItems.FILTER_ENCHANTED_EXACT, "Exact Enchantment Filter");
        addItem(MowLibItems.FILTER_ENCHANTED_FUZZY, "Any Enchantment Filter");
        addItem(MowLibItems.FILTER_FOOD, "Food Filter");
        addItem(MowLibItems.FILTER_TAG, "Tag Filter");
        addItem(MowLibItems.FILTER_TAG_MACHINE, "Tag Filter (Machines)");
        add(MODID + ".filter.tooltip_howto", "Click items onto it to list them; scroll to select one, right-click to remove it");
        add(MODID + ".filter.selected", "Selected: %s");
        // The pick-up / place keys at a block, holding a filter
        add(MODID + ".filter.block_added", "Added to the filter: %s");
        add(MODID + ".filter.block_removed", "Removed from the filter: %s");
        add(MODID + ".filter.block_missing", "%s isn't on the filter");
        add(MODID + ".filter.block_refused", "%s can't go on this filter");
        add(MODID + ".filter.list_full", "The filter's list is full");

        // ---- Tag Getter (items/filters/TagGetterItem) ----
        addItem(MowLibItems.TAG_GETTER, "Tag Getter");
        add(MODID + ".taggetter.created", "Tags read: %s");
        add(MODID + ".taggetter.none", "That has no tags");
        add(MODID + ".taggetter.clear", "Tags cleared");
        add(MODID + ".taggetter.selected", "Selected tag: %s");
        add(MODID + ".taggetter.empty", "No tags");
        add(MODID + ".taggetter.tooltip_header", "Tags of %s:");
        add(MODID + ".taggetter.tooltip_howto", "Click an item onto it to read its tags, or press the pick-up key at a block");

        add(MODID + ".filter.tooltip_filterdirection", "Applies to: ");
        add(MODID + ".tooltip_mode", "Mode: ");
        add(MODID + ".filter_type", "Type: ");
        add(MODID + ".filter_type_whitelist", "Whitelist");
        // Energy, experience and other amount-only modes (TransportType#isAmountOnly)
        add(MODID + ".filter_type_allowed", "Allowed");
        add(MODID + ".filter_type_disabled", "Disabled");
        add(MODID + ".filter_type_blacklist", "Blacklist");
        add(MODID + ".filter_type_above", "Above");
        add(MODID + ".filter_type_below", "Below");
        add(MODID + ".filter_mode_changed", "Filter mode: ");
        add(MODID + ".filter_type_changed", "Filter type: ");
        add(MODID + ".filter_changed", "Filter list updated");
        add(MODID + ".filter.message_twohanded", "Hold only one filter, in your offhand");
        // FilterDirection#getName: mowlib.filter_direction.<name in lower case>
        add(directionKey(FilterDirection.INSERT), "Inserting");
        add(directionKey(FilterDirection.EXTRACT), "Extracting");
        add(directionKey(FilterDirection.NEUTRAL), "Machine use");

        // ---- Work cards (items/workcards, workcard/WorkCardType) ----
        addItem(MowLibItems.WORKCARD_BASE, "Blank Work Card");
        add(MowLibItems.WORKCARD_BASE.get().getDescriptionId() + ".tooltip", "Press %s while holding it to pick a work card");
        add("picker." + MODID + ".work_cards", "Pick a work card");
        addItem(MowLibItems.WORKCARD_AREA, "Area Work Card");
        addItem(MowLibItems.WORKCARD_LOCATIONS, "Locations Work Card");
        add(MODID + ".workcard_blockpos_first", "First corner set");
        add(MODID + ".workcard_blockpos_second", "Second corner set");
        add(MODID + ".workcard_blockpos_full", "Both corners are set; right-click the air to clear the card");
        add(MODID + ".workcard_blockpos_added", "Location added");
        add(MODID + ".workcard_blockpos_removed", "Location removed");
        add(MODID + ".workcard_blockpos_clear", "Work card cleared");
        add(MODID + ".workcard_tooltip_blockpos_title", "Selected:");
        add(workCardKey(WorkCardType.AREA), "Area");
        add(workCardKey(WorkCardType.LOCATIONS), "Locations");
        add(workCardKey(WorkCardType.MACHINES), "Machines");
        add(workCardKey(WorkCardType.AREA_OR_LOCATIONS), "Area or Locations");

        // Action keys (client/KeyActionHandler, keys/) and activation messages
        add("key.mowlib.activate", "Activate item");
        add("key.mowlib.place", "Place held block");
        add("key.mowlib.pickup", "Pick up looked-at block");
        add("message.mowlib.activated", "%s activated");

        // Reading HUD lines (reading/ReadingPapers, ReadingLabels)
        add("hud.mowlib.filter", "Filter: %s");
        add("hud.mowlib.grows_up", "Grows up in: %s");
        add("hud.mowlib.breed_cooldown", "Can breed again in: %s");
        add("hud.mowlib.in_love", "In love");
        add("hud.mowlib.can_breed", "Ready to breed");

        // The client config screen (MowLibClientConfig)
        add("mowlib.configuration.title", "MowLib Settings");
        add("mowlib.configuration.section.mowlib.client.toml", "Screen settings");
        add("mowlib.configuration.section.mowlib.client.toml.title", "MowLib Screen Settings");
        add("mowlib.configuration.reading_paper", "Reading HUD: paper");
        add("mowlib.configuration.reading_label", "Reading HUD: label");
        add("mowlib.configuration.enabled", "Enabled");
        add("mowlib.configuration.anchor", "Screen position");
        add("mowlib.configuration.x_offset", "Move right (pixels)");
        add("mowlib.configuration.y_offset", "Move down (pixels)");
        add("mowlib.configuration.max_width", "Widest text (pixels)");
        add("mowlib.configuration.held_items", "Show held items");
        add("mowlib.configuration.show_amounts", "Show stored energy and fluids");

        // Compacting storage tooltips (compacting/Compacting)
        add("tooltip.mowlib.compacting.empty", "Empty: put in any item that compacts (gold nuggets, ingots or blocks...). Holds %s of its most compact form");
        add("tooltip.mowlib.compacting.tier", "%1$s %2$s");
        add("tooltip.mowlib.compacting.capacity", "Holds up to %1$s %2$s");

        // Guides (guide/): the hold key and the guide screen
        add("key.category." + MODID + ".guide", "MowLib: Guide");
        add("key.mowlib.guide", "Open guide (hold over an item)");
        add("guide.mowlib.hold", "Hold [%s] for the guide");
        add("guide.mowlib.count", "%s / %s");
        add("guide.mowlib.previous", "Previous scene (Left)");
        add("guide.mowlib.next", "Next scene (Right)");
        add("guide.mowlib.replay", "Replay (R)");
        add("guide.mowlib.pause", "Pause (Space)");
        add("guide.mowlib.play", "Play (Space)");
        add("guide.mowlib.hint", "Drag to turn, scroll to zoom");
        add("guide.mowlib.click.right", "Right-click");
        add("guide.mowlib.click.left", "Left-click");
        add("guide.mowlib.click.sneak", "Sneak + %s");
        add("guide.mowlib.shapeless", "Any order");

        // MowLib's own guide scenes (guide/client/MowLibGuides)
        add("guide.mowlib.color_picker.crafting.title", "Color Picker: making one");
        add("guide.mowlib.color_picker.crafting.1", "Craft any three dyes with a glass bottle, in any order.");
        add("guide.mowlib.color_picker.picking.title", "Color Picker: picking a color");
        add("guide.mowlib.color_picker.picking.1", "Right-click a block with the Color Picker to store its color, and which block it was.");
        add("guide.mowlib.color_picker.picking.2", "Colorable blocks from mods using MowLib give the color they're painted.");
        add("guide.mowlib.color_picker.picking.3", "Sneak + right-click the air to clear it.");
        add("guide.mowlib.color_picker.dye.title", "Color Picker: Custom Dye");
        add("guide.mowlib.color_picker.dye.1", "Craft a picker holding a color on its own: you get a Custom Dye of that color, named after the block. The picker comes back, cleared.");
        add("guide.mowlib.color_picker.dye.2", "A Custom Dye works like any dye: on colorable blocks, or in a Color Palette.");

        add("guide.mowlib.color_palette.crafting.title", "Color Palette: making one");
        add("guide.mowlib.color_palette.crafting.1", "Craft four planks round any dye.");
        add("guide.mowlib.color_palette.filling.title", "Color Palette: adding dyes");
        add("guide.mowlib.color_palette.filling.1", "Holding a dye, left-click the palette to put one in. It holds one of each dye; a second of the same is used up.");
        add("guide.mowlib.color_palette.filling.2", "Or hold the palette and left-click a dye.");
        add("guide.mowlib.color_palette.filling.3", "Holding the palette, right-click an empty slot to take the selected dye out.");
        add("guide.mowlib.color_palette.choosing.title", "Color Palette: choosing a dye");
        add("guide.mowlib.color_palette.choosing.1", "Scroll over the palette, or press the page keys with it hovered or held, to choose its dye. The palette shows that color.");
        add("guide.mowlib.color_palette.painting.title", "Color Palette: painting");
        add("guide.mowlib.color_palette.painting.1", "Right-click a colorable block (from mods using MowLib) to paint it the selected color. No dye is used up.");
        add("guide.mowlib.color_palette.painting.2", "It also stands in for a dye when dyeing items in a crafting grid, and comes back out.");

        add("guide.mowlib.filter_base.tool.title", "Blank Filter: the Filter Tool");
        add("guide.mowlib.filter_base.tool.1", "Hold paper in your offhand and a stick in your main hand, then right-click a bookshelf. You get a Filter Tool; the bookshelf, paper and stick are used up.");
        add("guide.mowlib.filter_base.crafting.title", "Blank Filter: making one");
        add("guide.mowlib.filter_base.crafting.1", "Craft the Filter Tool in the middle of eight sticks. The tool comes back out of the grid.");
        add("guide.mowlib.filter_base.picking.title", "Blank Filter: choosing a filter");
        add("guide.mowlib.filter_base.picking.1", "Hold the Blank Filter and press [%s] to open its menu, then click the filter you want.");
        add("guide.mowlib.filter_base.reset.title", "Blank Filter: starting again");
        add("guide.mowlib.filter_base.reset.1", "Craft any filter on its own to turn it back into a Blank Filter. Its settings are lost.");

        add("guide.mowlib.workcard_base.tool.title", "Blank Work Card: the Work Card Tool");
        add("guide.mowlib.workcard_base.tool.1", "Hold coal or charcoal in your offhand and a stick in your main hand, then right-click a bookshelf. You get a Work Card Tool; the bookshelf, coal and stick are used up.");
        add("guide.mowlib.workcard_base.crafting.title", "Blank Work Card: making one");
        add("guide.mowlib.workcard_base.crafting.1", "Craft the Work Card Tool in the middle of eight sticks. The tool comes back out of the grid.");
        add("guide.mowlib.workcard_base.picking.title", "Blank Work Card: choosing a card");
        add("guide.mowlib.workcard_base.picking.1", "Hold the Blank Work Card and press [%s] to open its menu, then click the card you want.");
        add("guide.mowlib.workcard_base.reset.title", "Blank Work Card: starting again");
        add("guide.mowlib.workcard_base.reset.1", "Craft any work card on its own to turn it back into a Blank Work Card. Its settings are lost.");

        // Tiered loot (loot/) and key vaults (vault/). Texts naming a mod's own content stay in that mod.
        add("mowlib.loot.tier.common", "[Common]");
        add("mowlib.loot.tier.uncommon", "[Uncommon]");
        add("mowlib.loot.tier.rare", "[Rare]");
        add("mowlib.loot.tier.epic", "[Epic]");
        add("mowlib.loot.tier.legendary", "[Legendary]");
        add("mowlib.loot.found", "%s %sx %s");
        add("mowlib.loot_bag.level", "Level %s");
        add("mowlib.loot_bag.open", "Right-click to open (sneak to open them all)");
        add("mowlib.vault.opened", "You've already opened this vault");
        add("mowlib.vault.wrong_key", "This key doesn't fit this vault");

        // Instanced dungeons (dungeon/Dungeon#unbreakableMessage; a mod can pass its own)
        add("mowlib.dungeon.unbreakable", "These walls don't yield");
    }

    // The same keys FilterDirection#getName and WorkCardType#getName build
    private static String directionKey(FilterDirection direction)
    {
        return MODID + ".filter_direction." + direction.name().toLowerCase();
    }

    private static String workCardKey(WorkCardType type)
    {
        return MODID + ".workcard_type." + type.name().toLowerCase();
    }
}
