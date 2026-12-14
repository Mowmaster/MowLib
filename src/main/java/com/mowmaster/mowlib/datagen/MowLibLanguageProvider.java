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
        addItem(MowLibItems.FILTER_ITEM_MACHINE, "Item Filter (Machines)");
        addItem(MowLibItems.FILTER_ITEMSTACK_MACHINE, "Exact Item Filter (Machines)");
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
        add("key.mowlib.reading_compact", "Reading HUD: compact / full");
        add("hud.mowlib.compact_on", "Reading HUD: compact");
        add("hud.mowlib.compact_off", "Reading HUD: full");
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

        // Filters (guide/client/MowLibGuides): what each matches, the list, the keys, modes
        add("guide.mowlib.filter.what.title", "%s: what it matches");
        add("guide.mowlib.filter.what.rule", "On a whitelist, things that match are let into the block holding the filter; on a blacklist, they're kept out.");
        add("guide.mowlib.filter.what.filter_item", "The Item Filter matches the same item as anything on its list, whatever else it has: damage, enchantments, a name. In fluids mode, the same fluid.");
        add("guide.mowlib.filter.what.filter_itemstack", "The Exact Item Filter matches only exactly what's on its list, data and all: a worn sword on the list doesn't match a new one.");
        add("guide.mowlib.filter.what.filter_mod", "The Mod Filter matches anything from the same mod as something on its list: list stone to match everything from Minecraft.");
        add("guide.mowlib.filter.what.filter_restricted", "The Restricted Filter lets anything in, but only up to an amount: the total count on its list. With 16 cobblestone listed, the block holds at most 16 of anything (16 mB of a fluid). Put it on another filter's list to give that filter the limit too.");
        add("guide.mowlib.filter.what.filter_durability", "The Durability Filter looks at how worn tools and armor are. Above (whitelist): at least the list's durability left; Below (blacklist): at most that. List a worn item to set it (a half-worn sword: 50%). Items that can't wear out never pass.");
        add("guide.mowlib.filter.what.filter_enchanted", "The Enchanted Filter matches anything enchanted, and enchanted books. It has no list.");
        add("guide.mowlib.filter.what.filter_enchantedcount", "The Enchantment Count Filter matches items with exactly as many enchantments as the items on its list have between them.");
        add("guide.mowlib.filter.what.filter_enchantedexact", "The Exact Enchantment Filter matches items whose every enchantment, at its level, is on a list item with the same number of enchantments.");
        add("guide.mowlib.filter.what.filter_enchantedfuzzy", "The Any Enchantment Filter matches items with any enchantment that's on a list item, at any level.");
        add("guide.mowlib.filter.what.filter_food", "The Food Filter matches food that fills hunger. It has no list.");
        add("guide.mowlib.filter.what.filter_tag", "The Tag Filter matches anything in the selected tag of any Tag Getter on its list: item tags in items mode, fluid tags in fluids mode. Only Tag Getters go on its list.");
        add("guide.mowlib.filter.what.filter_item_machine", "The Item Filter (Machines) is for machines that read their filter themselves, like a block breaker deciding what to break. A block on its list matches in any state: list wheat and every stage of it is taken, list an amethyst cluster and every cluster is, whichever way it faces.");
        add("guide.mowlib.filter.what.filter_itemstack_machine", "The Exact Item Filter (Machines) is for machines too, but a block listed with the pick-up key only matches in the exact state it was in: fully grown wheat (age 7) and not younger wheat, an amethyst cluster facing up and not one facing sideways. The list shows each block's state. A block clicked onto it from your inventory matches in any state.");
        add("guide.mowlib.filter.what.filter_tag_machine", "The Tag Filter (Machines) matches like the Tag Filter, but for machines that read their filter themselves (a block breaker deciding what to break), not for what goes into a block.");

        add("guide.mowlib.filter.list.title", "Filters: the list");
        add("guide.mowlib.filter.list.1", "In an inventory, holding an item, left-click the filter to put that item on its list (for the mode it's in). Nothing is used up: the item stays on your cursor.");
        add("guide.mowlib.filter.list.2", "Or hold the filter and left-click an item.");
        add("guide.mowlib.filter.list.3", "Holding an item, right-click the filter (or the filter onto the item) to take that item off the list.");
        add("guide.mowlib.filter.list.4", "Scroll over the filter (or use the page keys) to select a list item, then right-click it with an empty cursor to take the selected one off.");
        add("guide.mowlib.filter.list.5", "Hover the filter to see its list; the selected item is marked.");
        add("guide.mowlib.filter.keys.title", "Filters: listing blocks");
        add("guide.mowlib.filter.keys.1", "Holding a filter, look at a block and press [%s] to put it on the list (in fluids mode, a bucket of its fluid).");
        add("guide.mowlib.filter.keys.2", "Press [%s] at a block to take it off the list.");
        add("guide.mowlib.filter.modes.title", "Filters: modes and whitelist");
        add("guide.mowlib.filter.modes.1", "A filter has a mode for each kind of thing it can filter: items, fluids, energy and experience. Each mode has its own list and settings; the icon shows the mode.");
        add("guide.mowlib.filter.modes.2", "Holding it, press [%s] or [%s] to change the mode. Or with it in your offhand, sneak + right-click the air.");
        add("guide.mowlib.filter.modes.3", "Press [%s] while holding it, or hovering it in an inventory, to switch between whitelist and blacklist; a blacklist has a black frame. Or with it in your offhand, right-click the air.");
        add("guide.mowlib.filter.modes.4", "Energy and experience have no list: they're Allowed or Disabled, and a disabled one shows the plain icon.");

        // Tag Getter (guide/client/MowLibGuides)
        add("guide.mowlib.tag_getter.reading.title", "Tag Getter: reading tags");
        add("guide.mowlib.tag_getter.reading.1", "In an inventory, holding an item, left-click the Tag Getter (or the getter onto the item) to read that item's tags. The item isn't used up.");
        add("guide.mowlib.tag_getter.reading.2", "Hover the getter to see the tags; the selected one is gold. A bucket also gives its fluid's tags.");
        add("guide.mowlib.tag_getter.choosing.title", "Tag Getter: choosing a tag");
        add("guide.mowlib.tag_getter.choosing.1", "Scroll over the getter, or use the page keys, to choose the tag. The chosen one is what a Tag Filter uses.");
        add("guide.mowlib.tag_getter.choosing.2", "In the hand: right-click for the next tag, sneak + right-click to clear the getter.");
        add("guide.mowlib.tag_getter.blocks.title", "Tag Getter: block tags");
        add("guide.mowlib.tag_getter.blocks.1", "Holding the getter, look at a block and press [%s] to read the block's own tags (logs, mineable with an axe...).");
        add("guide.mowlib.tag_getter.blocks.2", "A Tag Filter matches block tags against the block an item places, so a log tag lets every log in.");
        add("guide.mowlib.tag_getter.filter.title", "Tag Getter: with a Tag Filter");
        add("guide.mowlib.tag_getter.filter.1", "Click a Tag Getter onto a Tag Filter to put it on the filter's list. Set the getter's tag first.");
        add("guide.mowlib.tag_getter.filter.2", "The filter then matches anything in that tag: a getter on #c:ingots lets every ingot through. Put several getters on for several tags.");
        add("guide.mowlib.tag_getter.filter.3", "The Tag Filter (Machines) works the same, for machines that read their filter themselves.");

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
