package tschipp.carryon.common.carry;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.SetMultimap;

import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketAnimation;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.GameType;
import net.minecraft.world.World;
import tschipp.carryon.CarryOnCommon;
import tschipp.carryon.Constants;
import tschipp.carryon.common.config.CarryOnConfig;
import tschipp.carryon.common.config.ListHandler;
import tschipp.carryon.common.pickupcondition.PickupCondition;
import tschipp.carryon.common.pickupcondition.PickupConditionHandler;
import tschipp.carryon.common.scripting.CarryOnScript;
import tschipp.carryon.common.scripting.ScriptManager;

public class PickupHandler
{
	private static final SetMultimap<World, BlockPos> PICKED_UP_BLOCKS = HashMultimap.create();
	private static final List<BlockPickup> BLOCK_PICKUPS = new ArrayList<>();
	private static boolean isRemovingEntity = false;

	public static boolean canCarryGeneral(EntityPlayerMP player)
	{
		if (!player.getHeldItemMainhand().isEmpty() || !player.getHeldItemOffhand().isEmpty())
			return false;

		CarryOnData carry = CarryOnDataManager.viewCarryData(player);
		if (carry.isCarrying())
			return false;

		if (!carry.isKeyPressed())
			return false;

		//Needed so that we don't pick up and place in the same tick
		if (player.ticksExisted == carry.getTick())
			return false;

		GameType gameType = player.interactionManager.getGameType();
		return gameType != GameType.SPECTATOR && gameType != GameType.ADVENTURE;
	}

	private static boolean isInDistance(EntityPlayerMP player, double x, double y, double z)
	{
		double maxDistance = CarryOnConfig.settings.maxDistance;
		if (CarryOnConfig.settings.scaleDistance)
		{
			IAttributeInstance reach = player.getEntityAttribute(EntityPlayer.REACH_DISTANCE);
			maxDistance *= reach.getAttributeValue() / reach.getBaseValue();
		}

		return player.getDistanceSq(x, y, z) < maxDistance * maxDistance;
	}

	public static boolean tryPickUpBlock(EntityPlayerMP player, BlockPos pos, World world, @Nullable BiPredicate<IBlockState, BlockPos> pickupCallback)
	{
		if (!canCarryGeneral(player))
			return false;

		IBlockState state = world.getBlockState(pos);
		if (state.getBlock().isAir(state, world, pos) || !ListHandler.isPermitted(state.getBlock()))
			return false;

		// Reject pickup of Double blocks, if they use the vanilla property
		if (hasPropertyType(state, BlockDoor.EnumDoorHalf.class) || hasPropertyType(state, BlockDoublePlant.EnumBlockHalf.class))
			return false;

		TileEntity tile = world.getTileEntity(pos);
		NBTTagCompound nbt = tile == null ? new NBTTagCompound() : tile.writeToNBT(new NBTTagCompound());

		Optional<CarryOnScript> result = ScriptManager.inspectBlock(state, world, pos, nbt);
		if (!result.isPresent() || !result.get().legacy)
		{
			if (!isInDistance(player, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5))
				return false;

			if (!result.isPresent() || !result.get().overrideChecks)
			{
				if (state.getBlockHardness(world, pos) == -1 && !player.isCreative() && !CarryOnConfig.settings.pickupUnbreakableBlocks)
					return false;

				if (tile == null && !CarryOnConfig.settings.pickupAllBlocks)
					return false;
			}

			//Check if TE is locked
			if (!nbt.getString("Lock").isEmpty())
				return false;

			Optional<PickupCondition> cond = PickupConditionHandler.getPickupCondition(state);
			if (cond.isPresent() && !cond.get().isFulfilled(player))
				return false;
		}

		if (result.isPresent() && !result.get().fulfillsConditions(player))
			return false;

		if (pickupCallback != null && !pickupCallback.test(state, pos))
			return false;

		if (player.openContainer != player.inventoryContainer)
			player.closeScreen();

		CarryOnData carry = CarryOnDataManager.getCarryData(player);
		if (result.isPresent())
		{
			carry.setActiveScript(result.get());
			CarryOnCommon.runScriptCommand(player, result.get().scriptEffects.commandInit);
		}

		SoundType soundType = state.getBlock().getSoundType(state, world, pos, player);
		carry.setBlock(state, tile);
		if (!removeBlock(player, world, pos, state, carry.getTileNbt()))
			return false;

		CarryOnDataManager.setCarryData(player, carry);
		BLOCK_PICKUPS.add(new BlockPickup(player, world, pos, state, carry.getTileNbt()));
		world.playSound(null, pos, soundType.getHitSound(), SoundCategory.BLOCKS, 1.0f, 0.5f);
		swingArm(player);
		CarryOnCommon.applySlowness(player, carry);
		return true;
	}

	static boolean removeBlock(EntityPlayerMP player, World world, BlockPos pos, IBlockState state, @Nullable NBTTagCompound tileData)
	{
		PICKED_UP_BLOCKS.put(world, pos);

		// The blocks of some mods can't handle that their tile entity is already gone, but it doesn't matter anymore
		try
		{
			world.removeTileEntity(pos);
		}
		catch (RuntimeException e)
		{
			Constants.LOG.error("Error while removing the tile entity of {}", state, e);
		}

		try
		{
			world.setBlockToAir(pos);
		}
		catch (RuntimeException e)
		{
			Constants.LOG.error("Error while removing {}", state, e);

			if (world.isAirBlock(pos))
				world.markAndNotifyBlock(pos, world.getChunkFromBlockCoords(pos), state, Blocks.AIR.getDefaultState(), 3);
		}

		if (world.getBlockState(pos).getBlock() == state.getBlock())
		{
			if (tileData != null)
				world.setTileEntity(pos, TileEntity.create(world, tileData));
			player.sendMessage(new TextComponentString(TextFormatting.RED + "Error detected. Cannot pick up block."));
			return false;
		}

		// Other players could still take something out of it until they are updated
		for (EntityPlayer other : world.playerEntities)
		{
			if (other.openContainer != other.inventoryContainer && !other.openContainer.canInteractWith(other))
				other.closeScreen();
		}
		return true;
	}

	public static boolean tryPickupEntity(EntityPlayerMP player, Entity entity, @Nullable Predicate<Entity> pickupCallback)
	{
		entity = getMultipartParentOrSelf(entity);

		if (!canCarryGeneral(player))
			return false;

		if (entity.hurtResistantTime != 0)
			return false;

		if (entity.isDead)
			return false;

		if (!player.world.isBlockModifiable(player, new BlockPos(entity)))
			return false;

		// Entities that aren't registered can't be saved
		if (!(entity instanceof EntityPlayer) && EntityList.getKey(entity) == null)
			return false;

		boolean permitted = ListHandler.isPermitted(entity);
		Optional<CarryOnScript> result = ScriptManager.inspectEntity(entity, permitted);
		if (!result.isPresent() || !result.get().legacy)
		{
			boolean overrideChecks = result.isPresent() && result.get().overrideChecks;

			if (!isInDistance(player, entity.posX, entity.posY, entity.posZ))
				return false;

			if (isTamed(entity) && !player.getUniqueID().equals(((EntityTameable) entity).getOwnerId()))
				return false;

			//We can pick up baby animals even if the grown up animal is blacklisted.
			if (!permitted && !overrideChecks && !(CarryOnConfig.settings.allowBabies && isBaby(entity)))
				return false;

			//Non-Creative only guards
			if (!player.isCreative())
			{
				if (!overrideChecks && !CarryOnConfig.settings.pickupHostileMobs && entity.isCreatureType(EnumCreatureType.MONSTER, false) && !(CarryOnConfig.settings.tamedHostileMobExemption && isTamed(entity)))
					return false;

				if (entity.height > CarryOnConfig.settings.maxEntityHeight || entity.width > CarryOnConfig.settings.maxEntityWidth)
					return false;
			}

			Optional<PickupCondition> cond = PickupConditionHandler.getPickupCondition(entity);
			if (cond.isPresent() && !cond.get().isFulfilled(player))
				return false;
		}

		if (entity instanceof EntityPlayer && (!CarryOnConfig.settings.pickupPlayers || ((EntityPlayer) entity).isCreative() && !player.isCreative()))
			return false;

		if (result.isPresent() && !result.get().fulfillsConditions(player))
			return false;

		if (pickupCallback != null && !pickupCallback.test(entity))
			return false;

		CarryOnData carry = CarryOnDataManager.getCarryData(player);
		result.ifPresent(carry::setActiveScript);

		entity.removePassengers();
		entity.dismountRidingEntity();

		if (entity instanceof EntityPlayer)
		{
			EntityPlayer otherPlayer = (EntityPlayer) entity;
			if (otherPlayer.isPlayerSleeping())
				otherPlayer.wakeUpPlayer(true, true, false);

			if (!otherPlayer.startRiding(player, true))
				return false;

			CarryOnCommon.syncPassengers(player);
			result.ifPresent(script -> CarryOnCommon.runScriptCommand(player, script.scriptEffects.commandInit));
			carry.setCarryingPlayer(otherPlayer);
		}
		else
		{
			if (entity instanceof EntityAnimal)
				((EntityAnimal) entity).clearLeashed(true, true);

			result.ifPresent(script -> CarryOnCommon.runScriptCommand(player, script.scriptEffects.commandInit));
			if (!carry.setEntity(entity))
				return false;

			removeEntity(entity);
		}

		CarryOnDataManager.setCarryData(player, carry);
		player.world.playSound(null, player.getPosition(), SoundEvents.ITEM_ARMOR_EQUIP_GENERIC, SoundCategory.AMBIENT, 1.0f, 0.5f);
		swingArm(player);
		// The client also runs its own interaction with the entity, so undo it there
		player.sendContainerToPlayer(player.inventoryContainer);
		CarryOnCommon.applySlowness(player, carry);
		return true;
	}

	private static void removeEntity(Entity entity)
	{
		isRemovingEntity = true;
		try
		{
			entity.setDead();
		}
		finally
		{
			isRemovingEntity = false;
		}
	}

	// Drops of picked up objects were already saved with them, so they would be duplicated
	public static boolean isDropOfPickedUpObject(World world, BlockPos pos)
	{
		return isRemovingEntity || PICKED_UP_BLOCKS.containsEntry(world, pos);
	}

	public static void onTickEnd()
	{
		PICKED_UP_BLOCKS.clear();

		for (BlockPickup pickup : BLOCK_PICKUPS)
		{
			try
			{
				pickup.checkUndone();
			}
			catch (RuntimeException e)
			{
				Constants.LOG.error("Could not check whether {} was put back", pickup.state, e);
			}
		}
		BLOCK_PICKUPS.clear();
	}

	// Also sent to the player, whose client doesn't know in advance if the interaction does something
	static void swingArm(EntityPlayerMP player)
	{
		player.swingArm(EnumHand.MAIN_HAND);
		player.connection.sendPacket(new SPacketAnimation(player, 0));
	}

	static Entity getMultipartParentOrSelf(Entity entity)
	{
		if (entity instanceof MultiPartEntityPart && ((MultiPartEntityPart) entity).parent instanceof Entity)
			return (Entity) ((MultiPartEntityPart) entity).parent;
		return entity;
	}

	private static boolean isTamed(Entity entity)
	{
		return entity instanceof EntityTameable && ((EntityTameable) entity).getOwnerId() != null;
	}

	private static boolean isBaby(Entity entity)
	{
		return entity instanceof EntityAgeable && (((EntityAgeable) entity).getGrowingAge() < 0 || ((EntityAgeable) entity).isChild());
	}

	private static boolean hasPropertyType(IBlockState state, Class<?> valueClass)
	{
		for (IProperty<?> prop : state.getPropertyKeys())
		{
			if (prop.getValueClass() == valueClass)
				return true;
		}
		return false;
	}

	// SpongeForge asks its plugins only after the click was handled, and puts the block back if one of them refuses.
	// The player would then have a second one
	private static class BlockPickup
	{
		private final EntityPlayerMP player;
		private final World world;
		private final BlockPos pos;
		private final IBlockState state;
		@Nullable
		private final NBTTagCompound tileData;

		private BlockPickup(EntityPlayerMP player, World world, BlockPos pos, IBlockState state, @Nullable NBTTagCompound tileData)
		{
			this.player = player;
			this.world = world;
			this.pos = pos.toImmutable();
			this.state = state;
			this.tileData = tileData == null ? null : tileData.copy();
		}

		private void checkUndone()
		{
			if (this.world.getBlockState(this.pos) != this.state || !CarryOnDataManager.isCarrying(this.player, CarryOnData.CarryType.BLOCK))
				return;

			TileEntity tile = this.world.getTileEntity(this.pos);
			NBTTagCompound restoredData = getComparableData(tile);
			if (!restoredData.equals(withoutNumbers(this.tileData)))
			{
				// SpongeForge can't restore the contents, because the tile entity was removed first. With any other contents it's a different block
				if (tile == null || this.tileData == null || !restoredData.equals(getComparableData(this.state.getBlock().createTileEntity(this.world, this.state))))
					return;

				tile.readFromNBT(this.tileData);
				tile.markDirty();
				this.world.notifyBlockUpdate(this.pos, this.state, this.state, 3);
			}
			PlacementHandler.stopCarrying(this.player);
		}

		private static NBTTagCompound getComparableData(@Nullable TileEntity tile)
		{
			return withoutNumbers(tile == null ? null : tile.writeToNBT(new NBTTagCompound()));
		}

		// The position and counters like the burn time of a furnace can be different
		private static NBTTagCompound withoutNumbers(@Nullable NBTTagCompound data)
		{
			NBTTagCompound result = data == null ? new NBTTagCompound() : data.copy();
			for (String key : new ArrayList<>(result.getKeySet()))
			{
				if (result.hasKey(key, 99))
					result.removeTag(key);
			}
			return result;
		}
	}
}
