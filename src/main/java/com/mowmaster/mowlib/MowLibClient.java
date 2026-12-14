package com.mowmaster.mowlib;

import com.mowmaster.mowlib.client.ClientActivations;
import com.mowmaster.mowlib.client.ItemPickerScreen;
import com.mowmaster.mowlib.picker.ItemPicker;
import com.mowmaster.mowlib.picker.PickerGroup;
import com.mowmaster.mowlib.client.MowLibClientConfig;
import com.mowmaster.mowlib.registry.MowLibItems;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import com.mowmaster.mowlib.client.CBBlockEntityTintSource;
import com.mowmaster.mowlib.tint.IColorableBlock;
import com.mowmaster.mowlib.client.ClientColorPaletteTooltip;
import com.mowmaster.mowlib.client.ClientPagedContentsTooltip;
import com.mowmaster.mowlib.client.MowLibKeyMappings;
import com.mowmaster.mowlib.client.FilterBlacklistProperty;
import com.mowmaster.mowlib.client.FilterListTint;
import com.mowmaster.mowlib.client.PagedFullnessProperty;
import com.mowmaster.mowlib.client.SelectedDyeTint;
import com.mowmaster.mowlib.palette.ColorPaletteTooltip;
import com.mowmaster.mowlib.paging.PagedContentsTooltip;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;


import java.util.ArrayList;
import java.util.List;

// Client-only setup. This class never loads on a dedicated server.
@Mod(value = MowLibReferences.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = MowLibReferences.MODID, value = Dist.CLIENT)
public class MowLibClient
{
    // This player's screen settings (where the reading HUD's panels go), and the in-game config screen for them
    // (Mods > MowLib > Config). FML hands a @Mod class's constructor its ModContainer.
    public MowLibClient(ModContainer container)
    {
        container.registerConfig(ModConfig.Type.CLIENT, MowLibClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        // Picker groups' radial menus (picker/ItemPicker): how the client opens one, and the activation key opening it
        // while holding a group's blank (the Blank Filter, the Blank Work Card, other mods' blanks). A predicate
        // (stack -> ...), so groups are only looked up when the key is pressed, after every mod has registered its own.
        ItemPicker.setClientOpener(ItemPickerScreen::open);
        ClientActivations.register(stack -> ItemPicker.forBase(stack).map(PickerGroup::activationKey).orElse(false),
                (stack, hand) -> ItemPicker.forBase(stack).ifPresent(group -> ItemPickerScreen.open(group, hand)));
    }

    // Every colourable block from every mod gets one tint source per tint region (region N = model tintindex N).
    // Mods using MowLib must not register their own tint sources for IColorableBlocks.
    @SubscribeEvent
    public static void registerTintSources(RegisterColorHandlersEvent.BlockTintSources event)
    {
        for (Block block : BuiltInRegistries.BLOCK)
        {
            if (block instanceof IColorableBlock colorable)
            {
                List<BlockTintSource> sources = new ArrayList<>();
                for (int region = 0; region < colorable.getTintRegionCount(); region++)
                {
                    sources.add(new CBBlockEntityTintSource(region));
                }
                event.register(sources, block);
            }
        }
    }

    // MowLib's keys (Options > Controls > Key Binds > MowLib): the page keys and the action keys. A custom category must
    // be registered as well.
    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event)
    {
        event.registerCategory(MowLibKeyMappings.CATEGORY);
        event.register(MowLibKeyMappings.PAGE_NEXT);
        event.register(MowLibKeyMappings.PAGE_PREVIOUS);
        event.register(MowLibKeyMappings.ACTIVATE);
        event.register(MowLibKeyMappings.PLACE);
        event.register(MowLibKeyMappings.PICKUP);
        event.register(MowLibKeyMappings.READING_COMPACT);
    }

    // Every mod's paged storage items get the page grid tooltip; the Color Palette shows all its dyes
    @SubscribeEvent
    public static void registerTooltips(RegisterClientTooltipComponentFactoriesEvent event)
    {
        event.register(PagedContentsTooltip.class, ClientPagedContentsTooltip::new);
        event.register(ColorPaletteTooltip.class, ClientColorPaletteTooltip::new);
    }

    // Item model tints: "mowlib:selected_dye" (the Color Palette, or any IDyeSource, in its selected colour) and
    // "mowlib:filter_list" (a filter's frame, black while its current mode is a blacklist / disabled)
    @SubscribeEvent
    public static void registerItemTintSources(RegisterColorHandlersEvent.ItemTintSources event)
    {
        event.register(MowLibReferences.id("selected_dye"), SelectedDyeTint.MAP_CODEC);
        event.register(MowLibReferences.id("filter_list"), FilterListTint.MAP_CODEC);
    }

    // Range properties (minecraft:range_dispatch): "mowlib:paged_fullness" for item models that fill up, and
    // "mowlib:filter_blacklist" (1 while a filter's current mode is a blacklist / disabled)
    @SubscribeEvent
    public static void registerRangeProperties(RegisterRangeSelectItemModelPropertyEvent event)
    {
        event.register(MowLibReferences.id("paged_fullness"), PagedFullnessProperty.MAP_CODEC);
        event.register(MowLibReferences.id("filter_blacklist"), FilterBlacklistProperty.MAP_CODEC);
    }
}
