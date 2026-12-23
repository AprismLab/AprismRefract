# AprismRefract（简体中文说明）

> 英文版为规范版本：[README.md](README.md)。
> 若两版有出入，以英文版为准。

<!-- GitHub@NDBlockConnect | BlockConnect@StarsailsClover -->

Aprism | 加载器支持 `.aep` 扩展，使 Aprism Loader 能够加载为其他
Minecraft 模加载器（Fabric、NeoForge、Forge、Quilt、LiteLoader）设计的
模组，并让它们协同工作。

> 作者：BlockConnect@StarsailsClover | 许可证：Apache-2.0
> [Aprism](https://github.com/AprismLab/Aprism) 的配套仓库。

## 本仓库是什么

Aprism Loader 是原生的，并不原生理解其他加载器的模组格式。加载器支持
完全通过 Aprism 扩展（`.aep`，类型 `loader-support`）交付。本仓库就是
这些扩展的所在地。每个加载器拥有自己的**分支**；Aprism 核心保留在
Aprism 仓库中。

## 分支模型（每分支一个加载器）

| 分支 | 加载器 | 加载器键 | 模组文件夹 | 状态 |
|---|---|---|---|---|
| `main` | 共享骨架、文档、扩展 SDK 规范 | - | - | 基础 |
| `fabric` | Fabric | `Fa` | `fabric-mods/` | 已开发（自 Aprism 迁移） |
| `neoforge` | NeoForge | `N` | `neoforge-mods/` | 已开发 |
| `forge` | Forge | `Fo` | `forge-mods/` | 已开发（v26.10-Alpha.4 完成官方 Forge 二进制生命周期与 raw 延迟内容探针 1.21.4 实机验证） |
| `quilt` | Quilt | `Q` | `quilt-mods/` | 已开发 |
| `liteloader` | LiteLoader | `L` | `liteloader-mods/` | 已开发 |

规则：

- `main` 只保存跨加载器内容：本 README、FACT.md、扩展 SDK 规范文档和
  共享 Gradle 脚手架。不含加载器代码。
- 每个加载器分支基于 `main`，只携带自己的加载器支持实现。跨加载器共享
  代码先进入 `main`，再由各分支获取。
- 同一加载器的加载器支持扩展从不在两个分支上共存；分支本身就是该加载器
  支持的身份。

<!-- GitHub@NDBlockConnect | BlockConnect@StarsailsClover -->

## 版本控制

沿用 Aprism 方案（Aprism 仓库 FACT.md 第 5 节）：

- 格式：`v<Year>.<minor>[-Alpha <n>]`；`v26` = 2026 线，含十个次要版本
  `v26.0`-`v26.9`；每个次要版本的 Alpha 1-Alpha 9 作为 GitHub
  Pre-Release；纯数字 = 次要版正式版（GitHub Release）；年度版
  `v26.2026` 于每年十二月发布。
- Alpha 记法：文档与显示使用空格形式（`v26.9-Alpha 2`）。点式
  （`v26.9-Alpha.2`）仅用于空格非法的场景：发布标签、产物文件名、命令行
  参数。清单 SemVer 保持点式小写（`26.9.0-alpha.2`）。
- 扩展产物命名遵循 Aprism FACT.md 9.14：
  `<Purpose>-A<AprismVerRange>-<LoaderKey><LoaderVerRange>-<MCEdit>-<MCVer>.aep`
  例：`Fabric-Support-A[26.0,28.0)-Fa[0.16.0,0.20.0)-JE-26.2.aep`。
- 接口契约：只允许单调递增；允许带通知地弃用；绝不移除/重命名。

## 扩展结构（loader-support .aep）

```
<name>.aep (ZIP)
  aprism.extension.json      # extensionId、version、type、aprismRange、
                             # loaderRange、mcEdit、mcVersion、entrypoint、
                             # provides
  aprismwarp.editor.json     # 可选（自 v26.9-Alpha 2）：AprismWarp 编辑器
                             # 目录，schema 为 aprismwarp.aep-editor/v1；
                             # 由 AprismWarp 读取，Aprism 运行时忽略
  extension.jar              # 入口类 + 加载器桥接代码
```

`aprism.extension.json` 字段（loader-support）：

- `extensionId`：如 `fabric-support`
- `version`：扩展自身版本（如 `26.9.0-alpha.2`），用于依赖范围匹配
  （自 v26.9-Alpha 2 起）
- `type`：`loader-support`
- `aprismRange`：本扩展支持的 Aprism 版本 SemVer 范围
  （当前为 `[26.0.0,28.0.0)`）
- `loaderRange`：目标加载器运行时的 SemVer 范围（如 Fabric Loader 版本）
- `mcEdit`：`JE`（按 Aprism 9.16，不存在 BE 加载器支持）
- `mcVersion`：该变体显式目标 MC 版本（32 变体构建系统为每个 MC 版本
  生成一个 .aep；null = 任意）
- `entrypoint`：`IAprismExtension` 实现类全名
- `provides`：能力声明（可选）

<!-- GitHub@NDBlockConnect | BlockConnect@StarsailsClover -->

加载时，扩展的 `onInitialize(ExtensionContext)` 通过
`context.registerLoaderSupport(key, folder)` 注册其加载器键与模组文件夹。
Aprism 随后在模组发现阶段（phase 2）扫描该文件夹，把加载器原生清单投影
为 Aprism 清单，并通过随本扩展交付的桥接器按该加载器自身的约定调用
入口点。

## Forge 覆盖（v26.10-Alpha.4）

Forge-Support 面向 Minecraft JE `1.21.4` 的 Forge `54.x`（已针对 Forge
`1.21.4-54.1.6` 完成实机验证），提供以下能力：

- **官方 Forge 二进制 raw 延迟内容表面（Alpha.4 新增）：** `RegistryObject<T>`
  为 `final`、实现 `Supplier<T>`，并暴露官方不涉及 MC 类型的描述符 `get`、
  `isPresent`、`orElse`、`orElseGet`、`orElseThrow`、`stream`、`ifPresent`、
  `filter`、`map`、`flatMap`、`lazyMap`、`equals`、`hashCode`；
  `DeferredRegister<T>` 暴露官方 `create(IForgeRegistry, String)`、
  `register(String, Supplier)`、`register(IEventBus)` 与
  `getEntries(): Collection`（不可变快照）；`RegisterEvent` 实现
  `IModBusEvent`；`ForgeRegistries` 保持 raw `IForgeRegistry` 常量。只对官方
  Forge 54.1.6 jar（编译期另加真实 MC 1.21.4 srg jar 供 javac 解析重载；产物
  不含非 Forge 的 `net/minecraft/*` 字节码引用）编译的模组，用 raw
  `(IForgeRegistry)` 强转在实机运行时通过 `DeferredRegister` 注册
  `probe_item` / `probe_block`。
- **官方 Forge 二进制生命周期/事件总线表面（Alpha.3）：** 支持官方唯一可注入构造形式
  `(FMLJavaModLoadingContext)`（`FMLJavaModLoadingContext` 继承
  `ModLoadingContext`）；EventBus 6.2.33 `IEventBus` 描述符
  （`addListener(Consumer)` / `(EventPriority, Consumer)` /
  `(EventPriority, boolean, Consumer)` /
  `(EventPriority, boolean, Class, Consumer)`、`addGenericListener`、
  `post(Event)`、`post(Event, IEventBusInvokeDispatcher)`、`fire`、`start`/`shutdown`），
  用随 jar 打包的 typetools `0.6.3`（Apache-2.0）从方法引用解析事件类型；
  官方生命周期继承链（`ModLifecycleEvent` -> `ParallelDispatchEvent` -> setup 事件）
  且 `enqueueWork` 返回 `CompletableFuture`；`Event.getPhase()/setPhase()/cancel()`
  与 `EventPriority.MONITOR`；`register(target)` 幂等。
- **Forge 约定垫片覆盖（Alpha.2，保留）：** `@Mod` 发现，兼容旧式
  `(IEventBus, ModContainer)` / `(IEventBus)` / 无参构造，自动注册
  `@SubscribeEvent`；生命周期顺序 `RegisterEvent` -> `FMLCommonSetupEvent` ->
  `RegisterCommandsEvent` -> `InterModEnqueueEvent` -> `InterModProcessEvent` ->
  `FMLClientSetupEvent` -> `FMLLoadCompleteEvent`。
- `ForgeEventBus` 支持优先级排序、取消与 `receiveCanceled`、布尔 `post`、
  `unregister` 及注解驱动注册。
- `DeferredRegister` / `RegistryObject` / `ForgeRegistries` / `RegisterEvent`
  通过 `ForgeCoverageBridge` 桥接到 Aprism 的实时类型化物品、方块、实体注册表；
  被宿主接受的内容会在冻结前绑定进 Minecraft 注册表。
- `RegisterCommandsEvent` -> 宿主 `CommandRegistration`、payload 通道 ->
  宿主 `NetworkRegistry`、资源重载 -> `ResourceReloadRegistry`，以及简化的
  `ForgeConfigSpec` / `ModConfig` 持久化子系统。
- 所有桥接注册都返回 `AdapterReport`；宿主服务缺失时 fail-closed
  （`CAPABILITY_UNAVAILABLE`），窗口关闭与重复 ID 分别为 `SURFACE_CLOSED`、
  `DUPLICATE_ID`。

**实机证据（2026-12-23）：** 真实 Minecraft `1.21.4`（混淆客户端、
Intermediary + 官方映射、`side=client`）同时加载 Alpha.4 `.aep`、
`officialforge-1.0.0.jar`（仅用官方 Forge 54.1.6 jar + 编译期 srg jar 编译，
编译类路径无 Aprism 垫片）以及 Alpha.2 垫片探针 `forgelive-1.0.0.jar`：
`phase=LOADED`、`okCount=3`、`failureCount=0`、`Loaded 3, failed 0`。官方探针日志输出
flush 前 `entries=1 itemPresent=false itemOrElse=fallback getThrewBeforeRegister=true`、
`RegisterEvent preFlush itemPresent=false entries=1`，flush 后
`itemPresent=true item=officialforge-item-token blockPresent=true
block=officialforge-block-token entries=1 streamCount=1 ifPresent=true
filterMatch=true filterMiss=false mappedLength=24
flatMapped=OFFICIALFORGE-ITEM-TOKEN lazyMapped=officialforge-item-token-lazy
equalsEntry=true`，并保留 Alpha.3 生命周期标记。宿主日志输出
`Content binding: 4/4 unit(s) bound to the live registries`，以及
`officialforge:probe_item` / `officialforge:probe_block` 的注册表读回
（`maxStackSize=64`、`destroyTime=1.5`、`explosionResistance=6.0`）；
forgelive 回归仍通过。单元/端到端测试共 33 项，0 跳过，0 失败。

**能力边界（v26.10-Alpha.4）：** Alpha.4 证明的是**不含 Minecraft 类型参数的 raw**
官方 `DeferredRegister` / `RegistryObject` / `ForgeRegistries` / `RegisterEvent`
描述符，**不是**任意官方 Forge 模组兼容声明。未实现接收
`RegistryHolder`/`ResourceKey`/`ResourceLocation` 的 `DeferredRegister` 重载、
`makeRegistry`、`key`、`createTagKey`、`addOptionalTagDefaults`、`getRegistryKey`、
`getRegistryName`，官方 `RegisterEvent.register(...)`/`getRegistryKey`/
`getForgeRegistry`/`getVanillaRegistry`、官方 `IForgeRegistry` 方法以及
`RegistryObject.getId/getKey/getHolder`。未构造真实 MC `Item`/`Block`：探针
supplier 返回字符串 token，宿主另行绑定使用默认属性的类型化注册表条目，
`RegistryObject.get()` 返回垫片 supplier token，而非 MC 实例。引用 Mojang 命名
MC 类的官方字节码在混淆 1.21.4 运行时无法解析（`net.minecraft.*` 路由给父加载器）；
SRG 成员重映射与命名→运行时重映射留待后续架构切面。既有边界同样保留：
`enqueueWork` 同步执行并返回已完成 future；`addGenericListener` payload 过滤较粗；
`post(Event, IEventBusInvokeDispatcher)` 忽略 dispatcher；未实现 `SimpleChannel`、
Brigadier 命令树与 TOML 配置往返；未实现 `@Mod.EventBusSubscriber`；
`aprism-status.json` 只反映发现/加载阶段；仅 1.21.4 / Forge 54.x 完成实机验证；
本次实机启动显式传入 `side=client`。`Missing model for variant:
'officialforge:probe_block#'` 警告是预期的（只注册内容、未提供客户端资源）。
完整证据摘录与边界列表见
[docs/release-notes/forge/v26.10-Alpha.4.zh.md](docs/release-notes/forge/v26.10-Alpha.4.zh.md)。

<!-- GitHub@NDBlockConnect | BlockConnect@StarsailsClover -->

## 构建与验证

每个加载器分支都是独立的 Gradle 构建。在分支根目录：

```
./gradlew build          # 编译 + 测试
./gradlew packageAep     # 组装 .aep（打包插件来自 Aprism）
```

打包插件与 Aprism API/manifest 依赖来自 Aprism 构建（分支
settings.gradle 中的 `pluginManagement.includeBuild`）。签名提交 +
签名标签为强制要求（Conventional Commits）。

## 发布与签名

- 标签：加载器前缀，`<loader>/v26.9-Alpha.<n>`（正式次要版为
  `<loader>/v26.9`），SSH 签名。加载器前缀用于区分五个加载器分支上的
  同版本标签；版本号本身不加改变地沿用 Aprism 方案。例：
  `forge/v26.9-Alpha.2`。当前 Forge 版本线：`v26.10-Alpha.4`（已签名
  Pre-Release；上一版本线：`v26.9-Alpha 2`）。
- 产物：`.aep`、`checksums.txt`（SHA-256）、cosign 无密钥签名
  （`.sig` + `.bundle`）、CycloneDX SBOM；Alpha 构建以 GitHub
  Pre-Release 发布，正式版以 GitHub Release 发布。
- 下载后验证：先校验和匹配，再
  `cosign verify-blob <name>.aep --bundle <name>.aep.bundle
  --certificate-identity-regexp https://github.com/AprismLab/AprismRefract
  --certificate-oidc-issuer https://token.actions.githubusercontent.com`。

<!-- GitHub@NDBlockConnect | BlockConnect@StarsailsClover -->

## 与 Aprism 的关系

- Aprism 核心（agent、类加载器、运行时、Mixin、重映射、打包）保留在
  Aprism 仓库。自加载器支持抽取（Aprism v26.1-Alpha 6 接缝，于
  AprismRefract v26.0-Alpha 2 完成）后，核心只交付
  `LoaderEntrypointHandler` SPI + 注册表与 Aprism 原生回退实现；不再
  携带任何加载器专属翻译层。
- 本仓库的每个加载器分支提供自己的翻译层：入口桥接器、加载器 API 垫片
  接口（`net.fabricmc.api.*`、`net.neoforged.fml.common.Mod`、
  `net.minecraftforge.fml.common.Mod`、
  `com.mumfrey.liteloader.core.LiteMod`）、`LoaderEntrypointHandler`
  实现以及 `.aep` 打包。参见
  [docs/extraction-architecture.md](docs/extraction-architecture.md)
  （接缝设计）与
  [docs/extension-sdk-conventions.md](docs/extension-sdk-conventions.md)
  （规范分工）。
- 版本对齐：AprismRefract `v26.<minor>-Alpha <n>` 构建时从同级 Aprism
  检出的 `gradle.properties` 动态解析 Aprism 核心对齐（动态对齐；当前
  为 Aprism `v26.10-Alpha.1`，由 `aprismRange` `[26.0.0,28.0.0)` 覆盖）。

<!-- GitHub@NDBlockConnect | BlockConnect@StarsailsClover -->
