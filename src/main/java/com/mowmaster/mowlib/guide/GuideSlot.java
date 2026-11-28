package com.mowmaster.mowlib.guide;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// One slot of a guide panel (a crafting grid, an inventory row: GuideStep.Crafting, GuideStep.Slots), written as:
//   "minecraft:paper" or {"id": ..., "count": .., "components": {...}}   one item (GuideItem)
//   ["minecraft:red_dye", "minecraft:blue_dye"]                        any of these: shown in turn, a second each
//   "#c:dyes"                                                          any item in the tag: shown in turn
//   []                                                                 an empty slot
// Tags are read when the panel is first drawn (in a world, the server's tags are known by then).
public record GuideSlot(List<GuideItem> items, Optional<TagKey<Item>> tag)
{
    public static final GuideSlot EMPTY = new GuideSlot(List.of(), Optional.empty());

    public static GuideSlot of(ItemLike... items)
    {
        List<GuideItem> list = new ArrayList<>();
        for (ItemLike item : items) list.add(new GuideItem(item.asItem(), 1));
        return new GuideSlot(List.copyOf(list), Optional.empty());
    }

    public static GuideSlot of(GuideItem item)
    {
        return new GuideSlot(List.of(item), Optional.empty());
    }

    public static GuideSlot tag(TagKey<Item> tag)
    {
        return new GuideSlot(List.of(), Optional.of(tag));
    }

    // "#namespace:path" -> a tag of items
    private static final Codec<TagKey<Item>> TAG = Codec.STRING.comapFlatMap(text -> {
        if (!text.startsWith("#")) return DataResult.error(() -> "Not a tag: " + text);
        // Identifier.parse throws on a bad id; turned into a codec error instead
        try {
            return DataResult.success(TagKey.create(Registries.ITEM, Identifier.parse(text.substring(1))));
        } catch (RuntimeException e) {
            return DataResult.error(() -> "Bad tag '" + text + "': " + e.getMessage());
        }
    }, tag -> "#" + tag.location());

    // Codec.either tries the left form first: a tag, then one item, then a list of items
    public static final Codec<GuideSlot> CODEC = Codec.either(TAG, Codec.either(GuideItem.CODEC, GuideItem.CODEC.listOf()))
            .xmap(GuideSlot::fromEither, GuideSlot::toEither);

    private static GuideSlot fromEither(Either<TagKey<Item>, Either<GuideItem, List<GuideItem>>> either)
    {
        return either.map(GuideSlot::tag, items -> items.map(item -> new GuideSlot(List.of(item), Optional.empty()),
                list -> new GuideSlot(List.copyOf(list), Optional.empty())));
    }

    private static Either<TagKey<Item>, Either<GuideItem, List<GuideItem>>> toEither(GuideSlot slot)
    {
        if (slot.tag().isPresent()) return Either.left(slot.tag().get());
        Either<GuideItem, List<GuideItem>> items = slot.items().size() == 1 ? Either.left(slot.items().getFirst()) : Either.right(slot.items());
        return Either.right(items);
    }

    // What the slot shows, in turn (empty: an empty slot). Unknown items (a mod that isn't installed) are left out.
    public List<ItemStack> stacks()
    {
        List<ItemStack> stacks = new ArrayList<>();
        if (tag.isPresent()) {
            // getTagOrEmpty: every item in the tag (none if the tag isn't known)
            for (Holder<Item> item : BuiltInRegistries.ITEM.getTagOrEmpty(tag.get())) stacks.add(new ItemStack(item));
        }
        for (GuideItem item : items) {
            ItemStack stack = item.stack();
            if (!stack.isEmpty()) stacks.add(stack);
        }
        return List.copyOf(stacks);
    }
}
