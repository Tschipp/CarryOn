package tschipp.carryon;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnData.CarryType;
import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.common.carry.PlacementHandler;
import tschipp.carryon.common.command.CommandCarryOn;
import tschipp.carryon.config.ConfigLoader;
import tschipp.carryon.networking.clientbound.ClientboundStartRidingPacket;
import tschipp.carryon.networking.clientbound.ClientboundSyncCarryDataPacket;
import tschipp.carryon.networking.clientbound.ClientboundSyncScriptsPacket;
import tschipp.carryon.networking.serverbound.ServerboundCarryKeyPressedPacket;
import tschipp.carryon.platform.Services;

public class CarryOnCommon
{
	public static void registerServerPackets()
	{
		Services.PLATFORM.registerServerboundPacket(
				Constants.PACKET_ID_KEY_PRESSED,
				0,
				ServerboundCarryKeyPressedPacket.class,
				ServerboundCarryKeyPressedPacket::toBytes,
				ServerboundCarryKeyPressedPacket::new,
				ServerboundCarryKeyPressedPacket::handle
		);
	}

	public static void registerClientPackets()
	{
		Services.PLATFORM.registerClientboundPacket(
				Constants.PACKET_ID_START_RIDING,
				1,
				ClientboundStartRidingPacket.class,
				ClientboundStartRidingPacket::toBytes,
				ClientboundStartRidingPacket::new,
				ClientboundStartRidingPacket::handle
		);

		Services.PLATFORM.registerClientboundPacket(
				Constants.PACKET_ID_SYNC_SCRIPTS,
				2,
				ClientboundSyncScriptsPacket.class,
				ClientboundSyncScriptsPacket::toBytes,
				ClientboundSyncScriptsPacket::new,
				ClientboundSyncScriptsPacket::handle
		);

		Services.PLATFORM.registerClientboundPacket(
				Constants.PACKET_ID_SYNC_CARRY_ON_DATA,
				3,
				ClientboundSyncCarryDataPacket.class,
				ClientboundSyncCarryDataPacket::toBytes,
				ClientboundSyncCarryDataPacket::new,
				ClientboundSyncCarryDataPacket::handle
		);
	}

	public static void registerConfig()
	{
		ConfigLoader.registerConfig(Constants.COMMON_CONFIG);
		ConfigLoader.registerConfig(Constants.CLIENT_CONFIG);
	}

	public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher)
	{
		CommandCarryOn.register(dispatcher);
	}


	public static void onCarryTick(ServerPlayer player)
	{
	    CarryOnData carry = CarryOnDataManager.getCarryData(player);
	    if(carry.isCarrying())
	    {
			// Safety net: resync once after joining or respawning, in case the client missed the initial sync
			if(player.tickCount == 1)
				CarryOnDataManager.syncCarryData(player);

			// The carried player is gone (e.g. dismounted by another mod, or a stale state from an old save)
			if(carry.isCarrying(CarryType.PLAYER) && !player.isVehicle())
			{
				carry.clear();
				CarryOnDataManager.setCarryData(player, carry);
				return;
			}

	        if(carry.getActiveScript().isPresent())
	        {
	            String cmd = carry.getActiveScript().get().scriptEffects().commandLoop();
	            if(!cmd.isEmpty())
	                player.getServer().getCommands().performPrefixedCommand(player.getServer().createCommandSourceStack(), "/execute as " + player.getGameProfile().getName() + " run " + cmd);
	        }

		    if (!Constants.COMMON_CONFIG.settings.slownessInCreative && player.isCreative())
			    return;

		    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1, potionLevel(carry, player.level()), false, false));

		    Inventory inv = player.getInventory();
			inv.selected = carry.getSelected();
	    }
	}

	/**
	 * Returns true if the block can be broken.
	 */
	public static boolean onTryBreakBlock(Player player)
	{
		if (player != null && !Constants.COMMON_CONFIG.settings.hitWhileCarrying)
		{
			CarryOnData carry = CarryOnDataManager.getCarryData(player);
			if(carry.isCarrying())
				return false;
		}
		return true;
	}

	/**
	 * Returns true of the entity can be attacked
	 */
	public static boolean onAttackedByPlayer(Player player)
	{
		if (player != null && !Constants.COMMON_CONFIG.settings.hitWhileCarrying)
		{
			CarryOnData carry = CarryOnDataManager.getCarryData(player);
			if(carry.isCarrying())
				return false;
		}
		return true;
	}

	public static void onPlayerAttacked(Player player, DamageSource source)
	{
		if (player.level().isClientSide)
			return;

		if (player.isInvulnerableTo(source) || (player.getAbilities().invulnerable && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)))
			return;

		if (Constants.COMMON_CONFIG.settings.dropCarriedWhenHit || source.is(DamageTypes.IN_WALL))
		{
			CarryOnData carry = CarryOnDataManager.getCarryData(player);
			if (carry.isCarrying())
			{
				PlacementHandler.placeCarried((ServerPlayer) player);
			}

		}
	}


	/**
	 * Called when a player disconnects or dies. If another player carries them, they are dropped first.
	 * Otherwise vanilla removes the carrier from the world together with the disconnecting passenger.
	 */
	public static void onRiderDisconnected(ServerPlayer rider)
	{
		if (rider.getVehicle() instanceof ServerPlayer carrier)
		{
			CarryOnData carry = CarryOnDataManager.getCarryData(carrier);
			if (carry.isCarrying(CarryType.PLAYER))
				PlacementHandler.placeCarried(carrier);
		}
	}

	public static void onPlayerDisconnected(ServerPlayer player)
	{
		onRiderDisconnected(player);

		// A carried player can't be saved together with the carrier, so drop them
		CarryOnData carry = CarryOnDataManager.getCarryData(player);
		if (carry.isCarrying(CarryType.PLAYER))
			PlacementHandler.placeCarried(player);
	}

	private static int potionLevel(CarryOnData carry, Level level)
	{
		if(carry.isCarrying(CarryType.PLAYER))
			return 1;
		if(carry.isCarrying(CarryType.ENTITY))
		{
			int i = 1;
			if (Constants.COMMON_CONFIG.settings.heavyEntities)
				i = carry.getWeight(level);

			i = (int) (i * Constants.COMMON_CONFIG.settings.entitySlownessMultiplier);
			return Math.min(i, 4);
		}
		if(carry.isCarrying(CarryType.BLOCK))
		{
			int i = 1;
			if (Constants.COMMON_CONFIG.settings.heavyTiles)
				i = carry.getWeight(level);

			i = (int) (i * Constants.COMMON_CONFIG.settings.blockSlownessMultiplier);
			return Math.min(i, 4);
		}
		return 0;
	}
}
