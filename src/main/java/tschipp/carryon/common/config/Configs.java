package tschipp.carryon.common.config;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.Config.Comment;

public class Configs {
	
	public static class Settings
	{
		@Comment("If the front of the Tile Entities should face the player or should face outward")
		public boolean facePlayer = false;
		
		@Comment("More complex Tile Entities slow down the player more")
		public boolean heavyTiles = true;
		
		@Comment("Allow all blocks to be picked up, not just Tile Entites. White/Blacklist will still be respected.")
		public boolean pickupAllBlocks = false;
		
		@Comment("Whether Blocks and Entities slow the creative player down when carried")
		public boolean slownessInCreative = true;
		
		@Config.RangeDouble(min = 0)
		@Comment("Maximum distance from where Blocks and Entities can be picked up")
		public double maxDistance = 2.5;
		
		@Comment("Pickup distance scales with player reach")
		public boolean scaleDistance = true;
		
		@Config.RangeDouble(min = 0, max = 10)
		@Comment("Max width of entities that can be picked up in survival mode")
		public float maxEntityWidth = 1.5f;
		
		@Config.RangeDouble(min = 0, max = 10)
		@Comment("Max height of entities that can be picked up in survival mode")
		public float maxEntityHeight = 2.5f;
		
		@Comment("Whether hostile mobs should be able to picked up in survival mode")
		public boolean pickupHostileMobs = false;
		
		@Comment("Whether tamed hostile mobs should be exempt from the above")
		public boolean tamedHostileMobExemption = true;
		
		@Comment("Whether Players can be picked up. Creative players can't be picked up in Survival Mode")
		public boolean pickupPlayers = true;
		
		@Comment("Whether players in Survival Mode can pick up unbreakable blocks. Creative players always can.")
		public boolean pickupUnbreakableBlocks = false;
		
		@Comment("Larger Entities slow down the player more")
		public boolean heavyEntities = true;
		
		@Comment("Slowness multiplier for blocks")
		public double blockSlownessMultiplier = 1.0;
		
		@Comment("Slowness multiplier for entities")
		public double entitySlownessMultiplier = 1.0;
		
		@Comment("Arms should render on sides when carrying. Set to false if you experience issues with mods that replace the player model (like MoBends, etc)")
		public boolean renderArms = true;
		
		@Comment("If Entities should be rotated sideways when carried")
		public boolean rotateEntitiesSideways = false;
		
		@Comment("Allow babies to be carried even when adult mob is blacklisted (or not whitelisted)")
		public boolean allowBabies = false;
		
		@Comment("Use Whitelist instead of Blacklist for Blocks")
		public boolean useWhitelistBlocks=false;
		
		@Comment("Use Whitelist instead of Blacklist for Entities")
		public boolean useWhitelistEntities=false;
		
		@Comment("Use Whitelist instead of Blacklist for Stacking")
		public boolean useWhitelistStacking=false;
		
		@Comment("Whether the player can hit blocks and entities while carrying or not")
		public boolean hitWhileCarrying=false;
		
		@Comment("Whether the player drops the carried object when hit or not")
		public boolean dropCarriedWhenHit=false;
		
		@Config.RequiresMcRestart()
		@Comment("Use custom Pickup Scripts. Having this set to false, will not allow you to run scripts, but will increase your performance")
		public boolean useScripts=false;
		
		@Comment("Allows entities to be stacked using Carry On")
		public boolean stackableEntities = true;
		
		@Config.RangeInt(min = 1)
		@Comment("Maximum stack limit for entities")
		public int maxEntityStackLimit = 10;
		
		@Comment("Whether entities' size matters when stacking or not. This means that larger entities cannot be stacked on smaller ones")
		public boolean entitySizeMattersStacking = true;
		
		@Comment("Usually all the block state information is retained when placing a block that was picked up. But some information is changed to a modified property, like rotation or orientation. In this list, add additional properties that should NOT be saved and instead be updated when placed. Format: modid:block[propertyname]. Note: You don't need to add an entry for every subtype of a same block. For example, we only add an entry for one type of slab, but the change is applied to all slabs.")
		public String[] placementStateExceptions = new String[]
				{
						"minecraft:standing_sign[rotation]",
						"minecraft:trapdoor[half]",
						"minecraft:quartz_block[variant]",
						"minecraft:lever[facing]",
						"minecraft:vine[north,east,south,west,up]"
				};
	}
	
	public static class WhiteList
	{
		@Comment("Entities that CAN be picked up")
		public String[] allowedEntities=new String[]
				{
				};
		
		@Comment("Blocks that CAN be picked up")
		public String[] allowedBlocks=new String[]
				{
				};
		
		@Comment("Entities that CAN have other entities stacked on top of them")
		public String[] allowedStacking = new String[]
				{	
				};
	}
	
	public static class Blacklist
	{
		@Comment("Tile Entities that cannot be picked up")
    	public String[] forbiddenTiles = new String[]
    			{
    					"minecraft:end_portal",
    					"minecraft:end_gateway",
    					"minecraft:piston_head",
    					"minecraft:portal",
    					"minecraft:double_plant",
    					"minecraft:bed",
    					"minecraft:wooden_door",
    					"minecraft:iron_door",
    					"minecraft:spruce_door",
    					"minecraft:birch_door",
    					"minecraft:jungle_door",
    					"minecraft:acacia_door",
    					"minecraft:dark_oak_door",
    					"minecraft:waterlily",
    					"minecraft:cake",
    					"animania:block_trough",
    					"animania:invisiblock",
    					"colossalchests:*",
    					"ic2:*",
    					"bigreactors:*",
    					"forestry:*",
    					"rustic:*",
    					"botania:*",
    					"astralsorcery:*",
    					"quark:colored_bed_*",
    					"immersiveengineering:*",
    					"embers:block_furnace",
    					"embers:ember_bore",
    					"embers:ember_activator",
    					"embers:mixer",
    					"embers:heat_coil",
    					"embers:large_tank",
    					"embers:crystal_cell",
    					"embers:alchemy_pedestal",
    					"embers:boiler",
    					"embers:combustor",
    					"embers:catalzyer",
    					"embers:field_chart",
    					"embers:inferno_forge",
    					"storagedrawers:framingtable",
    					"skyresources:*",
    					"lootbags:*",
    					"exsartagine:*",
    					"aquamunda:tank",
    					"opencomputers:*",
    					"malisisdoors:*",
    					"industrialforegoing:*",
    					"minecolonies:*",
    					"thaumcraft:pillar*",
    					"thaumcraft:infernal_furnace",
    					"thaumcraft:placeholder*",
    					"thaumcraft:infusion_matrix",
    					"thaumcraft:golem_builder",
    					"thaumcraft:thaumatorium*",
    					"magneticraft:oil_heater",
    					"magneticraft:solar_panel",
    					"magneticraft:steam_engine",
    					"magneticraft:shelving_unit",
    					"magneticraft:grinder",
    					"magneticraft:sieve",
    					"magneticraft:solar_tower",
    					"magneticraft:solar_mirror",
    					"magneticraft:container",
    					"magneticraft:pumpjack",
    					"magneticraft:solar_panel",
    					"magneticraft:refinery",
    					"magneticraft:oil_heater",
    					"magneticraft:hydraulic_press",
    					"magneticraft:multiblock_gap",
    					"refinedstorage:*",
    					"mcmultipart:*",
    					"enderstorage:*",
    					"betterstorage:*",
    					"practicallogistics2:*",
    					"wearablebackpacks:*",
    					"torcherino:*",
    					"rftools:screenBlock",
    					"opencomputers:*",
    					"translocators:*",
    					"cfm:bath_*",
    					"cfm:shower_*",
    					"cfm:modern_bed_*",
    					"cfm:grand_chair_*",
    					"cfm:fridge",
    					"cfm:freezer",
    					"architecturecraft:*",
    					"blockcraftery:*",
    					"dakimakuramod:*",
    					"stackable:*",
    					"placeableitems:*",
    					"dumpsterdiving:powergrinder",
    					"dumpsterdiving:poweringot",
    					"dumpsterdiving:trash_furn",
    					"dumpsterdiving:powerprocessor",
    					"dumpsterdiving:rep_casing",
    					"dumpsterdiving:trash_furn_g",
    					"dumpsterdiving:trash_furn_n",
    					"*door*",
    					"waystones:*",
    					"immersiverailroading:*",
    					"integrateddynamics:*",
    					"bloodmagic:*",
    					"rftools:screen",
						"rftools:creative_screen",
						"movingelevators:elevator_block",
						"movingelevators:display_block",
					    "forgemultipartcbe:*",
					    "integrateddynamics:cable",
					    "mekanismgenerators:wind_generator",
					    "stackable:*"
    			};
		
		@Comment("Entities that cannot be picked up")
		public String[] forbiddenEntities = new String[]
				{
						"minecraft:ender_crystal",
						"minecraft:ender_dragon",
						"minecraft:ghast",
						"minecraft:shulker",
						"minecraft:leash_knot",
						"minecraft:armor_stand",
						"minecraft:item_frame",
						"minecraft:painting",
						"minecraft:shulker_bullet",
						"minecraft:fireball",
						"minecraft:small_fireball",
						"minecraft:dragon_fireball",
						"minecraft:wither_skull",
						"minecraft:evocation_fangs",
						"minecraft:tnt",
						"minecraft:arrow",
						"minecraft:spectral_arrow",
						"animania:hamster",
						"animania:ferret*",
						"animania:hedgehog*",
						"animania:cart",
						"animania:wagon",
						"mynko:*",
						"astikorcarts:*",
						"dakimakuramod:*",
						"tektopia:*",
						"mocreatures:*",
						"pixelmon:*",
					    "thebetweenlands:draeton**",
		    	        "mysticalworld:*",
						"securitycraft:*",
						"taterzens:npc",
						"minecolonies:*"
				};
		
		
		@Comment("Entities that cannot have other entities stacked on top of them")
		public String[] forbiddenStacking = new String[]
				{
						"minecraft:horse",
						"minecraft:ender_dragon"
				};
		
	}
	
	public static class ModelOverrides
	{
		@Comment("Model Overrides based on NBT or on Meta. Advanced Users Only!")
    	public String[] modelOverrides = new String[]
    			{
    				"minecraft:lit_furnace->minecraft:furnace",
    				"minecraft:hopper->(block)minecraft:hopper",
    				"minecraft:unpowered_comparator->(block)minecraft:unpowered_comparator",
    				"minecraft:unpowered_repeater->(block)minecraft:unpowered_repeater",
    				"minecraft:powered_comparator->(block)minecraft:powered_comparator",
    				"minecraft:powered_repeater->(block)minecraft:powered_repeater",
    				"minecraft:cauldron->(block)minecraft:cauldron",
    				"minecraft:brewing_stand->(item)minecraft:brewing_stand",
    				"minecraft:tallgrass;1->(item)minecraft:tallgrass;1",
    				"minecraft:tallgrass;2->(item)minecraft:tallgrass;2",
    				"minecraft:flower_pot->(block)minecraft:flower_pot",
    				"minecraft:leaves2->(item)minecraft:leaves2",
    				"minecraft:reeds->(block)minecraft:reeds",
    				"minecraft:daylight_detector_inverted->minecraft:daylight_detector",
    	            "minecraft:standing_sign->(item)minecraft:sign",
    				"minecraft:wall_sign->(item)minecraft:sign",
    	            "minecraft:redstone_wire->(item)minecraft:redstone",
    	            "quark:custom_chest{type:\"spruce\"}->quark:custom_chest;0",
    	            "quark:custom_chest{type:\"birch\"}->quark:custom_chest;1",
    	            "quark:custom_chest{type:\"jungle\"}->quark:custom_chest;2",
    	            "quark:custom_chest{type:\"acacia\"}->quark:custom_chest;3",
    	            "quark:custom_chest{type:\"dark_oak\"}->quark:custom_chest;4",
    	            "quark:custom_chest_trap{type:\"spruce\"}->quark:custom_chest_trap;0",
    	            "quark:custom_chest_trap{type:\"birch\"}->quark:custom_chest_trap;1",
    	            "quark:custom_chest_trap{type:\"jungle\"}->quark:custom_chest_trap;2",
    	            "quark:custom_chest_trap{type:\"acacia\"}->quark:custom_chest_trap;3",
    	            "quark:custom_chest_trap{type:\"dark_oak\"}->quark:custom_chest_trap;4",
    	            "storagedrawers:basicdrawers;0{Mat:\"spruce\"}->storagedrawers:basicdrawers;0{material:\"spruce\"}",
    	            "storagedrawers:basicdrawers;0{Mat:\"birch\"}->storagedrawers:basicdrawers;0{material:\"birch\"}",
    	            "storagedrawers:basicdrawers;0{Mat:\"jungle\"}->storagedrawers:basicdrawers;0{material:\"jungle\"}",
    	            "storagedrawers:basicdrawers;0{Mat:\"acacia\"}->storagedrawers:basicdrawers;0{material:\"acacia\"}",
    	            "storagedrawers:basicdrawers;0{Mat:\"dark_oak\"}->storagedrawers:basicdrawers;0{material:\"dark_oak\"}",
    	            "storagedrawers:basicdrawers;1{Mat:\"spruce\"}->storagedrawers:basicdrawers;1{material:\"spruce\"}",
    	            "storagedrawers:basicdrawers;1{Mat:\"birch\"}->storagedrawers:basicdrawers;1{material:\"birch\"}",
    	            "storagedrawers:basicdrawers;1{Mat:\"jungle\"}->storagedrawers:basicdrawers;1{material:\"jungle\"}",
    	            "storagedrawers:basicdrawers;1{Mat:\"acacia\"}->storagedrawers:basicdrawers;1{material:\"acacia\"}",
    	            "storagedrawers:basicdrawers;1{Mat:\"dark_oak\"}->storagedrawers:basicdrawers;1{material:\"dark_oak\"}",
    	            "storagedrawers:basicdrawers;2{Mat:\"spruce\"}->storagedrawers:basicdrawers;2{material:\"spruce\"}",
    	            "storagedrawers:basicdrawers;2{Mat:\"birch\"}->storagedrawers:basicdrawers;2{material:\"birch\"}",
    	            "storagedrawers:basicdrawers;2{Mat:\"jungle\"}->storagedrawers:basicdrawers;2{material:\"jungle\"}",
    	            "storagedrawers:basicdrawers;2{Mat:\"acacia\"}->storagedrawers:basicdrawers;2{material:\"acacia\"}",
    	            "storagedrawers:basicdrawers;2{Mat:\"dark_oak\"}->storagedrawers:basicdrawers;2{material:\"dark_oak\"}",
    	            "storagedrawers:basicdrawers;3{Mat:\"spruce\"}->storagedrawers:basicdrawers;3{material:\"spruce\"}",
    	            "storagedrawers:basicdrawers;3{Mat:\"birch\"}->storagedrawers:basicdrawers;3{material:\"birch\"}",
    	            "storagedrawers:basicdrawers;3{Mat:\"jungle\"}->storagedrawers:basicdrawers;3{material:\"jungle\"}",
    	            "storagedrawers:basicdrawers;3{Mat:\"acacia\"}->storagedrawers:basicdrawers;3{material:\"acacia\"}",
    	            "storagedrawers:basicdrawers;3{Mat:\"dark_oak\"}->storagedrawers:basicdrawers;3{material:\"dark_oak\"}",
    	            "storagedrawers:basicdrawers;4{Mat:\"spruce\"}->storagedrawers:basicdrawers;4{material:\"spruce\"}",
    	            "storagedrawers:basicdrawers;4{Mat:\"birch\"}->storagedrawers:basicdrawers;4{material:\"birch\"}",
    	            "storagedrawers:basicdrawers;4{Mat:\"jungle\"}->storagedrawers:basicdrawers;4{material:\"jungle\"}",
    	            "storagedrawers:basicdrawers;4{Mat:\"acacia\"}->storagedrawers:basicdrawers;4{material:\"acacia\"}",
    	            "storagedrawers:basicdrawers;4{Mat:\"dark_oak\"}->storagedrawers:basicdrawers;4{material:\"dark_oak\"}",
    	            "animania:block_nest->(block)animania:block_nest",
    	            "animania:cheese_mold;0->(block)animania:cheese_mold;0",
    	            "animania:cheese_mold;1->(block)animania:cheese_mold;1",
    	            "animania:cheese_mold;2->(block)animania:cheese_mold;2",
    	            "animania:cheese_mold;3->(block)animania:cheese_mold;3",
    	            "animania:cheese_mold;4->(block)animania:cheese_mold;4",
    	            "animania:cheese_mold;5->(block)animania:cheese_mold;5",
    	            "animania:cheese_mold;6->(block)animania:cheese_mold;6",
    	            "animania:cheese_mold;7->(block)animania:cheese_mold;7",
    	            "animania:cheese_mold;8->(block)animania:cheese_mold;8",
    	            "animania:cheese_mold;9->(block)animania:cheese_mold;9",
    	            "animania:cheese_mold;10->(block)animania:cheese_mold;10"
    			};
	}
	
	
	
	public static class CustomPickupConditions
	{
		@Config.RequiresMcRestart()
		@Comment("Custom Pickup Conditions for Blocks")
    	public String[] customPickupConditionsBlocks = new String[]
    			{
    					
    			};	
		
		@Config.RequiresMcRestart()
		@Comment("Custom Pickup Conditions for Entities")
    	public String[] customPickupConditionsEntities = new String[]
    			{
    					
    			};	
	}

}
