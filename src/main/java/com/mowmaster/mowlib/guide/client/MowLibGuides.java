package com.mowmaster.mowlib.guide.client;

import com.mowmaster.mowlib.MowLibReferences;
import com.mowmaster.mowlib.client.MowLibKeyMappings;
import com.mowmaster.mowlib.filter.FilterData;
import com.mowmaster.mowlib.filter.TagGetterData;
import com.mowmaster.mowlib.guide.GuideItem;
import com.mowmaster.mowlib.guide.GuideScene;
import com.mowmaster.mowlib.guide.GuideSlot;
import com.mowmaster.mowlib.guide.RegisterGuidesEvent;
import com.mowmaster.mowlib.palette.ColorPaletteContents;
import com.mowmaster.mowlib.picker.ItemPicker;
import com.mowmaster.mowlib.picker.PickerGroup;
import com.mowmaster.mowlib.registry.MowLibDataComponents;
import com.mowmaster.mowlib.registry.MowLibItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// MowLib's own guide scenes (hold the guide key over the item in any screen): the Color Picker, the Color Palette, the
// Blank Filter and the Blank Work Card. Made in code (RegisterGuidesEvent) rather than JSON so the items with data
// (a picker holding a colour, a palette holding dyes) are built with MowLib's own classes. Their words are in
// MowLibLanguageProvider as guide.mowlib.<scene>.*.
@EventBusSubscriber(modid = MowLibReferences.MODID, value = Dist.CLIENT)
public final class MowLibGuides
{
    private MowLibGuides() {}

    // The diamond block's colour, for the picker and dye examples
    private static final int DIAMOND = 0x62DED6;
    // A block in the middle of the 5 x 5 floor, and points on it
    private static final BlockPos MIDDLE = new BlockPos(2, 1, 2);
    private static final Vec3 TOP = new Vec3(2.5, 2, 2.5);
    private static final Vec3 ABOVE = new Vec3(2.5, 2.6, 2.5);
    private static final GuideSlot EMPTY = GuideSlot.EMPTY;

    // Vanilla's coloured items and blocks, looked up by id: 26.2 moved them into collections (Items.DYE.pick(DyeColor.RED),
    // Blocks.CONCRETE.pick(DyeColor.WHITE)) while 26.1.2 still has a field each (Items.RED_DYE), and the id is the
    // same in both. Static fields are set when the class is first used: in client setup, when every item exists.
    private static final Item RED_DYE = vanillaItem("red_dye");
    private static final Item BLUE_DYE = vanillaItem("blue_dye");
    private static final Item YELLOW_DYE = vanillaItem("yellow_dye");
    private static final Block WHITE_CONCRETE = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("white_concrete"));

    private static Item vanillaItem(String path)
    {
        return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(path));
    }

    @SubscribeEvent
    public static void register(RegisterGuidesEvent event)
    {
        colorPicker(event);
        colorPalette(event);
        blank(event, "filter_base", MowLibItems.FILTER_BASE.get(), MowLibItems.TOOL_FILTER.get(), ItemPicker.FILTERS,
                MowLibItems.FILTER_ITEM.get(), Items.PAPER);
        blank(event, "workcard_base", MowLibItems.WORKCARD_BASE.get(), MowLibItems.TOOL_WORK.get(), ItemPicker.WORK_CARDS,
                MowLibItems.WORKCARD_AREA.get(), Items.COAL);
        filters(event);
        tagGetter(event);
    }

    // ---- helpers ----

    private static Component text(String scene, String line, Object... args)
    {
        return Component.translatable("guide." + MowLibReferences.MODID + "." + scene + "." + line, args);
    }

    private static GuideScene.Builder scene(String scene, int order, ItemLike... items)
    {
        return GuideScene.builder(text(scene, "title")).order(order).items(items);
    }

    private static void register(RegisterGuidesEvent event, String scene, GuideScene.Builder builder)
    {
        event.register(MowLibReferences.id(scene), builder.build());
    }

    // An item with data components (a picker holding a colour, a palette holding dyes)
    private static GuideItem with(Item item, int count, DataComponentPatch components)
    {
        return new GuideItem(BuiltInRegistries.ITEM.getKey(item), count, components);
    }

    // A 3 x 3 grid with one item in the middle and the rest empty or all `around`
    private static List<GuideSlot> middleOf(GuideSlot middle, GuideSlot around)
    {
        List<GuideSlot> grid = new ArrayList<>(Collections.nCopies(9, around));
        grid.set(4, middle);
        return grid;
    }

    // A Color Palette holding these dyes (in the palette's own order: by name), the selected one by index
    private static GuideItem palette(int selected, Item... dyes)
    {
        List<ItemStackTemplate> held = new ArrayList<>();
        // An ItemStack can't be made yet while guides are registered (in client setup, an item's components aren't
        // bound until the game has loaded its data), so the template is made from the item itself
        for (Item dye : dyes) held.add(new ItemStackTemplate(dye, 1));
        return with(MowLibItems.COLOR_PALETTE.get(), 1, DataComponentPatch.builder()
                .set(MowLibDataComponents.COLOR_PALETTE.get(), new ColorPaletteContents(List.copyOf(held), selected)).build());
    }

    // ---- Color Picker ----

    private static void colorPicker(RegisterGuidesEvent event)
    {
        Item picker = MowLibItems.COLOR_PICKER.get();
        // A picker that has picked the diamond block: its colour and which block it came from
        GuideItem filled = with(picker, 1, DataComponentPatch.builder()
                .set(DataComponents.DYED_COLOR, new DyedItemColor(DIAMOND))
                .set(MowLibDataComponents.PICKED_BLOCK.get(), Blocks.DIAMOND_BLOCK).build());
        // The Custom Dye it makes, named as CBPickedDyeRecipe names it ("Diamond Block Dye")
        GuideItem dye = with(MowLibItems.CUSTOM_DYE.get(), 1, DataComponentPatch.builder()
                .set(DataComponents.DYED_COLOR, new DyedItemColor(DIAMOND))
                .set(DataComponents.ITEM_NAME, Component.translatable("item." + MowLibReferences.MODID + ".custom_dye.from_block",
                        Blocks.DIAMOND_BLOCK.getName())).build());

        String crafting = "color_picker.crafting";
        GuideSlot anyDye = GuideSlot.tag(Tags.Items.DYES);
        register(event, crafting, scene(crafting, 0, picker).noPlate()
                .text(text(crafting, "1"), 110)
                .crafting(List.of(anyDye, anyDye, anyDye, GuideSlot.of(Items.GLASS_BOTTLE)), GuideSlot.of(picker), true, 110)
                .idle(110));

        String picking = "color_picker.picking";
        register(event, picking, scene(picking, 1, picker)
                .block(MIDDLE, Blocks.DIAMOND_BLOCK.defaultBlockState())
                .idle(10)
                .text(text(picking, "1"), TOP, 90)
                .click(TOP, true, picker, 40).idle(45)
                .item("picked", filled, ABOVE).idle(45)
                .text(text(picking, "2"), 80).idle(80)
                .remove("picked")
                .text(text(picking, "3"), new Vec3(2.5, 3.2, 2.5), 80)
                .click(new Vec3(2.5, 3.2, 2.5), true, filled, true, 50).idle(80));

        String making = "color_picker.dye";
        register(event, making, scene(making, 2, picker, MowLibItems.CUSTOM_DYE.get()).noPlate()
                .text(text(making, "1"), 120)
                .crafting(middleOf(GuideSlot.of(filled), EMPTY), GuideSlot.of(dye), true, 120)
                .idle(120)
                .text(text(making, "2"), 80).idle(80));
    }

    // ---- Color Palette ----

    private static void colorPalette(RegisterGuidesEvent event)
    {
        Item paletteItem = MowLibItems.COLOR_PALETTE.get();

        String crafting = "color_palette.crafting";
        GuideSlot planks = GuideSlot.tag(ItemTags.PLANKS);
        register(event, crafting, scene(crafting, 0, paletteItem).noPlate()
                .text(text(crafting, "1"), 110)
                .crafting(List.of(EMPTY, planks, EMPTY, planks, GuideSlot.tag(Tags.Items.DYES), planks, EMPTY, planks, EMPTY),
                        GuideSlot.of(paletteItem), false, 110)
                .idle(110));

        // Filling it: a dye onto the palette, then the palette onto a dye, then a dye taken back out
        String filling = "color_palette.filling";
        GuideSlot blue = GuideSlot.of(BLUE_DYE), yellow = GuideSlot.of(YELLOW_DYE);
        register(event, filling, scene(filling, 1, paletteItem).noPlate()
                .text(text(filling, "1"), 110)
                .slots(List.of(GuideSlot.of(paletteItem), EMPTY, blue, yellow), new GuideItem(RED_DYE, 4), 1, 0, false, 70).idle(70)
                .slots(List.of(GuideSlot.of(palette(0, RED_DYE)), GuideSlot.of(new GuideItem(RED_DYE, 3)), blue, yellow), null, -1, -1, false, 40).idle(40)
                .text(text(filling, "2"), 110)
                .slots(List.of(EMPTY, GuideSlot.of(new GuideItem(RED_DYE, 3)), blue, yellow), palette(0, RED_DYE), 0, 2, false, 70).idle(70)
                .slots(List.of(EMPTY, GuideSlot.of(new GuideItem(RED_DYE, 3)), EMPTY, yellow), palette(0, BLUE_DYE, RED_DYE), -1, -1, false, 40).idle(40)
                .text(text(filling, "3"), 110)
                .slots(List.of(EMPTY, GuideSlot.of(new GuideItem(RED_DYE, 3)), EMPTY, yellow), palette(0, BLUE_DYE, RED_DYE), 2, 2, true, 70).idle(70)
                .slots(List.of(EMPTY, GuideSlot.of(new GuideItem(RED_DYE, 3)), blue, yellow), palette(0, RED_DYE), -1, -1, false, 40).idle(40));

        // Choosing the dye: scrolling over it moves the selection; the palette shows the selected colour
        String choosing = "color_palette.choosing";
        register(event, choosing, scene(choosing, 2, paletteItem).noPlate()
                .text(text(choosing, "1"), 150)
                .slots(List.of(GuideSlot.of(palette(0, BLUE_DYE, RED_DYE, YELLOW_DYE))), null, -1, -1, false, 50).idle(50)
                .slots(List.of(GuideSlot.of(palette(1, BLUE_DYE, RED_DYE, YELLOW_DYE))), null, -1, -1, false, 50).idle(50)
                .slots(List.of(GuideSlot.of(palette(2, BLUE_DYE, RED_DYE, YELLOW_DYE))), null, -1, -1, false, 50).idle(50));

        // Painting: MowLib has no colourable blocks of its own (they're in the mods), so the block here stands in for one
        String painting = "color_palette.painting";
        register(event, painting, scene(painting, 3, paletteItem)
                .block(MIDDLE, WHITE_CONCRETE.defaultBlockState())
                .idle(10)
                .text(text(painting, "1"), TOP, 110)
                .click(TOP, true, palette(1, BLUE_DYE, RED_DYE, YELLOW_DYE), false, 50).idle(110)
                .text(text(painting, "2"), 90).idle(90));
    }

    // ---- Blank Filter / Blank Work Card ----

    // name: the blank's id (the scenes' words are guide.mowlib.<name>.*); offhand: the Dual Handed recipe's offhand item
    // (data/mowlib/mowlib/dual_handed_recipe/; the main hand holds a stick, the block is a bookshelf); pick: the choice
    // the picker scene clicks
    private static void blank(RegisterGuidesEvent event, String name, Item blank, Item tool, PickerGroup group, Item pick, Item offhand)
    {
        // Each scene is also shown for the tool, or for every item the blank can become, where it's about them
        List<ItemLike> choices = new ArrayList<>(group.choices());
        List<ItemLike> withChoices = new ArrayList<>(choices);
        withChoices.addFirst(blank);

        String making = name + ".tool";
        register(event, making, scene(making, 0, blank, tool)
                .block(MIDDLE, Blocks.BOOKSHELF.defaultBlockState())
                .idle(10)
                .text(text(making, "1"), 150)
                // The offhand item floats beside the click, the main hand item is the one clicked with
                .item("offhand", offhand, new Vec3(1.4, 2.4, 2.5))
                .click(TOP, true, Items.STICK, 40).idle(45)
                .remove("offhand")
                .hide(MIDDLE)
                // The tool rising from where the bookshelf was
                .item("tool", tool, TOP, ABOVE, 15)
                .idle(110));

        String crafting = name + ".crafting";
        GuideSlot stick = GuideSlot.of(Items.STICK);
        register(event, crafting, scene(crafting, 1, blank, tool).noPlate()
                .text(text(crafting, "1"), 110)
                .crafting(middleOf(GuideSlot.of(tool), stick), GuideSlot.of(blank), false, 110)
                .idle(110));

        String picking = name + ".picking";
        register(event, picking, scene(picking, 2, withChoices.toArray(ItemLike[]::new)).noPlate()
                .text(text(picking, "1", Component.keybind(MowLibKeyMappings.ACTIVATE_NAME)), 130)
                .picker(group.id(), pick, 130)
                .idle(130));

        String reset = name + ".reset";
        register(event, reset, scene(reset, 3, withChoices.toArray(ItemLike[]::new)).noPlate()
                .text(text(reset, "1"), 110)
                .crafting(middleOf(GuideSlot.of(choices.toArray(ItemLike[]::new)), EMPTY), GuideSlot.of(blank), true, 110)
                .idle(110));
    }

    // ---- Filters: what each one matches, its list, its keys, its modes ----

    private static Component key(String name)
    {
        // Component.keybind shows whatever key the player has bound to it
        return Component.keybind(name);
    }

    // A filter set to a mode (its item model shows the mode), optionally blacklisted in that mode
    private static GuideItem filter(Item item, String mode, boolean blacklist)
    {
        Identifier modeId = MowLibReferences.id(mode);
        return with(item, 1, DataComponentPatch.builder()
                .set(MowLibDataComponents.FILTER_MODE.get(), modeId)
                .set(MowLibDataComponents.FILTER_DATA.get(), new FilterData(Map.of(modeId, new FilterData.Entry(blacklist, List.of()))))
                .build());
    }

    // A Tag Getter that has read these tags from `source`, the selected one by index
    private static GuideItem getter(Item source, int selected, String... tags)
    {
        List<Identifier> ids = new ArrayList<>();
        for (String tag : tags) ids.add(Identifier.parse(tag));
        return with(MowLibItems.TAG_GETTER.get(), 1, DataComponentPatch.builder()
                .set(MowLibDataComponents.TAG_GETTER.get(), new TagGetterData(Optional.of(BuiltInRegistries.ITEM.getKey(source)), List.copyOf(ids), selected))
                .build());
    }

    // One "what it matches" scene for a filter: what it looks for, then the filter beside an example list (none for
    // filters without a list). Shown first for that filter (order -1).
    private static void whatItMatches(RegisterGuidesEvent event, Item filter, List<GuideSlot> exampleList, boolean plainRule)
    {
        String name = BuiltInRegistries.ITEM.getKey(filter).getPath();
        String scene = "filter.what." + name;
        List<GuideSlot> row = new ArrayList<>();
        row.add(GuideSlot.of(filter));
        row.addAll(exampleList);
        GuideScene.Builder builder = GuideScene.builder(text("filter.what", "title", Component.translatable(filter.getDescriptionId())))
                .order(-1).items(filter).noPlate()
                .text(text("filter.what", name), 140)
                .slots(row, null, -1, -1, false, 140).idle(140);
        if (plainRule) builder.text(text("filter.what", "rule"), 100).slots(row, null, -1, -1, false, 100).idle(100);
        event.register(MowLibReferences.id(scene), builder.build());
    }

    private static void filters(RegisterGuidesEvent event)
    {
        Item itemFilter = MowLibItems.FILTER_ITEM.get();
        GuideSlot sword = GuideSlot.of(Items.IRON_SWORD);
        // An iron sword at half its durability (250 uses, 125 taken)
        GuideSlot wornSword = GuideSlot.of(with(Items.IRON_SWORD, 1, DataComponentPatch.builder().set(DataComponents.DAMAGE, 125).build()));
        GuideSlot book = GuideSlot.of(Items.ENCHANTED_BOOK);
        GuideSlot ingotGetter = GuideSlot.of(getter(Items.IRON_INGOT, 0, "c:ingots", "c:ingots/iron", "minecraft:beacon_payment_items"));

        whatItMatches(event, itemFilter, List.of(sword), true);
        whatItMatches(event, MowLibItems.FILTER_ITEMSTACK.get(), List.of(wornSword), true);
        whatItMatches(event, MowLibItems.FILTER_ITEM_MACHINE.get(), List.of(GuideSlot.of(Items.WHEAT_SEEDS), GuideSlot.of(Items.AMETHYST_CLUSTER)), false);
        // Wheat listed at full growth: the seeds item with the crop's state, as the pick-up key lists it
        whatItMatches(event, MowLibItems.FILTER_ITEMSTACK_MACHINE.get(), List.of(GuideSlot.of(with(Items.WHEAT_SEEDS, 1, DataComponentPatch.builder()
                .set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of("age", "7"))).build()))), false);
        whatItMatches(event, MowLibItems.FILTER_MOD.get(), List.of(GuideSlot.of(Items.STONE)), true);
        whatItMatches(event, MowLibItems.FILTER_RESTRICTED.get(), List.of(GuideSlot.of(new GuideItem(Items.COBBLESTONE, 16))), false);
        whatItMatches(event, MowLibItems.FILTER_DURABILITY.get(), List.of(wornSword), false);
        whatItMatches(event, MowLibItems.FILTER_ENCHANTED.get(), List.of(), true);
        whatItMatches(event, MowLibItems.FILTER_ENCHANTED_COUNT.get(), List.of(book), true);
        whatItMatches(event, MowLibItems.FILTER_ENCHANTED_EXACT.get(), List.of(book), true);
        whatItMatches(event, MowLibItems.FILTER_ENCHANTED_FUZZY.get(), List.of(book), true);
        whatItMatches(event, MowLibItems.FILTER_FOOD.get(), List.of(), true);
        whatItMatches(event, MowLibItems.FILTER_TAG.get(), List.of(ingotGetter), true);
        whatItMatches(event, MowLibItems.FILTER_TAG_MACHINE.get(), List.of(ingotGetter), false);

        // The filters with a list (the enchanted and food filters have none)
        Item[] listed = {itemFilter, MowLibItems.FILTER_ITEMSTACK.get(), MowLibItems.FILTER_ITEM_MACHINE.get(), MowLibItems.FILTER_ITEMSTACK_MACHINE.get(), MowLibItems.FILTER_MOD.get(), MowLibItems.FILTER_RESTRICTED.get(),
                MowLibItems.FILTER_DURABILITY.get(), MowLibItems.FILTER_ENCHANTED_COUNT.get(), MowLibItems.FILTER_ENCHANTED_EXACT.get(),
                MowLibItems.FILTER_ENCHANTED_FUZZY.get(), MowLibItems.FILTER_TAG.get(), MowLibItems.FILTER_TAG_MACHINE.get()};
        List<ItemLike> every = new ArrayList<>(ItemPicker.FILTERS.choices());

        // Adding to and taking off the list, in an inventory. Nothing is used up: the item stays where it was.
        String list = "filter.list";
        GuideSlot filterSlot = GuideSlot.of(itemFilter);
        GuideItem cobble = new GuideItem(Items.COBBLESTONE, 16);
        GuideSlot dirt = GuideSlot.of(Items.DIRT);
        register(event, list, scene(list, 4, listed).noPlate()
                .text(text(list, "1"), 130)
                .slots(List.of(filterSlot, EMPTY, dirt), cobble, 1, 0, false, 70).idle(70)
                .slots(List.of(filterSlot, GuideSlot.of(cobble), dirt), null, -1, -1, false, 60).idle(60)
                .text(text(list, "2"), 110)
                .slots(List.of(filterSlot, GuideSlot.of(cobble), dirt), new GuideItem(itemFilter, 1), 0, 2, false, 70).idle(70)
                .slots(List.of(filterSlot, GuideSlot.of(cobble), dirt), null, -1, -1, false, 40).idle(40)
                .text(text(list, "3"), 110)
                .slots(List.of(filterSlot, EMPTY, dirt), cobble, 1, 0, true, 70).idle(70)
                .slots(List.of(filterSlot, GuideSlot.of(cobble), dirt), null, -1, -1, false, 40).idle(40)
                .text(text(list, "4"), 130)
                .slots(List.of(filterSlot, GuideSlot.of(cobble), dirt), null, -1, 0, true, 70).idle(70)
                .text(text(list, "5"), 90).idle(90));

        // The keys while holding it: list / unlist the looked-at block
        String keys = "filter.keys";
        register(event, keys, scene(keys, 5, listed)
                .block(MIDDLE, Blocks.OAK_LOG.defaultBlockState())
                .idle(10)
                .item("held", itemFilter, new Vec3(1.2, 2.6, 2.5))
                .highlight(MIDDLE, 0xFF55FF55, 110)
                .text(text(keys, "1", key(MowLibKeyMappings.PICKUP_NAME)), TOP, 110).idle(110)
                .highlight(MIDDLE, 0xFFFF5555, 100)
                .text(text(keys, "2", key(MowLibKeyMappings.PLACE_NAME)), TOP, 100).idle(100)
                .remove("held"));

        // Modes and whitelist / blacklist
        String modes = "filter.modes";
        GuideSlot everyMode = new GuideSlot(List.of(filter(itemFilter, "items", false), filter(itemFilter, "fluids", false),
                filter(itemFilter, "energy", false), filter(itemFilter, "experience", false)), Optional.empty());
        register(event, modes, scene(modes, 6, every.toArray(ItemLike[]::new)).noPlate()
                .text(text(modes, "1"), 120)
                .slots(List.of(everyMode), null, -1, -1, false, 120).idle(120)
                .text(text(modes, "2", key("key.mowlib.page_next"), key("key.mowlib.page_previous")), 120)
                .slots(List.of(everyMode), null, -1, -1, false, 120).idle(120)
                .text(text(modes, "3", key(MowLibKeyMappings.ACTIVATE_NAME)), 140)
                .slots(List.of(GuideSlot.of(filter(itemFilter, "items", false)), GuideSlot.of(filter(itemFilter, "items", true))),
                        null, -1, -1, false, 140).idle(140)
                .text(text(modes, "4"), 110)
                .slots(List.of(GuideSlot.of(filter(itemFilter, "energy", false)), GuideSlot.of(filter(itemFilter, "energy", true))),
                        null, -1, -1, false, 110).idle(110));
    }

    // ---- Tag Getter ----

    private static void tagGetter(RegisterGuidesEvent event)
    {
        Item getterItem = MowLibItems.TAG_GETTER.get();
        String[] ingotTags = {"c:ingots", "c:ingots/iron", "minecraft:beacon_payment_items"};
        Item tagFilter = MowLibItems.FILTER_TAG.get(), tagMachine = MowLibItems.FILTER_TAG_MACHINE.get();

        String reading = "tag_getter.reading";
        register(event, reading, scene(reading, 0, getterItem).noPlate()
                .text(text(reading, "1"), 130)
                .slots(List.of(GuideSlot.of(getterItem), EMPTY), new GuideItem(Items.IRON_INGOT, 1), 1, 0, false, 70).idle(70)
                .slots(List.of(GuideSlot.of(getter(Items.IRON_INGOT, 0, ingotTags)), GuideSlot.of(Items.IRON_INGOT)), null, -1, -1, false, 60).idle(60)
                .text(text(reading, "2"), 90)
                .slots(List.of(GuideSlot.of(getter(Items.IRON_INGOT, 0, ingotTags)), GuideSlot.of(Items.IRON_INGOT)), null, -1, -1, false, 90).idle(90));

        String choosing = "tag_getter.choosing";
        register(event, choosing, scene(choosing, 1, getterItem).noPlate()
                .text(text(choosing, "1"), 150)
                .slots(List.of(GuideSlot.of(getter(Items.IRON_INGOT, 0, ingotTags))), null, -1, -1, false, 50).idle(50)
                .slots(List.of(GuideSlot.of(getter(Items.IRON_INGOT, 1, ingotTags))), null, -1, -1, false, 50).idle(50)
                .slots(List.of(GuideSlot.of(getter(Items.IRON_INGOT, 2, ingotTags))), null, -1, -1, false, 50).idle(50)
                .text(text(choosing, "2"), 100).idle(100));

        String blocks = "tag_getter.blocks";
        register(event, blocks, scene(blocks, 2, getterItem)
                .block(MIDDLE, Blocks.OAK_LOG.defaultBlockState())
                .idle(10)
                .item("held", getterItem, new Vec3(1.2, 2.6, 2.5))
                .highlight(MIDDLE, 0xFFFFFF55, 130)
                .text(text(blocks, "1", key(MowLibKeyMappings.PICKUP_NAME)), TOP, 130).idle(130)
                .text(text(blocks, "2"), 100).idle(100)
                .remove("held"));

        String filtering = "tag_getter.filter";
        GuideItem ingots = getter(Items.IRON_INGOT, 0, ingotTags);
        register(event, filtering, scene(filtering, 3, getterItem, tagFilter, tagMachine).noPlate()
                .text(text(filtering, "1"), 130)
                .slots(List.of(GuideSlot.of(tagFilter), EMPTY), ingots, 1, 0, false, 70).idle(70)
                .slots(List.of(GuideSlot.of(tagFilter), GuideSlot.of(ingots)), null, -1, -1, false, 60).idle(60)
                .text(text(filtering, "2"), 110)
                .slots(List.of(GuideSlot.of(tagFilter), GuideSlot.of(Items.IRON_INGOT), GuideSlot.of(Items.GOLD_INGOT), GuideSlot.of(Items.NETHERITE_INGOT)),
                        null, -1, -1, false, 110).idle(110)
                .text(text(filtering, "3"), 100)
                .slots(List.of(GuideSlot.of(tagMachine)), null, -1, -1, false, 100).idle(100));
    }
}
