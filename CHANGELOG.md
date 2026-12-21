# Changelog

## [2.13.1] - 2026-12-21

- Fixed a crash when placing or dropping something with mods installed that hook into Carry On's placement code (#1020)

## [2.13.0] - 2026-12-20

- Updated to Minecraft 26.4
- Create Aeronautics/Simulated, Offroad, Sable, Universal Graves and Reliable Backpacks blocks are blacklisted for carrying by default (#1019, #982, #1005, #1007)
- Fixed blocks like stairs ignoring where you clicked when being placed (#742)
- Script commands no longer spam command feedback into operators' chat (#895)
- Fixed the carrier staying stuck in the carrying state after a carried player dismounted
- Fixed picking up a part of a multipart mob duplicating the mob (thanks to #1016)
- Fixed blocks like the Echo Chest making items disappear after being placed or dropped with Carry On (#984)
- Fixed other players sometimes not being shown as carrying something when walking up to them on Forge
- Fixed `dropCarriedWhenHit` on NeoForge reacting to attacking instead of being hit
- Lily pads and wither skulls are now actually blacklisted by default
- Fixed black- and whitelists, pickup conditions and model overrides being ignored on Forge until `/reload` was run
- Fixed the mod's black- and whitelist tags not being loaded by moving them to `tags/block` and `tags/entity_type`
- Carried blocks no longer replace blocks of other mods that store data (#688, #963)
- When there is no space to place a dropped carried block, it is now dropped as an item instead of replacing a block or getting lost outside the build height
- Carried entities are no longer lost when another mod prevents them from being placed, and Forge mods can now prevent placing mobs
- Fixed dropped carried entities being placed inside blocks
- Carried objects are now dropped when suffocating inside of blocks, so players can't get stuck (#966)
- Damage in creative mode no longer makes you drop what you carry on Fabric and Forge
- Carried players are now dropped when the carrier disconnects
- Land claim mods like FTB Chunks or Flan can now prevent picking up entities, and on Fabric also blocks (#816, #487)
- Entities can no longer be interacted with while carrying an entity or player
- Fixed Allays duplicating their item when picked up (#930, #856)
- Fixed mobs stacked on top of a player not showing up correctly for that player (#762)
- Fixed model overrides not working on Fabric when playing on a dedicated server
- Black- and whitelist entries added by other mods (IMC) are no longer lost when the config or tags reload, and stacking whitelist entries go to the right list
- New options are now added to existing Fabric config files, and broken config files are kept as a backup before being reset
- QuarryPlus (#834) and Fast Paintings (#606, #673) blocks are blacklisted for carrying by default

## [2.12.2] - 2026-11-09

- Actually fixed compatibility with Neoforge >= 26.3.0.37-beta (Thanks to [lunan0va](https://github.com/lunan0va) for the PR!)

## [2.12.1] - 2026-11-03

- Fixed compatibility with Neoforge >= 26.3.0.37-beta (Thanks to Flat for the PR!)

## [2.12.0] - 2026-09-27

- Updated to Minecraft 26.3
- Cushions are blacklisted for carrying by default
- Fixed carried entities' head and body jittering (#996, thanks to #997)
- Fixed the Mod Menu config button erroring when Cloth Config is not installed (#976, #985, #993)
- Inventory screens are now closed after they initialize on Forge and NeoForge, fixing crashes with some screens (#983)

## [2.11.1] - 2026-08-04

- Reimplemented Forge support for Minecraft 26.2
- Switched various usages to ItemStackTemplate
