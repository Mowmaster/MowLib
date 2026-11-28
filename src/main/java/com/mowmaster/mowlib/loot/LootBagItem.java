package com.mowmaster.mowlib.loot;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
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

import java.util.function.Consumer;
import java.util.function.Supplier;

// A loot bag carrying a level (in a data component the mod registers, an Integer: bags of different levels don't
// stack): right-click to open one, sneak and right-click to open the whole stack. open rolls and gives what's inside
// (TieredLoot does the rolling and the telling). Its tooltip shows the level (levelKey: mowlib.loot_bag.level, "Level
// %s", unless overridden) and how to open it.
public abstract class LootBagItem extends Item
{
    private final Supplier<DataComponentType<Integer>> levelComponent;

    protected LootBagItem(Properties properties, Supplier<DataComponentType<Integer>> levelComponent)
    {
        super(properties);
        this.levelComponent = levelComponent;
    }

    // Opens one bag of this level for the player
    protected abstract void open(ServerLevel level, Player player, ItemStack bag, int bagLevel);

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
                open(server, player, one, bagLevel);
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
