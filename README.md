# TrailMap

A small minimap + fullscreen world map in a single Fabric mod for **Minecraft 26.4**. It is original code (not derived from Xaero's mods). One jar goes in the `mods` folder of the **server and every client**.

The map is built on each client from the chunks the server already sends, so the server side does nothing except be present.

## Build it with GitHub

1. Create a new GitHub repository and upload everything in this folder (keep the `.github/workflows/build.yml` path exactly).
2. Open the **Actions** tab. The `build` workflow runs on every push (or press **Run workflow**).
3. When it finishes, open the run and download the **trailmap-jar** artifact. Unzip it to get `trailmap-1.0.0.jar`.
4. Put that jar in `mods/` on the server and on each client. Everyone also needs **Fabric Loader 0.19+** and **Fabric API** (`0.169.4+26.4` or newer for 26.4).

If the run is red, open the failed step and copy the lines that start with `error:`. Those are the exact things to fix.

## Controls (rebindable under Options > Controls > TrailMap)

| Key | Action |
| --- | --- |
| `M` | Open the world map |
| `N` | Show / hide the minimap |
| `Z` | Cycle minimap zoom |
| `B` | Add a waypoint at your position |

In the world map use the buttons at the bottom: `<` `>` `^` `v` pan, `+` `-` zoom, `Me` recentre on yourself, `WP+` adds a waypoint at the cross-hair, `WP-` removes the one nearest the cross-hair, `Done` (or Esc) closes.

## What it does

- Minimap in the top-right corner, north always up, with your heading, waypoints and coordinates.
- World map that remembers everything you have explored. Saved per server and dimension in `<game folder>/trailmap/`.
- Waypoints (per server, per dimension), shown on both maps.
- Vanilla map colours with hill shading and water-depth shading. The Nether is drawn under the roof.

## Known limits (v1)

- Singleplayer worlds are not saved between sessions. Multiplayer servers are.
- The world map has no mouse drag or scroll wheel yet; it is button-driven on purpose, to avoid depending on input APIs that changed across 26.x.
- Waypoints are named `WP1`, `WP2`, ... (no rename screen yet).

## Using 26.4.1 instead of 26.4

In `gradle.properties` change:

```
minecraft_version=26.4.1
fabric_api_version=0.170.0+26.4.1
```

The jar built for 26.4 should also load on 26.4.1 (`fabric.mod.json` accepts `~26.4`).

## Building locally

Java 25 and Gradle 9.8+ (`gradle build`). The jar appears in `build/libs/`.
