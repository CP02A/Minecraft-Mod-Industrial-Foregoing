# Industrial Foregoing — port to 26.3 + multiloader (NeoForge/Fabric): status & TODO

Branch: `26.3`. Goal (from the user): update the mod to Minecraft 26.3, then make it multiloader so it runs on Fabric.

## Status

- **Step 1 (26.3 on NeoForge) — done**, commit `22c10eab`. Verified at that commit: `compileJava`, `runData`,
  `runGameTestServer` (all data loads, no IF warnings), `runClient` (resources load, no IF errors).
  Gameplay in a world is **not** tested yet.
- **Step 2 (split into common/neoforge) — done.** `:common:compileJava` and `:neoforge:compileJava` pass;
  `:neoforge:runData` regenerates `common/src/generated` byte-identical to step 1 (733 files, 0 written);
  `:neoforge:runGameTestServer` passes with no IF warnings; `:neoforge:runClient` loads all resources with no new IF
  warnings (only the old `block/catears` missing texture reference).
  A client also joined a world and ran for a few minutes without errors; that run found two crashes, both fixed: the
  backpack key used `-1` as "unbound" (26.x uses `InputConstants.UNKNOWN`, key 0), and Titanium's
  `PlayerInventoryFinder` used `Player#getSlot` (fixed in `../Minecraft-Mod-Titanium`, **not committed there yet**).
  Machines and tools are still **not** tested in game.
- **Step 3 (Fabric) — not started.** This is next.

Titanium 26.3 comes from `../Minecraft-Mod-Titanium` (branch `26.3`, multiloader) via `./gradlew publishToMavenLocal`
there → `com.hrznstudio:titanium-{common,neoforge,fabric}:26.3-4.0`. Re-publish after Titanium changes.

## Architecture (keep following it)

- Modules: `common` (NeoForm/vanilla only, plus titanium-common, mixin, Forge Config API Port, JEI common API) and
  `neoforge` (compiles the common sources too). `build-logic/` is copied from Titanium. The NeoForge data run writes to
  `common/src/generated/resources`, which both loaders ship.
- Common code uses only Titanium's storages: `IItemStorage`, `IFluidStorage`, `IEnergyStorage`, `TitaniumFluidStack`.
  `TitaniumFluidStack` is immutable: `grow`, `shrink` and `copyWithAmount` return new stacks. Fluid actions are a
  `boolean simulate`.
- Titanium services used from common: `Services.PLATFORM` (`isModLoaded`, `isPhysicalClient`, `onCommonSetup`),
  `Services.REGISTRY` (`register`, `createMenuType`, `openMenu`).
- `platform/IFServices` (ServiceLoader, `META-INF/services` in each loader module) provides two IF services:
  - `IFTransferHelper`: storages of other blocks, entities and items. `utils/TransferCompat` is the short-hand facade.
  - `IFPlatformHelper` (NeoForge: `NeoForgeIFPlatformHelper`, complete):
    - current server, mod names by author, `createRegistry` (NeoForge queues them for `NewRegistryEvent`);
    - fake players, `canBreakBlock`, `placeItemIntoWorld`;
    - `getRarity(IFRarity)`, `getPersistentData(Entity)`, `captureDrops`, `supportsEnchantment`;
    - special plantables, `tryShear`;
    - conveyor/transporter tile factories (NeoForge returns `neoforge/tile/NeoForge{Conveyor,Transporter}Tile`, which
      implement `getModelData()`) and `requestModelDataRefresh`;
    - `componentIngredient(ItemStack)` (NeoForge `DataComponentIngredient`), `getMilkFluid()`,
      `getBlockExperience(...)` (NeoForge `getExpDrop`; must be called before the block is removed);
    - `withConditions(RecipeOutput, RecipeCondition...)` for datagen.
- Entry points: common `IndustrialForegoing` (no loader code); NeoForge `neoforge/IndustrialForegoingNeoForge` and
  `IndustrialForegoingNeoForgeClient` (`@Mod(dist = CLIENT)`), same layout as Titanium's.
- Events: all game event logic is reached through common `IFEvents` (server/common) and `proxy/client/IFClientHooks`
  (client tick incl. the backpack key, tooltip; owns the `OPEN_BACKPACK` key mapping and its category). The loader
  entry points only register listeners and translate cancellation. Hooks returning `true` mean "cancel";
  `onEntityInteract` returns an `InteractionResult` to cancel with, or null.
- Common replacements for NeoForge types:
  - `recipe/IFFluidIngredient` (same JSON as NeoForge's `SizedFluidIngredient`) and `recipe/IFSizedIngredient` (same
    JSON as `SizedIngredient.NESTED_CODEC`, count always written).
  - `recipe/RecipeCondition`, `utils/FluidTank`, `utils/IFRarity`, `utils/IFFakePlayer`, `gui/FilteredEditBox`.
  - `utils/Tags`: copy of the NeoForge `c:` tags IF uses (`Tags.Items.dye(DyeColor)` for `c:dyes/<color>`).
  - `utils/IFRecipes.simpleType(id)` replaces `RecipeType.simple`.
  - `plugin/jei/JEIFluids`: uses JEI's loader-independent fluid methods.
  - Titanium `IValueIOSerializable` replaces NeoForge `ValueIOSerializable`.
- NeoForge item/block extension overrides (`supportsEnchantment`, `onTreeGrow`, `canSustainPlant`,
  `getCreatorModId`, player-sensitive `getCloneItemStack`, `getRenderBoundingBox`, `onEntitySwing`, …) stay in common
  **without `@Override`** (marked with a `// NeoForge ...` comment), as long as their signatures use only vanilla
  types. NeoForge patches the extension interfaces into vanilla classes, so they still override there.
- Access: `common/src/main/resources/META-INF/accesstransformer.cfg` is used by both the common and NeoForge builds
  (`CreativeModeTab$Output`, `EnchantmentHelper#getComponentType`, `RecipeManager#recipes`,
  `SpriteContents#originalImage`). Fabric needs the same entries as an access widener.
- Minecraft is unobfuscated, so plain reflection by Mojang name works on both loaders (see `MobCrusherTile`).

## Step 3 — Fabric

- Create the `fabric/` module from Titanium's `fabric/build.gradle`: Loom 1.18.1, Fabric API 0.165.2+26.3,
  Forge Config API Port, `titanium-fabric`, JEI for Fabric. Add `include('fabric')` and a `fabric.mod.json` with the
  main, client and JEI entrypoints.
- Fabric implementations of the IF services:
  - `FabricIFTransferHelper`: Titanium's `ItemStorage.SIDED`/`FluidStorage.SIDED` and
    `TitaniumApiLookups.ENERGY`/`ENERGY_ITEM`. The item fluid storage needs a context that writes back into the stack.
  - `FabricIFPlatformHelper`:
    - fake players: `net.fabricmc.fabric.api.entity.FakePlayer`
    - block breaking: `PlayerBlockBreakEvents.BEFORE`
    - registries: `FabricRegistryBuilder`
    - persistent entity data: a Fabric data attachment
    - rarities: map to vanilla rarities
    - drop capture: collect the spawned item entities
    - `tryShear`: vanilla `Shearable`
    - tile factories: return subclasses with `getRenderData()`
- Fabric access widener with the entries of IF's `accesstransformer.cfg` (and Titanium's own widener is shipped by
  Titanium).
- Fabric implementations of the newer platform methods:
  - `componentIngredient`: `DefaultCustomIngredients.components(...)`;
  - `getMilkFluid`: no milk fluid on Fabric, return `Fluids.EMPTY`. Then skip registering `MilkStrawHandler` and the
    Slimey generator milk recipe/JEI entry when the fluid is empty;
  - `getBlockExperience`: vanilla drops ore XP in `spawnAfterBreak` (`DropExperienceBlock#xpRange`, needs widening);
  - `createRegistry`: `FabricRegistryBuilder`.
- Behaviour that only works through NeoForge extension methods (common keeps them without `@Override`):
  - infinity tools' `supportsEnchantment`: on Fabric add the items to the vanilla `enchantable/*` item tags;
  - `ItemInfinityHammer#getDefaultAttributeModifiers(ItemStack)` (damage grows with the tier): on Fabric, update the
    `ATTRIBUTE_MODIFIERS` component when the power changes;
  - player-sensitive `getCloneItemStack` (conveyor upgrade pick, transporter, backpack block keeping its data);
  - `getRenderBoundingBox` of `MycelialReactorTESR` and `WorkingAreaTESR` (use `shouldRenderOffScreen` on Fabric);
  - `HydroponicBedBlock#canSustainPlant`/`onTreeGrow`, `getCreatorModId`.
- Register IF's own item storages for Fabric lookups (infinity tools energy/fluid, meat feeder, backpack items) and the
  backpack block storages (see `NeoForgeCapabilities`).
- Events:
  - tick and lifecycle callbacks, `UseEntityCallback`, `PlayerBlockBreakEvents`, `DefaultItemComponentEvents.MODIFY`;
  - recipe sync to clients;
  - all hooks are in `IFEvents`/`IFClientHooks`; see `IndustrialForegoingNeoForge(Client)` for what each one needs;
  - mixins where Fabric has no event: entity tick (pre), item/XP pickup, entity mount, living death.
- Client: renderers, layers and layer definitions, tints, item model properties, conveyor/transporter models (Fabric
  block state model with render data), menu screens, key mapping, particles, the drill's block outline.
- No Fabric equivalent yet:
  - the `Rarity` enum extension;
  - `NeoForgeMod.enableMilkFluid()`;
  - NeoForge `FluidType` naming: ore meat names lose the ore suffix outside IF's own tooltips;
  - recipe `neoforge:conditions`: Fabric ignores them, so conditional recipes may log parse errors. Consider also
    generating `fabric:load_conditions`.
- Run the gametest server and the client on both loaders.

## Known follow-ups / regressions to check

- From 26.1:
  - The Dissolution Chamber no longer calls `Item#onCraftedBy`.
  - The Enchantment Applicator lost `isBookEnchantable`.
  - The milk straw clears all effects.
  - The Mob Imprisonment Tool tint is a hash of the entity id.
  - Ore meat buckets aren't tinted.
  - Several TESRs approximate render types: `TransporterTESR` and `MycelialReactorTESR` use eyes, `WorkingAreaTESR`
    uses debug quads, `FluidConveyorTESR` uses `entityTranslucent`.
  - Backpack magnet particles are sent from the server.
- From 26.3:
  - The Potion Brewer uses `RecipeType.BREWING` recipes and no longer fires NeoForge's brew events.
  - Fuel burn time comes from the `cooking_fuel` component. Data-driven fuels need the server, so they report 1 on a
    client without a server.
  - Ore meat fluid names no longer get the ore suffix from the NeoForge `FluidType`; IF's own tooltips add it via
    `FluidUtils.getFluidName`.
  - `ItemFeatureRenderer.getFoilRenderType` was replaced by `RenderTypes.entitySolidGlint`.
  - The `OVERWORLD_CARVER_REPLACEABLES` tag removal was dropped (the tag no longer exists).
- From the common/NeoForge split (step 2):
  - The infinity drill removes blocks with `Level#removeBlock` instead of NeoForge's `onDestroyedByPlayer`.
  - `TreeCache` shears leaves through the loot table with shears instead of NeoForge `IShearable` blocks.
  - The Mechanical Dirt calls `Mob#finalizeSpawn` directly (no NeoForge `FinalizeSpawnEvent`).
  - The Block Breaker checks `requiresCorrectToolForDrops`/`hasCorrectToolForDrops` instead of `canHarvestBlock`.
  - Saved data (`BackpackDataManager`, `MycelialDataManager`) uses the vanilla `SavedDataType` constructor with
    `DataFixTypes.SAVED_DATA_COMMAND_STORAGE` and the server's registries; check that old worlds still load.
  - `ResourcefulFurnaceTile` looks up its recipes in `setLevel` instead of NeoForge's `onLoad`.
  - The infinity tools' base attack attributes are a default `ATTRIBUTE_MODIFIERS` component now.
- Integrations disabled because they have no 26.x builds: EMI, Patchouli, Curios, FTB Chunks (excluded in both build
  scripts).

## Gotchas learned

- `ItemStack`s can't be built during datagen or recipe loading, so recipe codecs store an `ItemStackTemplate` and build
  the stack lazily. `TitaniumFluidStack` is fine (it doesn't need bound components).
- Recipes and loot tables are datapack registries in 26.3. Datagen goes through `GatherDataRegistryEntriesEvent`
  (`.recipe(...)`, `.lootTable(...)`), and advancement criteria need `output.lookup(Registries.RECIPE).getOrThrow(key)`.
- Machine recipes must return `isSpecial() == true`. Recipes aren't synced to clients by default (see `utils/IFRecipes`).
- API changes:
  - Titanium's `isMouseOver` now takes absolute mouse coordinates.
  - `Minecraft#screen` → `gui.screen()`.
  - `PoseStack#mulPose(Quaternion)` → `rotate`.
  - Tag appenders take `ResourceKey`s.
  - `EditBox#setFilter` is gone.
- Python edits on Windows: files use CRLF. Read and write in text mode and use `re.S` for multi-line regexes. Avoid
  big bash heredocs that contain `'''`.

## Useful commands

- `./gradlew :common:compileJava`, `:neoforge:compileJava`, `:neoforge:runData`, `:neoforge:runGameTestServer`,
  `:neoforge:runClient`.
- 26.3 sources for API lookups (unzip them somewhere and grep):
  - `build/moddev/artifacts/minecraft-patched-26.3.0.101-sources.jar` (from the step 1 build; any NeoForge build
    regenerates it);
  - `~/.gradle/caches/modules-2/files-2.1/net.neoforged/neoforge/26.3.0.101/*/neoforge-26.3.0.101-sources.jar`.
- Titanium's history shows many of the migrations, especially commit `701006eb` ("Port to Minecraft 26.3").
