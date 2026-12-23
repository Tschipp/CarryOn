package tschipp.carryon.core;

import java.util.Map;

import javax.annotation.Nullable;

import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

@IFMLLoadingPlugin.Name("Carry On")
@IFMLLoadingPlugin.MCVersion("1.12.2")
// Above 1000, so that the transformer runs after Forge has renamed the classes to SRG names
@IFMLLoadingPlugin.SortingIndex(1001)
@IFMLLoadingPlugin.TransformerExclusions("tschipp.carryon.core")
public class CarryOnLoadingPlugin implements IFMLLoadingPlugin
{
	@Override
	public String[] getASMTransformerClass()
	{
		return new String[] { "tschipp.carryon.core.CarryOnTransformer" };
	}

	@Override
	@Nullable
	public String getModContainerClass()
	{
		return null;
	}

	@Override
	@Nullable
	public String getSetupClass()
	{
		return null;
	}

	@Override
	public void injectData(Map<String, Object> data)
	{
	}

	@Override
	@Nullable
	public String getAccessTransformerClass()
	{
		return null;
	}
}
