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
| `forge` | Forge | `Fo` | `forge-mods/` | developed (live-validated on 1.21.4/Forge 54.x and 1.20.1/Forge 47.x with official named + SRG bytecode and inherited member resolution in v26.10-Alpha.7) |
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

## Forge coverage (v26.10-Alpha.7)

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
- **Official named Minecraft bytecode remap + exact-instance handoff (Alpha.5,
  requires Aprism core `v26.10-Alpha.2` or newer):** `OfficialNamedRemapper`
  maps Mojang named Minecraft classes, fields, methods and descriptors to the
  obfuscated runtime through `OfficialMappings` (`client.txt`), composed with
  the Intermediary remapper by `FallbackRemapper`. On the content path, a mod
  using official `DeferredRegister<Item>` / `DeferredRegister<Block>`,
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


**Live evidence (2026-12-23):**


- **Minecraft 1.21.4 / Forge 54.1.6:** obfuscated client with core
  `v26.10-Alpha.4` agent, Intermediary + official mappings, `side=client`,
  Alpha.7 `.aep`, updated `officialforge-1.0.0.jar` and Alpha.2 shim probe
  `forgelive-1.0.0.jar`: `phase=LOADED`, `okCount=3`, `failureCount=0`,
  `forge-support` `26.10.0-alpha.7`, `Loaded 3, failed 0`. Probe logs
  `[officialforge] named item constructed class=cwm maxStack=16` and
  `named block constructed class=djn
  inheritedProperties=dwx$d@1a783b5e explosionResistance=7.5` (the
  `properties()` call resolves through `BlockBehaviour`); post-flush
  `itemClass=cwm itemMaxStack=16 blockClass=djn inheritedProperties=dwx$d@...
  mappedMaxStack=16 flatMapped=64 lazyMapped=17 equalsEntry=true`. Host logs
  `Content binding: 4/4 unit(s) bound to the live registries`, readback
  `officialforge:probe_item` maxStack=16 and `officialforge:probe_block`
  destroyTime=2.25 / explosionResistance=7.5; forgelive remains `64` / `1.5` /
  `6.0`; main menu reached (`Sound engine started`).
  <!-- Gi   t   H   ub   @   Ap r  i  sm  L ab | A  p r   i   sm L   ab   @S  t   a   r  s   ai   l s   C   l o  ver -->
- **Minecraft 1.20.1 / Forge 47.4.32:** obfuscated client launched with core
  `v26.10-Alpha.4` agent, official `1.20.1-client.txt` + TSRG v2 `joined.tsrg`
  (`srgMappings=`), `side=client`, Alpha.7 `.aep` for `[47.0.0,48.0.0)`, and
  `officialforge-1.0.0.jar` (source `live-test/OfficialForgeSrgMod.java`,
  compiled against Forge 47.4.32 jars + real 1.20.1 srg jar): `phase=LOADED`,
  `okCount=2`, `failureCount=0`, `Loaded 2, failed 0`. Probe logs
  `[officialforge-srg] item constructed class=cfu maxStack=16` and `block
  constructed class=cpn descriptionId=block.minecraft.air
  lootTable=minecraft:blocks/air explosionResistance=7.5`; post-flush same
  values. Host logs `Content binding: 2/2 unit(s) bound to the live
  registries`, readback `officialforge:probe_item` maxStack=16 and
  `officialforge:probe_block` destroyTime=2.25 / explosionResistance=7.5; main
  menu reached (`Sound engine started`).
- Unit/E2E suite: Forge 34 tests, 0 failures, 0 skipped; core 778 tests,
  0 failures, 0 errors (4 skipped).

**Capability boundary (v26.10-Alpha.7):** Alpha.7 proves **superclass +
interface hierarchy traversal (unit-tested; class-header resource reads and
inherited interface/superinterface resolution)**, the existing live
declared/superclass-inherited surfaces, the narrow official config
`registerConfig(Type, IConfigSpec)` binary descriptor alignment, and Mojang
named-class + TSRG v2 SRG-member remapping for the 1.20.1 content probe — not
arbitrary official Forge mod compatibility. Missing/unknown runtime hierarchy
fails closed; SRG mapping covers TSRG v2 member names with named classes only
(no old SRG class names `net/minecraft/src/C_...`). The 1.20.1 probe exercises
`Item`, `Block`, their `Properties` builders, item/block property getters and
inherited `m_60589_`; it does not claim arbitrary 1.20.1 mods. Prior official
Forge API boundaries remain: `DeferredRegister` overloads taking
`RegistryHolder`/`ResourceKey`/`ResourceLocation`/`TagKey`, `createOptional`,
`makeRegistry`, `key`, `createTagKey`, `addOptionalTagDefaults`,
`getRegistryKey`, `getRegistryName`, official `RegisterEvent.register(...)`/
`getRegistryKey`/`getForgeRegistry`/`getVanillaRegistry`, official
`IForgeRegistry` methods, and `RegistryObject.getId/getKey/getHolder` are not
implemented; `ForgeRegistries` fields remain raw `IForgeRegistry` constants;
`BuildCreativeModeTabContentsEvent` and `@Mod.EventBusSubscriber` scanning are
absent. Prior boundaries also remain: synchronous `enqueueWork`, coarse
`addGenericListener` filtering, ignored `IEventBusInvokeDispatcher`, no
`SimpleChannel` / Brigadier tree / TOML config round-trip / full
nightconfig/TOML config behavior; `aprism-status.json` reflects
discovery/load only; only 1.21.4/Forge 54.x and 1.20.1/Forge 47.x are
live-validated (the other five `.aep` files are packaging targets); both live
launches passed `side=client`. Missing blockstate/model warnings for probe
content are expected. See
[docs/release-notes/forge/v26.10-Alpha.7.md](docs/release-notes/forge/v26.10-Alpha.7.md)
for full evidence excerpts and boundaries.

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
  `forge/v26.9-Alpha.2`. Current Forge line: `v26.10-Alpha.7` (signed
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

