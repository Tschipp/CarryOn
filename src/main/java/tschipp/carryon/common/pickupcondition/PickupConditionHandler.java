package tschipp.carryon.common.pickupcondition;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import tschipp.carryon.Constants;
import tschipp.carryon.common.config.CarryOnConfig;
import tschipp.carryon.compat.GamestageCompat;

public class PickupConditionHandler
{
	private static volatile List<PickupCondition> blockConditions = new ArrayList<>();
	private static volatile List<PickupCondition> entityConditions = new ArrayList<>();

	public static void initPickupConditions()
	{
		blockConditions = readConditions(CarryOnConfig.customPickupConditions.customPickupConditionsBlocks);
		entityConditions = readConditions(CarryOnConfig.customPickupConditions.customPickupConditionsEntities);
	}

	private static List<PickupCondition> readConditions(String[] entries)
	{
		List<PickupCondition> conditions = new ArrayList<>();
		for (String entry : entries)
		{
			PickupCondition condition = PickupCondition.of(entry);
			if (condition != null)
				conditions.add(condition);
			else
				Constants.LOG.error("Invalid custom pickup condition in the config: {}", entry);
		}

		// Conditions for a certain metadata are more important than those for all of them
		conditions.sort((a, b) -> Boolean.compare(b.hasMeta(), a.hasMeta()));
		return conditions;
	}

	public static Optional<PickupCondition> getPickupCondition(IBlockState state)
	{
		if (!GamestageCompat.isLoaded())
			return Optional.empty();

		return blockConditions.stream().filter(condition -> condition.matches(state)).findFirst();
	}

	public static Optional<PickupCondition> getPickupCondition(Entity entity)
	{
		if (!GamestageCompat.isLoaded())
			return Optional.empty();

		return entityConditions.stream().filter(condition -> condition.matches(entity)).findFirst();
	}
}
