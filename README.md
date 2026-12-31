<img src="docs/QuestLoom.png" alt="QuestLoom" width="92" align="right">

# QuestLoom

**A branching quest book for Minecraft 1.12.2** · Forge 14.23.5.2860 · Java 8

[Download 0.3.0](https://github.com/matvey19999/QuestLoom/releases/tag/v0.3.0) · [Русская версия](README-RU.md) · [Server guide](docs/ADMIN.md) · [Changelog](CHANGELOG.md)

Start with four logs. Follow the crafting table toward your first stone tools, or branch off to gather food. QuestLoom shows where each route leads, what you still need and which reward is waiting at the end.

![First steps in the included starter book](docs/screenshots/EN-01-map.png)

## For players

- Press **Grave** (the key below Esc), type `/veilquests`, or right-click the quest book. Craft one with a book and a sheet of paper in any arrangement. You can rebind the key in Controls.
- Search for a branch or quest, drag the map and scroll to zoom. Right-click a card to see its objectives and rewards together. Track one quest while you play.
- Read each objective carefully. Owning an item, breaking a block and crafting an item at a **3×3 crafting table** count separately. A craft in your inventory does not count toward a workbench objective.
- Claim your reward when the quest is complete. Right-click a loot chest to open it. Progress is personal and saved with the world.
- With [JEI](https://www.curseforge.com/minecraft/mc-mods/jei) installed, left-click an objective or reward icon in the quest window for recipes and right-click for uses.

![Two objectives and one reward in the First day quest](docs/screenshots/EN-02-objectives.png)

## For server admins and modpack makers

Give players a choice between technology and magic, then bring the two paths together in a later quest. The in-game editor lets you move cards by dragging, pick icons from the item catalogue and select prerequisites across branches. New IDs are generated automatically.

- **Server-controlled editor** with permission level 4. Players can use the book without operator access.
- **English and Russian** titles and descriptions. A local dictionary uses installed Minecraft and mod translations. Edit suggestions by hand when needed.
- **32 built-in 3D loot chests** plus custom chests defined in JSON. Reuse an existing model or load one from a resource pack.
- **Configurable progression** with up to 12 prerequisites, 16 objectives and 12 reward entries per quest. The bundled starter book contains 11 example quests across three branches. Your existing catalogue is preserved.

![Selecting a chest in the reward editor](docs/screenshots/EN-05-chests.png)

**How chest rewards work.** A themed chest checks the player's main inventory for a matching material. If the player has a sample, the chest grants more of that material. Otherwise it gives a vanilla fallback, including when a mod is missing. This checks inventory, not crafting history. Place chests at an appropriate point in your progression.

![Bilingual quest editor](docs/screenshots/EN-03-edit.png)

## Install or upgrade

1. Back up your world and `config/veilquests`. Stop Minecraft and the server.
2. Place the same **QuestLoom-1.12.2-0.3.0.jar** in both `mods` folders. Only Forge is required. JEI, ChunkBound and other content mods are optional.
3. Upgrading from VeilQuests? Replace its JAR. Keep the existing `veilquests` mod ID, directory and saved data. Never load both JARs together.

[Configure chests and build from source](docs/ADMIN.md) · [Example files](examples) · [More screenshots](docs/screenshots) · [Report an issue](https://github.com/matvey19999/QuestLoom/issues)

Created by [matvey19999](https://github.com/matvey19999). [All Rights Reserved](LICENSE).
