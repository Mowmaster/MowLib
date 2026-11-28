package com.mowmaster.mowlib.display;

import net.minecraft.world.level.block.state.BlockState;

// An entity drawn as a block (a floating block, a block brought to life): client/CarriedBlockRenderer draws whatever this gives
public interface CarriesBlock
{
    BlockState carriedBlock();
}
