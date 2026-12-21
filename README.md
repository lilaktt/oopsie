<p align="center"><img src="images/logo.png" alt="Oopsie" width="560"></p>

Everyone has stripped a log in a finished wall, hit their own dog or thrown a good sword into lava. Oopsie holds back the first click when an action looks like a mistake and tells you what was about to happen. If you meant it, click again.

It is client-side. You can use it on any server, and nobody else needs to install it.

<p align="center"><img src="images/axe.gif" alt="The first axe click on a log is held back, the second one strips it"></p>

## What it catches

| Action | When it asks |
| --- | --- |
| Axe | Stripping logs, scraping copper and wax |
| Shovel | Turning grass and dirt into a path |
| Exploding beds | Beds in the Nether and the End, charged respawn anchors outside the Nether |
| Your pets | Hitting an animal you tamed |
| Villagers, golems | Hitting villagers, wandering traders and golems |
| Named mobs | Hitting a peaceful mob with a name tag |
| Decorations | Breaking item frames, paintings and armor stands |
| No drops | Breaking budding amethyst, spawners, vaults, suspicious sand and gravel |
| Silk Touch | Breaking ender chests, bee nests and sculk blocks without Silk Touch |
| Wrong tool | Breaking ores and valuable blocks with a tool that gets nothing |
| Valuables | Dropping enchanted, named or rare items, diamond and netherite gear, full shulker boxes |
| Notch apple | Eating an enchanted golden apple |

Each one can be turned off.

## It stays out of your way

- After you confirm, you can keep going. Strip a whole wall and you are asked only once.
- Wait a moment before the second click. Fast clicking in a fight never counts as a confirmation, so a villager in the crowd is safe.
- With a torch or another block in your off hand, the axe and shovel leave the ground alone and the block is placed. Sneak if you do want to use the tool.
- Creative mode is not affected.
- Use `/oopsie` to open the settings. You can also bind a key that turns everything on or off.

## Limits

Sweep attacks, arrows and explosions can still hurt your pets. Oopsie only checks what you click on directly.

## Versions

| Loader | Minecraft |
| --- | --- |
| Fabric (needs Fabric API) | 1.20 to 1.21.11, 26.1 to 26.4 |
| NeoForge | 1.20.6 to 1.21.11, 26.1 to 26.4 |
| Forge | 1.20.1 |

Mod Menu is optional on Fabric. The settings also open from the mod list on NeoForge and Forge. Available in 12 languages.

## Building

All versions are built from the same sources in `src`. Lines like `//#if MC >= 26.2` choose the code for a version, `gradle/mod.gradle` holds the version table and the renames between versions.

- `./gradlew build` builds every version. You need Java 25 to run Gradle.
- `./gradlew -Ponly=mc-26.3 build` builds one. Projects are called `mc-*` for Fabric, `nf-*` for NeoForge and `fg-*` for Forge.
- `./gradlew -Ponly=mc-26.3 runClientGameTest` starts the game and tries every check in a test world. Add `-Pmc=1.21.1` to pick another Minecraft version from the same group.

## License

[Apache License 2.0](LICENSE). Found a bug or a mistake worth catching? [Open an issue](https://github.com/lilaktt/oopsie/issues).
