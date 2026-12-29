# EOTP Core third-party notices

This directory accompanies the Java source export. The source headers and upstream notices retain their original terms. The notices also describe assets from the larger game project. The source export omits those assets, the modpack and dependency binaries.

## Core integrations

| Java package or file | Source and accompanying terms |
| --- | --- |
| `dev.eotp.core.taiga` | The [TAIGA port notice](META-INF/taiga/NOTICE.txt) identifies the original revision and the [GPL version 3](META-INF/taiga/LICENSE.txt) terms for TAIGA-derived portions. `TaigaWorldgenFeature.java` carries the GPL-3.0-only identifier. |
| `dev.eotp.core.taiga.ArditeWorldgen` | The source identifies the Tinkers’ Construct 1.12 world generation adaptation. See the [MIT attribution](META-INF/taiga/ARDITE-NOTICE.txt) and [retained upstream README](META-INF/taiga/TCONSTRUCT-README.md). |
| `dev.eotp.core.packaged` | The machine integration uses the PackagedAuto interfaces. See the [PackagedAuto MIT notice](META-INF/licenses/PackagedAuto-MIT.txt). |
| `dev.eotp.core.confluence` | The [Confluence notice](META-INF/licenses/confluence/NOTICE.txt) identifies Otherworld 1.2.13 and the adapted weapon statistics. The project retained the [LGPL version 3 text](META-INF/licenses/confluence/LGPL-3.0.txt) and a [separate CC BY-NC-SA 4.0 asset license](META-INF/licenses/confluence/ASSET-LICENSE.txt). |

## Dimension ports

The [dimension port notice](META-INF/licenses/dimension-ports/NOTICE.txt) lists the upstream revisions and adaptations for the `betterend`, `betternether` and `edenring` source trees. All three ports supplied the same notice set. One copy is retained here.

- The BetterEnd, BetterNether, BCLib and Eden Ring ports include [BetterEnd](META-INF/licenses/dimension-ports/betterend/LICENSE), [BetterNether](META-INF/licenses/dimension-ports/betternether/LICENSE), [BCLib](META-INF/licenses/dimension-ports/bclib/LICENSE) and [Eden Ring](META-INF/licenses/dimension-ports/edenring/EdenRing-LICENSE.txt) MIT notices.
- The biome grid uses WorldWeaver adaptations. See its [MIT license](META-INF/licenses/dimension-ports/worldweaver/LICENSE) and [additional license file](META-INF/licenses/dimension-ports/worldweaver/LICENSE-worldweaver). The `OpenSimplexNoise.java` header credits Kurt Spencer.
- Team BetterX lists selected assets separately for [BetterEnd](META-INF/licenses/dimension-ports/betterend/LICENSE.ASSETS), [BetterNether](META-INF/licenses/dimension-ports/betternether/LICENSE.ASSETS) and [BCLib](META-INF/licenses/dimension-ports/bclib/LICENSE.ASSETS).

## More Planets

The [More Planets port notice](moreplanets/NOTICE.txt) records the source revision and NeoForge adaptations. The original [More Planets MIT license](moreplanets/LICENSE.md) and [Galacticraft MIT notice](moreplanets/META-INF/licenses/Galacticraft-LICENSE.txt) accompany the Java sources. The Galacticraft contributions include the Juicer model and crater noise code.

The header of `dev.eotp.moreplanets.FiniteGasBlock` identifies the Minecraft Forge 1.12 finite flow adaptation under LGPL-2.1-only. The [Forge license](moreplanets/META-INF/LICENSE-Forge-LGPL-2.1.txt) applies to this implementation. The [asset notice](moreplanets/META-INF/licenses/ASSET-NOTICE.txt) records separate rights for the artwork used by the game project.

## Preserving provenance

Keep the original source headers and applicable licenses with any redistribution. Some retained notices refer to resource paths and development artifacts in the original projects. Those references document the origin of the work. They do not grant rights to the omitted artwork, recordings or proprietary game files.
