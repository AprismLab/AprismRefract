# Forge-Support live probes (`forgelive` / `officialforge`)

## Alpha.2 shim coverage probe — `ForgeLiveMod.java`

`ForgeLiveMod.java` is the shim-surface coverage probe used since
v26.10-Alpha.2. It deliberately references **only** the extension's
`net.minecraftforge.*` shim and the Aprism API — no official Minecraft
classes — so it runs on a genuine obfuscated 1.21.4 client and exercises
@Mod discovery, lifecycle events, DeferredRegister, priority/cancel bus,
command window, payload delivery and config persistence. It is re-run as a
regression probe on v26.10-Alpha.3 alongside `officialforge`.

## Alpha.3 official Forge binary probe — `OfficialForgeMod.java`

`OfficialForgeMod.java` is the first **official Forge 1.21.4 binary** probe.
It is compiled **only** against the official Forge 54.1.6 artifacts (never
against Aprism's shim) and is then dropped unchanged into `forge-mods/`.
It uses official Forge API descriptors for:

- `(FMLJavaModLoadingContext)` constructor injection + `getModEventBus()`;
- `IEventBus.addListener(Consumer)`, `(EventPriority, Consumer)`,
  `(EventPriority, boolean, Consumer)`, and
  `(EventPriority, boolean, Class, Consumer)`;
- `IEventBus.register(Object)` + `@SubscribeEvent`;
- `IEventBus.post(Event)` on `MinecraftForge.EVENT_BUS`;
- `Event#getPhase()`;
- `ParallelDispatchEvent#enqueueWork(Runnable)` returning `CompletableFuture`.

### Compile against official Forge 54.1.6 only

Set `$mdlLibs` to your MDL/Forge library cache (the five jars below are the
official universal/FML/eventbus artifacts; no Aprism jar is on this
classpath):

```powershell
$mdlLibs = "$env:LOCALAPPDATA\mdl\libraries\net\minecraftforge"
$cp = @(
  "$mdlLibs\forge\1.21.4-54.1.6\forge-1.21.4-54.1.6-universal.jar",
  "$mdlLibs\fmlcore\1.21.4-54.1.6\fmlcore-1.21.4-54.1.6.jar",
  "$mdlLibs\fmlloader\1.21.4-54.1.6\fmlloader-1.21.4-54.1.6.jar",
  "$mdlLibs\javafmllanguage\1.21.4-54.1.6\javafmllanguage-1.21.4-54.1.6.jar",
  "$mdlLibs\eventbus\6.2.33\eventbus-6.2.33.jar"
) -join ';'
javac --release 21 -cp $cp -d build\live-test\officialforge\classes live-test\OfficialForgeMod.java
```

Add `META-INF/mods.toml` with `modId="officialforge"` and
`version="1.0.0"`, then package the classes + toml into
`officialforge-1.0.0.jar` and place it in `<instance>/forge-mods/` alongside
the `Forge-Support-A[26.0,28.0)-Fo[54.0.0,55.0.0)-JE-1.21.4.aep` in
`<instance>/aprism-extensions/`. No Aprism shim, Minecraft class or MCP
mapping is used at compile time.

Expected log markers:

```text
[officialforge] ctor param=FMLJavaModLoadingContext bus=com.aprism.refract.forge.ForgeEventBus@...
[officialforge] global ProbeEvent listener note=global-consumer
[officialforge] post-custom-event done
[officialforge] HIGH listener setup phase=HIGH
[officialforge] addListener(Consumer) setup phase=NORMAL
[officialforge] enqueueWork ran on ...
[officialforge] enqueueWork futureDone=true
[officialforge] @SubscribeEvent FMLCommonSetupEvent count=1 phase=NORMAL
[officialforge] LOW receiveCanceled listener setup phase=LOW
```

Bounded claim: this proves the listed official-binary lifecycle/event-bus
surface only. Official Forge mods that touch Minecraft classes, mapped/SRG
members, `DeferredRegister`, `SimpleChannel` or night-config `ForgeConfigSpec`
are not yet proven by this probe and remain future cuts.

## Compile the Alpha.2 shim coverage probe

From the repository root (after building the extension jar):

```powershell
$core = "..\Aprism"
$cp = @(
  "build\libs\AprismRefract-Forge-Support-v26.10-Alpha.3.jar",
  "$core\aprism-api\build\libs\aprism-api-v26.10-Alpha.1.jar",
  "$core\aprism-loader-core\build\libs\aprism-loader-core-v26.10-Alpha.1.jar",
  "$core\aprism-manifest\build\libs\aprism-manifest-v26.10-Alpha.1.jar"
) -join ';'
javac --release 21 -cp $cp -d build\live-test\classes live-test\ForgeLiveMod.java
```

Create `META-INF/mods.toml` with `modId="forgelive"` / `version="1.0.0"`,
package `build\live-test\classes\forgelive\*.class` + the toml as
`forgelive-1.0.0.jar`, and place it in `<instance>/forge-mods/`.

## Run (Minecraft 1.21.4)

Launch with the Aprism `v26.10-Alpha.1` agent, Intermediary + official
mappings, and explicitly pass `side=client` (required for the client lifecycle
dispatch on remapped obfuscated 1.21.4 in this environment):

```text
--javaagent:Aprism-v26.10-Alpha.1-JE-26.2.jar=aprismVersion=v26.10-Alpha.1;mcEdit=JE;mcVersion=1.21.4;side=client;gameRoot=<instance>;mappings=<1.21.4.tiny>;officialMappings=<1.21.4-client.txt>
```

With both probes loaded, expected host lines are `Loaded 3, failed 0`,
`[OK  ] extension forge-support [54.0.0,55.0.0)`, `[OK  ] mod forgelive
1.0.0`, `[OK  ] mod officialforge 1.0.0`, and `aprism-status.json` with
`phase=LOADED`, `okCount=3`, `failureCount=0`. The Alpha.2 probe still emits
`[ForgeLive]` constructor/config/payload lines, `RegisterEvent`,
`FMLCommonSetupEvent`, `deferred item present=true`, `config saved count=7`,
`eventBus post canceled=true`, `RegisterCommandsEvent accepted=true
acceptedIds=[forgelivecmd]`, `InterModEnqueueEvent`, `InterModProcessEvent`,
`FMLClientSetupEvent`, `FMLLoadCompleteEvent`, and host `Content binding: 2/2
unit(s) bound to the live registries`.

`payload sendResult=false` with `deliverCall=true received=true` is expected:
this probe has no network transport attached, so the host refuses `send`
instead of faking delivery, while in-process delivery still reaches the
listener.