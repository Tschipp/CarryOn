package tschipp.carryon.common.carry;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import tschipp.carryon.CarryOn;
import tschipp.carryon.common.carry.CarryOnData.CarryType;
import tschipp.carryon.networking.clientbound.ClientboundSyncCarryDataPacket;

public class CarryOnDataManager
{
	// Returns a copy, changes only take effect through setCarryData
	public static CarryOnData getCarryData(EntityPlayer player)
	{
		return viewCarryData(player).clone();
	}

	// Not a copy, must not be modified. For code that runs every tick or frame
	public static CarryOnData viewCarryData(EntityPlayer player)
	{
		ICarryOnDataCapability capability = player.getCapability(CarryOnDataCapability.CAPABILITY, null);
		return capability == null ? new CarryOnData() : capability.getCarryData();
	}

	public static boolean isCarrying(EntityPlayer player)
	{
		return viewCarryData(player).isCarrying();
	}

	public static boolean isCarrying(EntityPlayer player, CarryType type)
	{
		return viewCarryData(player).isCarrying(type);
	}

	public static void setCarryData(EntityPlayer player, CarryOnData data)
	{
		data.setSelected(player.inventory.currentItem);
		data.setTick(player.ticksExisted);
		storeCarryData(player, data.clone());

		if (player instanceof EntityPlayerMP)
			syncCarryData((EntityPlayerMP) player);
	}

	// Doesn't sync, used on the client for data that comes from the server
	public static void storeCarryData(EntityPlayer player, CarryOnData data)
	{
		ICarryOnDataCapability capability = player.getCapability(CarryOnDataCapability.CAPABILITY, null);
		if (capability != null)
			capability.setCarryData(data);
	}

	// Both sides already know this, so it isn't synced
	public static void setKeyPressed(EntityPlayer player, boolean keyPressed)
	{
		viewCarryData(player).setKeyPressed(keyPressed);
	}

	public static void syncCarryData(EntityPlayerMP player)
	{
		if (!canReceivePackets(player))
			return;

		ClientboundSyncCarryDataPacket packet = new ClientboundSyncCarryDataPacket(player);
		CarryOn.network.sendToAllTracking(packet, player);
		CarryOn.network.sendTo(packet, player);
	}

	public static void sendCarryData(EntityPlayer carrier, EntityPlayerMP receiver)
	{
		if (canReceivePackets(receiver))
			CarryOn.network.sendTo(new ClientboundSyncCarryDataPacket(carrier), receiver);
	}

	private static boolean canReceivePackets(EntityPlayerMP player)
	{
		// Fake players of other mods have no connection, or one without a channel
		return player.connection != null && player.connection.netManager != null && player.connection.netManager.channel() != null;
	}
}
