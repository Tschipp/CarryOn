package tschipp.carryon.events;

import java.util.ArrayList;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import tschipp.carryon.CarryOnCommon;
import tschipp.carryon.Constants;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnData.CarryType;
import tschipp.carryon.common.carry.CarryOnDataCapability;
import tschipp.carryon.common.carry.CarryOnDataCapabilityProvider;
import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.common.carry.PickupHandler;
import tschipp.carryon.common.carry.PlacementHandler;
import tschipp.carryon.common.item.ItemEntity;
import tschipp.carryon.common.item.ItemTile;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID)
public class CommonEvents
{
	@SubscribeEvent
	public static void onRegisterItems(RegistryEvent.Register<Item> event)
	{
		event.getRegistry().registerAll(new ItemTile(), new ItemEntity());
	}

	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void onBlockClick(PlayerInteractEvent.RightClickBlock event)
	{
		if (event.getWorld().isRemote)
		{
			// The server decides what happens. FAIL prevents swinging the arm in case it's nothing
			if (CarryOnDataManager.isCarrying(event.getEntityPlayer()))
				cancel(event, EnumActionResult.FAIL);
			return;
		}

		EntityPlayerMP player = (EntityPlayerMP) event.getEntityPlayer();
		boolean isMainHand = event.getHand() == EnumHand.MAIN_HAND;
		CarryOnData carry = CarryOnDataManager.viewCarryData(player);

		if (carry.isCarrying())
		{
			if (isMainHand)
				place(player, carry, event);
			cancel(event, EnumActionResult.SUCCESS);
		}
		else if (isMainHand)
		{
			if (PickupHandler.tryPickUpBlock(player, event.getPos(), event.getWorld(), (state, pos) -> !MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(event.getWorld(), pos, state, player))))
				cancel(event, EnumActionResult.SUCCESS);
		}
		else if (player.ticksExisted == carry.getTick() || player.ticksExisted == carry.getTick() + 1)
		{
			// Offhand part of the click that placed something. It would open the clicked chest, for example
			cancel(event, EnumActionResult.SUCCESS);
		}
	}

	private static void place(EntityPlayerMP player, CarryOnData carry, PlayerInteractEvent.RightClickBlock event)
	{
		// This mod repeats clicks while the button is held, so blocks would be placed right after being picked up
		if (Loader.isModLoaded("betterplacement") && carry.isKeyPressed())
			return;

		EnumFacing facing = event.getFace() == null ? EnumFacing.UP : event.getFace();
		if (!carry.isCarrying(CarryType.BLOCK))
		{
			PlacementHandler.tryPlaceEntity(player, event.getPos(), facing);
			return;
		}

		World world = event.getWorld();
		PlacementHandler.tryPlaceBlock(player, event.getPos(), facing, event.getHitVec(), (pos, state) -> {
			BlockSnapshot snapshot = new BlockSnapshot(world, pos, world.getBlockState(pos))
			{
				@Override
				public IBlockState getCurrentBlock()
				{
					// It isn't placed yet, but handlers want to know what it will be
					return state;
				}
			};
			return !MinecraftForge.EVENT_BUS.post(new BlockEvent.PlaceEvent(snapshot, world.getBlockState(event.getPos()), player, EnumHand.MAIN_HAND));
		});
	}

	// Low priority, so that land claim mods can cancel it first
	@SubscribeEvent(priority = EventPriority.LOW)
	public static void onEntityRightClick(PlayerInteractEvent.EntityInteract event)
	{
		boolean cancel = isCarryingEntityOrPlayer(event.getEntityPlayer());

		if (!event.getWorld().isRemote && event.getHand() == EnumHand.MAIN_HAND)
		{
			EntityPlayerMP player = (EntityPlayerMP) event.getEntityPlayer();
			if (cancel)
				PlacementHandler.tryStackEntity(player, event.getTarget());
			else if (!CarryOnDataManager.isCarrying(player))
			{
				// AttackEntityEvent as well, because claim mods don't know the other one
				cancel = PickupHandler.tryPickupEntity(player, event.getTarget(), target -> !MinecraftForge.EVENT_BUS.post(new EntityPickupEvent(player, target)) && !MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(player, target)));
			}
		}

		if (cancel)
			cancel(event, EnumActionResult.SUCCESS);
	}

	@SubscribeEvent(priority = EventPriority.LOW)
	public static void onEntityRightClickSpecific(PlayerInteractEvent.EntityInteractSpecific event)
	{
		// PASS, because this is posted before the event above
		if (isCarryingEntityOrPlayer(event.getEntityPlayer()))
			cancel(event, EnumActionResult.PASS);
	}

	private static boolean isCarryingEntityOrPlayer(EntityPlayer player)
	{
		return CarryOnDataManager.isCarrying(player, CarryType.ENTITY) || CarryOnDataManager.isCarrying(player, CarryType.PLAYER);
	}

	private static void cancel(PlayerInteractEvent event, EnumActionResult result)
	{
		event.setCanceled(true);
		event.setCancellationResult(result);
	}

	@SubscribeEvent
	public static void onServerTick(TickEvent.ServerTickEvent event)
	{
		if (event.phase != TickEvent.Phase.END)
			return;

		// A copy, because script commands could kick players
		for (EntityPlayerMP player : new ArrayList<>(FMLCommonHandler.instance().getMinecraftServerInstance().getPlayerList().getPlayers()))
			CarryOnCommon.onCarryTick(player);

		CarryOnCommon.sendChangedPassengers();
		PickupHandler.onTickEnd();
	}

	@SubscribeEvent
	public static void onClone(PlayerEvent.Clone event)
	{
		PlacementHandler.placeCarriedOnDeath((EntityPlayerMP) event.getOriginal(), (EntityPlayerMP) event.getEntityPlayer(), event.isWasDeath());
	}

	@SubscribeEvent
	public static void harvestSpeed(PlayerEvent.BreakSpeed event)
	{
		if (!CarryOnCommon.onTryBreakBlock(event.getEntityPlayer()))
			event.setNewSpeed(0);
	}

	@SubscribeEvent
	public static void attackEntity(AttackEntityEvent event)
	{
		if (!CarryOnCommon.onAttackedByPlayer(event.getEntityPlayer()))
			event.setCanceled(true);
	}

	@SubscribeEvent
	public static void onBreakBlock(BlockEvent.BreakEvent event)
	{
		if (!CarryOnCommon.onTryBreakBlock(event.getPlayer()))
			event.setCanceled(true);
	}

	@SubscribeEvent
	public static void playerAttack(LivingAttackEvent event)
	{
		if (event.getEntity() instanceof EntityPlayer)
			CarryOnCommon.onPlayerAttacked((EntityPlayer) event.getEntity(), event.getSource());
	}

	@SubscribeEvent
	public static void onLivingUpdate(LivingUpdateEvent event)
	{
		if (!(event.getEntity() instanceof EntityPlayer))
			return;

		EntityPlayer player = (EntityPlayer) event.getEntity();
		CarryOnData carry = CarryOnDataManager.viewCarryData(player);
		if (!carry.isCarrying(CarryType.ENTITY))
			return;

		BlockPos pos = player.getPosition();
		if (player.world.getBlockState(pos).getMaterial() == Material.WATER || player.world.getBlockState(pos.down()).getMaterial() == Material.WATER)
			player.addVelocity(0, -0.01 * carry.getWeight(), 0);
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onDismount(EntityMountEvent event)
	{
		// The passenger is still in the list at this point
		if (event.isDismounting() && event.getEntityMounting() instanceof EntityPlayerMP && event.getEntityBeingMounted() instanceof EntityPlayerMP && event.getEntityBeingMounted().getPassengers().size() < 2)
			CarryOnCommon.onPlayerDismounted((EntityPlayerMP) event.getEntityBeingMounted());
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onTravelToDimension(EntityTravelToDimensionEvent event)
	{
		if (event.getEntity() instanceof EntityPlayerMP)
			CarryOnCommon.onPlayerLeft((EntityPlayerMP) event.getEntity());
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onPlayerDie(LivingDeathEvent event)
	{
		if (event.getEntity() instanceof EntityPlayerMP)
			CarryOnCommon.onPlayerLeft((EntityPlayerMP) event.getEntity());
	}

	@SubscribeEvent
	public static void onPlayerLoggedOut(PlayerLoggedOutEvent event)
	{
		if (event.player instanceof EntityPlayerMP)
			CarryOnCommon.onPlayerLeft((EntityPlayerMP) event.player);
	}

	@SubscribeEvent
	public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event)
	{
		if (event.getObject() instanceof EntityPlayer)
			event.addCapability(CarryOnDataCapability.ID, new CarryOnDataCapabilityProvider());
	}

	@SubscribeEvent
	public static void onStartTracking(PlayerEvent.StartTracking event)
	{
		if (event.getTarget() instanceof EntityPlayer && CarryOnDataManager.isCarrying((EntityPlayer) event.getTarget()))
			CarryOnDataManager.sendCarryData((EntityPlayer) event.getTarget(), (EntityPlayerMP) event.getEntityPlayer());
	}

	@SubscribeEvent
	public static void onJoinWorld(EntityJoinWorldEvent event)
	{
		if (event.getWorld().isRemote)
			return;

		Entity entity = event.getEntity();
		if (entity instanceof EntityPlayerMP)
			CarryOnDataManager.sendCarryData((EntityPlayerMP) entity, (EntityPlayerMP) entity);
		else if (entity instanceof EntityItem && PickupHandler.isDropOfPickedUpObject(event.getWorld(), new BlockPos(entity)))
			event.setCanceled(true);
	}

	@SubscribeEvent
	public static void onHarvestDrops(BlockEvent.HarvestDropsEvent event)
	{
		if (!event.getWorld().isRemote && PickupHandler.isDropOfPickedUpObject(event.getWorld(), event.getPos()))
			event.getDrops().clear();
	}
}
