# Changelog

## [2.2.8] - 2026-12-21

- Fixed a crash when placing or dropping something with mods installed that hook into Carry On's placement code (#1020)

## [2.2.7] - 2026-12-20

- Create Aeronautics/Simulated, Offroad, Sable, Universal Graves and Reliable Backpacks blocks are blacklisted for carrying by default (#1019, #982, #1005, #1007)
- Fixed blocks like stairs ignoring where you clicked when being placed (#742)
- Script commands no longer spam command feedback into operators' chat (#895)
- Fixed the carrier keeping slowness after a carried player dismounted, and staying stuck in the carrying state after changing dimension
- Fixed picking up a part of a multipart mob duplicating the mob (thanks to [xiaolinwqiang](https://github.com/xiaolinwqiang) for the PR!)
- Fixed the hotbar selection jumping back after pressing Shift + number (#1015, thanks to [Octidote](https://github.com/Octidote) for the PR!)
- Fixed slowness staying after `/carryon clear`, `/carryon place` or after dropping the carried object when hit
- Carried players are now dropped when the carrier disconnects
- Fixed carried blocks being lost when placed outside the build height
- Carried blocks no longer replace blocks of mods like Chisels & Bits, LittleTiles or Mekanism (#688, #963)
- When there is no space to place a dropped carried block, it is now dropped as an item instead of replacing a block
- Carried entities are no longer lost when another mod prevents them from being placed, and Forge mods can now prevent placing mobs
- Fixed dropped carried entities being placed inside blocks
- Carried objects are now dropped when suffocating inside of blocks, so players can't get stuck (#966)
- Damage in creative mode no longer makes you drop what you carry
- Fixed a crash with Create's stock keeper and other screens when opening them while carrying something on Forge and NeoForge (#998, #959)
- Fixed the Fabric config crashing the game when the file is broken. The broken file is kept as a backup.
- New options are now added to existing Fabric config files
- Land claim mods like FTB Chunks or Flan can now prevent picking up entities, and on Fabric also blocks (#816, #487)
- Entities can no longer be interacted with while carrying an entity or player
- Fixed Allays duplicating their item when picked up (#930, #856)
- Fixed mobs stacked on top of a player not showing up correctly for that player (#762)
- Fixed carried jeb_ sheep rapidly flashing colors (#994). Carried entities are no longer recreated every frame, which also improves performance (#893).
- Carried blocks now render in their actual state, e.g. unlit campfires no longer look lit (#869)
- Fixed brewing stands and other multipart blocks being invisible when carried (#559)
- Modded chests now face the right way when carried
- Fixed model overrides not working on Fabric when playing on a dedicated server
- Black- and whitelist entries added by other mods (IMC) are no longer lost when the config or tags reload, and stacking whitelist entries go to the right list
- QuarryPlus (#834) and Fast Paintings (#606, #673) blocks are blacklisted for carrying by default
- Fixed blocks like the Echo Chest making items disappear after being placed or dropped with Carry On (#984)
- Fixed other players sometimes not being shown as carrying something when walking up to them on Forge and NeoForge
- Fixed `dropCarriedWhenHit` on NeoForge reacting to attacking instead of being hit
- Fixed the middle mouse button acting as the carry key when the key is bound to Mouse 4 (#986)
- Lily pads and wither skulls are now actually blacklisted by default
- Moved the black- and whitelist tags to the folders used since 1.21 (`tags/block` and `tags/entity_type`)
- Added Spanish (Argentina, Ecuador), Hungarian and Ukrainian translations
