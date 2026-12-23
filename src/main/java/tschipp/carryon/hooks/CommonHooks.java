package tschipp.carryon.hooks;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import tschipp.carryon.common.carry.CarryOnData.CarryType;
import tschipp.carryon.common.carry.CarryOnDataManager;

// Called from the code that CarryOnTransformer inserts, so anything renamed here has to be renamed there as well
public class CommonHooks
{
	public static boolean isSlotLocked(InventoryPlayer inventory)
	{
		return inventory.player != null && CarryOnDataManager.isCarrying(inventory.player);
	}

	public static int getFirstEmptyUnlockedSlot(InventoryPlayer inventory)
	{
		int lockedSlot = CarryOnDataManager.viewCarryData(inventory.player).getSelected();
		for (int i = 0; i < inventory.mainInventory.size(); i++)
		{
			if (i != lockedSlot && inventory.mainInventory.get(i).isEmpty())
				return i;
		}
		return -1;
	}

	public static boolean positionPassenger(Entity vehicle, Entity passenger)
	{
		if (!isCarriedPlayer(vehicle, passenger) || !vehicle.isPassenger(passenger))
			return false;

		Vec3d forward = new Vec3d(0, 0, 0.6).rotateYaw((float) Math.toRadians(-((EntityPlayer) vehicle).renderYawOffset));
		passenger.setPosition(vehicle.posX + forward.x, vehicle.posY + 0.4, vehicle.posZ + forward.z);
		onPassengerTurned(vehicle, passenger);
		return true;
	}

	public static void onPassengerTurned(Entity vehicle, Entity passenger)
	{
		if (!isCarriedPlayer(vehicle, passenger))
			return;

		passenger.setRenderYawOffset(vehicle.rotationYaw);
		float yaw = MathHelper.wrapDegrees(passenger.rotationYaw - vehicle.rotationYaw);
		float clampedYaw = MathHelper.clamp(yaw, -30.0F, 30.0F);
		passenger.prevRotationYaw += clampedYaw - yaw;
		passenger.rotationYaw += clampedYaw - yaw;
		passenger.setRotationYawHead(passenger.rotationYaw);
	}

	private static boolean isCarriedPlayer(Entity vehicle, Entity passenger)
	{
		return vehicle instanceof EntityPlayer && passenger instanceof EntityPlayer && CarryOnDataManager.isCarrying((EntityPlayer) vehicle, CarryType.PLAYER);
	}
}
