package com.mowmaster.mowlib.loot;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

// How rare a find is, for tiered loot (TieredLoot): each with a colour and a label ("[Rare]", mowlib.loot.tier.<name>)
public enum LootTier
{
    COMMON(ChatFormatting.WHITE), UNCOMMON(ChatFormatting.GREEN), RARE(ChatFormatting.AQUA), EPIC(ChatFormatting.LIGHT_PURPLE), LEGENDARY(ChatFormatting.GOLD);

    public final ChatFormatting color;

    LootTier(ChatFormatting color)
    {
        this.color = color;
    }

    public Component label()
    {
        return Component.translatable("mowlib.loot.tier." + name().toLowerCase(java.util.Locale.ROOT)).withStyle(color);
    }

    public boolean atLeast(LootTier tier)
    {
        return ordinal() >= tier.ordinal();
    }

    // A datapack table's items: how rare they read, from their own rarity
    public static LootTier of(ItemStack stack)
    {
        Rarity rarity = stack.getRarity();
        if (rarity == Rarity.EPIC) return EPIC;
        if (rarity == Rarity.RARE) return RARE;
        if (rarity == Rarity.UNCOMMON) return UNCOMMON;
        return COMMON;
    }
}
