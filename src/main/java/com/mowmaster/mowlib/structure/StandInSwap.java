package com.mowmaster.mowlib.structure;

import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.jspecify.annotations.Nullable;

// What a StandInProcessor does to each block of a template: returns the block to place instead (current itself to
// leave it as built, null to leave it out). settings.getRandom(current.pos()) gives a random seeded by position, so a
// choice doesn't change with the chunk being built. Made for one variant by the factory given to StandIns.register.
@FunctionalInterface
public interface StandInSwap
{
    @Nullable StructureBlockInfo swap(LevelReader level, StructureBlockInfo current, StructurePlaceSettings settings);
}
