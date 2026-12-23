package tschipp.carryon.common.carry;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;

import javax.annotation.Nullable;

import com.google.common.base.CharMatcher;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Lists;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBanner.BlockBannerHanging;
import net.minecraft.block.BlockBanner.BlockBannerStanding;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockSkull;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStandingSign;
import net.minecraft.block.BlockWallSign;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import tschipp.carryon.CarryOnCommon;
import tschipp.carryon.Constants;
import tschipp.carryon.common.carry.CarryOnData.CarryType;
import tschipp.carryon.common.config.CarryOnConfig;
import tschipp.carryon.common.config.ListHandler;
import tschipp.carryon.common.scripting.CarryOnScript;
import tschipp.carryon.utils.ItemHelper;

public class PlacementHandler
{
	private static final Vec3d BLOCK_CENTER = new Vec3d(0.5, 0.5, 0.5);
	private static final Set<String> FACING_KEYS = ImmutableSet.of("rotation", "rot", "facing", "face", "direction", "dir", "front", "forward");
	private static final Map<Class<?>, Boolean> PLACEMENT_STATE_OVERRIDES = new HashMap<>();

	public static boolean tryPlaceBlock(EntityPlayerMP player, BlockPos pos, EnumFacing facing, @Nullable Vec3d hitVec, @Nullable BiPredicate<BlockPos, IBlockState> placementCallback)
	{
		CarryOnData carry = CarryOnDataManager.getCarryData(player);
		if (!carry.isCarrying(CarryType.BLOCK))
			return false;

		if (player.ticksExisted == carry.getTick())
			return false;

		World world = player.world;
		Vec3d hit = hitVec == null ? BLOCK_CENTER : hitVec.subtract(pos.getX(), pos.getY(), pos.getZ());

		if (!canReplace(world, pos))
			pos = pos.offset(facing);

		IBlockState state = getPlacementState(carry.getBlock(), player, pos, facing, hit);

		boolean canPlace = canPlace(world, pos, state, facing) && player.canPlayerEdit(pos, facing, ItemStack.EMPTY) && world.isBlockModifiable(player, pos);
		if (!canPlace)
		{
			playFailSound(player);
			return false;
		}

		if (placementCallback != null && !placementCallback.test(pos, state))
			return false;

		if (!setBlock(player, pos, state, carry.getTileNbt()))
		{
			playFailSound(player);
			return false;
		}

		SoundType soundType = state.getBlock().getSoundType(state, world, pos, player);
		world.playSound(null, pos, soundType.getPlaceSound(), SoundCategory.BLOCKS, 1.0f, 0.5f);
		finishPlacement(player, carry);
		return true;
	}

	private static void finishPlacement(EntityPlayerMP player, CarryOnData carry)
	{
		Optional<CarryOnScript> script = carry.getActiveScript();
		stopCarrying(player, carry);
		PickupHandler.swingArm(player);
		// Last, because the command could hurt the player and make them drop what they carry
		script.ifPresent(s -> CarryOnCommon.runScriptCommand(player, s.scriptEffects.commandPlace));
	}

	public static void stopCarrying(EntityPlayerMP player)
	{
		CarryOnData carry = CarryOnDataManager.getCarryData(player);
		if (carry.isCarrying())
			stopCarrying(player, carry);
	}

	private static void stopCarrying(EntityPlayerMP player, CarryOnData carry)
	{
		boolean carriesPlayer = carry.isCarrying(CarryType.PLAYER);

		carry.clear();
		CarryOnDataManager.setCarryData(player, carry);
		player.removePotionEffect(MobEffects.SLOWNESS);

		if (carriesPlayer)
		{
			player.removePassengers();
			CarryOnCommon.syncPassengers(player);
		}
	}

	private static void playFailSound(EntityPlayer player)
	{
		player.world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.BLOCK_LAVA_POP, SoundCategory.PLAYERS, 0.5F, 0.5F);
	}

	private static boolean canReplace(World world, BlockPos pos)
	{
		return world.getBlockState(pos).getBlock().isReplaceable(world, pos) && world.getTileEntity(pos) == null;
	}

	private static boolean canPlace(World world, BlockPos pos, IBlockState state, EnumFacing facing)
	{
		// The carried block is air if its mod was removed
		if (state.getBlock() == Blocks.AIR || world.isOutsideBuildHeight(pos) || !canReplace(world, pos) || !state.getBlock().canPlaceBlockOnSide(world, pos, facing))
			return false;

		// For signs and banners, only their items check whether they have something to stand on or hang from
		BlockPos support = null;
		if (state.getBlock() instanceof BlockStandingSign || state.getBlock() instanceof BlockBannerStanding)
			support = pos.down();
		else if (state.getBlock() instanceof BlockWallSign || state.getBlock() instanceof BlockBannerHanging)
			support = pos.offset(state.getValue(BlockWallSign.FACING).getOpposite());
		if (support != null && !world.getBlockState(support).getMaterial().isSolid())
			return false;

		AxisAlignedBB box = state.getCollisionBoundingBox(world, pos);
		return box == null || world.checkNoEntityCollision(box.offset(pos));
	}

	private static IBlockState getPlacementState(IBlockState state, EntityPlayer player, BlockPos pos, EnumFacing facing, Vec3d hit)
	{
		IBlockState placementState = getStateForPlacement(state, player, pos, facing, hit);
		for (IProperty<?> prop : state.getPropertyKeys())
		{
			Class<?> valueClass = prop.getValueClass();
			if (valueClass == EnumFacing.class || valueClass == EnumFacing.Axis.class || valueClass == BlockLog.EnumAxis.class || ListHandler.isPropertyException(prop))
				state = updateProperty(state, placementState, prop);
		}

		return state;
	}

	private static <T extends Comparable<T>> IBlockState updateProperty(IBlockState state, IBlockState otherState, IProperty<T> prop)
	{
		return state.withProperty(prop, otherState.getValue(prop));
	}

	private static IBlockState getStateForPlacement(IBlockState state, EntityPlayer player, BlockPos pos, EnumFacing facing, Vec3d hit)
	{
		Block block = state.getBlock();
		EnumFacing towardsPlayer = player.getHorizontalFacing().getOpposite();

		// These vanilla blocks are turned after being placed, or by their items
		if (block instanceof BlockChest)
			return state.withProperty(BlockChest.FACING, towardsPlayer);
		if (block instanceof BlockStandingSign || block instanceof BlockBannerStanding)
			return state.withProperty(BlockStandingSign.ROTATION, getRotation(player.rotationYaw + 180.0F));
		if (block instanceof BlockWallSign || block instanceof BlockBannerHanging)
			return facing.getAxis().isHorizontal() ? state.withProperty(BlockWallSign.FACING, facing) : state;
		if (block instanceof BlockSkull)
			return state.withProperty(BlockSkull.FACING, facing == EnumFacing.DOWN ? EnumFacing.UP : facing);

		// Asking these for a state fails, and they have no direction
		if (block instanceof BlockSlab && ((BlockSlab) block).isDouble())
			return state;

		if (overridesPlacementState(block.getClass()))
		{
			try
			{
				IBlockState placementState = block.getStateForPlacement(player.world, pos, facing, (float) hit.x, (float) hit.y, (float) hit.z, block.damageDropped(state), player, EnumHand.MAIN_HAND);
				if (placementState != null && placementState.getBlock() == block)
					return placementState;
			}
			catch (RuntimeException e)
			{
				Constants.LOG.warn("Could not get the placement state of {}", state, e);
			}
		}

		// A block that is turned after being placed as well
		for (IProperty<?> prop : state.getPropertyKeys())
		{
			if (prop.getValueClass() == EnumFacing.class)
				state = withFacing(state, prop, prop.getAllowedValues().contains(EnumFacing.UP) ? EnumFacing.getDirectionFromEntityLiving(pos, player) : towardsPlayer);
		}
		return state;
	}

	@SuppressWarnings("unchecked")
	private static IBlockState withFacing(IBlockState state, IProperty<?> prop, EnumFacing facing)
	{
		return prop.getAllowedValues().contains(facing) ? state.withProperty((IProperty<EnumFacing>) prop, facing) : state;
	}

	private static int getRotation(float yaw)
	{
		return MathHelper.floor(yaw * 16.0F / 360.0F + 0.5D) & 15;
	}

	private static boolean overridesPlacementState(Class<?> blockClass)
	{
		return PLACEMENT_STATE_OVERRIDES.computeIfAbsent(blockClass, clazz -> {
			try
			{
				// Found by its parameters, because one of the two variants is obfuscated
				for (Method method : Block.class.getMethods())
				{
					if (method.getReturnType() == IBlockState.class && method.getParameterCount() >= 8 && getDeclaringClass(clazz, method) != Block.class)
						return true;
				}
				return false;
			}
			catch (ReflectiveOperationException | LinkageError e)
			{
				return true;
			}
		});
	}

	private static Class<?> getDeclaringClass(Class<?> blockClass, Method method) throws ReflectiveOperationException
	{
		try
		{
			return blockClass.getMethod(method.getName(), method.getParameterTypes()).getDeclaringClass();
		}
		catch (LinkageError e)
		{
			// Happens on servers if any method of the block uses a client class. Method handles only look at the one method
			MethodHandles.Lookup lookup = MethodHandles.lookup();
			MethodHandle handle = lookup.findVirtual(blockClass, method.getName(), MethodType.methodType(method.getReturnType(), method.getParameterTypes()));
			return lookup.revealDirect(handle).getDeclaringClass();
		}
	}

	private static boolean setBlock(EntityPlayerMP player, BlockPos pos, IBlockState state, @Nullable NBTTagCompound tileData)
	{
		World world = player.world;
		IBlockState oldState = world.getBlockState(pos);
		try
		{
			if (!world.setBlockState(pos, state))
				return false;

			restoreFacing(world, pos, state);

			if (tileData != null)
				loadTileEntity(player, pos, state, tileData.copy());

			world.notifyNeighborsOfStateChange(pos.down(), world.getBlockState(pos.down()).getBlock(), true);
			return true;
		}
		catch (RuntimeException e)
		{
			Constants.LOG.error("Could not place carried block {}", state, e);
			player.sendMessage(new TextComponentString(TextFormatting.RED + "Error detected. Cannot place block. Execute \"/carryon clear\" to remove it"));
			PickupHandler.removeBlock(player, world, pos, state, null);
			world.setBlockState(pos, oldState);
			return false;
		}
	}

	// Vanilla flips furnaces and dispensers in onBlockAdded if a full block is in front of them, so set the intended facing again
	private static void restoreFacing(World world, BlockPos pos, IBlockState state)
	{
		IBlockState placedState = world.getBlockState(pos);
		// Chests turn to connect to each other
		if (placedState.getBlock() != state.getBlock() || state.getBlock() instanceof BlockChest)
			return;

		for (IProperty<?> prop : state.getPropertyKeys())
		{
			if (prop.getValueClass() == EnumFacing.class)
				placedState = updateProperty(placedState, state, prop);
		}
		world.setBlockState(pos, placedState, 2);
	}

	private static void loadTileEntity(EntityPlayer player, BlockPos pos, IBlockState state, NBTTagCompound tileData)
	{
		tileData.setInteger("x", pos.getX());
		tileData.setInteger("y", pos.getY());
		tileData.setInteger("z", pos.getZ());
		rotateTileData(player, state, tileData);

		World world = player.world;
		TileEntity tile = world.getTileEntity(pos);
		if (tile == null || !new ResourceLocation(tileData.getString("id")).equals(TileEntity.getKey(tile.getClass())))
		{
			// Some blocks don't create the right tile entity by themselves
			TileEntity savedTile = TileEntity.create(world, tileData);
			if (savedTile != null)
			{
				world.setTileEntity(pos, savedTile);
				savedTile.markDirty();
				return;
			}
		}

		if (tile != null)
		{
			tile.readFromNBT(tileData);
			tile.markDirty();
		}
		else
			Constants.LOG.error("Carried block {} has no tile entity anymore, its data is lost: {}", state, tileData);
	}

	private static void rotateTileData(EntityPlayer player, IBlockState state, NBTTagCompound tileData)
	{
		if (state.getBlock() instanceof BlockSkull && state.getValue(BlockSkull.FACING) == EnumFacing.UP)
		{
			tileData.setByte("Rot", (byte) getRotation(player.rotationYaw));
			return;
		}

		for (IProperty<?> prop : state.getPropertyKeys())
		{
			if (prop.getValueClass() == EnumFacing.class)
				return;
		}

		EnumFacing facing = player.getHorizontalFacing().getOpposite();
		for (String key : tileData.getKeySet())
		{
			if (!FACING_KEYS.contains(key.toLowerCase(Locale.ROOT)))
				continue;

			if (tileData.hasKey(key, 8))
			{
				boolean isUpperCase = CharMatcher.javaUpperCase().matchesAllOf(tileData.getString(key));
				tileData.setString(key, isUpperCase ? facing.getName().toUpperCase(Locale.ROOT) : facing.getName());
			}
			else if (tileData.hasKey(key, 3))
				tileData.setInteger(key, facing.getIndex());
			else if (tileData.hasKey(key, 1))
				tileData.setByte(key, (byte) facing.getIndex());
			return;
		}
	}

	public static boolean tryPlaceEntity(EntityPlayerMP player, BlockPos pos, EnumFacing facing)
	{
		CarryOnData carry = CarryOnDataManager.getCarryData(player);
		if (!carry.isCarrying(CarryType.ENTITY) && !carry.isCarrying(CarryType.PLAYER))
			return false;

		if (player.ticksExisted == carry.getTick())
			return false;

		World world = player.world;
		if (!world.getBlockState(pos).getBlock().isReplaceable(world, pos))
			pos = pos.offset(facing);

		if (!world.getBlockState(pos).getBlock().isReplaceable(world, pos))
		{
			playFailSound(player);
			return false;
		}

		if (carry.isCarrying(CarryType.PLAYER))
		{
			EntityPlayer otherPlayer = carry.getCarryingPlayer(world);
			player.removePassengers();
			if (otherPlayer != null)
				otherPlayer.setPositionAndUpdate(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);

			finishPlacement(player, carry);
			return true;
		}

		Entity entity = carry.getEntity(world);
		if (entity == null)
		{
			playFailSound(player);
			return false;
		}

		entity.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		if (!spawnEntity(player, entity))
			return false;

		if (entity instanceof EntityLiving)
			((EntityLiving) entity).playLivingSound();

		finishPlacement(player, carry);
		return true;
	}

	private static boolean spawnEntity(EntityPlayer player, Entity entity)
	{
		if (player.world.spawnEntity(entity))
			return true;

		Constants.LOG.warn("Could not place carried entity {}, the spawn was refused", entity);
		playFailSound(player);
		return false;
	}

	public static void tryStackEntity(EntityPlayerMP player, Entity entityClicked)
	{
		if (!CarryOnConfig.settings.stackableEntities)
			return;

		CarryOnData carry = CarryOnDataManager.getCarryData(player);
		World world = player.world;

		Entity entityHeld;
		if (carry.isCarrying(CarryType.ENTITY))
			entityHeld = carry.getEntity(world);
		else if (carry.isCarrying(CarryType.PLAYER))
			entityHeld = carry.getCarryingPlayer(world);
		else
			return;

		if (entityHeld == null)
			return;

		if (!world.isBlockModifiable(player, new BlockPos(entityClicked)))
		{
			playFailSound(player);
			return;
		}

		double sizeHeldEntity = entityHeld.height * entityHeld.width;
		double distance = entityClicked.getPosition().distanceSq(player.getPosition());
		entityClicked = PickupHandler.getMultipartParentOrSelf(entityClicked);
		Entity lowestEntity = entityClicked.getLowestRidingEntity();
		if (getPassengerCount(lowestEntity) >= CarryOnConfig.settings.maxEntityStackLimit - 1)
		{
			playFailSound(player);
			return;
		}

		Entity topEntity = getTopPassenger(lowestEntity);
		if (topEntity == entityHeld || !ListHandler.isStackingPermitted(topEntity))
			return;

		if (CarryOnConfig.settings.entitySizeMattersStacking && sizeHeldEntity > topEntity.height * topEntity.width)
		{
			playFailSound(player);
			return;
		}

		if (topEntity instanceof EntityHorse)
			((EntityHorse) topEntity).setHorseTamed(true);

		if (carry.isCarrying(CarryType.ENTITY))
		{
			entityHeld.setPosition(entityClicked.posX, distance < 6 ? entityClicked.posY + 2.6 : entityClicked.posY, entityClicked.posZ);
			if (!spawnEntity(player, entityHeld))
				return;

			if (distance < 6)
				entityHeld.setPositionAndUpdate(entityClicked.posX, entityClicked.posY, entityClicked.posZ);
			entityHeld.startRiding(topEntity, false);
		}
		else if (!entityHeld.startRiding(topEntity, false))
		{
			playFailSound(player);
			return;
		}

		if (topEntity instanceof EntityPlayerMP)
			CarryOnCommon.syncPassengers((EntityPlayerMP) topEntity);

		world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_HORSE_SADDLE, SoundCategory.PLAYERS, 0.5F, 1.5F);
		finishPlacement(player, carry);
	}

	public static void placeCarriedOnDeath(EntityPlayerMP oldPlayer, EntityPlayerMP newPlayer, boolean died)
	{
		CarryOnData carry = CarryOnDataManager.getCarryData(oldPlayer);
		if (!carry.isCarrying())
			return;

		boolean keepCarrying = (!died || oldPlayer.world.getGameRules().getBoolean("keepInventory")) && !carry.isCarrying(CarryType.PLAYER);
		if (keepCarrying || !placeCarried(oldPlayer))
		{
			newPlayer.inventory.currentItem = carry.getSelected();
			CarryOnDataManager.setCarryData(newPlayer, carry);
		}
	}

	public static boolean placeCarried(EntityPlayerMP player)
	{
		CarryOnData carry = CarryOnDataManager.getCarryData(player);
		if (carry.isCarrying(CarryType.ENTITY))
		{
			Entity entity = carry.getEntity(player.world);
			if (entity == null)
				return false;

			moveToDropPos(entity, player);
			if (!spawnEntity(player, entity))
				return false;
		}
		else if (carry.isCarrying(CarryType.BLOCK))
		{
			if (!placeNearby(player, carry) && !dropAsItem(player, carry))
				return false;
		}

		stopCarrying(player);
		return true;
	}

	private static boolean placeNearby(EntityPlayerMP player, CarryOnData carry)
	{
		for (BlockPos pos : getNearbyPositions(player))
		{
			if (!canReplace(player.world, pos))
				continue;

			IBlockState state = getPlacementState(carry.getBlock(), player, pos, EnumFacing.UP, BLOCK_CENTER);
			if (canPlace(player.world, pos, state, EnumFacing.UP))
				return setBlock(player, pos, state, carry.getTileNbt());
		}
		return false;
	}

	private static boolean dropAsItem(EntityPlayerMP player, CarryOnData carry)
	{
		IBlockState state = carry.getBlock();
		ItemStack stack = ItemHelper.getItem(state, carry.getTileNbt());
		if (stack.isEmpty())
		{
			Constants.LOG.warn("Found no space to place carried block {}, and it has no item to drop", state);
			return false;
		}

		// Skulls already have everything they need
		if (carry.getTileNbt() != null && !(state.getBlock() instanceof BlockSkull))
			stack.setTagInfo("BlockEntityTag", carry.getTileNbt().copy());

		player.entityDropItem(stack, 0);
		return true;
	}

	private static List<BlockPos> getNearbyPositions(EntityPlayer player)
	{
		int distance = 14;
		BlockPos center = new BlockPos(player);
		List<BlockPos> positions = Lists.newArrayList(BlockPos.getAllInBox(center.add(-distance, -distance, -distance), center.add(distance, distance, distance)));
		positions.sort(Comparator.comparingDouble(pos -> pos.distanceSqToCenter(player.posX, player.posY, player.posZ)));
		return positions;
	}

	private static void moveToDropPos(Entity entity, EntityPlayer player)
	{
		entity.setPosition(player.posX, player.posY, player.posZ);
		if (hasSpace(entity))
			return;

		for (BlockPos pos : getNearbyPositions(player))
		{
			entity.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			if (!player.world.isOutsideBuildHeight(pos) && hasSpace(entity))
				return;
		}

		entity.setPosition(player.posX, player.posY, player.posZ);
	}

	private static boolean hasSpace(Entity entity)
	{
		return entity.world.getCollisionBoxes(entity, entity.getEntityBoundingBox()).isEmpty();
	}

	private static int getPassengerCount(Entity entity)
	{
		int passengers = 0;
		while (entity.isBeingRidden())
		{
			entity = entity.getPassengers().get(0);
			passengers++;
		}
		return passengers;
	}

	private static Entity getTopPassenger(Entity entity)
	{
		while (entity.isBeingRidden())
			entity = entity.getPassengers().get(0);
		return entity;
	}
}
