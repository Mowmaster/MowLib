package com.mowmaster.mowlib.loot;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

// A loot bag carrying a level (in a data component the mod registers, an Integer: bags of different levels don't
// stack): right-click to open one, sneak and right-click to open the whole stack. open rolls and gives what's inside
// (TieredLoot does the rolling and the telling). Its tooltip shows the level (levelKey: mowlib.loot_bag.level, "Level
// %s", unless overridden) and how to open it.
//
// What's inside: a datapack loot table if there is one, otherwise the mod's own open(). The table is looked up at
//   data/<namespace>/loot_table/loot_bags/<path>.json      (the bag item's id: mymod:archon_bag -> loot_bags/archon_bag)
// (lootTable() can name another, or return null to never use one). MowLib ships none, so out of the box every bag uses
// its mod's code, and a datapack or modpack can replace any bag's loot without code. The table is the "gift" kind:
// this_entity is the player opening it, origin where they stand, and luck is the bag's level (so a table can give more
// with "bonus_rolls" or luck-scaled weights at higher levels). Each item's tier (for the chat line, the broadcast and
// the sound) comes from its rarity (LootTier.of); TieredLoot.give hands it out, with broadcastKey / broadcastFrom.
public abstract class LootBagItem extends Item
{
    private final Supplier<DataComponentType<Integer>> levelComponent;

    protected LootBagItem(Properties properties, Supplier<DataComponentType<Integer>> levelComponent)
    {
        super(properties);
        this.levelComponent = levelComponent;
    }

    // Opens one bag of this level for the player: the mod's own loot, used when there's no loot table (see above)
    protected abstract void open(ServerLevel level, Player player, ItemStack bag, int bagLevel);

    // The datapack loot table that replaces open() when it exists: loot_bags/<the bag's id path> in the bag's namespace.
    // Override for another (one per bag level or variant, say), or return null to never look for one.
    protected @Nullable ResourceKey<LootTable> lootTable(ItemStack bag)
    {
        Identifier id = BuiltInRegistries.ITEM.getKey(bag.getItem());
        return ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(id.getNamespace(), "loot_bags/" + id.getPath()));
    }

    // Who else hears about a loot table's finds: the chat key (player, item, tier label) and the lowest tier told.
    // null: nobody else is told. (A mod's own open() does its own telling.)
    protected @Nullable String broadcastKey()
    {
        return null;
    }

    protected LootTier broadcastFrom()
    {
        return LootTier.EPIC;
    }

    // Opens one bag: its loot table if a datapack has one, otherwise the mod's open()
    private void openOne(ServerLevel level, Player player, ItemStack bag, int bagLevel)
    {
        ResourceKey<LootTable> key = lootTable(bag);
        if (key != null) {
            // The "gift" parameters: who's opening it and where; luck is the bag's level
            LootParams params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.THIS_ENTITY, player)
                    .withParameter(LootContextParams.ORIGIN, player.position())
                    .withLuck(bagLevel)
                    .create(LootContextParamSets.GIFT);
            List<TieredLoot.Reward> rewards = TieredLoot.fromTable(level, key, params);
            if (rewards != null) {
                TieredLoot.give(level, player, rewards, broadcastKey(), broadcastFrom());
                return;
            }
        }
        open(level, player, bag, bagLevel);
    }

    public int level(ItemStack bag)
    {
        return Math.max(1, bag.getOrDefault(levelComponent.get(), 1));
    }

    // A bag of this item at this level
    public ItemStack withLevel(int level)
    {
        ItemStack bag = new ItemStack(this);
        bag.set(levelComponent.get(), Math.max(1, level));
        return bag;
    }

    protected String levelKey()
    {
        return "mowlib.loot_bag.level";
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand)
    {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            int bagLevel = level(stack);
            ItemStack one = stack.copyWithCount(1);
            int count = player.isShiftKeyDown() ? stack.getCount() : 1;
            for (int i = 0; i < count && !stack.isEmpty(); i++) {
                stack.consume(1, player);
                openOne(server, player, one, bagLevel);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag)
    {
        super.appendHoverText(stack, context, display, builder, flag);
        builder.accept(Component.translatable(levelKey(), level(stack)).withStyle(ChatFormatting.GOLD));
        builder.accept(Component.translatable("mowlib.loot_bag.open").withStyle(ChatFormatting.GRAY));
    }
}
