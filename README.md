# Lifesteal (Fabric 26.4)

Kill players to steal their hearts. Die to anything else (mobs, falls, lava) and your heart drops as an item that anyone can pick up and absorb.

## Rules

- Everyone starts with the normal 10 hearts.
- **Killed by a player:** the killer gains 1 heart and the victim loses 1.
- **Died to anything else:** the victim loses 1 heart, and a **Heart** item drops where they died. Pick it up and right-click it to absorb it (+1 heart for whoever uses it).
- Nobody goes below 1 heart.
- The natural max is 20 hearts. If the killer is already at 20, the heart drops instead.
- Hearts are kept through death, respawn, and server restarts.

## Commands

| Command | Who | What it does |
| --- | --- | --- |
| `/lifesteal hearts` | everyone | Shows your hearts |
| `/lifesteal hearts <player>` | everyone | Shows someone else's hearts |
| `/lifesteal set <player> <hearts>` | ops (level 2+) | Sets hearts from 1 to 512, past the 20 max |

Hearts are Ghast Tears named **Heart**, so they stack and trade like any Ghast Tear.

## Changing the balance

Open `src/main/java/com/lifesteal/Hearts.java` and edit `MIN_HEARTS`, `NATURAL_MAX_HEARTS`, and `ABSOLUTE_MAX_HEARTS`.

## Installing

1. Build the jar (see below), or download it from the build artifacts.
2. Put `lifesteal-1.0.0.jar` and Fabric API for 26.4 in your server's `mods` folder. Players don't need to install anything.
3. Start the server.

## Building on GitHub

Push this project to GitHub. The workflow in `.github/workflows/build.yml` builds it and uploads the jar as the `lifesteal-mod` artifact.

## License

CC0-1.0 (from the Fabric template). Change it if you want.
