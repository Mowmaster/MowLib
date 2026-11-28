package com.mowmaster.mowlib.loot;

import com.mowmaster.mowlib.storage.StorageInteractions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// Loot rolled by rarity (loot bags, vaults, boss chests...): each roll first picks how rare (LootTier, by weight; the
// rarer tiers weigh more at higher levels: Weights) and then the mod picks something of that tier. With the defaults, at
// level 1 a roll is Epic about 3% of the time, at level 10 about 5%, at 50 about 9%.
//   rolls        how many rolls: a base, one more every so many levels, at most a cap
//   rollTier     one roll's tier
//   fromTable    a datapack's loot table instead (null if it has none: use the built-in rolls), each item's tier from its
//                rarity (LootTier.of)
//   give         hands the finds to the player (dropped at their feet when their inventory is full), tells them each
//                one ("[Rare] 2x Diamond"), tells everyone about the rare ones (broadcast key: player, item, tier label)
//                and plays a sound for the best
public final class TieredLoot
{
    public record Reward(LootTier tier, ItemStack stack) {}

    // A tier's weight for one roll at a level
    @FunctionalInterface
    public interface Weights
    {
        float weight(LootTier tier, int level);

        Weights DEFAULT = (tier, level) -> switch (tier) {
            case COMMON -> 60.0F;
            case UNCOMMON -> 26.0F + 0.5F * level;
            case RARE -> 9.0F + 0.6F * level;
            case EPIC -> 3.0F + 0.3F * level;
            case LEGENDARY -> 0.6F + 0.08F * level;
        };
    }

    private TieredLoot() {}

    public static int rolls(int level, int base, int levelsPerRoll, int max)
    {
        return Math.min(max, base + level / Math.max(1, levelsPerRoll));
    }

    public static LootTier rollTier(RandomSource random, int level)
    {
        return rollTier(random, level, Weights.DEFAULT);
    }

    public static LootTier rollTier(RandomSource random, int level, Weights weights)
    {
        float total = 0;
        for (LootTier tier : LootTier.values()) total += weights.weight(tier, level);
        float roll = random.nextFloat() * total;
        for (LootTier tier : LootTier.values()) {
            roll -= weights.weight(tier, level);
            if (roll < 0) return tier;
        }
        return LootTier.COMMON;
    }

    // A datapack's table, rolled; null when there's none
    public static @Nullable List<Reward> fromTable(ServerLevel level, ResourceKey<LootTable> key, LootParams params)
    {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        if (table == LootTable.EMPTY) return null;
        List<Reward> rewards = new ArrayList<>();
        for (ItemStack stack : table.getRandomItems(params)) if (!stack.isEmpty()) rewards.add(new Reward(LootTier.of(stack), stack));
        return rewards;
    }

    // Gives the finds (see above); broadcastKey null: nobody else is told. Returns the best tier found.
    public static LootTier give(ServerLevel level, Player player, List<Reward> rewards, @Nullable String broadcastKey, LootTier broadcastFrom)
    {
        LootTier best = LootTier.COMMON;
        for (Reward reward : rewards) {
            if (reward.stack().isEmpty()) continue;
            if (reward.tier().ordinal() > best.ordinal()) best = reward.tier();
            player.sendSystemMessage(Component.translatable("mowlib.loot.found", reward.tier().label(),
                    reward.stack().getCount(), reward.stack().getHoverName().copy().withStyle(reward.tier().color)));
            StorageInteractions.giveToPlayer(player, reward.stack().copy());
        }
        if (broadcastKey != null) announce(level, player, rewards, broadcastKey, broadcastFrom);
        level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (best.atLeast(LootTier.EPIC)) {
            level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
        } else if (best == LootTier.RARE) {
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.2F);
        }
        return best;
    }

    // Tells everyone about the finds of tier from or better (key: player, item, tier label)
    public static void announce(ServerLevel level, Player player, List<Reward> rewards, String key, LootTier from)
    {
        for (Reward reward : rewards) {
            if (reward.stack().isEmpty() || !reward.tier().atLeast(from)) continue;
            level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable(key, player.getDisplayName(),
                    reward.stack().getHoverName().copy().withStyle(reward.tier().color), reward.tier().label()), false);
        }
    }

    // min to max of an item (at most a stack)
    public static ItemStack stack(ItemLike item, int min, int max, RandomSource random)
    {
        Item asItem = item.asItem();
        return new ItemStack(asItem, Math.min(asItem.getDefaultMaxStackSize(), min + random.nextInt(Math.max(1, max - min + 1))));
    }
}
