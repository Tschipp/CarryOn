package tschipp.carryon.compat;

import java.lang.reflect.Method;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.Loader;
import tschipp.carryon.Constants;

// Uses reflection, because the classes were renamed in version 2 of Game Stages and both are supported
public class GamestageCompat
{
	@Nullable
	private static Method getData;
	@Nullable
	private static Method hasStage;
	private static boolean initialized;

	public static boolean isLoaded()
	{
		return Loader.isModLoaded("gamestages");
	}

	public static boolean hasStage(EntityPlayer player, String stage)
	{
		if (!isLoaded())
			return true;

		if (!initialized)
		{
			initialized = true;
			if (!init("net.darkhax.gamestages.GameStageHelper", "getPlayerData", "net.darkhax.gamestages.data.IStageData", "hasStage") && !init("net.darkhax.gamestages.capabilities.PlayerDataHandler", "getStageData", "net.darkhax.gamestages.capabilities.PlayerDataHandler$IStageData", "hasUnlockedStage"))
				Constants.LOG.error("This version of Game Stages is not supported. Conditions that need a stage are ignored");
		}

		if (getData == null || hasStage == null)
			return true;

		try
		{
			return (boolean) hasStage.invoke(getData.invoke(null, player), stage);
		}
		catch (ReflectiveOperationException e)
		{
			Constants.LOG.error("Could not check for the stage {}", stage, e);
			return true;
		}
	}

	private static boolean init(String helperClass, String dataMethod, String dataClass, String stageMethod)
	{
		try
		{
			getData = Class.forName(helperClass).getMethod(dataMethod, EntityPlayer.class);
			hasStage = Class.forName(dataClass).getMethod(stageMethod, String.class);
			return true;
		}
		catch (ReflectiveOperationException e)
		{
			return false;
		}
	}
}
