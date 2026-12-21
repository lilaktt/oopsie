<p align="center"><img src="images/logo.png" alt="Oopsie" width="560"></p>

Everyone has stripped a log in a finished wall, hit their own dog or thrown a good sword into lava. Oopsie holds back the first click when an action looks like a mistake and tells you what was about to happen. If you meant it, click again.

It is client-side. You can use it on any server, and nobody else needs to install it.

<p align="center"><img src="images/axe.gif" alt="The first axe click on a log is held back, the second one strips it"></p>

## What it catches

| Action | When it asks |
| --- | --- |
| Axe | Stripping logs, scraping copper |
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

## Requirements

Minecraft 26.3, Fabric Loader and Fabric API. Mod Menu is optional. Available in English and Ukrainian.

## Building

`./gradlew build` with Java 25. The jar appears in `build/libs`. `./gradlew runClientGameTest` starts the game and checks every guard in a test world.

## License

[Apache License 2.0](LICENSE). Found a bug or a mistake worth catching? [Open an issue](https://github.com/lilaktt/oopsie/issues).
