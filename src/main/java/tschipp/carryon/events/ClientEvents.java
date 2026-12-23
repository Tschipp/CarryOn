package tschipp.carryon.events;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import tschipp.carryon.CarryOnCommonClient;
import tschipp.carryon.Constants;
import tschipp.carryon.client.render.CarriedObjectRender;
import tschipp.carryon.client.render.CarryRenderHelper;
import tschipp.carryon.common.item.LegacyCarryItem;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, value = Side.CLIENT)
public class ClientEvents
{
	@SubscribeEvent
	public static void onRegisterModels(ModelRegistryEvent event)
	{
		for (Item item : ForgeRegistries.ITEMS)
		{
			if (item instanceof LegacyCarryItem)
				ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(Constants.MOD_ID + ":tile", "inventory"));
		}
	}

	@SubscribeEvent
	public static void renderHand(RenderSpecificHandEvent event)
	{
		if (CarriedObjectRender.drawFirstPerson(event.getHand(), event.getPartialTicks()))
			event.setCanceled(true);
	}

	@SubscribeEvent
	public static void onGuiInit(GuiScreenEvent.InitGuiEvent.Post event)
	{
		CarryOnCommonClient.closeContainerScreen();
	}

	@SubscribeEvent
	public static void onKeyInput(InputEvent.KeyInputEvent event)
	{
		CarryOnCommonClient.consumeSlotKeys();
	}

	@SubscribeEvent
	public static void onMouseInput(InputEvent.MouseInputEvent event)
	{
		CarryOnCommonClient.consumeSlotKeys();
	}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event)
	{
		if (event.phase != TickEvent.Phase.END)
			return;

		CarryOnCommonClient.checkForKeybinds();
		CarryOnCommonClient.onCarryClientTick();
	}

	@SubscribeEvent
	public static void onWorldUnload(WorldEvent.Unload event)
	{
		if (event.getWorld().isRemote)
			CarryRenderHelper.clearRenderObjects();
	}
}
