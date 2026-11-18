package tschipp.carryon.client.modeloverride;

import com.mojang.serialization.DataResult;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import tschipp.carryon.Constants;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

public class ModelOverrideHandler
{
	private static volatile List<ModelOverride> OVERRIDES = new ArrayList<>();

	// Overrides added by other mods (IMC). Kept separately, so they survive reloading the overrides.
	private static final List<String> EXTRA_OVERRIDES = new CopyOnWriteArrayList<>();

	public static void initModelOverrides()
	{
		List<ModelOverride> overrides = new ArrayList<>();

		for(String ov : Constants.CLIENT_CONFIG.modelOverrides)
			parse(ov).ifPresent(overrides::add);

		for(String ov : EXTRA_OVERRIDES)
			parse(ov).ifPresent(overrides::add);

		OVERRIDES = overrides;
	}

	public static Optional<ModelOverride> getModelOverride(BlockState state, @Nullable CompoundTag tag)
	{
		for(ModelOverride ov : OVERRIDES)
		{
			if(ov.matches(state, tag))
				return Optional.of(ov);
		}
		return Optional.empty();
	}

	public static void addFromString(String str)
	{
		EXTRA_OVERRIDES.add(str);
		parse(str).ifPresent(OVERRIDES::add);
	}

	private static Optional<ModelOverride> parse(String str)
	{
		DataResult<ModelOverride> res = ModelOverride.of(str);
		if(res.result().isPresent())
			return res.result();

		Constants.LOG.debug("Error while parsing ModelOverride: " + res.error().get().message());
		return Optional.empty();
	}

}
