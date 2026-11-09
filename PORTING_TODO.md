# Industrial Foregoing — port to 26.3 + multiloader (NeoForge/Fabric): status & TODO

Branch: `26.3`. Goal (from the user): update the mod to Minecraft 26.3, then make it multiloader so it runs on Fabric.

## Status

- **Step 1 (26.3 on NeoForge) — done**, commit `22c10eab`. Verified at that commit: `compileJava`, `runData`,
  `runGameTestServer` (all data loads, no IF warnings), `runClient` (resources load, no IF errors).
  Gameplay in a world is **not** tested yet.
- **Step 2 (split into common/neoforge) — in progress.** Commit `ddff7122` is a WIP checkpoint that **does not
  compile**.
- **Step 3 (Fabric) — not started.**

Titanium 26.3 comes from `../Minecraft-Mod-Titanium` (branch `26.3`, multiloader) via `./gradlew publishToMavenLocal`
there → `com.hrznstudio:titanium-{common,neoforge,fabric}:26.3-4.0`. Re-publish after Titanium changes.

## Architecture decided in steps 1/2 (keep following it)

- Common code uses only Titanium's storages: `IItemStorage`, `IFluidStorage`, `IEnergyStorage`, `TitaniumFluidStack`.
  `TitaniumFluidStack` is immutable: `grow`, `shrink` and `copyWithAmount` return new stacks. Fluid actions are a
  `boolean simulate`.
- `platform/IFServices` (ServiceLoader, `META-INF/services` in each loader module) provides two services:
  - `IFTransferHelper`: storages of other blocks, entities and items. `utils/TransferCompat` is the short-hand facade.
  - `IFPlatformHelper`:
    - current server, mod names by author, `createRegistry`;
    - fake players, `canBreakBlock`, `placeItemIntoWorld`;
    - `getRarity(IFRarity)`, `getPersistentData(Entity)`, `captureDrops`, `supportsEnchantment`;
    - special plantables, `tryShear`;
    - conveyor/transporter tile factories (on NeoForge they return subclasses that implement `getModelData()`) and
      `requestModelDataRefresh`;
    - `withConditions(RecipeOutput, RecipeCondition...)` for datagen.

    **The interface was just extended; `NeoForgeIFPlatformHelper` does not implement the new methods yet.**
- Common replacements:
  - `recipe/IFFluidIngredient`: same JSON as NeoForge's `SizedFluidIngredient`.
  - `recipe/RecipeCondition`, `utils/FluidTank`, `utils/IFRarity`, `utils/IFFakePlayer`, `gui/FilteredEditBox`.
  - `utils/Tags`: copy of the NeoForge `c:` tags IF uses.
  - `plugin/jei/JEIFluids`: uses JEI's loader-independent fluid methods.
- NeoForge item/block extension overrides (`supportsEnchantment`, `onTreeGrow`, `canSustainPlant`,
  `getCreatorModId`, …) can stay in common **without `@Override`**, as long as their signatures use only vanilla
  types. NeoForge patches the extension interfaces into vanilla classes, so they still override there.
- Event logic lives in common static hooks; the loaders only register listeners. Hooks done so far:
  - `MycelialReactorTile.onLevelTickPost(Level)`, `ModuleCore.onLevelTickPost(Level)`
  - `ModuleMisc.onEntityTickPre(Entity)`
  - `OneThreeFiveHandler.onClientTick()`, `onPlayerTick(Player)`, `onEntityKill(LivingEntity, DamageSource)`
  - `ItemInfinityBackpack.onItemPickup(Player, ItemEntity)` and `onXpPickup(Player, ExperienceOrb)` (true = cancel)
  - `ItemInfinitySaw.onBreakBlock(...)` (true = cancel)

## Step 2 — remaining work (in order)

Already in place:
- Build files:
  - `settings.gradle` (common, neoforge) and the root `build.gradle`.
  - `build-logic/`, copied from Titanium and adapted: version `mc-mod_version`, mavenLocal for `com.hrznstudio`,
    `-Xmaxerrs 10000`.
  - `common/build.gradle`: NeoForm plus titanium-common, mixin, mixinextras, Forge Config API Port and the JEI common
    API. `src/generated/resources` belongs to common.
  - `neoforge/build.gradle`: runs client, server, gameTestServer and data. The data run writes to
    `common/src/generated/resources`.
  - `gradle.properties` with Titanium-style names, Gradle wrapper 9.7.1, `gradle/gradle-daemon-jvm.properties`.
- Moved to `neoforge/`:
  - `neoforge.mods.toml`, `enumextensions.json`, the services files and the `neoforge/*` package.
  - `ClientProxy`, `IFItemModelHooks`, the conveyor/transporter block models and model data, `IFClientEvents`,
    `ContributorsCatEarsRender`.
  - `utils/data/*`, `IndustrialTagsProvider`, `IndustrialRecipeProvider`, `utils/CustomRarity`.
- Common `IndustrialForegoing` rewritten (no `@Mod`, no NeoForge code). `IFRegistries.init()` goes through the
  platform, and `IFAttachments` registers through Titanium's `Services.REGISTRY` (call `IFAttachments.init()`).

1. **Finish the common event hooks** and remove the NeoForge listener code from common:
   - `proxy/CommonProxy` registers `FakePlayerRideEntityHandler`, `MobImprisonmentTamableEntitiesHandler` and
     `ExplosionTickHandler.serverTick(ServerTickEvent.Pre)`. Turn these into hooks:
     - `onEntityMount(Entity)`, returning whether to cancel
     - `onEntityInteract(Player, ItemStack, Entity)`, returning an `InteractionResult` or null
     - `ExplosionTickHandler.serverTick()`
   - Add a common `IFEvents` class that collects all hooks. Also add:
     - `onServerStarting` → `IFFakePlayer.clear()`
     - client `onClientTickPost`: OneThreeFive particles, and the backpack key sends `BackpackOpenMessage`
     - `onItemTooltip`: the April 1st line
2. **Create the NeoForge entry point** `neoforge/.../IndustrialForegoingNeoForge` (`@Mod`). The old wiring is in
   `IndustrialForegoing.java` at commit `22c10eab`. It needs to:
   - call `new IndustrialForegoing()`;
   - register `NeoForgeCapabilities::register`;
   - handle `NewRegistryEvent` for the registries queued by `createRegistry`;
   - handle `ModifyDefaultComponentsEvent` (`IFDefaultComponents`);
   - send `IFRecipes.syncedTypes()` on `OnDatapackSyncEvent`, and on the client pass `RecipesReceivedEvent` to
     `IFRecipes.setClientRecipes`;
   - call `NeoForgeMod.enableMilkFluid()`;
   - forward all game events to the common hooks;
   - wire datagen: `GatherDataRegistryEntriesEvent` for recipes and loot, `GatherDataEvent.Client` for tags and
     models;
   - on the client: `Services.PLATFORM.onClientSetup`, the `ClientProxy` registrations, menu screens
     (`ContainerTransporter`, `ContainerConveyor`), the key mapping and the client tick.
3. **Implement the new `IFPlatformHelper` methods in `NeoForgeIFPlatformHelper`.** Create `NeoForgeConveyorTile` and
   `NeoForgeTransporterTile`; their `getModelData()` overrides get the code removed from the tiles.
4. **Fix the remaining common compile errors** with `./gradlew :common:compileJava` (about 1400 before the latest
   batch of fixes).
   - Switch these callers to the platform:
     - `ConveyorTile`/`TransporterTile` (`getModelData`, `getModelDataManager`); `ConveyorBlock` (`new ConveyorTile`,
       the tile factory); `TransporterBlock`.
     - `MobCrusherTile`: `captureDrops`, `CommonHooks.onLivingDrops`, and `ObfuscationReflectionHelper` → plain
       reflection on `dropCustomDeathLoot`.
     - `EnchantmentApplicatorTile` (`supportsEnchantment`).
     - `HydroponicBedTile`/`PlantSowerTile` (`SpecialPlantable`); `AnimalRancherTile` (`IShearable` → `tryShear`).
     - `MechanicalDirtTile` (`EventHooks`), `BlockUtils`.
     - `ModuleTransportStorage`: `IMenuTypeExtension.create` → `Services.REGISTRY.createMenuType`.
     - `ModuleTool`: drop `setShouldReceiveVelocityUpdates`; remove the `BlockEvent` and
       `RegisterCapabilitiesEvent` leftovers.
     - `ItemInfinity` (`FMLEnvironment`).
   - Recipe conditions:
     - Recipe classes: replace `ICondition`s with `RecipeCondition`, wrap the output with
       `IFServices.PLATFORM.withConditions(output, …)`, then use the 3-argument `accept`.
     - `IFShapedRecipeBuilder` and `IFShapelessRecipeBuilder`: same change.
   - `IFRecipeHelper`, `IFIngredients` and `LaserDrillOreRecipe` use NeoForge's `SizedIngredient` and
     `DataComponentIngredient`. They need a common replacement, or a vanilla `Ingredient` plus a count.
   - NeoForge milk (`NeoForgeMod`): `SlimeyGeneratorType`, `MilkStrawHandler`, `JEICustomPlugin`. `PotionGeneratorType`
     also has NeoForge references.
   - `FluidType` in `FluidCollectorTile`, `FluidPlacerTile`, `ModuleCore`; `ValueIOSerializable` in
     `MycelialGeneratorTile`; `TriPredicate` in `LaserDrillOreCategory`.
   - Small vanilla replacements:
     - `ResourcefulFurnaceTile`: `onLoad` → `setLevel`.
     - `Gui*`: `getMinecraft()` → `Minecraft.getInstance()`.
     - `LaserLensItem`: `color.getTag()` → `c:dyes/<color>`.
     - `holderOrThrow(key)` → `lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key)`.
   - Also: `INBTSerializable`, `Lazy`, `ModList`, the FarmersDelight and ImmersiveEngineering plugins, and an unused
     `IShearable` import in `TreeCache`.
   - Remove `@Override` from NeoForge extension methods (see Architecture).
5. Get `:neoforge:compileJava`, `:neoforge:runData`, `:neoforge:runGameTestServer` and `:neoforge:runClient` working
   again (same checks as step 1). Compare `common/src/generated` with the step 1 output, then commit.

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
- Register IF's own item storages for Fabric lookups (infinity tools energy/fluid, meat feeder, backpack items) and the
  backpack block storages (see `NeoForgeCapabilities`).
- Events:
  - tick and lifecycle callbacks, `UseEntityCallback`, `PlayerBlockBreakEvents`, `DefaultItemComponentEvents.MODIFY`;
  - recipe sync to clients;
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
