# Industrial Foregoing — port to 26.3 + multiloader (NeoForge/Fabric): status & TODO

Branch: `26.3`. Goal (from the user): update the mod to Minecraft 26.3, then make it multiloader so it runs on Fabric.

## Current state (commit `3d46582d`)

The mod is ported to **Minecraft 26.1.2 / NeoForge 26.1.2.126** against the published
**Titanium 26.1.2-4.0.16** (NeoForge-only), JEI 29.53, Java 25, Gradle 9.5, ModDevGradle 2.0.141.

Verified:
- `./gradlew compileJava` passes.
- `./gradlew runData` succeeds (it's a *clientData* run now). It regenerates `src/generated/resources`
  (recipes in the 26.1 format, client item definitions in `assets/industrialforegoing/items/`).
- `./gradlew runGameTestServer` (headless, no EULA) loads all recipes with no IF warnings.
- `./gradlew runClient` reaches the main menu and JEI starts without errors.

**Not verified:** actual gameplay in a world (machines, GUIs, conveyors/transporters, infinity tools, backpack,
networking). Do a manual play test before building on top of this.

Disabled (no 26.x builds yet; excluded in `build.gradle` → `sourceSets.main.java.exclude`): EMI, Patchouli,
Curios, FTB Chunks. PneumaticCraft oil is a data-only conditional recipe.

## Big change since the plan was made

The Titanium port at `../Minecraft-Mod-Titanium` (branch `26.3`) is finished and is now **multiloader**:
`common/`, `neoforge/`, `fabric/` + `build-logic/` (convention plugins `multiloader-common` / `multiloader-loader`),
MC 26.3, NeoForge 26.3.0.101, Fabric API 0.165.2+26.3, Forge Config API Port for configs on Fabric.

Its **common API differs from Titanium 26.1.2** (which IF currently uses):
- `InventoryComponent` implements Titanium's `IItemStorage` (not NeoForge `ItemStacksResourceHandler`);
  `getStackInSlot`/`setStackInSlot`/`getSlots`/`getSlot` exist.
- `FluidTankComponent` implements Titanium's `IFluidTank`/`IFluidStorage` and uses `TitaniumFluidStack`;
  `setValidator`, `fill/drain(…, boolean simulate)`, `fillForced/drainForced` are back.
- `EnergyStorageComponent` implements Titanium's own `IEnergyStorage`.
- Loader specifics go through `com.hrznstudio.titanium.platform.Services` (`IPlatformHelper`, `IRegistryHelper`,
  `INetworkHelper`, `ITransferHelper`, `IFluidHelper`, `IConfigHelper`, `IClientHelper`).
- Missing in common versus what IF imports: `EventManager`, `CapabilityItemStackHolder`, `BlockItemModelGeneratorProvider`,
  `material.ResourceRegistry/ResourceType`.
- Fabric energy lookups: `TitaniumApiLookups.ENERGY` / `ENERGY_ITEM`; items and fluids via `ItemStorage.SIDED` / `FluidStorage.SIDED`.
- Before starting, read its last three commits (`git log -3` in the Titanium repo) and `common/.../platform/services/*`.

## TODO

### 1. Re-target to Titanium 26.3 (NeoForge first) — done
- [x] Switch to MC 26.3 / NeoForge 26.3.0.101 / JEI 31.17.0.109. Consume Titanium from the local checkout:
      composite build `includeBuild('../Minecraft-Mod-Titanium')`, or `publishToMavenLocal` there. Check its artifact
      coordinates for common/neoforge/fabric first.
- [x] Fix the 26.1.2 → 26.3 Minecraft API deltas.
- [x] Replace IF's NeoForge-transfer glue with Titanium common storages:
      - Remove or retarget `utils/TransferCompat`, `utils/IFSidedFluidTankComponent` (Titanium has `setValidator` again),
        `utils/LegacyItemHandlerAdapter`, `item/infinity/InfinityItemCapabilities`.
      - Keep the `IFCompat.shrinkSlot` call sites; recheck whether Titanium's `getStackInSlot` still returns a copy.
- [ ] `EventManager` is gone from common. Find Titanium's replacement for event subscription (or use loader events in IF's
      loader modules). IF uses it in `IndustrialForegoing.java`, `ModuleTool`, `ModuleTransportStorage`,
      `ClientProxy.registerModBusEvents()` and others.
- [x] Get `compileJava`, `runData`, `runGameTestServer` and `runClient` working again. Commit.

### 2. Split IF into common / neoforge / fabric
- [ ] Copy Titanium's `build-logic` conventions; add `settings.gradle` includes; move code into `common/` by default.
- [ ] Move the NeoForge-only pieces into `neoforge/`:
      - capability registration (`ModuleTool` `RegisterCapabilitiesEvent`, backpack caps)
      - mod-bus/client events (`IndustrialForegoing` constructor, `ClientProxy`)
      - `ModifyDefaultComponentsEvent`, `OnDatapackSyncEvent` / `RecipesReceivedEvent` (recipe sync in `utils/IFRecipes`)
      - `RegisterFluidModelsEvent` (`fluid/OreFluidInstance`), key mappings
      - NeoForge item/block extension overrides: `getCreatorModId`, `onEntitySwing`, `onTreeGrow`,
        `shouldCauseReequipAnimation`, `supportsEnchantment`
      - `neoforge.mods.toml`, `enumextensions.json` (Rarity), datagen (`utils/data`, `recipe/provider`)
- [ ] Define small IF platform services for whatever common code still needs, following Titanium's `Services` pattern.
- [ ] Mixins: `FungusBlockMixin`, `HugeFungusFeatureMixin`, `IBushBlockMixin` are vanilla targets, so they can live in common.

### 3. Fabric
- [ ] `fabric.mod.json`, entrypoints, Fabric implementations of IF services: storages via Titanium's
      `ItemStorage.SIDED`/`FluidStorage.SIDED`/`TitaniumApiLookups`, client renderer/model/tint registration, key mapping,
      default components, recipe sync.
- [ ] Find replacements for NeoForge-only features used by IF:
      - `BreakBlockEvent` cancellation (Infinity Saw, `BlockUtils.canBlockBeBroken`)
      - fake players
      - the `Rarity` enum extension
      - `NeoForgeMod.enableMilkFluid()` (milk fluid)
      - `IClientFluidTypeExtensions`
- [ ] Run `runGameTestServer` on both loaders, then a client on both.

### Known 26.1 port follow-ups (`TODO(26.1 port)` markers in the code)
- Dissolution Chamber no longer calls `Item#onCraftedBy` (needs a Player now).
- Enchantment Applicator lost the per-item `isBookEnchantable` veto (removed from NeoForge).
- Milk straw clears all effects (NeoForge `EffectCures` removed).
- Mob Imprisonment Tool tint: spawn-egg colours no longer exist, so the colour is derived from a hash of the entity id.
- Ore meat buckets aren't tinted per ore type (the `fluid_container` item model only uses the fluid tint).
- Renderers approximated with vanilla render types:
  - `TransporterTESR` and `MycelialReactorTESR` use `eyes`.
  - `WorkingAreaTESR` uses debug quads.
  - `FluidConveyorTESR` uses `entityTranslucent` with atlas sprites.
  - `InfinityLauncherProjectileArmorLayer` positioning may differ slightly.
- Dropped behaviour:
  - `IFClientEvents`: the old `RenderPlayerEvent.Pre` handler was already dead code.
  - The backpack's client-side magnet particles are now sent from the server, because `inventoryTick` is server-only.
- `ModuleTool`: the backpack block's fluid/energy caps go through `ItemAccess.forStack` on the tile's stack. Verify the
  changes persist.
- `IndustrialBlockstateProvider` handles only one rotation property (enough for IF).

### Issues found in Titanium (report to / fix in the Titanium repo)
- 26.1.2 `TitaniumShapedRecipeBuilder` / `TitaniumShapelessRecipeBuilder` resolve tags against `BuiltInRegistries`, which
  crashes datagen ("Missing tag"). IF works around it with `recipe/provider/IFShapedRecipeBuilder` /
  `IFShapelessRecipeBuilder`. Check whether the 26.3 builders still do this.
- Titanium components are created during datagen, where item/fluid holder components are unbound. IF binds empty fluid
  components inside `IndustrialRecipeProvider` as a datagen-only workaround.

## 26.1 gotchas learned (apply them again in step 1)
- `ItemStack`/`FluidStack` can't be constructed during datagen or recipe loading (holder components unbound). Recipe
  codecs must store `ItemStackTemplate` / `FluidStackTemplate` and create stacks lazily (`getOutputStack()`,
  `getOutput()`, `getOutputFluid()`).
- Machine recipes must have `isSpecial() == true`, otherwise `RecipeManager` drops recipes whose
  `placementInfo()` is `NOT_PLACEABLE`.
- Recipes aren't synced to clients by default. IF sends its types (`utils/IFRecipes`), so GUIs and JEI can see them.
- Every Item/Block `Properties` needs a registry id. Use Titanium's `DeferredRegistryHelper.applyItemRegistrationId` /
  `applyBlockRegistrationId`; block items also need `useBlockDescriptionPrefix()`.
- Item/block models can't mix the items and blocks atlases; Blockbench `#missing` faces break this.
- Item defaults (old `verifyComponentsAfterLoad`) are now provided via `item/IFDefaultComponents` + `ModifyDefaultComponentsEvent`.
- `inventoryTick` is server-only; `appendHoverText` takes a `Consumer`; block tooltips go through
  `IndustrialBlockItem` → `IndustrialBlock#appendBlockTooltip`.

## Useful commands
- `./gradlew compileJava` | `./gradlew runData` | `./gradlew runGameTestServer` | `./gradlew runClient`
- To find 26.x API names, run `javap` (JDK 25 at `~/.gradle/jdks/eclipse_adoptium-25-*/bin`) against
  `build/moddev/artifacts/minecraft-patched-*.jar` and the NeoForge universal jar in `~/.gradle/caches/modules-2`.
- Titanium's own git history is the best reference for how a given API was migrated.
