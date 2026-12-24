# AprismRefract

Aprism | Loader-support `.aep` extensions that let Aprism Loader load mods
designed for other Minecraft mod loaders (Fabric, NeoForge, Forge, Quilt,
LiteLoader) and make them work together.

> Author: BlockConnect@StarsailsClover | License: Apache-2.0
> Companion repository of [Aprism](https://github.com/AprismLab/Aprism).
> 简体中文说明：[README.zh.md](README.zh.md)

## What this repository is

Aprism Loader is native and does NOT natively understand other loaders' mod
formats. Loader support is delivered exclusively through Aprism Extensions
(`.aep`, type `loader-support`). This repository is where those extensions
live. Each loader gets its own **branch**; the Aprism core stays in the
Aprism repository.

## Branch model (one loader per branch)

| Branch | Loader | Loader key | Mod folder | Status |
|---|---|---|---|---|
| `main` | shared skeleton, docs, extension SDK conventions | - | - | foundation |
| `fabric` | Fabric | `Fa` | `fabric-mods/` | developed (migrated from Aprism) |
| `neoforge` | NeoForge | `N` | `neoforge-mods/` | developed |
| `forge` | Forge | `Fo` | `forge-mods/` | developed (live-validated on 1.21.4/Forge 54.x and 1.20.1/Forge 47.x with official named + SRG bytecode, MC-typed descriptors via compile stubs, and inherited member resolution in v26.10-Alpha.10) |
| `quilt` | Quilt | `Q` | `quilt-mods/` | developed |
| `liteloader` | LiteLoader | `L` | `liteloader-mods/` | developed |

Rules:

- `main` holds only cross-loader material: this README, FACT.md, the extension
  SDK conventions document, and shared Gradle scaffolding. No loader code.
- Every loader branch is based on `main` and carries ONLY its own loader
  support implementation. Cross-loader shared code goes to `main` first, then
  branches pick it up.
- Loader-support extensions for the same loader never coexist on two
  branches; the branch IS the identity of the loader support.

## Versioning

Mirrors the Aprism scheme (FACT.md section 5 of the Aprism repository):

<!-- G   i   t H u   b   @ Ap r i   s  m La b  |    A   p  r i  s mL  a   b  @   S t a  r  sa  i   l   s C   l   o  v e  r -->

- Format: `v<Year>.<minor>[-Alpha <n>]`; `v26` = the 2026 line with ten
  minors `v26.0`-`v26.9`; Alpha 1-Alpha 9 per minor as GitHub Pre-Releases;
  bare number = minor official (GitHub Release); annual edition `v26.2026`
  each December.
- Alpha notation: docs and display use the spaced form (`v26.9-Alpha 2`).
  The dotted form (`v26.9-Alpha.2`) is reserved for contexts where spaces
  are invalid: release tags, artifact filenames, CLI arguments. Manifest
  SemVer stays dotted-lowercase (`26.9.0-alpha.2`).
  <!-- G   itH  u  b @   A   p ri   s m L  a   b | A   p   r i   sm La  b   @   St   a   r   s a   i l  s C l   ov   er -->
- Extension artifact naming follows Aprism FACT.md 9.14:
  `<Purpose>-A<AprismVerRange>-<LoaderKey><LoaderVerRange>-<MCEdit>-<MCVer>.aep`
  e.g. `Fabric-Support-A[26.0,28.0)-Fa[0.16.0,0.20.0)-JE-26.2.aep`.
- Interface contract: monotonic increment only; deprecation allowed with
  notice; never remove/rename.


## Extension anatomy (loader-support .aep)


```
<name>.aep (ZIP)
  aprism.extension.json      # extensionId, version, type, aprismRange,
                             # loaderRange, mcEdit, mcVersion, entrypoint,
                             # provides
  aprismwarp.editor.json     # OPTIONAL (since v26.9-Alpha 2): AprismWarp
                             # editor catalog, schema aprismwarp.aep-editor/v1;
                             # read by AprismWarp, ignored by Aprism runtime
  extension.jar              # entrypoint class + loader bridge code
```


`aprism.extension.json` fields (loader-support):

- `extensionId`: e.g. `fabric-support`
- `version`: extension version (e.g. `26.9.0-alpha.2`), used for dependency
  range matching (since v26.9-Alpha 2)
- `type`: `loader-support`
- `aprismRange`: SemVer range of Aprism versions this extension supports
  (currently `[26.0.0,28.0.0)`)
- `loaderRange`: SemVer range of the target loader runtime (e.g. Fabric
  Loader versions)
- `mcEdit`: `JE` (BE loader-support does not exist per Aprism 9.16)
- `mcVersion`: explicit Minecraft version targeted by this variant (the
  32-variant build system emits one .aep per MC version; null = any)
- `entrypoint`: the `IAprismExtension` implementation class name
- `provides`: capability declarations (optional)


At load time the extension's `onInitialize(ExtensionContext)` registers its
loader key and mod folder via `context.registerLoaderSupport(key, folder)`.
Aprism then scans that folder during mod loading (phase 2), projects the
loader's native manifest to an Aprism manifest, and invokes entrypoints
through the loader's own convention via a bridge shipped with this extension.

## Forge coverage (v26.10-Alpha.10)

Forge-Support targets Forge `54.x` on Minecraft JE `1.21.4` (live-validated
against Forge `1.21.4-54.1.6`) and Forge `47.x` on Minecraft JE `1.20.1`
(live-validated against Forge `1.20.1-47.4.32`), and ships these capabilities:

<!-- G  i  t H  u   b   @  Ap ri s m  L ab | A   p r  i sm La  b @S   t  a  r  sa   i   l   s   Cl o v   e  r -->

- **Inherited member resolution (Alpha.6; interface hierarchy from core
  `v26.10-Alpha.4`):** `OfficialNamedRemapper` walks the runtime superclass
  chain and interface hierarchy (via `ClassSuperResolver`, class-header
  resource reads including direct interfaces, cached, no class initialization)
  when a member is not declared on the bytecode owner. Interface/superinterface
  resolution is unit-tested; the 1.21.4 probe live-exercises the superclass
  `block.properties()` call (owner `Block`, declared on `BlockBehaviour`);
  unresolved hierarchy fails closed.
- **Named-class + SRG-member remap (Alpha.6; hierarchy from core
  `v26.10-Alpha.4`):** `SrgMappings` parses TSRG v2 (`joined.tsrg`);
  `SrgRemapper` maps named classes/descriptors through `OfficialMappings` and
  resolves `m_..._`/`f_..._` members with exact descriptors and fail-closed
  superclass + interface hierarchy traversal. The 1.20.1 probe is compiled
  against official Forge 47.4.32 jars + the real 1.20.1 srg jar and invokes SRG
  members including the inherited `Block.m_60589_()` declared on
  `BlockBehaviour`.
- **Official Forge config binary descriptor alignment (new in Alpha.7,
  requires core `v26.10-Alpha.4`):** added `IConfigSpec` and
  `ForgeConfigSpec implements IConfigSpec<ForgeConfigSpec>`, official
  `ModLoadingContext.registerConfig(ModConfig.Type, IConfigSpec<?>)` and
  `(Type, IConfigSpec<?>, String)` overloads, `ModLoadingContext.getContainer()/
  getActiveNamespace()`, `ModConfig.Type.extension()`, and
  `ForgeConfigSpec.Builder.comment(String)` alongside the varargs overload.
  Only the `registerConfig` call path is covered; full nightconfig/TOML
  behavior is not claimed.
- **MC-typed Forge descriptors via compile-only named stubs (new in Alpha.8):**
  the `mcStubs` source set compiles shim signatures against minimal named
  Minecraft types (never packaged); `AprismClassLoader` applies the same
  official/SRG remapper to extension classes, so the descriptors resolve to
  runtime classes. Added `DeferredRegister.create/createOptional` for
  `ResourceKey` and `ResourceLocation` (item/block/entity kinds only),
  `RegistryObject.getId()/getKey()`, and `RegisterEvent.register(...)` plus
  nested `RegisterHelper` (String/ResourceKey/ResourceLocation forms); event
  dispatch activates `ModLoadingContext` for the String form. Other registry
  kinds and the remaining MC-typed APIs fail closed / remain unclaimed.
- **`@Mod.EventBusSubscriber` scanning (new in Alpha.9):** nested annotation
  matches official defaults (`Dist[]` default both sides, `modid` default "",
  `bus` default FORGE; nested `Bus { FORGE, MOD }`). Raw jar scanning finds
  annotated classes; matching subscribers are registered after mod construction
  and before RegisterEvent/setup dispatch (`Bus.MOD` -> mod bus, `Bus.FORGE` ->
  `MinecraftForge.EVENT_BUS`). `ForgeEventBus.register(Class<?>)` invokes

<!-- G i t  H  ub  @ A  p r is  m L   a   b    |     A   pr  i s m   L   ab  @  St a  r sail   sCl   ov er -->

<!-- G  i  t   Hu  b @A   p  r   i  s  mL   ab   |      Ap   ris   m Lab @   S  t  a  r  s   a i  ls  C   l  o  v e  r -->

  static `@SubscribeEvent` methods only, idempotently; non-static annotated
  methods in subscriber classes are skipped.
- **Per-registry `RegisterEvent` stream + metadata (new in Alpha.10):**
  `ForgeEntrypointHandler` posts one event per supported registry in order
  `minecraft:item`, `minecraft:block`, `minecraft:entity_type`. `RegisterEvent`
  exposes official `getRegistryKey()`, `getForgeRegistry()` and
  `getVanillaRegistry()`; `getVanillaRegistry()` returns the live
  `BuiltInRegistries` object via compile-only `DefaultedRegistry`/
  `BuiltInRegistries` stubs. `DeferredRegister` flushes only on its matching
  registry event; direct `register(...)` calls silently no-op on key mismatch
  like official Forge. `IForgeRegistry` remains a minimal shared handle
  (identity checks pass; official query/name methods are not yet implemented).
- **Official named Minecraft bytecode remap + exact-instance handoff (Alpha.5,
  requires Aprism core `v26.10-Alpha.2` or newer):** `OfficialNamedRemapper`
  maps Mojang named Minecraft classes, fields, methods and descriptors to the
  obfuscated runtime through `OfficialMappings` (`client.txt`), composed with
  the Intermediary remapper by `FallbackRemapper`. On the content path, a mod
  using official `DeferredRegister<Item>` / `DeferredRegister<Block>`,

<!-- Gi t   H   u   b@   A   p   r  i  s   m  L a b      | A p ris m   L   a  b  @   St  a   r  s a i   l   sC   l   o v  e r -->

<!-- G   i  t  H  u b@Ap   r   i s   m L a   b    |     A   p r  is m L   a b @ S t  a  r   s  a i   l s C   l   o  v e  r -->

  `ResourceKey.create`, `ResourceLocation.fromNamespaceAndPath`,
  `Registries.ITEM` / `Registries.BLOCK`, `Item.Properties` and
  `BlockBehaviour.Properties` constructs real named `Item` / `Block` instances
  whose bytecode is remapped and executed. `ForgeCoverageBridge` hands those
  live instances to `GameRegistries`, `GameContentBindingInstaller` registers
  that exact object (validating its runtime type), and `ForgeContentProperties`
  reads back the real item/block properties (1.21.4 and 1.20.1 layouts). Raw
  string-token probes keep the synthetic path.
- **Official Forge binary raw deferred content surface (Alpha.4, preserved):**
  `RegistryObject<T>` is `final`, implements `Supplier<T>`, and exposes the

<!-- G i   t   Hu  b  @   A  p   r  i   s   m   L a b     |      Ap  r   i sm  L ab @  S t a  r   s a i l   s   Clov  e  r -->

<!-- G i t   H  ub   @ Ap r i s m  La   b    |    A p   r i   s   m L  a b   @  S t ar   s  ai l   sC l   o v   e   r -->

  official no-MC-typed descriptors `get`, `isPresent`, `orElse`, `orElseGet`,
  `orElseThrow`, `stream`, `ifPresent`, `filter`, `map`, `flatMap`, `lazyMap`,
  `equals`, `hashCode`; `DeferredRegister<T>` exposes official
  `create(IForgeRegistry, String)`, `register(String, Supplier)`,
  `register(IEventBus)` and `getEntries(): Collection` (immutable snapshot);
  `RegisterEvent` implements `IModBusEvent`; `ForgeRegistries` keeps raw
  `IForgeRegistry` constants. A mod compiled only against official Forge
  54.1.6 jars (plus the real MC 1.21.4 srg jar at compile time for javac
  overload resolution; no non-Forge `net/minecraft/*` bytecode references)
  uses raw `(IForgeRegistry)` casts to register `probe_item` / `probe_block`
  through `DeferredRegister` on the live runtime.
  <!-- G i   t H   u  b @A  p   r   i sm  L a b | A   p r is m L  ab @   S t a   r   s   ai  l sC   l o  v  e r -->
- **Official Forge binary lifecycle/event-bus surface (Alpha.3):** constructor
  injection for the official `(FMLJavaModLoadingContext)` form
  (`FMLJavaModLoadingContext` extends `ModLoadingContext`); EventBus 6.2.33
  `IEventBus` descriptors (`addListener(Consumer)` /
  `(EventPriority, Consumer)` / `(EventPriority, boolean, Consumer)` /
  `(EventPriority, boolean, Class, Consumer)`, `addGenericListener`,
  `post(Event)`, `post(Event, IEventBusInvokeDispatcher)`, `fire`,
  `start`/`shutdown`), with typetools `0.6.3` (bundled, Apache-2.0) resolving
  event types from method references; official lifecycle hierarchy
  (`ModLifecycleEvent` -> `ParallelDispatchEvent` -> setup events) with
  `enqueueWork` returning `CompletableFuture`; `Event.getPhase()/setPhase()/
  cancel()` and `EventPriority.MONITOR`; idempotent `register(target)`.
- **Forge-convention shim coverage (Alpha.2, preserved):** `@Mod` discovery
  with legacy `(IEventBus, ModContainer)` / `(IEventBus)` / no-arg
  constructors, `@SubscribeEvent` auto-registration, lifecycle order
  `RegisterEvent` -> `FMLCommonSetupEvent` -> `RegisterCommandsEvent` ->
  `InterModEnqueueEvent` -> `InterModProcessEvent` -> `FMLClientSetupEvent` ->
  `FMLLoadCompleteEvent`.
- `ForgeEventBus` priority ordering, cancellation with `receiveCanceled`,
  boolean `post`, `unregister`, and annotation-driven registration.
- `DeferredRegister` / `RegistryObject` / `ForgeRegistries` / `RegisterEvent`
  bridged through `ForgeCoverageBridge` into Aprism's live typed item, block,
  and entity registries; accepted content binds into Minecraft's registries
  before freeze.
- `RegisterCommandsEvent` -> host `CommandRegistration`, payload channels ->
  host `NetworkRegistry`, resource reload -> `ResourceReloadRegistry`, and a
  simplified `ForgeConfigSpec` / `ModConfig` persistence subsystem.
- Every bridge registration returns an `AdapterReport`; missing host services
  fail closed (`CAPABILITY_UNAVAILABLE`), with `SURFACE_CLOSED` and
  `DUPLICATE_ID` for closed windows and duplicate ids.


**Live evidence (2026-12-24):**


- **Minecraft 1.21.4 / Forge 54.1.6:** obfuscated client with core
  `v26.10-Alpha.4` agent, Intermediary + official mappings, `side=client`,
  Alpha.10 `.aep`, updated `officialforge-1.0.0.jar` and Alpha.2 shim probe
  `forgelive-1.0.0.jar`: `phase=LOADED`, `okCount=3`, `failureCount=0`,
  `forge-support` `26.10.0-alpha.10`, `Loaded 3, failed 0`. Probe logs
  `keyItemPresent=true keyItemId=officialforge:key_item
  keyItemKey=ResourceKey[minecraft:item / officialforge:key_item]
  keyItemMaxStack=8 keyEquals=true` plus existing named item/block and
  inherited `Block.properties()` output; host readback includes
  `officialforge:key_item` maxStack=8, `officialforge:direct_item` maxStack=4,
  `officialforge:helper_item` maxStack=2, and `Content binding: 7/7 unit(s)
  bound to the live registries`; forgelive remains `64` / `1.5` / `6.0`; main
  menu reached (`Sound engine started`). Subscriber markers:
  `[officialforge] subscriber MOD setup phase=NORMAL` and
  `[officialforge] subscriber FORGE commands`. Register-event markers:
  `[officialforge] registerEvent key=minecraft:item forgePresent=true
  forgeIsItems=true forgeIsBlocks=false forgeIsEntities=false
  vanillaPresent=true vanillaClass=jl` plus matching `minecraft:block` and
  `minecraft:entity_type` lines.
  <!-- Gi   t   H   ub   @   Ap r  i  sm  L ab | A  p r   i   sm L   ab   @S  t   a   r  s   ai   l s   C   l o  ver -->
- **Minecraft 1.20.1 / Forge 47.4.32:** obfuscated client launched with core
  `v26.10-Alpha.4` agent, official `1.20.1-client.txt` + TSRG v2 `joined.tsrg`
  (`srgMappings=`), `side=client`, Alpha.10 `.aep` for `[47.0.0,48.0.0)`, and
  `officialforge-1.0.0.jar` (source `live-test/OfficialForgeSrgMod.java`,
  compiled against Forge 47.4.32 jars + real 1.20.1 srg jar): `phase=LOADED`,
  `okCount=2`, `failureCount=0`, `Loaded 2, failed 0`. Probe logs
  `keyItemPresent=true keyItemId=officialforge:key_item
  keyItemKey=ResourceKey[minecraft:item / officialforge:key_item]
  keyItemMaxStack=8` plus existing named-class + SRG output; host readback
  includes `officialforge:key_item` maxStack=8,
  `officialforge:direct_srg_item` maxStack=64,
  `officialforge:helper_srg_item` maxStack=64 and `Content binding: 5/5
  unit(s) bound to the live registries`; main menu reached (`Sound engine
  started`). Subscriber markers: `[officialforge-srg] subscriber MOD setup
  phase=NORMAL` and `[officialforge-srg] subscriber FORGE commands`.
  Register-event markers: `[officialforge-srg] registerEvent key=minecraft:item
  forgePresent=true forgeIsItems=true forgeIsBlocks=false
  forgeIsEntities=false vanillaPresent=true vanillaClass=gy` plus matching
  block/entity_type lines.
- Unit/E2E suite: Forge 41 tests, 0 failures, 0 skipped; core 778 tests,
  0 failures, 0 errors (4 skipped).

**Capability boundary (v26.10-Alpha.10):** Alpha.10 proves **per-registry
`RegisterEvent` dispatch with official registry-key/forge/vanilla metadata
getters and a live vanilla `BuiltInRegistries` object** on both live targets;
Alpha.9 proves **`@Mod.EventBusSubscriber` scanning/registration with static MOD
and FORGE bus listener dispatch**; Alpha.8 proves **MC-typed Forge descriptors
via compile-only named stubs + loader extension-class remapping**
(`DeferredRegister.create/createOptional` for `ResourceKey` and
`ResourceLocation`, `RegistryObject.getId()/getKey()`, `RegisterEvent`
`register(ResourceKey, ResourceLocation, Supplier)` /
`register(ResourceKey, Consumer<RegisterHelper>)` and `RegisterHelper`) for
item/block/entity registry kinds, plus prior hierarchy, config descriptor and
SRG surfaces — not arbitrary official Forge mod compatibility. Other registry
kinds fail closed. `getForgeRegistry()` returns the non-null shared
`ForgeRegistries` handle, but `IForgeRegistry` still lacks its official
query/name surface (`getRegistryKey`, ResourceLocation-returning
`getRegistryName`, `getValue/containsKey/getKey/getEntries`). Still not
implemented: `DeferredRegister` `RegistryHolder`/TagKey forms, `makeRegistry`,
`key`, tag-key helpers, `RegistryObject.getHolder()`,
`BuildCreativeModeTabContentsEvent`, and full nightconfig `IConfigSpec`
methods. Subscriber classes must use static `@SubscribeEvent` methods; empty

<!-- Git H   u   b @  A p  r   i smL a   b    |     A   p ri   s m   L a b@S   t a r  s   a  il sC lov  e  r -->

<!-- Gi   t   Hu b@   A p r  i  s m   L   a   b   |   Ap   r i  s  mL a b  @ S   ta   r   s a   i   l s Cl   o   v  e   r -->

annotation `modid` matches the scanned mod; Dist filter applies to current side.
Missing/unknown runtime hierarchy fails closed; SRG mapping covers TSRG v2
member names with named classes only (no old SRG class names
`net/minecraft/src/C_...`). Prior boundaries also remain: synchronous
`enqueueWork`, coarse `addGenericListener` filtering, ignored
`IEventBusInvokeDispatcher`, no `SimpleChannel` / Brigadier tree / TOML config
round-trip / full nightconfig/TOML config behavior; `aprism-status.json`
reflects discovery/load only; only 1.21.4/Forge 54.x and 1.20.1/Forge 47.x are
live-validated (the other five `.aep` files are packaging targets); both live
launches passed `side=client`. Missing blockstate/model warnings for probe
content are expected. See
[docs/release-notes/forge/v26.10-Alpha.10.md](docs/release-notes/forge/v26.10-Alpha.10.md)
for full evidence excerpts and boundaries.

<!-- G  i tHu b @   A  pr i  sm   L a   b |    A pr  i   s  m  L  a b@  St a r  s  a i   l  s   C  l o v   e  r -->

<!-- G  i   t   Hu b@   A p r ism   La  b   |     A  pr  i  sm  L a b @ S  t a r s   a  i l  s   C   l   o   ver -->

<!-- G i   t H u   b  @   A   pr  i  s   m L   a  b      |      Ap  ris   m La  b@S t   ar  s a   i  l s   C l o v  er -->

<!-- G i   t H   u  b@ A  p  r   i  sm   L  a b | A  p  ris   m  L a  b@ S t   a  r   s  ai   l  s  C   lo v er -->


## Build & verify


Each loader branch is a self-contained Gradle build. From the branch root:


```
./gradlew build          # compile + tests
./gradlew packageAep     # assemble the .aep (packaging plugin from Aprism)
```

The packaging plugin and Aprism API/manifest dependencies are consumed from
the Aprism build (`pluginManagement.includeBuild` in the branch's
settings.gradle). Signed commits + signed tags are mandatory
(Conventional Commits).

## Release & signing

- Tags: loader-prefixed, `<loader>/v26.9-Alpha.<n>` (and bare
  `<loader>/v26.9` for minor officials), SSH-signed. The loader prefix
  disambiguates same-version tags across the five loader branches; the version
  number itself mirrors the Aprism scheme unchanged. Example:
  `forge/v26.9-Alpha.2`. Current Forge line: `v26.10-Alpha.10` (signed
  Pre-Release; earlier line: `v26.9-Alpha 2`).
- Artifacts: the `.aep`, `checksums.txt` (SHA-256), cosign keyless signature
  (`.sig` + `.bundle`), CycloneDX SBOM; published as GitHub Pre-Releases for
  Alpha builds and GitHub Releases for officials.
- Verify after download: checksum match, then
  `cosign verify-blob <name>.aep --bundle <name>.aep.bundle
  --certificate-identity-regexp https://github.com/AprismLab/AprismRefract
  --certificate-oidc-issuer https://token.actions.githubusercontent.com`.

## Relationship to Aprism

- Aprism core (agent, classloader, runtime, Mixin, remap, packaging) stays in
  the Aprism repository. Since the loader-support extraction (Aprism
  v26.1-Alpha 6 seam, completed at AprismRefract v26.0-Alpha 2) the core ships
  only the `LoaderEntrypointHandler` SPI + registry and the Aprism-native
  fallback; it no longer carries any loader-specific translation.
- Each loader branch here supplies its OWN translation layer: the entrypoint
  bridge, the loader API shim interfaces (`net.fabricmc.api.*`,
  `net.neoforged.fml.common.Mod`, `net.minecraftforge.fml.common.Mod`,
  `com.mumfrey.liteloader.core.LiteMod`), the `LoaderEntrypointHandler`
  implementation, and the `.aep` packaging. See
  [docs/extraction-architecture.md](docs/extraction-architecture.md) for the
  seam design and [docs/extension-sdk-conventions.md](docs/extension-sdk-conventions.md)
  for the normative split.
- Version alignment: an AprismRefract `v26.<minor>-Alpha <n>` is built against
  the Aprism core alignment recorded in its `gradle.properties` at build time
  (dynamic alignment; currently Aprism `v26.10-Alpha.4`, covered by
  `aprismRange` `[26.0.0,28.0.0)`).

<!-- G   it  H u   b@Ap  ri  s   mL a  b  | A p r  i  s   m   L a   b@  St   ar s  a  i  l s  Cl ove   r -->




<!-- GitH  ub@   A   pr i s mLab | A   p  ri  smL   a b   @  S  tar  s a i   l   s  C l o  ve  r -->

