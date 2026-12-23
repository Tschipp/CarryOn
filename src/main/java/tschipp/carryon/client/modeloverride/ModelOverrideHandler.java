package tschipp.carryon.client.modeloverride;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import tschipp.carryon.Constants;
import tschipp.carryon.common.config.CarryOnConfig;

public class ModelOverrideHandler
{
	private static volatile List<ModelOverride> overrides = new ArrayList<>();
	// Added by other mods (IMC), kept separately so they survive reloading the config
	private static final List<String> EXTRA_OVERRIDES = new CopyOnWriteArrayList<>();

	public static void initModelOverrides()
	{
		List<ModelOverride> list = new ArrayList<>();
		for (String entry : CarryOnConfig.modelOverrides.modelOverrides)
			addFromString(entry, list);
		for (String entry : EXTRA_OVERRIDES)
			addFromString(entry, list);

		// Entries without metadata apply to all of it, so the others have to be tried first
		list.sort((a, b) -> Boolean.compare(b.hasMeta(), a.hasMeta()));
		overrides = list;
	}

	private static void addFromString(String entry, List<ModelOverride> list)
	{
		try
		{
			ModelOverride override = ModelOverride.of(entry);
			if (override != null)
				list.add(override);
		}
		catch (IllegalArgumentException e)
		{
			Constants.LOG.error("Invalid model override {}: {}", entry, e.getMessage());
		}
	}

	public static void addModelOverride(String toAdd)
	{
		EXTRA_OVERRIDES.add(toAdd);
	}

	public static Optional<ModelOverride> getModelOverride(IBlockState state, @Nullable NBTTagCompound tileData)
	{
		for (ModelOverride override : overrides)
		{
			if (override.matches(state, tileData))
				return Optional.of(override);
		}
		return Optional.empty();
	}
}
