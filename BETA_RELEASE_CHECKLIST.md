# Beta Release Checklist - v1.0.0-beta.1

Ticked boxes were checked by the build, the automated game tests or a development game start. None of it was played by hand.

## Pre-Release

### Code and data
- [x] 87 items registered
- [x] Mod builds
- [x] Every item has a loaded recipe, no clashes with vanilla or within Stockpile
- [x] 6 chest loot tables load and add rare loot
- [x] 92 advancements load, in one tab
- [x] Enchantments, paxel, spear reach, Toy Sword knockback pass the game tests
- [x] Development game reaches the main menu with no errors or missing textures in the log
- [x] JAR contains no reference textures, placeholder files or game tests

### Textures
- [x] All vanilla placeholder textures replaced with our own
- [x] No texture copied from another mod
- [x] Mod logo

### Metadata and documentation
- [x] Author, description and versions in the mod info
- [x] MIT LICENSE
- [ ] README and wiki read through by Lille

## Testing by hand

- [ ] World loads with the mod
- [ ] Creative tab shows all items
- [ ] Items look right in inventory and in hand
- [ ] Crafting a sample from each tier and each ingot
- [ ] Repairing with the material
- [ ] Toy Sword colours and knockback
- [ ] Paxel mining and right click
- [ ] Fishing with a rod, cast picture shows
- [ ] Tools break at their durability
- [ ] Voidsteel and better survive lava
- [ ] Loot found in the six chest types
- [ ] Advancements unlock and the tree looks right

## Release

- [x] Jar built: `./gradlew build` (`Stockpile-1.0.0-beta.1.jar`)
- [x] Release notes and store page texts written
- [ ] Commit, and merge into `EDGE_Repo` by pull request
- [ ] Publish the wiki changes
- [ ] Test the JAR in a clean instance
- [ ] Tag `v1.0.0-beta.1` and create the GitHub Release
- [ ] Upload to CurseForge and Modrinth (proposed)

## Feedback to ask for

Balance, loot rarity, recipes, anything confusing, performance, crashes and clashes with other mods.

## Sign-Off

**Release date:** ______  
**Tested by:** ______
