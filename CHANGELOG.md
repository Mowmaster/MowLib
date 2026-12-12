# MowLib changelog

What changed in each alpha, and what a mod using MowLib should check when it updates. Newest first.
"Check" lines are what can break or change behaviour in a mod; "New" lines are additions a mod may want to use.
Changes go under **Unreleased** as they're made; when `mod_version` is bumped, that section gets the version's name.

## Unreleased (after 0.0.7)

### Check
- **Fixed: scrolling (or page keys) over a paged item in the creative inventory didn't reach the server**, so a
  Color Palette painted with the dye selected before (the same for filters' selected list item, Tag Getters, paged
  storage items). Hovered slots are now sent as `network/SlotTarget` (the player's own items by inventory slot,
  anything else by menu slot). `SelectPagePayload` and `KeyPayloads.Activate` changed shape (the old constructors still
  work); network version 7, so client and server must both be on this MowLib.

## 0.0.7

### Check
- **Machines should ask about blocks with `IFilterHolder.machineFilterAllowsBlock(state)`** (or
  `ITransportFilter.allowsWorkingOn(filter, state)`) rather than `machineFilterAllows(new ItemStack(block))`: the new
  Exact Item Filter (Machines) checks the block's state, which the item can't carry. The old call still works and
  treats every state alike.
- **Loot bags read a datapack loot table first.** `LootBagItem` now looks for
  `data/<namespace>/loot_table/loot_bags/<bag item path>.json` (a "gift" table: `this_entity` is the player, luck is the
  bag's level) and only calls the mod's `open()` when there's none. MowLib ships no tables, so nothing changes unless a
  datapack adds one. Override `lootTable(bag)` for another table, or return `null` to never use one; `broadcastKey()` /
  `broadcastFrom()` say who hears about a table's rare finds.
- **`FaceItemRenderer.light` takes a `Level`** (`light(Level, BlockPos, Direction)`: pass `blockEntity.getLevel()`).
  The `BlockAndTintGetter` one is deprecated and still works. A call passing a `ClientLevel` variable now fits both
  and won't compile: cast it to `Level`.
- `guide/client/GuideFrame` has a new `panels` field (before `yaw`), so its constructor changed. Only code building
  `GuideFrame`s itself is affected; scenes, `GuideScene` and the builder are unchanged.
- **The place and pick-up keys are marked in-game only** (`KeyConflictContext.IN_GAME`; they never acted with a
  screen open). In Controls they no longer show as clashing with screen-only keys on the same key, such as the guide
  key, which also starts on G.

### New
- **Machine filters for items** (1.20's FilterItemMachine / FilterItemStackMachine): `mowlib:filter_item_machine` and
  `mowlib:filter_itemstack_machine` (NEUTRAL, for block breakers, harvesters...). For blocks in the world, the item one
  matches a listed block in any state; the exact one only in the exact state it was listed in with the pick-up key
  (stored as the list item's `minecraft:block_state`), so only fully grown crops, or clusters facing one way, are
  worked on. A block clicked onto it from an inventory matches in any state. New `ITransportFilter#allowsBlock`
  (default: the block as its item), `ITransportFilter.allowsWorkingOn`, `IFilterHolder#machineFilterAllowsBlock`,
  and `BaseFilterItem#blockEntryAt` (what the pick-up / place keys list). Both are in the Blank Filter's picker and
  have guide scenes.
- **Guide panels:** three new guide step types drawn flat over the view, for what happens in a screen: `crafting`
  (a crafting grid and its result), `picker` (a picker group's menu, the pointer picking one) and `slots` (a row of
  inventory slots, the item on the mouse moving and clicking). Slots are `guide/GuideSlot`s: an item, a list shown in
  turn, `"#tag"`, or `[]` for empty. Builder methods `crafting`, `picker`, `slots`. See `GUIDES.md`.
- **Guides for MowLib's items** (`guide/client/MowLibGuides`): the Color Picker (crafting, picking, Custom Dye), the
  Color Palette (crafting, adding dyes, choosing, painting), the Blank Filter and the Blank Work Card (the tool, the
  blank, the picker menu, turning back into a blank).
- **Guides for filters and the Tag Getter:** what each filter matches (one scene per filter), putting items on and
  taking them off a filter's list, listing blocks with the pick-up / place keys, modes and whitelist / blacklist; the
  Tag Getter reading item and block tags, choosing a tag, and use with the Tag Filters.
- `client/ItemPickerScreen.layout` / `drawTile` / `drawName`: the picker menu's layout and drawing, shared with guides.
- **Instanced dungeons** (`dungeon/`, from Dust): runs built in slots of one shared dimension (`DungeonGrid`), saved in
  a `DungeonData` subclass (`DungeonRun` subclasses with the mod's own codec), the rules in a `Dungeon` subclass
  registered with `Dungeons` (one event subscriber for all): return point and respawn, kept inventory inside,
  unbreakable walls, no explosions / griefing / portals, boss re-waking, empty runs closed. `ReturnPoint`,
  `KeptInventory` (the attachments stay the mod's).
- `client/OutlineRenderer`: the shared drawing step for block outlines (`LinkOutlines` and `TimedOutlines` both use
  it). A mod's own outline feature extracts `OutlineRenderer.Outline`s and calls `OutlineRenderer.submit` from
  `SubmitCustomGeometryEvent`; the 26.1.2 difference is handled inside.

## 0.0.6

### Check
- **MowLib builds for two Minecraft versions now: 26.3 and 26.1.2** (one set of sources, Stonecutter). Each is
  published under its own Maven name: `com.mowmaster.mowlib:mowlib-26.3` and `com.mowmaster.mowlib:mowlib-26.1.2`
  (was `com.mowmaster.mowlib:mowlib`). In each mod's `build.gradle`, ask for the one matching the mod's Minecraft
  version; the version range stays as it is:
  `jarJar(implementation(group: 'com.mowmaster.mowlib', name: "mowlib-${minecraft_version}")) { ... }`
  Then delete the old `~/.m2/repository/com/mowmaster/mowlib/mowlib/` folder, or the mod keeps building against
  the last MowLib published under the old name without any error.
- **On 26.1.2, a few things run older code** (same behaviour intended; check them in game if your mod uses them):
  link outlines (drawn with `ShapeRenderer`), Dual Handed recipe loading (`DataPackRegistryEvent.NewRegistry`),
  key place / pick-up swings (no swing animation before 26.3), `StorageInteractions.giveToPlayer`, the hotbar page
  message and the reading HUD's F1 hiding. MowLib's datagen exists only in the 26.3 build.
- **Fluid storages can have several tanks** (`TransportStorageHost#getTankCount`, default 1, so existing storages
  are unchanged). Code reading a fluid storage's `getResource(0)` only sees the first tank; use `size()` /
  `FluidTransportType.Storage#tank(i)` for all of them. Placing fluid in the world takes from the first tank whose
  fluid fits.
- **Item storages may hold more than a stack per slot** (`TransportStorageHost#getSlotLimit`, default a normal
  stack). Only storages that allow it save differently (`bulk_stacks` instead of `stacks`); loading reads either.

### New
- **Color Picker recipe** (`mowlib:color_picker`): any 3 dyes (`#c:dyes`) + a glass bottle, shapeless.
- **From Dust** (all additions; nothing existing changed):
  - **Guides** (`guide/`, `guide/client/`): animated scenes of a block or item in use, opened by holding the guide key
    (G, in screens) over an item. Scenes from JSON (`assets/<namespace>/guides/`) or code (`RegisterGuidesEvent`);
    `GuideAnimated` lets block entities play their moving parts, `GuideContext` tells a renderer it's in a guide.
    Format and API: `GUIDES.md`.
  - **Model slots** (`slots/`): clickable areas on a block's model (`ModelSlot`, `IModelSlots`), right-click puts the
    held item in, left-click takes one out (`ModelSlotInteractions`), hoppers and pipes reach them by role
    (`ModelSlotHandler`, an item capability).
  - `client/TimedOutlines`: outline any blocks in colours for a number of ticks, in named groups.
  - `structure/`: `TemplateScan` (a template's markers, filled / empty positions, variants; reads 26.3 templates on
    26.1.2), `Build` (building in a turned frame), `StandInProcessor` (`mowlib:stand_in`, registered by MowLib) +
    `StandIns` + `StandInSwap` (stand-in block swaps), `StandInTemplatePiece` (worldgen piece from a template),
    `LiveTemplates` (place / pick / connect templates in a live level).
  - `block/Flammable`, `block/VerticalSlabBlock` (+ `models/block/template_vertical_slab.json`),
    `block/ITexturedChest` + `client/BlockTexturedChestRenderer`, `display/CarriesBlock` +
    `client/CarriedBlockRenderer`, `util/SafeConfig`.
  - `loot/` (`LootTier`, `TieredLoot`, `LootBagItem`), `spawner/` (`WaveSpawnerBlockEntity`, `WavePhase`),
    `vault/` (`KeyVaultBlockEntity`, `VaultPhase`).
- **Links** (`link/`): `ILinkable` + `LinkList` (links between block entities: direction, range, max links,
  toggle / flip, `removeLinksTo`), `LinkResult`, `LinkingToolItem` (base item for mods' linking tools:
  `mowlib:linked_pos`, `mowlib:link_sticky`). Client: `client/LinkBeams`, `client/LinkOutlines`,
  `client/BeamRenderer`; `blockentity/ClientLoadedBlockEntities`.
- **GUI helpers:** `client/PaperGui` (the paper look: sprite, ink, slot frames, ghost items, icon toggles),
  `client/StorageGauge` (a fill gauge and tooltip for any transport storage slot),
  `StorageInteractions.useCursorContainer` (the cursor item used on a storage in an open container).

## 0.0.5

### Check
- **Knapping deprecated** (`knapping/`: `KnappingRecipe`, `KnappingRecipes`, `KnappingHandler`). It still works
  for now but will be removed; move recipes to Dual Handed recipes: JSON in
  `data/<namespace>/mowlib/dual_handed_recipe/` (see `recipes/DualHandedRecipe`). Uses of `KnappingRecipes.register`
  show deprecation warnings.

### New
- **Compacting storage** (`compacting/`): `CompactingContents` (`mowlib:compacting_contents`), `CompactingChains`
  (the `mowlib:compacting` item data map, then two-way crafting recipes), `Compacting` (insert / extract /
  tooltip), `ICompactingItem` + `CompactingItemHandler`.

## 0.0.4

### Check
- **Work card crafting recipes removed** (`workcards/area_card`, `workcards/location_card`). Work cards now come from
  the Blank Work Card's picker menu (Work Card Tool + 8 sticks -> Blank Work Card).
- **Filters: setting the list changed.** Sneak + right-clicking a container no longer sets a filter's list; items are
  clicked onto the filter in an inventory (bundle-style, nothing used up). Tell players / update docs.
- **`HeldFilters` follows the filter's direction**, like block filters: `allows` / `holderAllows` without a direction
  mean INSERT; an EXTRACT or NEUTRAL filter no longer restricts what goes into the item. Use
  `holderAllows(holder, type, resource, direction)` / `holderAllowsExtract` / `holderLimit` where needed.
- **`FilterData.Entry` has a `selected` field** (the list item picked by scroll / page keys). The old 2-value
  constructor still works.
- **`MobDisplay` has an `onFire` field** (`.burning(true)`). The old 7-value constructor still works.
- **`MobDisplayRenderer` lighting:** the mob is lit by the world at its feet by default. `extract(...)` without a
  light argument is the normal call; passing a block entity render state's `lightCoords` makes it dark (that's the light
  inside the block). `MobDisplayRenderer.WORLD_LIGHT` (-1) = use the world. No shadow is drawn any more.
- **Page wording** is one format everywhere ("Page 3/8: 12 Bread", `paging/PageText`). Removed lang keys:
  `tooltip.mowlib.paged.page`, `tooltip.mowlib.paged.empty_page`, `message.mowlib.page`, `message.mowlib.page_empty`,
  `message.mowlib.page_item`, `hud.mowlib.page`, `hud.mowlib.page_item`, `hud.mowlib.empty_page`.
- **Stored amounts wording:** `TransportStorage#describe()` now reads "Water: 1000 mB / 16000 mB",
  "Energy: 500 FE / 10000 FE" (`TransportType#describeStored`). Custom transport types can override `amountText`.
- **`PagedStorageInteractions`** runs through `InventoryClicks` (same method signatures). A click onto a slot the
  player may not change now does the normal vanilla click instead of trying to store into it.
- **`CBPixelBox.quarterTurns` deprecated**: use `HorizontalFacing.quarterTurns`.
- **`CBTintBlockEntity` now extends `CBSyncedBlockEntity`** (same client data). Subclasses overriding
  `getUpdateTag` / `getUpdatePacket` still work.
- **`InventoryClick` / `InventoryClicks`** use `net.minecraft.world.entity.SlotAccess` (the earlier
  `net.minecraft.world.SlotAccess` import didn't compile).
- **Turning a looked-at block's pages by key** now needs the player's real reach and permission to change the block
  (`isWithinBlockInteractionRange` + `mayInteract`), instead of a fixed 8 blocks.
- **Network version 6**: client and server must run the same MowLib.
- **Color Palette** sorts its dyes by name (A to Z), not colour.

### New
- From Bibliomania: `blockentity/CBSyncedBlockEntity`, `block/HorizontalFacing`, `client/CBItemRenderer`,
  `client/FaceItemRenderer`, `client/HudAnchor`, the reading HUD (`reading/`, `client/reading/ReadingHud`,
  `#mowlib:grants_reading` item and enchantment tags), `client/MowLibClientConfig` (`mowlib-client.toml`), the action
  keys (`keys/`: `IActivatable`, `IKeyPlaceable`, `IPickupableBlock`, `IPageKeyTool`; `client/KeyActionHandler`),
  `storage/IInventoryUsable` + `InventoryClicks` + `InventoryClick`, `transport/ITransportStorageItem` +
  `ItemTransportStorage` + `TransportItemInteractions`, `filter/HeldFilters` (`mowlib:held_filter`),
  `util/LeftClickCooldown`, `IPagedStorageItem#allowsTakeOut`, `StorageInteractions.withSlotAccess` / `cursorAccess` /
  `move`.
- **Picker groups** (`picker/`): blank items that turn into one of a set through a radial menu. `ItemPicker.register`,
  `ItemPicker.open` (server) / `openOnClient` (client), `items/PickerBaseItem`, `client/ItemPickerScreen`,
  `recipes/PickerResetRecipe` (`mowlib:picker_reset`: any group item alone -> its blank). MowLib's groups: Blank
  Filter (`mowlib:filter_base`, Filter Tool + 8 sticks) and Blank Work Card (`mowlib:workcard_base`, Work Card Tool +
  8 sticks). Client config `[picker_menu] ring_max`.
- **Dual Handed crafting** (`recipes/DualHandedRecipe` + `DualHandedCrafting`): offhand item + main hand item +
  right-clicked block (each optionally used up) -> an item; data-driven (synced world datapack registry, item and block
  tags allowed). MowLib's: Filter Tool (paper + stick on a bookshelf), Work Card Tool (coal + stick on a bookshelf).
- **Tag Getter and tag filters** (`mowlib:tag_getter`, `mowlib:filter_tag`, `mowlib:filter_tag_machine`; data
  `filter/TagGetterData`): the getter reads an item's tags (clicked onto it) or a block's block tags (pick-up key).
- **Filter keys:** page keys while holding switch mode; activation key toggles whitelist/blacklist; pick-up / place keys
  add / remove the looked-at block (`keys/IBlockKeyTool`, `TransportType#filterEntryAt`). Scroll / page keys over a
  filter select a list item; right-click removes the selected one. Blacklist tint on the frame
  (`mowlib:filter_list`), Allowed / Disabled with the plain icon for amount-only modes (`TransportType#isAmountOnly`,
  `mowlib:filter_blacklist`).
- `IPageable#describePage`, `#turnHeld`, `#showsHeldPageMessages`; `IInventoryUsable#usedOnEmptySlots`;
  `InventoryClick#take` / `#putTaken`; `client/ClientActivations` (client-side activation-key actions);
  `client/SlotGrid`; `client/ClientLook`; `storage/TwoSlotItemAccess`; `MowLibTextUtils.effectName`;
  `ITransportFilter.applies` / `allowsMoving` / `limitStored`; `TransportType#amountText` / `describeStored`.
- `MowLibToolItem` (Filter Tool, Work Card Tool, subclasses) comes back out of crafting grids.
- `MobDisplay` can show a burning mob.

## 0.0.3

### New
- **Mob display:** `display/MobDisplay` (which mob; spin / face player / fixed; baby, adult or growing up; sheep colour
  and sheared; size), `client/MobDisplayRenderer` (use inside your own block entity renderer),
  `display/IMobDisplayHolder` + `client/MobDisplayBlockRenderer`. `#mowlib:mob_display_blacklist` entity tag.

## 0.0.2

### Check
- `IColorableBlock.dyeColorOf` asks `tint/IDyeSource` items first (the Color Palette dyes with its selected dye).

### New
- **Color Palette** (`mowlib:color_palette`): holds one of each dye, paints with the selected one, tints its model
  (`mowlib:selected_dye`).
- Custom Dyes crafted from a colour picker are named after the picked block (`mowlib:picked_block`).

## 0.0.1

First alpha: tinting (`tint/`), bulk and paged storage, transport types, filters, work cards, paging, ghost items,
spinning items, bonus drops, the colour picker and Custom Dye, block colour data map, utilities.

### Check (compared with the code the mods had before MowLib)
- Registry ids are under `mowlib:`; mods moving things here keep old worlds loading with registry aliases.
- Shared block entity types (`mowlib:tint_block_entity`, `mowlib:bulk_storage`) find every mod's blocks themselves;
  mods don't register them.
- `CBBulkItemHandler.insertStack` / `extractStack` are deprecated: use `StorageInteractions`.
- Items given to players go through `StorageInteractions.giveToPlayer` (drops what doesn't fit; `Inventory#add` lost
  it).
