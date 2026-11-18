package tschipp.carryon.utils;

import net.minecraft.world.entity.Entity;

public class SizeHelper
{
	// Entities that were just created (e.g. the carried entity recreated from NBT) haven't been ticked yet,
	// so read their size from the dimensions of their pose instead of their bounding box.

	public static float getEntityWidth(Entity entity)
	{
		if (entity.tickCount == 0)
			return entity.getDimensions(entity.getPose()).width;
		return entity.getBbWidth();
	}

	public static float getEntityHeight(Entity entity)
	{
		if (entity.tickCount == 0)
			return entity.getDimensions(entity.getPose()).height;
		return entity.getBbHeight();
	}
}
