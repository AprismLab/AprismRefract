# Forge-Support live probes (`forgelive` / `officialforge`)

## Alpha.2 shim coverage probe — `ForgeLiveMod.java`

`ForgeLiveMod.java` is the shim-surface coverage probe used since
v26.10-Alpha.2. It deliberately references **only** the extension's
`net.minecraftforge.*` shim and the Aprism API — no official Minecraft
classes — so it runs on a genuine obfuscated 1.21.4 client and exercises
@Mod discovery, lifecycle events, DeferredRegister, priority/cancel bus,
command window, payload delivery and config persistence. It is re-run as a
regression probe on v26.10-Alpha.10 alongside `officialforge`.

## Alpha.6 official Forge 1.21.4 binary probe — `OfficialForgeMod.java`

`OfficialForgeMod.java` is the **official Forge 1.21.4 binary** probe for
Alpha.6. It is compiled against the official Forge 54.1.6 artifacts plus the
real Minecraft 1.21.4 srg jar (never against Aprism's shim) and is dropped
unchanged into `forge-mods/`. Unlike Alpha.4's raw probe, its bytecode contains
Mojang-named `net/minecraft/*` references, which the Aprism `v26.10-Alpha.4`
core agent remaps to the obfuscated runtime. It also calls the inherited
`Block.properties()` method (owner `Block`, declared on `BlockBehaviour`) to
exercise superclass-chain member resolution. It exercises:

- `(FMLJavaModLoadingContext)` constructor injection + `getModEventBus()`;
- `IEventBus.addListener(Consumer)`, `(EventPriority, Consumer)`,
  `(EventPriority, boolean, Consumer)`, and
  `(EventPriority, boolean, Class, Consumer)`;
- `IEventBus.register(Object)` + `@SubscribeEvent`;
- `IEventBus.post(Event)` on `MinecraftForge.EVENT_BUS`;
- `Event#getPhase()`;
- `ParallelDispatchEvent#enqueueWork(Runnable)` returning `CompletableFuture`;
- `DeferredRegister.create((IForgeRegistry) ForgeRegistries.ITEMS, ...)` /
  `BLOCKS` with `register(String, Supplier)`, `register(IEventBus)`,
  `getEntries()`;
- named `Item` / `Block` construction through `Item.Properties.stacksTo(16)
  .setId(key)` and `BlockBehaviour.Properties.of().strength(2.25F, 7.5F)
  .setId(key)`, with `ResourceKey.create(Registries.ITEM/BLOCK,
  ResourceLocation.fromNamespaceAndPath(...))`;
- named property getters (`getDefaultMaxStackSize`, `getExplosionResistance`),
  inherited `Block.properties()` and `RegistryObject<T>` helpers (`isPresent`,
  `get`, `orElse`, `orElseGet`, `ifPresent`, `filter`, `map`, `flatMap`,
  `lazyMap`, `stream`, `equals`).

<!-- Git   H u   b@  A p  r  is m  L   a   b  |     A   p  rism   L   a b   @ S  t a   rs   ai l   sC   l   o  v er -->

<!-- G  it H   u   b@  A  p   r   ismL a   b    |       Ap r  i s m L a   b  @S t  a  r  s   a  il s C  lov   e   r -->


### Compile against official Forge 54.1.6 + compile-time MC srg jar

<!-- G   i  tH ub   @A   p  ri s   m   La  b | A p r   i  s  m  L ab   @   S t   a r  s   a i   l   sC   l   ov   e  r -->

Set `$mdlLibs` to your MDL/Forge library cache. The five jars below are the
official universal/FML/eventbus artifacts; the real Minecraft 1.21.4 srg jar
is added **only at compile time** so `javac` resolves official Minecraft named
types (`Item`, `Block`, `ResourceKey`, `ResourceLocation`, `Registries`) and
the `DeferredRegister` overloads. No Aprism jar or shim is on this classpath.


```powershell
$mdlLibs = "$env:LOCALAPPDATA\mdl\libraries\net\minecraftforge"
$srg = "$env:LOCALAPPDATA\mdl\libraries\net\minecraft\client\1.21.4-20241203.161809\client-1.21.4-20241203.161809-srg.jar"
$cp = @(
  "$mdlLibs\forge\1.21.4-54.1.6\forge-1.21.4-54.1.6-universal.jar",
  "$mdlLibs\fmlcore\1.21.4-54.1.6\fmlcore-1.21.4-54.1.6.jar",
  "$mdlLibs\fmlloader\1.21.4-54.1.6\fmlloader-1.21.4-54.1.6.jar",
  "$mdlLibs\javafmllanguage\1.21.4-54.1.6\javafmllanguage-1.21.4-54.1.6.jar",
  "$mdlLibs\eventbus\6.2.33\eventbus-6.2.33.jar",
  $srg
) -join ';'
javac --release 21 -cp $cp -d build\live-test\officialforge\classes live-test\OfficialForgeMod.java
javap -v -p -cp build\live-test\officialforge\classes officialforge.OfficialForgeMod |
  Select-String 'net/minecraft/(world/item/Item|world/level/block/Block|resources/ResourceKey|resources/ResourceLocation|core/registries/Registries)'
# Expected: named MC references are present (they are remapped at runtime).
```


Add `META-INF/mods.toml` with `modLoader="javafml"`,
`loaderVersion="[54,)"`, `modId="officialforge"` and `version="1.0.0"`, then
package the classes + toml into `officialforge-1.0.0.jar` and place it in
`<instance>/forge-mods/` alongside the
`Forge-Support-A[26.0,28.0)-Fo[54.0.0,55.0.0)-JE-1.21.4.aep` in
`<instance>/aprism-extensions/`. The srg jar is **not** copied to the runtime
classpath.

Expected log markers:

```text
[officialforge] ctor param=FMLJavaModLoadingContext bus=com.aprism.refract.forge.ForgeEventBus@...
[officialforge] content queued entries=1 itemPresent=false itemOrElseNull=true itemOrElseGetNull=true getThrewBeforeRegister=true
[officialforge] global ProbeEvent listener note=global-consumer
[officialforge] post-custom-event done
[officialforge] content RegisterEvent preFlush itemPresent=false itemAbsent=true entries=1
[officialforge] named item constructed class=cwm maxStack=16
[officialforge] named block constructed class=djn inheritedProperties=dwx$d@... explosionResistance=7.5
[officialforge] HIGH listener setup phase=HIGH
[officialforge] addListener(Consumer) setup phase=NORMAL
[officialforge] content postFlush itemPresent=true itemClass=cwm itemMaxStack=16 blockPresent=true blockClass=djn inheritedProperties=dwx$d@... blockExplosionResistance=7.5 keyItemPresent=true keyItemId=officialforge:key_item keyItemKey=ResourceKey[minecraft:item / officialforge:key_item] keyItemMaxStack=8 keyEquals=true entries=1 streamCount=1 ifPresent=true filterMatch=true filterMiss=false mappedMaxStack=16 flatMapped=64 lazyMapped=17 equalsEntry=true
[officialforge] enqueueWork ran on ...
[officialforge] enqueueWork futureDone=true
[officialforge] @SubscribeEvent FMLCommonSetupEvent count=1 phase=NORMAL
[officialforge] LOW receiveCanceled listener setup phase=LOW
[officialforge] subscriber MOD setup phase=NORMAL
[officialforge] subscriber FORGE commands
[officialforge] registerEvent key=minecraft:item forgePresent=true forgeIsItems=true forgeIsBlocks=false forgeIsEntities=false vanillaPresent=true vanillaClass=jl
[officialforge] registerEvent key=minecraft:block forgePresent=true forgeIsItems=false forgeIsBlocks=true forgeIsEntities=false vanillaPresent=true vanillaClass=jl
[officialforge] registerEvent key=minecraft:entity_type forgePresent=true forgeIsItems=false forgeIsBlocks=false forgeIsEntities=true vanillaPresent=true vanillaClass=jl
```

<!-- Gi   t  Hu b@ Ap ri  smL  a b | A p  rism   L a   b  @S   ta  rs a i   l   s  C lo  v  e   r -->


Host lines expected: `Content binding: 7/7 unit(s) bound to the live
registries`, readbacks for `officialforge:probe_item` maxStack=16,
`officialforge:key_item` maxStack=8, `officialforge:direct_item` maxStack=4,
`officialforge:helper_item` maxStack=2 and `officialforge:probe_block`
destroyTime=2.25 explosionResistance=7.5, and `Loaded 3, failed 0`. The
forgelive regression entry still reads back `64`, `1.5`, `6.0`. The
`Missing model for variant: 'officialforge:probe_block#'` warning is expected
(content registered without client assets).


Bounded claim: this proves the listed named `Item` / `Block` bytecode remap
(including inherited `Block.properties()`), exact-instance registration,
Alpha.9 MC-typed `DeferredRegister.create(ResourceKey, String)`,
`RegistryObject.getId()/getKey()` and `RegisterEvent.register(...)` /
`RegisterHelper` on the item path, Alpha.9 `@Mod.EventBusSubscriber` MOD and
FORGE static subscriber discovery/registration, Alpha.10 per-registry
`RegisterEvent` stream with `getRegistryKey()` / `getForgeRegistry()` identity /
non-null live `getVanillaRegistry()` and prior lifecycle/event-bus and raw
content surfaces only. Named remap resolves
declared owner members first, then the runtime superclass + interface hierarchy
(interface/superinterface traversal is unit-tested; this probe exercises the
superclass `properties()` call); unresolved hierarchy fails closed. Official
Forge mods that rely on other Minecraft named APIs, SRG names on this target,
unsupported MC-typed `DeferredRegister` overloads, `RegistryObject.getHolder`,
`SimpleChannel`, full nightconfig `IConfigSpec` / `ForgeConfigSpec`,
`BuildCreativeModeTabContentsEvent` or `IForgeRegistry` query/name methods
(`getRegistryKey`, ResourceLocation `getRegistryName`, `getValue`, `containsKey`,
`getKey`, `getEntries`) are not proven by this probe and remain future cuts.
Subscriber classes with non-static `@SubscribeEvent` methods are not registered
by class-target scanning.

## Alpha.6 official Forge 1.20.1 named-class + SRG probe — `OfficialForgeSrgMod.java`

`OfficialForgeSrgMod.java` is the official Forge 1.20.1 (Forge `47.4.32`)
binary probe for Alpha.6. It is compiled against the official Forge 47.4.32
jars plus the real Minecraft 1.20.1 srg jar; its bytecode uses Mojang named
classes and SRG member names (`m_41487_`, `m_41459_`, `m_284310_`, `m_60913_`,
`m_7705_`, `m_7325_`) and calls the inherited `Block.m_60589_()` declared on
`BlockBehaviour`. The runtime launch needs core `v26.10-Alpha.4` with both
`officialMappings=<1.20.1-client.txt>` and
`srgMappings=<1.20.1-joined.tsrg>`.

<!-- Gi  t   H  ub  @   Ap r  i  s   mL ab      |     A   pr   i s  mL   a  b@  S t  a   r  s  a i  l s Cl o ve r -->

<!-- Gi   t H  ub @ Apr ism  L ab |  A p ris mL ab  @S  t ars  a i  l s Clo ve  r -->

### Compile against official Forge 47.4.32 + 1.20.1 srg jar

```powershell
$mdlLibs = "$env:LOCALAPPDATA\mdl\libraries\net\minecraftforge"
$srg = "$env:LOCALAPPDATA\mdl\libraries\net\minecraft\client\1.20.1-20230612.114412\client-1.20.1-20230612.114412-srg.jar"
$cp = @(
  "$mdlLibs\forge\1.20.1-47.4.32\forge-1.20.1-47.4.32-universal.jar",
  "$mdlLibs\fmlcore\1.20.1-47.4.32\fmlcore-1.20.1-47.4.32.jar",
  "$mdlLibs\fmlloader\1.20.1-47.4.32\fmlloader-1.20.1-47.4.32.jar",
  "$mdlLibs\javafmllanguage\1.20.1-47.4.32\javafmllanguage-1.20.1-47.4.32.jar",
  "$mdlLibs\eventbus\6.0.5\eventbus-6.0.5.jar",
  $srg
) -join ';'
javac --release 17 -cp $cp -d build\live-test\officialforge-srg\classes live-test\OfficialForgeSrgMod.java
```

Create `META-INF/mods.toml` with `modLoader="javafml"`, `loaderVersion="[47,)"`,
`modId="officialforge"` and `version="1.0.0"`, package the classes + toml as
`officialforge-1.0.0.jar`, and place it in `<instance>/forge-mods/` alongside
the `Forge-Support-A[26.0,28.0)-Fo[47.0.0,48.0.0)-JE-1.20.1.aep` in
`<instance>/aprism-extensions/`.

<!-- G  i   t   H  u  b @ A  p  r is m   La  b    |  Apr  i  s   m La  b@  S t a  r   sa   il   s  C l  o   v  e  r -->

<!-- Gi  t   H   ub@  Apri   sm   L a b | Ap  r  is m  L   ab   @S   t a r   s   ai   l  sC lover -->


Expected markers:

```text
[officialforge-srg] ctor bus=com.aprism.refract.forge.ForgeEventBus@...
[officialforge-srg] item constructed class=cfu maxStack=16
[officialforge-srg] block constructed class=cpn descriptionId=block.minecraft.air lootTable=minecraft:blocks/air explosionResistance=7.5
[officialforge-srg] postFlush itemPresent=true itemClass=cfu itemMaxStack=16 blockPresent=true blockClass=cpn blockDescriptionId=block.minecraft.air inheritedLootTable=minecraft:blocks/air blockExplosionResistance=7.5 keyItemPresent=true keyItemId=officialforge:key_item keyItemKey=ResourceKey[minecraft:item / officialforge:key_item] keyItemMaxStack=8
[officialforge-srg] subscriber MOD setup phase=NORMAL
[officialforge-srg] subscriber FORGE commands
[officialforge-srg] registerEvent key=minecraft:item forgePresent=true forgeIsItems=true forgeIsBlocks=false forgeIsEntities=false vanillaPresent=true vanillaClass=gy
[officialforge-srg] registerEvent key=minecraft:block forgePresent=true forgeIsItems=false forgeIsBlocks=true forgeIsEntities=false vanillaPresent=true vanillaClass=gy
[officialforge-srg] registerEvent key=minecraft:entity_type forgePresent=true forgeIsItems=false forgeIsBlocks=false forgeIsEntities=true vanillaPresent=true vanillaClass=gy
```

Host lines expected: `Content binding: 5/5 unit(s) bound to the live
registries`, readbacks for `officialforge:probe_item` maxStack=16,
`officialforge:key_item` maxStack=8, `officialforge:direct_srg_item`
maxStack=64, `officialforge:helper_srg_item` maxStack=64 and
`officialforge:probe_block` destroyTime=2.25 explosionResistance=7.5, and
`Loaded 2, failed 0`. Missing blockstate/model warnings for the probe are expected.

Launch 1.20.1 with core `v26.10-Alpha.4`:

```text
--javaagent:Aprism-v26.10-Alpha.4-JE-26.2.jar=aprismVersion=v26.10-Alpha.4;mcEdit=JE;mcVersion=1.20.1;side=client;gameRoot=<instance>;officialMappings=<1.20.1-client.txt>;srgMappings=<1.20.1-joined.tsrg>
```

Bounded claim: the listed named-class + SRG member surface (content item /
block construction, property getters, inherited `m_60589_`) plus Alpha.9
MC-typed descriptors (`DeferredRegister.create(ResourceKey, String)`,
`RegistryObject.getId()/getKey()`, `RegisterEvent.register(...)` and
`RegisterHelper`) and `@Mod.EventBusSubscriber` MOD/FORGE static subscriber
registration plus Alpha.10 per-registry `RegisterEvent` metadata getters
(non-null live vanilla registry, Forge handle identity) are live-proven on
1.20.1 / Forge 47.4.32 for the item registry path. Old SRG class names,
arbitrary 1.20.1 Forge APIs, unsupported MC-typed Forge descriptors, other
registry kinds and other Forge versions remain unclaimed. Interface hierarchy
traversal exists in core and is unit-tested, but this probe does not contain
an interface-owned inherited call.

<!-- G i  t  H ub @  A p r i s m  L a b |  A pr i sm L ab@ S  t ar  s ai l s C  l o ver -->

## Compile the Alpha.2 shim coverage probe

From the repository root (after building the extension jar):

```powershell
$core = "..\Aprism"
$cp = @(
  "build\libs\AprismRefract-Forge-Support-v26.10-Alpha.10.jar",
  "$core\aprism-api\build\libs\aprism-api-v26.10-Alpha.4.jar",
  "$core\aprism-loader-core\build\libs\aprism-loader-core-v26.10-Alpha.4.jar",
  "$core\aprism-manifest\build\libs\aprism-manifest-v26.10-Alpha.4.jar"
) -join ';'
javac --release 21 -cp $cp -d build\live-test\classes live-test\ForgeLiveMod.java
```

Create `META-INF/mods.toml` with `modId="forgelive"` / `version="1.0.0"`,
package `build\live-test\classes\forgelive\*.class` + the toml as
`forgelive-1.0.0.jar`, and place it in `<instance>/forge-mods/`.

## Run (Minecraft 1.21.4)

Launch with the Aprism `v26.10-Alpha.4` agent, Intermediary + official
mappings, and explicitly pass `side=client` (required for the client lifecycle
dispatch on remapped obfuscated 1.21.4 in this environment):

<!-- Gi tH  u   b  @ A   pr is   m  L   a  b | A   p   ri   s m   L a  b @ St a rs  a  i l   s  C  l  o   v   e  r -->

```text
--javaagent:Aprism-v26.10-Alpha.4-JE-26.2.jar=aprismVersion=v26.10-Alpha.4;mcEdit=JE;mcVersion=1.21.4;side=client;gameRoot=<instance>;mappings=<1.21.4.tiny>;officialMappings=<1.21.4-client.txt>
```

With both probes loaded, expected host lines are `Loaded 3, failed 0`,
`[OK  ] extension forge-support [54.0.0,55.0.0)`, `[OK  ] mod forgelive
1.0.0`, `[OK  ] mod officialforge 1.0.0`, and `aprism-status.json` with
`phase=LOADED`, `okCount=3`, `failureCount=0`. The Alpha.2 probe still emits
`[ForgeLive]` constructor/config/payload lines, `RegisterEvent`,
`FMLCommonSetupEvent`, `deferred item present=true`, `config saved count=7`,
`eventBus post canceled=true`, `RegisterCommandsEvent accepted=true
acceptedIds=[forgelivecmd]`, `InterModEnqueueEvent`, `InterModProcessEvent`,
`FMLClientSetupEvent`, `FMLLoadCompleteEvent`.


`payload sendResult=false` with `deliverCall=true received=true` is expected:
this probe has no network transport attached, so the host refuses `send`
instead of faking delivery, while in-process delivery still reaches the
listener.




<!-- Gi t   H u b@  Apri s   m   L  a b | A  p   r  i  s m  L a b   @S  tars ai  l   s   C lo  v e r -->

