package com.mowmaster.mowlib.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.mowlib.MowLibReferences;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jspecify.annotations.Nullable;

// A structure processor swapping a template's stand-in blocks for others: which swap (a StandInSwap registered with
// StandIns, by id) and for which variant. Lets one set of templates be built in many looks (an element's blocks, a
// biome's, a theme's) without a processor class per mod. Registered as mowlib:stand_in, so it also works from a
// datapack's processor list:
//   {"processor_type": "mowlib:stand_in", "swaps": "mymod:ruins", "variant": "desert"}
// In code: settings.addProcessor(StandIns.processor(id, variant)).
// Stonecutter: 26.3's processors give their codec (registered as is); 26.1.2 registers a StructureProcessorType wrapping
// it. Both are handled here; callers don't need version comments.
@EventBusSubscriber(modid = MowLibReferences.MODID)
//? if >=26.3 {
public class StandInProcessor implements StructureProcessor
//?} else {
/*public class StandInProcessor extends StructureProcessor
*///?}
{
    public static final Identifier ID = Identifier.fromNamespaceAndPath(MowLibReferences.MODID, "stand_in");
    public static final MapCodec<StandInProcessor> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Identifier.CODEC.fieldOf("swaps").forGetter(StandInProcessor::swaps),
            Codec.STRING.optionalFieldOf("variant", "").forGetter(StandInProcessor::variant)
    ).apply(instance, StandInProcessor::new));

    //? if <26.3 {
    /*private static final net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType<StandInProcessor> TYPE = () -> CODEC;
    *///?}

    private final Identifier swaps;
    private final String variant;

    public StandInProcessor(Identifier swaps, String variant)
    {
        this.swaps = swaps;
        this.variant = variant;
    }

    public Identifier swaps()
    {
        return swaps;
    }

    public String variant()
    {
        return variant;
    }

    @Override
    public @Nullable StructureBlockInfo process(LevelReader level, BlockPos offset, BlockPos pivot, StructureBlockInfo original, StructureBlockInfo current,
                                                StructurePlaceSettings settings, @Nullable StructureTemplate template)
    {
        StandInSwap swap = StandIns.get(swaps, variant);
        return swap == null ? current : swap.swap(level, current, settings);
    }

    @SubscribeEvent
    public static void register(RegisterEvent event)
    {
        //? if >=26.3 {
        event.register(Registries.STRUCTURE_PROCESSOR, ID, () -> CODEC);
        //?} else {
        /*event.register(Registries.STRUCTURE_PROCESSOR, ID, () -> TYPE);
        *///?}
    }

    //? if >=26.3 {
    @Override
    public MapCodec<StandInProcessor> codec()
    {
        return CODEC;
    }
    //?} else {
    /*@Override
    protected net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType<?> getType()
    {
        return TYPE;
    }
    *///?}
}
