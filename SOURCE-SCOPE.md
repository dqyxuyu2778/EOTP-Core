# Public source scope

This is a standalone source snapshot of the EOTP Core 0.0.270-dev development tree for the paired MMCR EOTP Edition. Its Git history starts with the reviewed source export. No pack repository, personal machine settings, credentials or previous commits are required to use the build.

## Standalone repository · 2026-12-31

This update adds the EOTP Lychee slot adapter, client registration, related page changes and standalone tests to the existing public source history. It preserves the public build inputs, notices and optional terminal boundary. No modpack checkout or game assets are part of the update.

## Changes for the public tree · 2026-12-29

- The Gradle build compiles the Core and dimension code with explicit, checksum-locked third-party inputs. It retains the four nested *source-built* modules and their metadata. The pack deployment, external music validation, image processing and test tasks that depend on a game installation are omitted.
- `PotionBullet` uses base AE2 and Minecraft types for the transaction. The two typed terminal hooks reside in `src/appliedEffect/java`. By default Gradle omits those hooks and their two entries in the processed Mixin configuration. Supplying `-PappliedEffectJar` opts in. The independent terminal mod is outside this repository.
- The BetterEnd port uses a separate implementation of `ArmoredElytraLayer` for this export. It attaches the existing EOTP wing model and resolves the texture from game resources at runtime. No Minecraft implementation or vanilla texture is supplied with that layer. Visual equivalence has not been tested in a game.
- The source contains the Java registration tables, service descriptors, enum extensions, access transformer, mod declarations and Mixin configurations required by the build. The public snapshot omits pack data, private datapacks, media, resource packs, generated images, animation data, offline-only artwork sources and build caches.
- The test selection is designed for standalone use. The optional `MaterialBladeTest` is marked skipped when the private trajectory is unavailable. Tests requiring private scripts or a live modpack installation are omitted.

The code archive is useful for compiling dependent projects and running the selected tests. For example, the private scene data used by the Hymn renderer and the citrus orbit data are absent. Building the Java classes does not validate world loading, in-game graphics, recipe balance or save compatibility.

Original licensing and provenance are listed in [the notices index](notices/README.md). References in historical notices to artwork, recordings and the original build tree describe the upstream projects. They do not add those materials to this repository.
