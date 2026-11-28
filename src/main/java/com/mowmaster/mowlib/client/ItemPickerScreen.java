package com.mowmaster.mowlib.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mowmaster.mowlib.MowLibReferences;
import com.mowmaster.mowlib.picker.ItemPicker;
import com.mowmaster.mowlib.picker.PickerGroup;
import com.mowmaster.mowlib.util.SafeConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

// The radial menu of a picker group (picker/PickerGroup): every item the blank can become (the Blank Filter's filters,
// the Blank Work Card's work cards, another mod's group), each on a small label (the reading HUD's sprite), centred on
// the screen. Up to MowLibClientConfig.PICKER_RING_MAX of them (8 by default) go in a ring; more go in a grid 9 across.
// The hovered item's name is on a piece of paper under them. Clicking one swaps one blank in `hand` for it
// (ItemPicker.Pick, checked by the server) and closes the menu; Escape closes it.
// Opened with open(group, hand): by the activation key (MowLibClient), ItemPicker.openOnClient or ItemPicker.open.
// The layout and drawing are static (layout, drawTile, drawName) so a guide (guide/client/GuideScreen) draws the very
// same menu.
// 26.x screens draw by "extracting" what to draw each frame (extractRenderState, given a GuiGraphicsExtractor) and get
// clicks as a MouseButtonEvent (its x(), y() and button()).
public class ItemPickerScreen extends Screen
{
    // GUI sprites (textures/gui/sprites), nine-sliced by their .png.mcmeta, shared with the reading HUD
    private static final Identifier PAPER = MowLibReferences.id("reading_paper");
    private static final Identifier LABEL = MowLibReferences.id("reading_label");
    // The reading HUD's dark brown ink (0xAARRGGBB)
    private static final int INK = 0xFF3B2A1A;
    // An item's tile, and the bigger one under the mouse
    private static final int TILE = 22;
    private static final int TILE_HOVERED = 26;
    // Space between tiles, in the ring and the grid
    private static final int GAP = 6;
    private static final int GRID_COLUMNS = 9;
    private static final int PAPER_PADDING = 8;
    // Between the tiles and the name paper under them
    private static final int TEXT_GAP = 8;

    private final PickerGroup group;
    private final InteractionHand hand;
    private final List<Item> choices;
    // Where the tiles go; worked out in init (which also runs when the window is resized, since the screen's width and
    // height change)
    private Layout layout = new Layout(new int[0], new int[0], 0);
    // The tile under the mouse when last drawn, or -1
    private int hovered = -1;

    public ItemPickerScreen(PickerGroup group, InteractionHand hand)
    {
        super(group.title());
        this.group = group;
        this.hand = hand;
        this.choices = group.choices();
    }

    // Opens the menu (client). Since 26.2 screens are set on the Gui (Minecraft#gui), not on Minecraft itself.
    public static void open(PickerGroup group, InteractionHand hand)
    {
        Minecraft.getInstance().gui.setScreen(new ItemPickerScreen(group, hand));
    }

    // ---- Layout (shared with guides) ----

    // Each tile's centre, and the bottom edge of all the tiles
    public record Layout(int[] x, int[] y, int bottom) {}

    // count tiles round (centerX, centerY): a ring up to MowLibClientConfig.PICKER_RING_MAX of them, a grid beyond
    // (SafeConfig: the default if the client config hasn't loaded yet)
    public static Layout layout(int count, int centerX, int centerY)
    {
        return count <= SafeConfig.get(MowLibClientConfig.PICKER_RING_MAX) ? ring(count, centerX, centerY) : grid(count, centerX, centerY);
    }

    // Evenly round a ring, the first at the top, going clockwise. The ring is big enough that the tiles don't overlap
    // (its length is 2 x pi x radius).
    private static Layout ring(int count, int centerX, int centerY)
    {
        int[] x = new int[count], y = new int[count];
        int radius = Math.max(40, (int) Math.ceil(count * (TILE + GAP) / (2 * Math.PI)));
        for (int index = 0; index < count; index++)
        {
            double angle = -Math.PI / 2 + 2 * Math.PI * index / count;
            x[index] = centerX + (int) Math.round(Math.cos(angle) * radius);
            y[index] = centerY + (int) Math.round(Math.sin(angle) * radius);
        }
        return new Layout(x, y, centerY + radius + TILE / 2);
    }

    // Rows of 9 (fewer if there are fewer items), the whole grid centred. The last row starts at the left.
    private static Layout grid(int count, int centerX, int centerY)
    {
        int[] x = new int[count], y = new int[count];
        int step = TILE + GAP;
        int columns = Math.min(GRID_COLUMNS, count);
        int rows = (count + GRID_COLUMNS - 1) / GRID_COLUMNS;
        int left = centerX - (columns * step - GAP) / 2;
        int top = centerY - (rows * step - GAP) / 2;
        for (int index = 0; index < count; index++)
        {
            x[index] = left + (index % GRID_COLUMNS) * step + TILE / 2;
            y[index] = top + (index / GRID_COLUMNS) * step + TILE / 2;
        }
        return new Layout(x, y, top + rows * step - GAP);
    }

    @Override
    protected void init()
    {
        super.init();
        layout = layout(choices.size(), width / 2, height / 2);
    }

    // The item under the point, or -1
    private int tileAt(double x, double y)
    {
        for (int index = 0; index < layout.x().length; index++)
        {
            if (Math.abs(x - layout.x()[index]) <= TILE / 2.0 && Math.abs(y - layout.y()[index]) <= TILE / 2.0) return index;
        }
        return -1;
    }

    // ---- Drawing (shared with guides) ----

    // An item on its label, centred on (x, y); bigger while hovered
    public static void drawTile(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, boolean big)
    {
        int size = big ? TILE_HOVERED : TILE;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LABEL, x - size / 2, y - size / 2, size, size);
        // Items are drawn 16 x 16 from their top-left corner
        graphics.item(stack, x - 8, y - 8);
    }

    // Text on a piece of paper, centred on centerX, its top at `top`
    public static void drawName(GuiGraphicsExtractor graphics, Font font, String text, int centerX, int top)
    {
        int paperWidth = Math.max(64, font.width(text) + 2 * PAPER_PADDING);
        int paperHeight = 9 + 2 * PAPER_PADDING;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PAPER, centerX - paperWidth / 2, top, paperWidth, paperHeight);
        // false: no drop shadow (ink doesn't have one)
        graphics.text(font, text, centerX - font.width(text) / 2, top + PAPER_PADDING, INK, false);
    }

    // Where drawName's paper goes under a layout
    public static int nameTop(Layout layout)
    {
        return layout.bottom() + TEXT_GAP;
    }

    // ---- Drawing (every frame) ----

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick)
    {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        hovered = tileAt(mouseX, mouseY);
        for (int index = 0; index < layout.x().length; index++)
        {
            drawTile(graphics, new ItemStack(choices.get(index)), layout.x()[index], layout.y()[index], index == hovered);
        }
        // Under the tiles, on paper: the hovered item's name, or what to do (the group's title). Under them, so a long
        // name never runs across the tiles.
        String text = hovered >= 0 ? new ItemStack(choices.get(hovered)).getHoverName().getString() : title.getString();
        drawName(graphics, font, text, width / 2, nameTop(layout));
    }

    // ---- Clicking ----

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick)
    {
        // Since 26.3 mouse buttons use SDL's numbers (left is 1, where it used to be 0), so compare with the
        // InputConstants constant rather than a raw number. That raw 0 is why clicking did nothing before.
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT)
        {
            int index = tileAt(event.x(), event.y());
            // The tile last drawn as hovered, if the click's position didn't land on one
            if (index < 0) index = hovered;
            if (index >= 0)
            {
                Identifier id = BuiltInRegistries.ITEM.getKey(choices.get(index));
                ClientPacketDistributor.sendToServer(new ItemPicker.Pick(group.id(), hand == InteractionHand.OFF_HAND, id));
                onClose();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
