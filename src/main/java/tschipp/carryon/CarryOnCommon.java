package tschipp.carryon;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.command.CommandSenderWrapper;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.network.play.server.SPacketSetPassengers;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnData.CarryType;
import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.common.carry.PlacementHandler;
import tschipp.carryon.common.config.CarryOnConfig;

public class CarryOnCommon
{
	private static final Set<EntityPlayerMP> CHANGED_VEHICLES = new HashSet<>();

	public static void onCarryTick(EntityPlayerMP player)
	{
		CarryOnData carry = CarryOnDataManager.viewCarryData(player);
		if (!carry.isCarrying())
			return;

		if (carry.isCarrying(CarryType.PLAYER) && !isCarriedPlayerPresent(player))
		{
			PlacementHandler.placeCarried(player);
			return;
		}

		player.inventory.currentItem = carry.getSelected();

		// Respawning with keepInventory removes the effect
		if (player.ticksExisted == 1)
			applySlowness(player, carry);

		if (carry.getActiveScript().isPresent())
			runScriptCommand(player, carry.getActiveScript().get().scriptEffects.commandLoop);
	}

	private static boolean isCarriedPlayerPresent(EntityPlayerMP player)
	{
		for (Entity passenger : player.getPassengers())
		{
			if (passenger instanceof EntityPlayer && passenger.world == player.world)
				return true;
		}
		return false;
	}

	public static void runScriptCommand(EntityPlayerMP player, String cmd)
	{
		if (cmd.isEmpty())
			return;

		MinecraftServer server = player.getServerWorld().getMinecraftServer();
		ICommandSender sender = CommandSenderWrapper.create(server).withEntity(player, player.getPositionVector()).withSendCommandFeedback(false);
		server.getCommandManager().executeCommand(sender, cmd);
	}

	/**
	 * Returns true if the block can be broken.
	 */
	public static boolean onTryBreakBlock(EntityPlayer player)
	{
		return player == null || CarryOnConfig.settings.hitWhileCarrying || !CarryOnDataManager.isCarrying(player);
	}

	/**
	 * Returns true if the entity can be attacked.
	 */
	public static boolean onAttackedByPlayer(EntityPlayer player)
	{
		return player == null || CarryOnConfig.settings.hitWhileCarrying || !CarryOnDataManager.isCarrying(player);
	}

	public static void onPlayerAttacked(EntityPlayer player, DamageSource source)
	{
		// Always drop when suffocating, as the player can't break free while carrying
		if (!(player instanceof EntityPlayerMP) || !CarryOnConfig.settings.dropCarriedWhenHit && source != DamageSource.IN_WALL)
			return;

		// The event is also posted for damage that has no effect
		if (player.isEntityInvulnerable(source) || player.capabilities.disableDamage && !source.canHarmInCreative())
			return;

		if (CarryOnDataManager.isCarrying(player))
			PlacementHandler.placeCarried((EntityPlayerMP) player);
	}

	public static void onPlayerDismounted(EntityPlayerMP vehicle)
	{
		CarryOnData carry = CarryOnDataManager.getCarryData(vehicle);
		if (!carry.isCarrying(CarryType.PLAYER))
			return;

		carry.clear();
		CarryOnDataManager.setCarryData(vehicle, carry);
		vehicle.removePotionEffect(MobEffects.SLOWNESS);
		syncPassengers(vehicle);
	}

	public static void onPlayerLeft(EntityPlayerMP player)
	{
		if (player.getRidingEntity() instanceof EntityPlayerMP)
		{
			EntityPlayerMP vehicle = (EntityPlayerMP) player.getRidingEntity();
			if (CarryOnDataManager.isCarrying(vehicle, CarryType.PLAYER))
				PlacementHandler.placeCarried(vehicle);
		}

		if (CarryOnDataManager.isCarrying(player, CarryType.PLAYER))
			PlacementHandler.placeCarried(player);
	}

	// Vanilla doesn't tell the vehicle itself who is riding it
	public static void syncPassengers(EntityPlayerMP vehicle)
	{
		CHANGED_VEHICLES.add(vehicle);
	}

	public static void sendChangedPassengers()
	{
		for (EntityPlayerMP vehicle : CHANGED_VEHICLES)
			vehicle.connection.sendPacket(new SPacketSetPassengers(vehicle));
		CHANGED_VEHICLES.clear();
	}

	public static void applySlowness(EntityPlayer player, CarryOnData carry)
	{
		if (!player.isCreative() || CarryOnConfig.settings.slownessInCreative)
			player.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 100000000, potionLevel(carry), false, false));
	}

	public static int potionLevel(CarryOnData carry)
	{
		int i = 1;
		if (carry.isCarrying(CarryType.ENTITY))
		{
			if (CarryOnConfig.settings.heavyEntities)
				i = (int) carry.getWeight();
			i = (int) (i * CarryOnConfig.settings.entitySlownessMultiplier);
		}
		else if (carry.isCarrying(CarryType.BLOCK))
		{
			if (CarryOnConfig.settings.heavyTiles)
				i = (int) carry.getWeight();
			i = (int) (i * CarryOnConfig.settings.blockSlownessMultiplier);
		}

		return Math.min(i, 4);
	}
}
