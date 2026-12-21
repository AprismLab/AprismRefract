# Forge-Support live probe (`forgelive`)

`ForgeLiveMod.java` is the minimal probe used for the v26.10-Alpha.2 real
Minecraft 1.21.4 live validation. It deliberately references **only** the
extension's `net.minecraftforge.*` shim and the Aprism API — no official
Minecraft classes — so it runs on a genuine obfuscated 1.21.4 client without
claiming official Forge binary-mod compatibility.

## Compile and package

From the repository root (after building the extension jar):

```powershell
$core = "..\Aprism"
$cp = @(
  "build\libs\AprismRefract-Forge-Support-v26.10-Alpha.2.jar",
  "$core\aprism-api\build\libs\aprism-api-v26.10-Alpha.1.jar",
  "$core\aprism-loader-core\build\libs\aprism-loader-core-v26.10-Alpha.1.jar",
  "$core\aprism-manifest\build\libs\aprism-manifest-v26.10-Alpha.1.jar"
) -join ';'
javac -cp $cp -d build\live-test\classes live-test\ForgeLiveMod.java
```

Create `META-INF/mods.toml` alongside the classes:

```toml
modLoader="javafml"
loaderVersion="[54,)"
license="Apache-2.0"

[[mods]]
modId="forgelive"
version="1.0.0"
displayName="Forge Live Probe"
description="Aprism Forge-Support live coverage probe"
```

Package `build\live-test\classes\forgelive\*.class` and `META-INF/mods.toml`
as `forgelive-1.0.0.jar`, place it in `<instance>/forge-mods/`, and place the
`Forge-Support-A[26.0,28.0)-Fo[54.0.0,55.0.0)-JE-1.21.4.aep` in
`<instance>/aprism-extensions/`.

## Run (Minecraft 1.21.4)

Launch with the Aprism `v26.10-Alpha.1` agent, Intermediary + official
mappings, and explicitly pass `side=client` (required for the client lifecycle
dispatch on remapped obfuscated 1.21.4 in this environment):

```text
--javaagent:Aprism-v26.10-Alpha.1-JE-26.2.jar=aprismVersion=v26.10-Alpha.1;mcEdit=JE;mcVersion=1.21.4;side=client;gameRoot=<instance>;mappings=<1.21.4.tiny>;officialMappings=<1.21.4-client.txt>
```

Expected log markers include `[ForgeLive]` constructor/config/payload lines,
`RegisterEvent`, `FMLCommonSetupEvent`, `deferred item present=true` and
`block present=true`, `config saved count=7`, `eventBus post canceled=true`,
`RegisterCommandsEvent accepted=true acceptedIds=[forgelivecmd]`,
`InterModEnqueueEvent`, `InterModProcessEvent`, `FMLClientSetupEvent`, and
`FMLLoadCompleteEvent`, plus host `Content binding: 2/2 unit(s) bound to the
live registries` and `aprism-status.json` with `phase=LOADED`, `okCount=2`,
`failureCount=0`.

`payload sendResult=false` with `deliverCall=true received=true` is expected:
this probe has no network transport attached, so the host refuses `send`
instead of faking delivery, while in-process delivery still reaches the
listener.