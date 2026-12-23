package tschipp.carryon;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLInterModComms.IMCEvent;
import net.minecraftforge.fml.common.event.FMLInterModComms.IMCMessage;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import tschipp.carryon.client.modeloverride.ModelOverrideHandler;
import tschipp.carryon.common.carry.CarryOnDataCapability;
import tschipp.carryon.common.command.CommandCarryOn;
import tschipp.carryon.common.command.CommandCarryOnReload;
import tschipp.carryon.common.config.CarryOnConfig;
import tschipp.carryon.common.config.ListHandler;
import tschipp.carryon.common.scripting.ScriptReader;
import tschipp.carryon.networking.clientbound.ClientboundSyncCarryDataPacket;
import tschipp.carryon.networking.serverbound.ServerboundCarryKeyPressedPacket;

@Mod(modid = CarryOn.MODID, name = Constants.MOD_NAME, version = Tags.VERSION, guiFactory = "tschipp.carryon.client.gui.GuiFactoryCarryOn", dependencies = CarryOn.DEPENDENCIES, acceptedMinecraftVersions = CarryOn.ACCEPTED_VERSIONS)
public class CarryOn
{
	public static final String MODID = Constants.MOD_ID;
	public static final String ACCEPTED_VERSIONS = "[1.12.2,1.13)";
	public static final String DEPENDENCIES = "required-after:forge@[14.23.5.2847,);after:gamestages;";

	public static SimpleNetworkWrapper network;

	public CarryOn()
	{
		CarryOnConfig.updateOldConfig(Loader.instance().getConfigDir());
	}

	@EventHandler
	public void preInit(FMLPreInitializationEvent event)
	{
		ScriptReader.preInit(event.getModConfigurationDirectory());
		CarryOnDataCapability.register();

		network = NetworkRegistry.INSTANCE.newSimpleChannel("CarryOn");
		network.registerMessage(ClientboundSyncCarryDataPacket.Handler.class, ClientboundSyncCarryDataPacket.class, 0, Side.CLIENT);
		network.registerMessage(ServerboundCarryKeyPressedPacket.Handler.class, ServerboundCarryKeyPressedPacket.class, 1, Side.SERVER);
	}

	@EventHandler
	public void init(FMLInitializationEvent event)
	{
		if (event.getSide().isClient())
			CarryOnCommonClient.init();
	}

	@EventHandler
	public void postInit(FMLPostInitializationEvent event)
	{
		// Not earlier, so that everything is registered and the messages of other mods have arrived
		CarryOnConfig.onConfigLoaded();
		ScriptReader.reloadScripts();
	}

	@EventHandler
	public void serverLoad(FMLServerStartingEvent event)
	{
		event.registerServerCommand(new CommandCarryOn());
		event.registerServerCommand(new CommandCarryOnReload());
	}

	@EventHandler
	public void imcEvent(IMCEvent event)
	{
		for (IMCMessage msg : event.getMessages())
		{
			if (!msg.isStringMessage())
				continue;

			String str = msg.getStringValue();
			switch (msg.key)
			{
				case "blacklistBlock":
					ListHandler.addForbiddenTiles(str);
					break;
				case "blacklistEntity":
					ListHandler.addForbiddenEntities(str);
					break;
				case "whitelistBlock":
					ListHandler.addAllowedTiles(str);
					break;
				case "whitelistEntity":
					ListHandler.addAllowedEntities(str);
					break;
				case "blacklistStacking":
					ListHandler.addForbiddenStacking(str);
					break;
				case "whitelistStacking":
					ListHandler.addAllowedStacking(str);
					break;
				case "addModelOverride":
					ModelOverrideHandler.addModelOverride(str);
					break;
			}
		}
	}
}
