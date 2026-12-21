# Changelog

## [2.1.6] - 2026-12-21

- Fixed a crash when placing or dropping something with mods installed that hook into Carry On's placement code, like Locks Reforged (#1020)

## [2.1.5] - 2026-12-20

**Client and server must both be updated. The Fabric version now requires Fabric API 0.92.0 or newer.**

- Modernized the build (Gradle 9, ModDevGradle Legacy, Loom) and added automatic publishing via tags
- Carry data is now stored in a Forge capability / Fabric data attachment instead of synced entity data, fixing desyncs and crashes together with other mods such as ModernFix (#552). Carried objects from older versions are kept.
- Fixed the carrier getting stuck in a broken state when the carried player disconnects (#721)
- Carried players are now dropped when they die or disconnect
- Fixed picking up a sneaking player getting you stuck without actually carrying them (#763)
- Fixed tags in the black- and whitelists not working on Forge (#739, #584, #855)
- Fixed model overrides not working on Fabric when playing on a dedicated server
- Model overrides for modded blocks now work on Forge
- Black- and whitelist entries and model overrides added by other mods (IMC) are no longer lost when the config or tags reload, and stacking whitelist entries go to the right list
- Fixed picking up blocks on Valkyrien Skies ships and Create Aeronautics contraptions (#776)
- The pickup distance now scales with the player's reach on Forge (new option `scaleDistance`)
- Double blocks like doors and tall plants can no longer be picked up, as only one half was picked up
- Fixed carried blocks being lost when placed outside the build height
- Fixed carried entities being placed inside blocks
- Carried entities are no longer lost when another mod prevents them from being placed, and Forge mods can now prevent placing mobs
- Scripts can now skip some pickup checks with `"override_checks": true` (#853)
- The slowness from carrying heavy objects is now capped even with high slowness multipliers, and the server no longer recreates the carried entity every tick to calculate it
- Fixed the Fabric config crashing the game when the file is broken. The broken file is kept as a backup.
- New options are now added to existing Fabric config files
- Fixed carried jeb_ sheep rapidly flashing colors (#994). Carried entities are no longer recreated every frame, which also improves performance.
- Fixed very large carried entities rendering upside down or invisible
- Modded chests now face the right way when carried
- Improved compatibility with Real Camera
- Fixed a crash with Create's stock keeper and other screens when opening them while carrying something on Forge (#998, #959)
- Blocks and entities of mods that are known to crash the game, duplicate or delete items when picked up are now blacklisted even in existing configs (new option `useBuiltinBlacklist`). This includes Little Tiles, Sophisticated Storage, Functional Storage, Expanded Storage, Extended Drawers, Copycats+, Domum Ornamentum, Replication, Stargate Journey, Butcher's Delight, Snow! Real Magic!, QuarryPlus (#834), Fast Paintings (#606, #673), You're in Grave Danger, Modern Industrialization pipes and cables, and Create, SWEM, Tom's Mobs, Connectible Chains and Colored Item Frames entities.
- Interaction, marker and display entities (#659), glow item frames, Forbidden Arcanus black holes and Farmer's Delight cutting boards can no longer be picked up
- Updated the default black- and whitelists for new configs
- Added German, Japanese, Simplified and Traditional Chinese, Spanish (Argentina, Ecuador), Hungarian and Ukrainian translations, updated Korean and Turkish
- Fixed Allays duplicating their item when picked up (#930)
- Fixed tamed wolves healing to full health when placed down (#866)
- Carried blocks now render in their actual state, e.g. unlit campfires no longer look lit (#869)
- Fixed brewing stands and other multipart blocks being invisible when carried (#559)
- Fixed mobs stacked on top of a player not showing up correctly for that player (#762)
- Entities can no longer be interacted with while carrying an entity or player
- Stairs, trapdoors and similar blocks are now placed depending on where you click, like in vanilla (#742)
- Land claim mods like FTB Chunks or Flan can now prevent picking up entities, and on Fabric also blocks (#816)
- Carried objects are now dropped when suffocating inside of blocks, so players can't get stuck (#966)
- Carried blocks no longer replace blocks of mods like Chisels & Bits or LittleTiles (#688)
- When there is no space to place a dropped carried block, it is now dropped as an item instead of replacing a block
- Damage in creative mode no longer makes you drop what you carry
- Fixed blocks like the Echo Chest making items disappear after being placed or dropped with Carry On (#984)
- Fixed the middle mouse button acting as the carry key when the key is bound to Mouse 4 (#986)
