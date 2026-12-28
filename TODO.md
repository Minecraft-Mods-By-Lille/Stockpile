# Stockpile Mod - TODO List

## Completed

"Tested" means an automated game test.

- [x] NeoForge 1.21.1 project, Gradle build works
- [x] 87 items registered: 81 tools, Toy Sword, 5 ingots
- [x] Recipes for every item, no clashes with vanilla or within Stockpile (tested)
- [x] Toy Sword: 16 colours in recipes, knockback without damage (tested)
- [x] Spear reach (tested)
- [x] Paxel: tier limits and right click actions (tested)
- [x] Enchantments accepted (tested)
- [x] Chest loot: loads, rare, no tier 5-6, vanilla loot unchanged (tested)
- [x] Questline: 92 advancements in an own tab, with a path from Bone to Dragonsteel and rewards
- [x] Optional FTB Quests chapter in `optional/ftbquests`
- [x] English names and advancement texts
- [x] Development game starts without errors and draws every item
- [x] Mod info in `neoforge.mods.toml` filled from `gradle.properties`
- [x] Reference textures and placeholder files left out of the JAR

## Textures

- [x] Own 16x16 set for all items, with cast fishing rods and a two-part Toy Sword
- [x] Glow and slow animation from Adamantine up (`*_glow.png` with `.mcmeta`)

The Toy Sword blade stays light so the wool colour shows. Keep work files outside the project and never in `build/`.

## To decide

- [ ] Obsidian Alloy is tier 3 but is found in Nether fortresses: keep?
- [ ] Ingots in chest loot: keep?
- [ ] Stats, ingot amounts and dungeon/stronghold loot are proposals: adjust after playing

## Ideas (not decided)

- More loot places: mineshaft, desert temple, jungle temple, underwater ruins, bastion, woodland mansion
- Sounds, particles, tool abilities
- Storage blocks for the ingots

## Commands

- Build: `./gradlew build`
- Game tests: `./gradlew runGameTestServer`
- Dev game: `./gradlew runClient`
- In game: `/locate structure`, `/give @s stockpile:bone_sword`, key `L` for advancements
