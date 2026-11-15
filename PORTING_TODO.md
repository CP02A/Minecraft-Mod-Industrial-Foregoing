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
  `PlayerInventoryFinder` used `Player#getSlot` (fixed in Titanium commit `258b3edf`).
  Machines and tools are still **not** tested in game.
- **Step 3 (Fabric) — in progress, committed.** The `fabric` module compiles; `:fabric:runClient` loads all
  resources and models with no IF errors. NeoForge still passes `runGameTestServer` and its client loads. Tests
  (see `docs/Isolation-rules.md` for the rules they check):
  - `:fabric:runGametest`: headless game tests of the Fabric Transfer API bridge, both directions (items, fluids).
  - `:fabric:runClientGametest` (`-PclientTests=models,showcase,machine,conveyor,infinity,transporter` to pick): UI
    tests in the real game window with screenshots in `fabric/runs/clientGametest/screenshots`. They cover models of
    every block and item, every block placed and item shown, the Latex Processing Unit GUI, a conveyor line, the
    infinity drill/saw/backpack and an item transporter (the transporter test also checks that clients get the
    transporter state through block updates).
  - `:fabric:check` fails if the jar contains classes outside `com.buuz135.industrial`.
  Energy is not bridged to Team Reborn Energy yet: that needs the bridge in Titanium (in progress there); then add
  energy game tests. See "Step 3 — Fabric" for what is done and what is left.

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

Done:
- `fabric/` module (Loom 1.18.1, Fabric API, Forge Config API Port, `titanium-fabric`, JEI). `fabric.mod.json` has
  the main, client and `jei_mod_plugin` entrypoints and loads both mixin configs. Access widener:
  `fabric/src/main/resources/industrialforegoing.accesswidener` (the AT entries, plus `DropExperienceBlock#xpRange`
  and the client item model `ID_MAPPER`s).
- Services: `FabricIFPlatformHelper` and `FabricIFTransferHelper`.
  - `fabric/transfer/FabricStorages`: Fabric storages as Titanium storages (droplets <-> mB).
  - `FabricItemStacks.inPlace(stack)`: a context that writes into the stack (the item can't change).
  - IF's own item storages are used directly by the transfer helper.
- `FabricStorageRegistration` registers the item lookups (infinity energy/fluid, meat feeder, backpack items) and the
  backpack block. The block uses fallback providers, because Titanium already registered providers for every tile type.
- Events: Fabric events in `IndustrialForegoingFabric`. Mixins in `fabric/mixin` cover entity tick (pre), player tick
  (post), item/XP pickup, mount, and drop capture (`Entity#spawnAtLocation`, used by `captureDrops` and `tryShear`).
- Recipe sync: IF's recipe serializers go through `RecipeSynchronization`. The client gets them from
  `ClientRecipeSynchronizedEvent` via `IFRecipes.setClientRecipes(Collection)`.
- `supportsEnchantment`: new common interface `item/IFEnchantable`, and Fabric `EnchantmentEvents.ALLOW_ENCHANTING`.
- Conditional data: `:neoforge:runData` is finalized by `addFabricLoadConditions`. It writes the
  `neoforge:conditions` of each generated file again as a `fabric:load_conditions` object. Fabric has to skip these,
  because recipes are a registry and one bad entry fails the whole load. The two hand-written conditional recipes
  (`manual.json`, `laser_drill_fluid/oil.json`) carry both by hand.
- Client (`IndustrialForegoingFabricClient`): screens, key mapping, renderers, layers, particles, conveyor tint, item
  tints/properties/models, and the drill outline (`LevelRenderEvents.BEFORE_BLOCK_OUTLINE`). Upgrade models of the
  conveyor and transporter use `fabric/client/FabricBlockModels`, which wraps the models with `emitQuads` and the tile
  render data.
- Shared client code moved to common: `IFItemModelHooks` (takes registration callbacks), `InfinityDrillOutline`,
  `IFClientRegistrations` (working-area machines, conveyor tint, layer definitions).
- Fluid buckets: the common item definitions use NeoForge's `fluid_container` model. Fabric ships its own definitions:
  the bucket plus `item/bucket_fluid_mask`, tinted with `industrialforegoing:fluid_bucket`. Fabric's
  `processResources` leaves out common files that the Fabric module overrides.
- Dedicated server safety: server-loaded classes must not pass client subtypes (`ClientLevel`, `LocalPlayer`,
  client widgets/particles/sounds) where a vanilla type is expected. The verifier then loads the client class, and a
  dedicated server crashes; Fabric enforces this in dev too. Use `proxy/client/ClientAccess` or move the code into a
  client class (see `NukeClientSounds`, `gui/IntegerEditBoxAddon`, `IFClientHooks.tickSpecialParticles`).
- Fabric registers right away, so registration suppliers must not read the static field being assigned (fixed for the
  backpack block entity type).

Left to do:
- Test in a world on Fabric: machines, transfer with other mods, backpack, infinity tools, conveyors/transporters
  (upgrade models), JEI (fluid amounts now scale with `JEIFluids.amount`, for droplets on Fabric).
- Milk: Fabric has no milk fluid (`getMilkFluid` is `Fluids.EMPTY`). The Slimey generator can't run, so **the
  Mycelial Reactor can't be completed on Fabric**. The animal rancher makes no milk, and the Slimey recipe/JEI entry
  holds an empty fluid. Option: register an IF milk fluid on Fabric only, with `FluidStorage` for `Items.MILK_BUCKET`.
- Behaviour that only works through NeoForge extension methods (common keeps them without `@Override`):
  - `ItemInfinityHammer#getDefaultAttributeModifiers(ItemStack)`: on Fabric, update `ATTRIBUTE_MODIFIERS` when the
    power changes;
  - player-sensitive `getCloneItemStack` (conveyor upgrade pick, transporter, backpack block keeping its data);
  - `getRenderBoundingBox` of `MycelialReactorTESR` and `WorkingAreaTESR` (use `shouldRenderOffScreen` on Fabric);
  - `HydroponicBedBlock#canSustainPlant`/`onTreeGrow`, `getCreatorModId`, `onEntitySwing`, `shouldCauseReequipAnimation`.
- Contributor cat ears: the model uses NeoForge's OBJ loader, so the layer isn't registered on Fabric.
- No Fabric equivalent: the `Rarity` enum extension (Fabric maps to vanilla rarities), special plantables
  (`SpecialPlantable`), entity item/fluid capabilities (only `Container` entities expose items), NeoForge
  `onLivingDrops` and `FinalizeSpawn`-style hooks, and the `FluidType` ore names.
- Block experience on Fabric (`getBlockExperience`) only knows the vanilla XP blocks.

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
  `:neoforge:runClient`, `:fabric:compileJava`, `:fabric:runGametest`, `:fabric:runClient`.
- Fabric API class signatures: unpack the module jars from
  `~/.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/` and use `javap` (no sources jars are downloaded).
- 26.3 sources for API lookups (unzip them somewhere and grep):
  - `build/moddev/artifacts/minecraft-patched-26.3.0.101-sources.jar` (from the step 1 build; any NeoForge build
    regenerates it);
  - `~/.gradle/caches/modules-2/files-2.1/net.neoforged/neoforge/26.3.0.101/*/neoforge-26.3.0.101-sources.jar`.
- Titanium's history shows many of the migrations, especially commit `701006eb` ("Port to Minecraft 26.3").
