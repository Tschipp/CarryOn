package tschipp.carryon.common.config;

import java.io.File;
import java.lang.invoke.MethodHandle;
import java.util.Map;
import java.util.Optional;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.client.config.IConfigElement;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import tschipp.carryon.CarryOn;
import tschipp.carryon.Constants;
import tschipp.carryon.client.modeloverride.ModelOverrideHandler;
import tschipp.carryon.common.helper.ReflectionUtil;
import tschipp.carryon.common.pickupcondition.PickupConditionHandler;

@Config(modid = CarryOn.MODID)
public class CarryOnConfig
{

	@Config.LangKey(CarryOn.MODID)
	@Config.Comment("General Mod Settings")
	public static Configs.Settings settings = new Configs.Settings();

	@Config.LangKey(CarryOn.MODID)
	@Config.Comment("Blacklist for Blocks and Entities")
	public static Configs.Blacklist blacklist = new Configs.Blacklist();

	@Config.LangKey(CarryOn.MODID)
	@Config.Comment("Whitelist for Blocks and Entities (useWhitelist must be true!)")
	public static Configs.WhiteList whitelist = new Configs.WhiteList();

	@Config.LangKey(CarryOn.MODID)
	@Config.Comment("Model Overrides based on NBT or on Meta. Advanced Users Only!")
	public static Configs.ModelOverrides modelOverrides = new Configs.ModelOverrides();

	@Config.LangKey(CarryOn.MODID)
	@Config.Comment("Custom Pickup Conditions for certain blocks. ONLY WORKS WHEN GAMESTAGES IS INSTALLED! Advanced Users Only!")
	public static Configs.CustomPickupConditions customPickupConditions = new Configs.CustomPickupConditions();
	
	// Config files from before 1.12.8 have a maximum entity height of 1.5, which is too low for players and many animals.
	// Has to be called before Forge loads the config.
	public static void updateOldConfig(File configDirectory)
	{
		File file = new File(configDirectory, CarryOn.MODID + ".cfg");
		if (!file.exists())
			return;

		Configuration configuration = new Configuration(file);
		ConfigCategory category = configuration.getCategory("general.settings");
		// Only new files have this option. In those, the height is what the user wants, even if it is 1.5
		if (category.containsKey("pickupPlayers") || !category.containsKey("maxEntityHeight"))
			return;

		Property height = category.get("maxEntityHeight");
		if (height.getDouble() == 1.5)
		{
			height.set(settings.maxEntityHeight);
			configuration.save();
			Constants.LOG.info("Raised maxEntityHeight in the config from 1.5 to {}", settings.maxEntityHeight);
		}
	}

	public static void onConfigLoaded()
	{
		ListHandler.initConfigLists();
		PickupConditionHandler.initPickupConditions();
		ModelOverrideHandler.initModelOverrides();
	}

	@Mod.EventBusSubscriber
	public static class EventHandler
	{

		/**
		 * The {@link ConfigManager#CONFIGS} getter.
		 */
		private static final MethodHandle CONFIGS_GETTER = ReflectionUtil.findFieldGetter(ConfigManager.class, "CONFIGS");

		/**
		 * The {@link Configuration} instance.
		 */
		private static Configuration configuration;

		/**
		 * Get the {@link Configuration} instance from {@link ConfigManager}.
		 * <p>
		 * TODO: Use a less hackish method of getting the
		 * {@link Configuration}/{@link IConfigElement}s when possible.
		 *
		 * @return The Configuration instance
		 */
		public static Configuration getConfiguration()
		{
			if (EventHandler.configuration == null)
				try
				{
					final String fileName = CarryOn.MODID + ".cfg";

					@SuppressWarnings("unchecked")
					final Map<String, Configuration> configsMap = (Map<String, Configuration>) EventHandler.CONFIGS_GETTER.invokeExact();

					final Optional<Map.Entry<String, Configuration>> entryOptional = configsMap.entrySet().stream().filter(entry -> fileName.equals(new File(entry.getKey()).getName())).findFirst();

					entryOptional.ifPresent(stringConfigurationEntry -> EventHandler.configuration = stringConfigurationEntry.getValue());
				}
				catch (Throwable throwable)
				{
					throwable.printStackTrace();
				}

			return EventHandler.configuration;
		}

		/**
		 * Inject the new values and save to the config file when the config has
		 * been changed from the GUI.
		 *
		 * @param event
		 *            The event
		 */
		@SubscribeEvent
		public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event)
		{
			if (event.getModID().equals(CarryOn.MODID))
			{
				ConfigManager.load(CarryOn.MODID, Config.Type.INSTANCE);
				onConfigLoaded();
			}
		}

	}

}
