# ParCool — Architectury API port (Minecraft 1.20.5)

A multiloader port of the Minecraft mod **ParCool** by **alRex_U** (LGPL-3.0), originally built for
NeoForge, reworked onto the [Architectury API](https://github.com/architectury/architectury-api) so
that one codebase ships both a **Fabric** and a **NeoForge** artifact.

Minecraft **1.20.5**, Java **21**.

> This repository contains a *port*, not alRex_U's original sources. The original project lives at
> <https://github.com/alRex-U/ParCool> and on CurseForge at
> <https://www.curseforge.com/minecraft/mc-mods/parcool>. All credit for the mod's design and assets
> goes to alRex_U; this repository only carries the loader-abstraction work.

## Modules

| Module     | Contents |
|------------|----------|
| `common`   | The whole mod: registries, `ParCoolData` (replacement for NeoForge's attachment API), the network layer, the JSON config backend, the vanilla mixins, and the platform seam. |
| `fabric`   | Fabric entrypoints, `FabricParCoolPlatform` / `FabricParCoolNetwork`, and the ServiceLoader binding. |
| `neoforge` | NeoForge entrypoints, `NeoForgeParCoolPlatform` / `NeoForgeParCoolNetwork`, plus the optional Paraglider, EpicFight and BetterThirdPerson integrations. |

There is intentionally **no source-set split**: ParCool is client-authoritative, and NeoForge ships a
merged jar, so `common` stays a single tree. The two loader modules differ only in their entrypoints
and their platform implementation.

## Requirements

* JDK 21 (pinned through the Gradle toolchain in `build.gradle`, no machine-specific path needed)

## Building

```bash
./gradlew :common:build   # once on a fresh checkout, ~15 s
./gradlew build           # from then on
```

See [BUILDING.md](BUILDING.md) for the module layout, the 1.21.1 → 1.20.6 → 1.20.5 port notes (this
tree is the 1.20.6 port retargeted; the loader modules moved from ModDevGradle to NeoGradle, `@Mod`
gained no `dist` attribute on this line, and the metadata ranges follow), the dev run tasks
(`:fabric:runClient`, `:neoforge:runClient`, `:fabric:runServer`, `:neoforge:runServer`), the mixin
target verifier (`tools/verify_mixins.py`) and the loader-independence check.

## Installing

Drop the matching jar into `mods/`:

* Fabric — `fabric/build/libs/parcool-1.20.5-3.4.3.3-fabric.jar`
* NeoForge — `neoforge/build/libs/parcool-neoforge.jar`

## Dependencies

**Required**

* Architectury API 12.0.29 or newer (the 1.20.5 line)
* Fabric: [Fabric API](https://modrinth.com/mod/fabric-api) 0.97.8+1.20.5

**Optional**

* [Patchouli](https://modrinth.com/mod/patchouli) — in-game guide
* [ShoulderSurfing](https://www.curseforge.com/minecraft/mc-mods/shouldersurfing)
* [Paraglider](https://www.curseforge.com/minecraft/mc-mods/paraglider) — NeoForge only
* [EpicFight](https://www.curseforge.com/minecraft/mc-mods/epicfight) — NeoForge only
* BetterThirdPerson — NeoForge only

None of the optional integration mods published a 1.20.5-era build (their release lines jump from the
1.20.x era to 1.21), so their integration code is compiled against the 1.21.1-era API and every
entry point reports the mod absent at runtime when its classes are not loadable — see
[BUILDING.md](BUILDING.md).

## Attribution and license

ParCool was created by **alRex_U** and is licensed under the
**GNU Lesser General Public License v3.0** — the full text is in [LICENSE](LICENSE).

The unofficial Architectury port keeps the same LGPL-3.0 license and links to this repository for
sources and issue reporting (see [NOTICE_MODIFICATIONS.txt](NOTICE_MODIFICATIONS.txt) for the
LGPL-3.0 Section 5 modification notice and asset attribution). This port is not affiliated with
or endorsed by alRex_U or the ParCool Team.
