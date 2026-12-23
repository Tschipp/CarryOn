package tschipp.carryon.client.keybinds;

import org.lwjgl.input.Keyboard;

import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import tschipp.carryon.CarryOn;
import tschipp.carryon.networking.serverbound.ServerboundCarryKeyPressedPacket;

@SideOnly(Side.CLIENT)
public class CarryOnKeybinds
{
	public static KeyBinding carryKey;

	public static void registerKeybinds()
	{
		carryKey = new KeyBinding("key.carry.desc", Keyboard.KEY_LSHIFT, "key.carry.category");
		ClientRegistry.registerKeyBinding(carryKey);
	}

	public static boolean isCarryKeyDown(EntityPlayer player)
	{
		return carryKey.getKeyCode() == Keyboard.KEY_NONE ? player.isSneaking() : carryKey.isKeyDown();
	}

	public static void onCarryKey(boolean pressed)
	{
		CarryOn.network.sendToServer(new ServerboundCarryKeyPressedPacket(pressed));
	}
}
