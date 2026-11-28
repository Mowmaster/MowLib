package com.mowmaster.mowlib.structure;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

// Building from structure templates in a live level (a dungeon's rooms and corridors, built when a run starts, not by
// worldgen): rooms placed turned any way with a point of theirs (a data marker: TemplateScan) put where wanted, corridor
// templates tiled end to end between two rooms, and doorways cut through the rooms' walls where corridors meet. A
// template's outer layer counts as its walls, floor and ceiling (Placed.inside is the rest).
//   pick       a template by id, with numbered variants (<name>_2, <name>_3...) chosen at random; the first id that has
//              any is used (e.g. a theme's own, then a shared one)
//   place      places one; returns where it went (Placed: its box, its markers and blocks in the world)
//   connect    the corridor from one placed template's wall to another's, along the line through a point of the first,
//              and a doorway through each wall (from the outer face in until the inside is reached, at most a depth);
//              the insides it makes are added to a list (for keeping walls unbreakable, clearing later...)
//   clear      empties what was built (a list of insides, their walls with them) and the entities left in it
// Blocks are set with Build.FLAGS. The processors given are added after the structure-block filter (e.g. a
// StandInProcessor).
public final class LiveTemplates
{
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final int MAX_DOOR_DEPTH = 4;

    private LiveTemplates() {}

    // A template placed: which, how, where (its box: all of it), and what's in it
    public record Placed(Identifier id, StructureTemplate template, StructurePlaceSettings settings, BlockPos position, BoundingBox box, TemplateScan scan)
    {
        public BlockPos world(BlockPos local)
        {
            return StructureTemplate.calculateRelativePosition(settings, local).offset(position);
        }

        // A marker's position in the world, or the middle of its floor if it hasn't that marker
        public BlockPos marker(String name)
        {
            BlockPos local = scan.marker(name);
            return world(local == null ? middle(scan) : local);
        }

        public boolean has(String marker)
        {
            return scan.marker(marker) != null;
        }

        public List<BlockPos> blocks(Block block)
        {
            List<BlockPos> found = new ArrayList<>();
            for (BlockPos local : TemplateScan.blocks(template, block)) found.add(world(local));
            return found;
        }

        // Inside its outer layer
        public BoundingBox inside()
        {
            return new BoundingBox(box.minX() + 1, box.minY() + 1, box.minZ() + 1, box.maxX() - 1, box.maxY() - 1, box.maxZ() - 1);
        }
    }

    // A corridor template and the size of its inside (its outer layer is walls, floor and ceiling); its length is how far
    // apart copies are laid
    public record Corridor(Identifier id, StructureTemplate template, int width, int height, int length)
    {
        public static Corridor of(StructureTemplateManager templates, Identifier id)
        {
            StructureTemplate template = templates.getOrCreate(id);
            TemplateScan scan = TemplateScan.of(id, template);
            return new Corridor(id, template, Math.max(1, scan.size().getX() - 2), Math.max(1, scan.size().getY() - 2), Math.max(1, scan.size().getZ()));
        }

        public int outerWidth()
        {
            return width + 2;
        }

        public int outerHeight()
        {
            return height + 2;
        }
    }

    // The middle of a template, standing on its bottom layer
    public static BlockPos middle(TemplateScan scan)
    {
        return new BlockPos(scan.size().getX() / 2, 1, scan.size().getZ() / 2);
    }

    // An anchor: a template's marker, or the middle of its floor
    public static Function<TemplateScan, BlockPos> at(String marker)
    {
        return scan -> {
            BlockPos local = scan.marker(marker);
            return local == null ? middle(scan) : local;
        };
    }

    // A template from the first of these ids that has any (each with its numbered variants), at random; null, with an
    // error, if none has
    public static @Nullable Identifier pick(StructureTemplateManager templates, RandomSource random, Identifier... firstChoices)
    {
        for (Identifier first : firstChoices) {
            List<Identifier> choices = TemplateScan.variants(templates, first);
            if (!choices.isEmpty()) return choices.get(random.nextInt(choices.size()));
        }
        if (firstChoices.length > 0) {
            Identifier last = firstChoices[firstChoices.length - 1];
            LOGGER.error("No template {} (data/{}/structure/{}.nbt): that part is left out", last, last.getNamespace(), last.getPath());
        }
        return null;
    }

    public static @Nullable Placed place(ServerLevel level, StructureTemplateManager templates, @Nullable Identifier id, Rotation rotation,
                                         Function<TemplateScan, BlockPos> anchor, BlockPos at, RandomSource random, StructureProcessor... processors)
    {
        return id == null ? null : place(level, id, templates.getOrCreate(id), rotation, anchor, at, null, random, processors);
    }

    // Places a template turned by rotation, its point anchor (its own coordinates, from its scan) at at; only what falls
    // in clip, if there is one
    public static Placed place(ServerLevel level, Identifier id, StructureTemplate template, Rotation rotation, Function<TemplateScan, BlockPos> anchor,
                               BlockPos at, @Nullable BoundingBox clip, RandomSource random, StructureProcessor... processors)
    {
        TemplateScan scan = TemplateScan.of(id, template);
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation).setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING)
                .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
        for (StructureProcessor processor : processors) settings.addProcessor(processor);
        if (clip != null) settings.setBoundingBox(clip);
        BlockPos position = at.subtract(StructureTemplate.calculateRelativePosition(settings, anchor.apply(scan)));
        template.placeInWorld(level, position, position, settings, random, Build.FLAGS);
        return new Placed(id, template, settings, position, template.getBoundingBox(settings, position), scan);
    }

    // The corridor from a's wall to b's (corridor null: just the doorways), on the line through aCentre, heading for
    // bCentre, and a doorway through each wall; the insides made are added to interiors; returns the doorways (a's, b's)
    public static BoundingBox[] connect(ServerLevel level, @Nullable Corridor corridor, Placed a, BlockPos aCentre, Placed b, BlockPos bCentre,
                                        int doorWidth, int doorHeight, List<BoundingBox> interiors, RandomSource random, StructureProcessor... processors)
    {
        Direction way = aCentre.getX() != bCentre.getX() && aCentre.getZ() == bCentre.getZ()
                ? (bCentre.getX() > aCentre.getX() ? Direction.EAST : Direction.WEST)
                : (bCentre.getZ() > aCentre.getZ() ? Direction.SOUTH : Direction.NORTH);
        Direction.Axis axis = way.getAxis();
        int aFace = Build.face(a.box(), way), bFace = Build.face(b.box(), way.getOpposite());
        int length = Math.abs(bFace - aFace) - 1;
        if (corridor != null && length > 0) {
            BlockPos start = Build.with(aCentre, axis, aFace).relative(way);
            Direction across = way.getClockWise();
            int reach = corridor.outerWidth() + corridor.outerHeight();
            BoundingBox clip = BoundingBox.fromCorners(start.relative(across, -reach).below(reach), start.relative(way, length - 1).relative(across, reach).above(reach));
            Rotation rotation = Build.rotation(way);
            for (int along = 0; along < length; along += corridor.length()) {
                place(level, corridor.id(), corridor.template(), rotation, scan -> new BlockPos(scan.size().getX() / 2, 1, 0), start.relative(way, along), clip,
                        random, processors);
            }
            int half = corridor.width() / 2;
            interiors.add(BoundingBox.fromCorners(start.relative(across, -half),
                    start.relative(way, length - 1).relative(across, corridor.width() - 1 - half).above(corridor.height() - 1)));
        }
        BoundingBox aDoor = doorway(level, a.box(), aCentre, way, doorWidth, doorHeight, MAX_DOOR_DEPTH);
        BoundingBox bDoor = doorway(level, b.box(), Build.with(aCentre, axis, bFace), way.getOpposite(), doorWidth, doorHeight, MAX_DOOR_DEPTH);
        interiors.add(aDoor);
        interiors.add(bDoor);
        return new BoundingBox[] {aDoor, bDoor};
    }

    // Cuts a doorway (width across, height up from the floor at line's height) through a box's wall facing way, on the
    // line through line: from the outer face in, until it reaches the inside (air; at most maxDepth deep); returns it
    public static BoundingBox doorway(ServerLevel level, BoundingBox box, BlockPos line, Direction way, int width, int height, int maxDepth)
    {
        Direction.Axis axis = way.getAxis();
        Direction across = way.getClockWise();
        int half = width / 2;
        BlockPos outer = Build.with(line, axis, Build.face(box, way));
        BlockPos layer = outer;
        int depth = 0;
        while (depth < maxDepth) {
            if (depth > 0 && level.getBlockState(layer).isAir()) break;
            for (int side = -half; side <= width - 1 - half; side++) {
                for (int up = 0; up < height; up++) {
                    BlockPos pos = layer.relative(across, side).above(up);
                    if (!level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Build.FLAGS);
                }
            }
            depth++;
            layer = layer.relative(way.getOpposite());
        }
        BlockPos inner = outer.relative(way.getOpposite(), depth - 1);
        return BoundingBox.fromCorners(outer.relative(across, -half), inner.relative(across, width - 1 - half).above(height - 1));
    }

    // Everything built round these insides (with their walls, and margin more), or null if there are none
    public static @Nullable AABB around(List<BoundingBox> interiors, int margin)
    {
        BoundingBox all = null;
        for (BoundingBox box : interiors) all = all == null ? box : BoundingBox.encapsulatingBoxes(List.of(all, box)).orElse(all);
        return all == null ? null : AABB.of(all.inflatedBy(margin));
    }

    // Empties what was built round these insides (the insides and their walls) and the entities (not players) left in it
    public static void clear(ServerLevel level, List<BoundingBox> interiors)
    {
        AABB built = around(interiors, 2);
        if (built != null) for (Entity entity : level.getEntitiesOfClass(Entity.class, built, entity -> !(entity instanceof Player))) entity.discard();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BoundingBox box : interiors) {
            BoundingBox shell = box.inflatedBy(1);
            for (BlockPos pos : BlockPos.betweenClosed(shell.minX(), shell.minY(), shell.minZ(), shell.maxX(), shell.maxY(), shell.maxZ())) {
                if (!level.getBlockState(pos).isAir()) level.setBlock(pos, air, Build.FLAGS);
            }
        }
    }
}
