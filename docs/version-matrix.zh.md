# AprismRefract 版本兼容矩阵（简体中文）

> 英文版为规范版本：[version-matrix.md](version-matrix.md)。
> v26.10 | 将 Minecraft 版本映射到加载器版本与 `.aep` 产物名。
> 维护者：BlockConnect@StarsailsClover


## 如何阅读本矩阵

每行代表一个 `.aep` 变体。Aprism 运行时通过运行中的 MC 版本（`mcEdit` +
`mcVersion`）与目标加载器版本（`loaderRange`）匹配变体。

一台 MC 26.2（JE）+ MC 26.2 版 Fabric-Support `.aep` 的 Aprism 实例会
扫描 `fabric-mods/` 并分发 Fabric 模组。没有该 `.aep` 时，该文件夹被
静默忽略。

## Fabric（加载器键 `Fa`）

| MC 版本 | Fabric Loader 范围 | .aep 产物 |
|---|---|---|
| 26.2 | [0.16.0, 0.20.0) | `Fabric-Support-A[26.0,28.0)-Fa[0.16.0,0.20.0)-JE-26.2.aep` |
| 26.1.2 | [0.16.0, 0.20.0) | `Fabric-Support-A[26.0,28.0)-Fa[0.16.0,0.20.0)-JE-26.1.2.aep` |
| 1.21.10 | [0.16.0, 0.20.0) | `Fabric-Support-A[26.0,28.0)-Fa[0.16.0,0.20.0)-JE-1.21.10.aep` |
| 1.21.4 | [0.16.0, 0.20.0) | `Fabric-Support-A[26.0,28.0)-Fa[0.16.0,0.20.0)-JE-1.21.4.aep` |
| 1.20.6 | [0.15.0, 0.16.0) | `Fabric-Support-A[26.0,28.0)-Fa[0.15.0,0.16.0)-JE-1.20.6.aep` |
| 1.20.1 | [0.15.0, 0.16.0) | `Fabric-Support-A[26.0,28.0)-Fa[0.15.0,0.16.0)-JE-1.20.1.aep` |
| 1.16.5 | [0.14.0, 0.15.0) | `Fabric-Support-A[26.0,28.0)-Fa[0.14.0,0.15.0)-JE-1.16.5.aep` |

Fabric 仅支持 MC 1.14+。MC 1.8.9 至 1.12.2 不受 Fabric 支持；这些版本请
使用 Forge 或 LiteLoader。


## NeoForge（加载器键 `N`）

| MC 版本 | NeoForge Loader 范围 | .aep 产物 |
|---|---|---|
| 26.2 | [21.4.0, 21.5.0) | `NeoForge-Support-A[26.0,28.0)-N[21.4.0,21.5.0)-JE-26.2.aep` |
| 26.1.2 | [21.4.0, 21.5.0) | `NeoForge-Support-A[26.0,28.0)-N[21.4.0,21.5.0)-JE-26.1.2.aep` |
| 1.21.10 | [21.4.0, 21.5.0) | `NeoForge-Support-A[26.0,28.0)-N[21.4.0,21.5.0)-JE-1.21.10.aep` |
| 1.21.4 | [21.4.0, 21.5.0) | `NeoForge-Support-A[26.0,28.0)-N[21.4.0,21.5.0)-JE-1.21.4.aep` |
| 1.20.6 | [21.0.0, 21.1.0) | `NeoForge-Support-A[26.0,28.0)-N[21.0.0,21.1.0)-JE-1.20.6.aep` |
| 1.20.1 | [21.0.0, 21.1.0) | `NeoForge-Support-A[26.0,28.0)-N[21.0.0,21.1.0)-JE-1.20.1.aep` |

NeoForge 于 MC 1.20.1 从 Forge 分叉。1.20.1 以下 MC 版本不受 NeoForge
支持；请使用 Forge。

<!-- G   it  H  u   b@  A  p  r i  s m   L   a  b      |       A   pr   i   s m L   ab   @ S  t  a   r sai   l s   C   l   o v  e   r -->

<!-- Gi  t Hu b @  A  p   r   is m  L  a b | A p   ri s  m   La  b@  St a   r  s   a  i l   sC   l   o   ve r -->

## Forge（加载器键 `Fo`）

| MC 版本 | Forge Loader 范围 | .aep 产物 |
|---|---|---|
| 1.21.4 | [54.0.0, 55.0.0) | `Forge-Support-A[26.0,28.0)-Fo[54.0.0,55.0.0)-JE-1.21.4.aep` — **v26.10-Alpha.10 实机验证（官方命名字节码 + 继承成员解析 + 精确实例内容探针；Forge 1.21.4-54.1.6）** |
| 1.20.1 | [47.0.0, 48.0.0) | `Forge-Support-A[26.0,28.0)-Fo[47.0.0,48.0.0)-JE-1.20.1.aep` — **v26.10-Alpha.10 实机验证（官方 Forge 47.4.32 命名类 + SRG 成员探针，含继承 SRG 调用；核心 `srgMappings` + `officialMappings`）** |
| 1.16.5 | [36.0.0, 37.0.0) | `Forge-Support-A[26.0,28.0)-Fo[36.0.0,37.0.0)-JE-1.16.5.aep` — 仅打包目标，未实机验证 |
| 1.12.2 | [14.23.0, 14.24.0) | `Forge-Support-A[26.0,28.0)-Fo[14.23.0,14.24.0)-JE-1.12.2.aep` — 仅打包目标，未实机验证 |
| 1.11.2 | [13.20.0, 13.21.0) | `Forge-Support-A[26.0,28.0)-Fo[13.20.0,13.21.0)-JE-1.11.2.aep` — 仅打包目标，未实机验证 |
| 1.10.2 | [12.18.0, 12.19.0) | `Forge-Support-A[26.0,28.0)-Fo[12.18.0,12.19.0)-JE-1.10.2.aep` — 仅打包目标，未实机验证 |
| 1.8.9 | [11.15.0, 11.16.0) | `Forge-Support-A[26.0,28.0)-Fo[11.15.0,11.16.0)-JE-1.8.9.aep` — 仅打包目标，未实机验证 |


注：Forge 没有 MC 26.x 官方构建（NeoForge 于 1.20.1 分叉），MC 26.x 用户
应优先选择 NeoForge。v26.10-Alpha.10 中 JE 1.21.4 + Forge 54.x 与 JE 1.20.1
+ Forge 47.x 均完成实机验证（1.21.4 命名探针含继承 `Block.properties()` 解析；
1.20.1 命名类 + TSRG v2 SRG 成员探针含继承 `m_60589_` 与精确物品/方块读回）。
核心继承遍历覆盖父类 + 接口（接口遍历由单元测试覆盖；实机探针覆盖声明/父类
调用）；SRG 映射要求先加载官方映射，且只支持 Mojang 命名类 + TSRG v2 成员名。
上表旧版本行仅为打包目标，不声称已实机验证。


## Quilt（加载器键 `Q`）


| MC 版本 | Quilt Loader 范围 | .aep 产物 |
|---|---|---|
| 26.2 | [0.29.0, 0.30.0) | `Quilt-Support-A[26.0,28.0)-Q[0.29.0,0.30.0)-JE-26.2.aep` |
| 26.1.2 | [0.29.0, 0.30.0) | `Quilt-Support-A[26.0,28.0)-Q[0.29.0,0.30.0)-JE-26.1.2.aep` |
| 1.21.10 | [0.29.0, 0.30.0) | `Quilt-Support-A[26.0,28.0)-Q[0.29.0,0.30.0)-JE-1.21.10.aep` |
| 1.21.4 | [0.29.0, 0.30.0) | `Quilt-Support-A[26.0,28.0)-Q[0.29.0,0.30.0)-JE-1.21.4.aep` |
| 1.20.6 | [0.26.0, 0.27.0) | `Quilt-Support-A[26.0,28.0)-Q[0.26.0,0.27.0)-JE-1.20.6.aep` |
| 1.20.1 | [0.26.0, 0.27.0) | `Quilt-Support-A[26.0,28.0)-Q[0.26.0,0.27.0)-JE-1.20.1.aep` |
| 1.16.5 | [0.26.0, 0.27.0) | `Quilt-Support-A[26.0,28.0)-Q[0.26.0,0.27.0)-JE-1.16.5.aep` |


Quilt 与 Fabric 版本支持一致（MC 1.14+）。Quilt 模组通过 Quilt 内置
Fabric 兼容层实现 `net.fabricmc.api.ModInitializer`。

## LiteLoader（加载器键 `L`）

| MC 版本 | LiteLoader 范围 | .aep 产物 |
|---|---|---|
| 1.12.2 | [1.12.0, 1.13.0) | `LiteLoader-Support-A[26.0,28.0)-L[1.12.0,1.13.0)-JE-1.12.2.aep` |
| 1.11.2 | [1.11.0, 1.12.0) | `LiteLoader-Support-A[26.0,28.0)-L[1.11.0,1.12.0)-JE-1.11.2.aep` |
| 1.10.2 | [1.10.0, 1.11.0) | `LiteLoader-Support-A[26.0,28.0)-L[1.10.0,1.11.0)-JE-1.10.2.aep` |
| 1.8.9 | [1.8.0, 1.9.0) | `LiteLoader-Support-A[26.0,28.0)-L[1.8.0,1.9.0)-JE-1.8.9.aep` |

<!-- G  i  tHu  b  @   A   p  r   i s   m   L  a   b     |    Ap   ri  sm  Lab  @ S t  a   r sa   i  l  sCl  o   v  e  r -->

<!-- Gi  t  H ub  @  A pr   i sm   La  b    |    A  pr   i sm  L  a  b @ S   t   a  r   sai  l s C   l  o   v er -->

LiteLoader 仅支持 MC 1.7.10 至 1.12.2。不支持 MC 1.14+ 或 26.x。


## 汇总：各加载器的 MC 版本覆盖

| MC 版本 | Fabric | NeoForge | Forge | Quilt | LiteLoader |
|---|---|---|---|---|---|
| 26.2 | 是 | 是 | 否 | 是 | 否 |

<!-- G   it Hu   b @Ap  r   i s m L a   b      |   A  pr  i s m   La b  @St   a   r s   a i  ls   C lov er -->

| 26.1.2 | 是 | 是 | 否 | 是 | 否 |
| 1.21.10 | 是 | 是 | 否 | 是 | 否 |
| 1.21.4 | 是 | 是 | 是（Alpha.9 实机验证） | 是 | 否 |
| 1.20.6 | 是 | 是 | 否 | 是 | 否 |
| 1.20.1 | 是 | 是 | 是（Alpha.9 实机验证） | 是 | 否 |
| 1.16.5 | 是 | 否 | （仅打包） | 是 | 否 |
| 1.12.2 | 否 | 否 | （仅打包） | 否 | 是 |
| 1.11.2 | 否 | 否 | （仅打包） | 否 | 是 |
| 1.10.2 | 否 | 否 | （仅打包） | 否 | 是 |
| 1.8.9 | 否 | 否 | （仅打包） | 否 | 是 |

<!-- G i  t   Hu  b @   Apr   is mLa  b    |   A p r   ism La b@   St   a  r   s ai   l  s Cl  o   ve r -->

<!-- G  i   tH ub   @   A pri   sm   L   a b | Apri   s   m   L  a b  @   St a  r   s   a   i l s   C   l   o  v  er -->

.aep 变体总数：7（Fabric）+ 6（NeoForge）+ 7（Forge）+ 7（Quilt）
+ 4（LiteLoader）= **31 个变体**。




<!-- G   it   H  ub  @A p  r  i s   mLab | A  p   r  ism  L a  b  @  Sta   rsa  i  l   s   Clo v  e r -->

