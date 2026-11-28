package com.mowmaster.mowlib.dungeon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

import java.util.List;

// What a player who died in a dungeon had (every inventory slot, and their experience), handed back when they respawn
// outside (Dungeon: keep inventory): nothing is dropped in a dungeon that's about to be rebuilt. Kept on the player in an
// attachment the mod registers.
public record KeptInventory(List<ItemStack> items, int level, float progress, int total)
{
    public static final KeptInventory NONE = new KeptInventory(List.of(), 0, 0.0F, 0);

    public static final Codec<KeptInventory> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("items").forGetter(KeptInventory::items),
            Codec.INT.fieldOf("level").forGetter(KeptInventory::level),
            Codec.FLOAT.fieldOf("progress").forGetter(KeptInventory::progress),
            Codec.INT.fieldOf("total").forGetter(KeptInventory::total)
    ).apply(instance, KeptInventory::new));

    public boolean isEmpty()
    {
        return items.isEmpty() && level == 0 && total == 0;
    }
}
