package tschipp.carryon.common.config;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import tschipp.carryon.Constants;
import tschipp.carryon.utils.StringHelper;

public class ListHandler
{
	// Players have no registry name in 1.12, this is the one from later versions
	private static final String PLAYER_NAME = "minecraft:player";

	// Replaced as a whole when the config changes, because the server reads them on a different thread
	private static volatile Set<String> forbiddenTiles = new HashSet<>();
	private static volatile Set<String> forbiddenEntities = new HashSet<>();
	private static volatile Set<String> allowedEntities = new HashSet<>();
	private static volatile Set<String> allowedTiles = new HashSet<>();
	private static volatile Set<String> forbiddenStacking = new HashSet<>();
	private static volatile Set<String> allowedStacking = new HashSet<>();
	private static volatile Set<IProperty<?>> propertyExceptions = new HashSet<>();

	// Entries added by other mods (IMC), kept separately so they survive reloading the lists
	private static final List<String> EXTRA_FORBIDDEN_TILES = new CopyOnWriteArrayList<>();
	private static final List<String> EXTRA_FORBIDDEN_ENTITIES = new CopyOnWriteArrayList<>();
	private static final List<String> EXTRA_ALLOWED_ENTITIES = new CopyOnWriteArrayList<>();
	private static final List<String> EXTRA_ALLOWED_TILES = new CopyOnWriteArrayList<>();
	private static final List<String> EXTRA_FORBIDDEN_STACKING = new CopyOnWriteArrayList<>();
	private static final List<String> EXTRA_ALLOWED_STACKING = new CopyOnWriteArrayList<>();

	public static boolean isPermitted(Block block)
	{
		if (CarryOnConfig.settings.useWhitelistBlocks)
			return allowedTiles.contains(getName(block));
		else
			return !forbiddenTiles.contains(getName(block));
	}

	public static boolean isPermitted(Entity entity)
	{
		if (getName(entity).isEmpty())
			return false;

		if (CarryOnConfig.settings.useWhitelistEntities)
			return allowedEntities.contains(getName(entity));
		else
			return !forbiddenEntities.contains(getName(entity));
	}

	public static boolean isStackingPermitted(Entity entity)
	{
		if (getName(entity).isEmpty())
			return false;

		if (CarryOnConfig.settings.useWhitelistStacking)
			return allowedStacking.contains(getName(entity));
		else
			return !forbiddenStacking.contains(getName(entity));
	}

	public static boolean isPropertyException(IProperty<?> property)
	{
		return propertyExceptions.contains(property);
	}

	public static String getName(Block block)
	{
		return String.valueOf(block.getRegistryName());
	}

	public static String getName(Entity entity)
	{
		if (entity instanceof EntityPlayer)
			return PLAYER_NAME;

		ResourceLocation name = EntityList.getKey(entity);
		return name == null ? "" : name.toString();
	}

	public static void initConfigLists()
	{
		Collection<ResourceLocation> blocks = ForgeRegistries.BLOCKS.getKeys();
		Collection<ResourceLocation> entities = new HashSet<>(ForgeRegistries.ENTITIES.getKeys());
		entities.add(new ResourceLocation(PLAYER_NAME));

		forbiddenTiles = createList(CarryOnConfig.blacklist.forbiddenTiles, EXTRA_FORBIDDEN_TILES, blocks);
		forbiddenEntities = createList(CarryOnConfig.blacklist.forbiddenEntities, EXTRA_FORBIDDEN_ENTITIES, entities);
		forbiddenStacking = createList(CarryOnConfig.blacklist.forbiddenStacking, EXTRA_FORBIDDEN_STACKING, entities);
		allowedTiles = createList(CarryOnConfig.whitelist.allowedBlocks, EXTRA_ALLOWED_TILES, blocks);
		allowedEntities = createList(CarryOnConfig.whitelist.allowedEntities, EXTRA_ALLOWED_ENTITIES, entities);
		allowedStacking = createList(CarryOnConfig.whitelist.allowedStacking, EXTRA_ALLOWED_STACKING, entities);

		Set<IProperty<?>> properties = new HashSet<>();
		for (String entry : CarryOnConfig.settings.placementStateExceptions)
			addProperties(properties, entry);
		propertyExceptions = properties;
	}

	private static Set<String> createList(String[] configEntries, List<String> extraEntries, Collection<ResourceLocation> registry)
	{
		Set<String> list = new HashSet<>();
		for (String entry : configEntries)
			addWithWildcards(list, entry, registry);
		for (String entry : extraEntries)
			addWithWildcards(list, entry, registry);
		return list;
	}

	private static void addWithWildcards(Set<String> list, String entry, Collection<ResourceLocation> registry)
	{
		if (!entry.contains("*"))
		{
			list.add(entry);
			return;
		}

		for (ResourceLocation key : registry)
		{
			if (StringHelper.matchesWildcards(key.toString(), entry))
				list.add(key.toString());
		}
	}

	private static void addProperties(Set<IProperty<?>> properties, String entry)
	{
		int start = entry.indexOf('[');
		int end = entry.indexOf(']');
		Block block = start == -1 || end < start ? null : Block.getBlockFromName(entry.substring(0, start).trim());
		if (block == null)
		{
			Constants.LOG.error("Invalid placementStateExceptions entry in the config: {}", entry);
			return;
		}

		for (String name : entry.substring(start + 1, end).split(","))
		{
			for (IProperty<?> property : block.getDefaultState().getPropertyKeys())
			{
				if (property.getName().equals(name.trim()))
					properties.add(property);
			}
		}
	}

	public static void addForbiddenTiles(String toAdd)
	{
		EXTRA_FORBIDDEN_TILES.add(toAdd);
	}

	public static void addForbiddenEntities(String toAdd)
	{
		EXTRA_FORBIDDEN_ENTITIES.add(toAdd);
	}

	public static void addForbiddenStacking(String toAdd)
	{
		EXTRA_FORBIDDEN_STACKING.add(toAdd);
	}

	public static void addAllowedTiles(String toAdd)
	{
		EXTRA_ALLOWED_TILES.add(toAdd);
	}

	public static void addAllowedEntities(String toAdd)
	{
		EXTRA_ALLOWED_ENTITIES.add(toAdd);
	}

	public static void addAllowedStacking(String toAdd)
	{
		EXTRA_ALLOWED_STACKING.add(toAdd);
	}
}
