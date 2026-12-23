package tschipp.carryon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import tschipp.carryon.client.keybinds.CarryOnKeybinds;
import tschipp.carryon.client.render.CarryingItemRenderLayer;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.compat.MoBendsCompat;
import tschipp.carryon.networking.clientbound.ClientboundSyncCarryDataPacket;

@SideOnly(Side.CLIENT)
public class CarryOnCommonClient
{
	public static void init()
	{
		CarryOnKeybinds.registerKeybinds();

		for (RenderPlayer renderer : Minecraft.getMinecraft().getRenderManager().getSkinMap().values())
			renderer.addLayer(new CarryingItemRenderLayer());

		MoBendsCompat.init();
	}

	public static void onCarryDataReceived(ClientboundSyncCarryDataPacket packet)
	{
		Minecraft mc = Minecraft.getMinecraft();
		mc.addScheduledTask(() -> {
			Entity entity = mc.world == null ? null : mc.world.getEntityByID(packet.getEntityId());
			if (entity instanceof EntityPlayer)
				CarryOnDataManager.storeCarryData((EntityPlayer) entity, packet.readCarryData());
		});
	}

	public static void checkForKeybinds()
	{
		EntityPlayerSP player = Minecraft.getMinecraft().player;
		if (player == null)
			return;

		boolean isPressed = CarryOnKeybinds.isCarryKeyDown(player);
		if (isPressed != CarryOnDataManager.viewCarryData(player).isKeyPressed())
		{
			CarryOnKeybinds.onCarryKey(isPressed);
			CarryOnDataManager.setKeyPressed(player, isPressed);
		}
	}

	public static void onCarryClientTick()
	{
		EntityPlayerSP player = Minecraft.getMinecraft().player;
		if (player == null)
			return;

		CarryOnData carry = CarryOnDataManager.viewCarryData(player);
		if (carry.isCarrying())
		{
			player.inventory.currentItem = carry.getSelected();
			closeContainerScreen();
		}
	}

	public static void closeContainerScreen()
	{
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.player != null && mc.currentScreen instanceof GuiContainer && CarryOnDataManager.isCarrying(mc.player))
			mc.player.closeScreen();
	}

	public static void consumeSlotKeys()
	{
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.player == null || !CarryOnDataManager.isCarrying(mc.player))
			return;

		GameSettings settings = mc.gameSettings;
		for (KeyBinding key : settings.keyBindsHotbar)
			consume(key);
		consume(settings.keyBindPickBlock);
		consume(settings.keyBindSwapHands);
	}

	private static void consume(KeyBinding key)
	{
		while (key.isPressed())
		{
			// isPressed takes away one of the waiting presses
		}
	}
}
