# Terminator Boss (Fabric 1.21.11)

A flying 1000 HP boss. Vanilla wither-skeleton model and texture, vanilla swing and crouch animations, vanilla wither effect on hit.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for 1.21.11.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and the built `terminator-boss-1.0.0.jar` in `mods/`.

## Command

`/terminator summon` (requires operator level 2). Spawns the boss about 10 blocks from you.

Remove it with `/kill @e[type=terminatorboss:terminator]`.

## Behaviour

- **Health:** 1000. Size is doubled.
- **Targeting:** flies to the nearest survival or adventure player within 256 blocks. Creative and spectator players are never targeted.
- **Boss bar:** red, shown only to players within 48 blocks, and hidden again once they leave.
- **Kneeling:** every 20 to 35 seconds of chasing, he drops onto one knee for 4 seconds and stops attacking. That is your window to hit him.
- **Hiding:** if he has no line of sight to the target for 2 seconds, or the target is inside a block, he destroys every block in a radius of 4 around himself and 2 around the target. He also tunnels through any wall that stops him.
- **Gamemode rule:** anyone except `Deeiaar` who is in creative or spectator within 40 blocks of the boss is switched to survival.
- **Death:** announces "The Terminator has been destroyed." to the server.

## Warnings

- Block breaking is real and permanent. It destroys bedrock, containers, and everything else in the radius. **Back up your world before summoning him.**
- Only Deeiaar can stay in creative or spectator near him. The name check is case-insensitive.

## Build

Locally, with JDK 21 and Gradle 8.14+:

```
gradle build
```

The jar appears in `build/libs/`. GitHub Actions does the same on every push (see `.github/workflows/build.yml`) and uploads the jar as an artifact.

## If the build fails

- **Version resolution errors:** update `minecraft_version`, `loader_version`, `loom_version`, and `fabric_api_version` in `gradle.properties` to the current values on https://fabricmc.net/develop.
- **Cannot find `ResourceLocation`:** Mojang renamed it to `Identifier` in some versions. Replace `ResourceLocation` with `Identifier` in `TerminatorBoss.java`, `TerminatorRenderer.java`, and any other file that imports it.
- **Other mapping errors:** the error line names a Minecraft method that changed. Check the official Mojang mappings for that version.
