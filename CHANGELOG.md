# Changelog

## [1.12.8] - 2026-12-23

This version brings Carry On for Minecraft 1.12.2 up to the features of version 2.13.1 for newer Minecraft versions.

**Before you update:**

- Make a backup of your world. Whatever is being carried is converted automatically, but going back to an older version of Carry On loses everything that is being carried at that moment.
- Clients and servers both need the new version.
- Forge 14.23.5.2847 or newer is required.

**Changes:**

- Carried blocks and entities are no longer items in your inventory. The selected hotbar slot stays empty and locked while carrying, so other mods can't move, store or duplicate what you carry
- Items of older versions turn into carried objects as soon as they are in the inventory of a player whose hands are free. If the mod of the block or entity is missing, the item stays as it is
- Players can now pick up other players. Turn it off with the new `pickupPlayers` option
- The arms of the player model, armor and skin layers are now posed properly while carrying, also when Mo Bends 1.2.2 is installed
- Picking something up plays a sound and swings the arm
- Double blocks like doors and tall plants can no longer be picked up
- Carried objects are now dropped when suffocating inside of blocks, so players can't get stuck
- Dropped objects go to the closest free position. If there is none, blocks are dropped as items that keep their contents
- Carried blocks no longer replace blocks that store data
- Riders no longer die or fall into the void when the boat, minecart or animal below them is picked up
- Entities in the protected spawn area of a server can no longer be picked up or stacked on, except by operators
- Fixed blocks being duplicated on SpongeForge servers when a plugin like GriefDefender doesn't allow picking them up
- Carried objects are now sent to all players nearby, also to those who join or come closer later
- The pickup distance now depends on the reach of the player. Turn it off with the new `scaleDistance` option
- Added the options `pickupUnbreakableBlocks`, `placementStateExceptions` and `rotateEntitiesSideways`
- `maxEntityHeight` is now 2.5 instead of 1.5, so players, villagers, horses and other tall entities can be picked up in survival mode. Existing configs are updated as well, unless the value was changed
- Scripts can now have a `priority` and `override_checks`. Scripts without `override_checks` work like before
- Scripts are only needed on the server
- Script commands no longer spam command feedback into operators' chat
- Added `/carryon place [player]` to place what a player is carrying. `/carryon clear` now also accepts a player
- Updated the translations and added German, French, Hungarian, Italian, Japanese, Korean, Spanish, Turkish, Ukrainian and Chinese

**For mod developers:**

- Use `CarryOnDataManager.getCarryData(player)` to find out what a player is carrying. Checking for the tile or entity item in their hand no longer works
- Added `EntityPickupEvent`, which can be canceled to prevent picking up an entity