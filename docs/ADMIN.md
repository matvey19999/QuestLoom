# QuestLoom • Administrator guide

[English overview](../README.md) · [Инструкция на русском](ADMIN-RU.md)

## Publish your first quest

1. Start a test world with Forge 14.23.5.2860 and the same QuestLoom JAR on the client and server. Back up the world and `config/veilquests` before updating an existing pack.
2. Open the quest book with Grave or `/veilquests`. Server permission level 4 is required for editing. Ordinary players cannot save edits.
3. Choose a branch, enter the editor and create a quest. Pick an item icon and enter English and Russian titles. IDs are automatic. The local dictionary uses installed translations. Ctrl+T translates the focused field. Check the result manually, especially for full sentences.
4. Choose **Objectives**. Collect checks inventory, Craft requires taking the output of a 3×3 crafting table, and Break counts confirmed block breaks. All objectives must be met. For example, combine breaking four logs and keeping four logs to teach both actions.
5. Pick prerequisites from this branch or other branches. Drag the saved quest in the tree to place it. A quest can have 12 prerequisites, 16 objectives and 12 reward entries.
6. In **Rewards**, choose **+ Loot chest**, click a model, enter a quantity and apply. Save the quest. Complete it on a test player before distributing the pack.

![Configuring two objectives](screenshots/EN-04-objectives.png)

The initial book contains 11 example quests in three branches. Your server catalogue lives in `config/veilquests/quests.json`. Back it up alongside your world. Keep IDs stable across edits. Progress is per player.

## Add your own chests

The built-in [loot tables](../src/main/resources/assets/veilquests/loot.json) are copied to `config/veilquests/loot.json`. Keep all 32 IDs. Customize the material, variant, maximum and fallback choices there. An invalid built-in table falls back to the bundled defaults.

For additional chests use `config/veilquests/custom_chests.json` on both sides. By default it is an empty array. Copy the [two examples](../examples/custom_chests.json) or merge them into your array. Completely restart both client and server. The examples appear on page two.

- **Prospector** reuses the built-in `tinkers` model. It works with just the JSON.
- **Northern Lights** uses `custom/aurora`. Copy [QuestLoom-Aurora.zip](../examples/QuestLoom-Aurora.zip) to the client’s `resourcepacks` folder and enable it. The model path is `assets/veilquests/models/item/custom/aurora.json`. A texture reference such as `veilquests:items/custom/aurora` points to `assets/veilquests/textures/items/custom/aurora.png`.

![Two example chests with their own English names](screenshots/EN-custom.png)

| Field | Meaning |
| --- | --- |
| `id` | Unique, permanent ID starting with a lowercase ASCII letter, then lowercase letters, digits or underscores. Maximum 48 characters. `aurora` registers `veilquests:loot_aurora`. |
| `nameEn`, `nameRu` | Both names required. Up to 48 characters each. Use short names for the single-line caption. |
| `model` | A built-in chest ID or `custom/my_model`. |
| `item`, `meta` | Resource ID and variant. Use a stackable, undamaged material without custom NBT. |
| `max` | From 1 to 64. One opening grants 1 to this maximum, limited by stack size. |
| `fallback` | Nonempty list of available vanilla item IDs with variant 0. One is chosen at random and awarded in a quantity of 1–3, subject to stack size. |

The server checks main inventory and hotbar for a matching sample, including metadata and NBT. The sample stays in place. If no sample is present or the mod is missing, the player receives fallback supplies. This is an inventory check. Consider trading and access to materials when designing progression. If a chest stack cannot fit a whole reward, the opening is cancelled. A single chest can be replaced in hand.

Up to 480 extra chests can be defined. Do not remove IDs that exist in saves or quests. If custom definitions are malformed, startup stops with an error so the world does not load without its registered items. Correct the JSON, then restart.

## Build from source

Use JDK 8 and the included Gradle wrapper. Supply JEI 4.24.0.1043 for the optional compile-time integration. The JAR does not include JEI.

```bat
gradlew.bat build -PjeiJar=C:\mods\jei_1.12.2-4.24.0.1043.jar
```

Look for the mod in `build/libs`. [Author and usage terms](../LICENSE).
