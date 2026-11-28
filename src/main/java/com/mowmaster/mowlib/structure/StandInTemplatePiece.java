package com.mowmaster.mowlib.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.Collection;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

// A worldgen structure piece built from one template with its stand-in blocks swapped (StandInProcessor: which swap, and
// a variant), turned some way. Minecraft builds it a chunk at a time: the template's blocks in that chunk, its data
// markers emptied (handleDataMarker), and then whatever the subclass adds in postProcess (after super.postProcess), with
// helpers for shoring up the ground under it and filling the chests it left empty. Structure blocks aren't placed;
// blocks placed where water was aren't waterlogged (only what the template has); templates saved by 26.3 are read with
// 26.1.2's names there (TemplateScan.fixLegacy). Saved as the template's name, position, "rotation" and the variant (under
// the tag name the subclass gives), so every chunk builds the same piece.
// The subclass registers its StructurePieceType (its tag constructor as the factory) and passes its swap id.
public abstract class StandInTemplatePiece extends TemplateStructurePiece
{
    private final String variantTag;
    protected final String variant;

    protected StandInTemplatePiece(StructurePieceType type, StructureTemplateManager templates, Identifier template, BlockPos position, Rotation rotation,
                                   Identifier swaps, String variantTag, String variant)
    {
        super(type, 0, templates, template, template.toString(), settings(rotation, swaps, variant), position);
        this.variantTag = variantTag;
        this.variant = variant;
    }

    protected StandInTemplatePiece(StructurePieceType type, StructurePieceSerializationContext context, CompoundTag tag, Identifier swaps, String variantTag)
    {
        super(type, tag, context.structureTemplateManager(), template -> settings(rotation(tag), swaps, tag.getStringOr(variantTag, "")));
        this.variantTag = variantTag;
        this.variant = tag.getStringOr(variantTag, "");
        TemplateScan.fixLegacy(makeTemplateLocation(), template);
    }

    // Turned; structure blocks left out; stand-ins swapped; no waterlogging but the template's own
    public static StructurePlaceSettings settings(Rotation rotation, Identifier swaps, String variant)
    {
        return new StructurePlaceSettings().setRotation(rotation).setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING)
                .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK).addProcessor(StandIns.processor(swaps, variant));
    }

    public static Rotation rotation(CompoundTag tag)
    {
        String name = tag.getStringOr("rotation", "");
        for (Rotation rotation : Rotation.values()) if (rotation.name().equals(name)) return rotation;
        return Rotation.NONE;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag)
    {
        super.addAdditionalSaveData(context, tag);
        tag.putString("rotation", placeSettings.getRotation().name());
        tag.putString(variantTag, variant);
    }

    // Data markers only tell the code where things are (TemplateScan); where one stood is emptied
    @Override
    protected void handleDataMarker(String marker, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox chunkBox)
    {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Build.FLAGS);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox,
                            ChunkPos chunkPos, BlockPos pivot)
    {
        TemplateScan.fixLegacy(makeTemplateLocation(), template);
        super.postProcess(level, structures, generator, random, chunkBox, chunkPos, pivot);
    }

    public StructureTemplate template()
    {
        return template;
    }

    // A position in the template, in the world
    public BlockPos world(BlockPos local)
    {
        return StructureTemplate.calculateRelativePosition(placeSettings, local).offset(templatePosition);
    }

    // Under the template's ground layer (ground: its blocks there, in its own coordinates), wherever the ground dips,
    // walls down to the ground (up to depth blocks), so nothing hangs over a hollow; never into the template's own blocks
    // (filled, its own coordinates) and only in this chunk
    protected void shoreUp(WorldGenLevel level, Collection<BlockPos> ground, Set<BlockPos> filled, BoundingBox chunkBox, int depth, Supplier<BlockState> wall)
    {
        for (BlockPos local : ground) {
            BlockPos top = world(local);
            if (top.getX() < chunkBox.minX() || top.getX() > chunkBox.maxX() || top.getZ() < chunkBox.minZ() || top.getZ() > chunkBox.maxZ()) continue;
            for (int down = 1; down <= depth; down++) {
                if (filled.contains(local.below(down))) break;
                BlockPos below = top.below(down);
                if (!chunkBox.isInside(below)) break;
                BlockState there = level.getBlockState(below);
                if (!there.canBeReplaced() && there.getFluidState().isEmpty()) break;
                level.setBlock(below, wall.get(), Build.FLAGS);
            }
        }
    }

    // The chests and barrels at these template positions (in this chunk) that the template left empty (no items, no
    // loot table), handed to fill
    protected void fillEmptyContainers(WorldGenLevel level, Collection<BlockPos> containers, BoundingBox chunkBox, RandomSource random,
                                       BiConsumer<RandomizableContainerBlockEntity, RandomSource> fill)
    {
        for (BlockPos local : containers) {
            BlockPos pos = world(local);
            if (!chunkBox.isInside(pos)) continue;
            BlockEntity entity = level.getBlockEntity(pos);
            if (!(entity instanceof ChestBlockEntity) && !(entity instanceof BarrelBlockEntity)) continue;
            RandomizableContainerBlockEntity container = (RandomizableContainerBlockEntity) entity;
            if (container.getLootTable() == null && container.isEmpty()) fill.accept(container, random);
        }
    }
}
