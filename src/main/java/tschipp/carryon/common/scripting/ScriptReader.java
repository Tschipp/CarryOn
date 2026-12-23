package tschipp.carryon.common.scripting;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import net.minecraft.util.JsonUtils;
import tschipp.carryon.Constants;
import tschipp.carryon.common.config.CarryOnConfig;

public class ScriptReader
{
	private static File folder;

	public static void preInit(File configDirectory)
	{
		folder = new File(configDirectory, "carryon-scripts");
		folder.mkdirs();
	}

	public static void reloadScripts()
	{
		ScriptManager.SCRIPTS.clear();

		if (!CarryOnConfig.settings.useScripts)
			return;

		File[] files = folder.listFiles((dir, name) -> name.endsWith(".json"));
		if (files == null)
			return;

		Arrays.sort(files);
		for (File file : files)
		{
			try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))
			{
				ScriptManager.SCRIPTS.add(CarryOnScript.fromJson(JsonUtils.getJsonObject(new JsonParser().parse(reader), "script")));
			}
			catch (IOException | JsonParseException e)
			{
				Constants.LOG.error("Could not load script {}", file.getName(), e);
			}
		}

		ScriptManager.SCRIPTS.sort((s1, s2) -> Integer.compare(s2.priority, s1.priority));
		Constants.LOG.info("Loaded {} scripts", ScriptManager.SCRIPTS.size());
	}
}
