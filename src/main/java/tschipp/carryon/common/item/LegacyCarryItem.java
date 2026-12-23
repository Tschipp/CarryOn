package tschipp.carryon.common.item;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketHeldItemChange;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import tschipp.carryon.CarryOnCommon;
import tschipp.carryon.Constants;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.common.carry.PlacementHandler;

/*
 * Until 1.12.7, whatever a player carried was an item in their hand. These items still have to exist, so that the ones in
 * old worlds can be converted. If that isn't possible, they stay as they are.
 */
public abstract class LegacyCarryItem extends Item
{
	private static final String[] OLD_PLAYER_TAGS = {"carrySlot", "overrideKey", "carryOnKeyPressed"};

	protected LegacyCarryItem(String name)
	{
		this.setRegistryName(Constants.MOD_ID, name);
		this.setUnlocalizedName(name);
		this.setMaxStackSize(1);
	}

	protected abstract String getContentName(NBTTagCompound tag);

	@Nullable
	protected abstract CarryOnData createCarryData(NBTTagCompound tag, World world, BlockPos pos);

	@Nullable
	private CarryOnData createCarryData(ItemStack stack, Entity holder)
	{
		if (!stack.hasTagCompound())
			return null;

		try
		{
			return this.createCarryData(stack.getTagCompound(), holder.world, holder.getPosition());
		}
		catch (RuntimeException e)
		{
			Constants.LOG.error("Could not convert old item {}", stack.getTagCompound(), e);
			return null;
		}
	}

	@Override
	public void onUpdate(ItemStack stack, World world, Entity entity, int itemSlot, boolean isSelected)
	{
		// Fake players of other mods don't save what they carry
		if (world.isRemote || !(entity instanceof EntityPlayerMP) || entity instanceof FakePlayer || entity.ticksExisted % 10 != 0)
			return;

		EntityPlayerMP player = (EntityPlayerMP) entity;
		if (!player.isEntityAlive() || player.isSpectator() || CarryOnDataManager.isCarrying(player))
			return;

		// Don't take it away while the player is moving items around
		if (player.openContainer != player.inventoryContainer || !player.inventory.getItemStack().isEmpty())
			return;

		CarryOnData data = this.createCarryData(stack, player);
		if (data == null || !removeFromInventory(player, stack))
			return;

		CarryOnDataManager.setCarryData(player, data);
		CarryOnCommon.applySlowness(player, data);
		for (String key : OLD_PLAYER_TAGS)
			player.getEntityData().removeTag(key);
		Constants.LOG.info("Converted old item with {} that {} was carrying", this.getContentName(stack.getTagCompound()), player.getName());
	}

	private static boolean removeFromInventory(EntityPlayerMP player, ItemStack stack)
	{
		InventoryPlayer inventory = player.inventory;
		// The slot that onUpdate gets is ambiguous, because armor and offhand are counted separately
		int slot = -1;
		for (int i = 0; i < inventory.getSizeInventory(); i++)
		{
			if (inventory.getStackInSlot(i) == stack)
				slot = i;
		}
		if (slot == -1)
			return false;

		if (InventoryPlayer.isHotbar(slot))
		{
			inventory.setInventorySlotContents(slot, ItemStack.EMPTY);
			inventory.currentItem = slot;
			player.connection.sendPacket(new SPacketHeldItemChange(slot));
		}
		else
		{
			inventory.setInventorySlotContents(slot, inventory.getCurrentItem());
			inventory.setInventorySlotContents(inventory.currentItem, ItemStack.EMPTY);
		}
		return true;
	}

	@Override
	public boolean onEntityItemUpdate(EntityItem entityItem)
	{
		World world = entityItem.world;
		if (world.isRemote || entityItem.ticksExisted % 20 != 1)
			return false;

		// /give also drops a copy that nobody can pick up, only to show the animation. It has to disappear again
		if (entityItem.writeToNBT(new NBTTagCompound()).getShort("PickupDelay") == Short.MAX_VALUE)
			return false;

		entityItem.setNoDespawn();
		CarryOnData data = this.createCarryData(entityItem.getItem(), entityItem);
		if (data == null || !place(data, (WorldServer) world, entityItem))
			return false;

		entityItem.setDead();
		return true;
	}

	private static boolean place(CarryOnData data, WorldServer world, EntityItem entityItem)
	{
		FakePlayer player = FakePlayerFactory.getMinecraft(world);
		player.setWorld(world);
		player.setPosition(entityItem.posX, entityItem.posY, entityItem.posZ);

		CarryOnDataManager.setCarryData(player, data);
		boolean isPlaced = PlacementHandler.placeCarried(player);
		CarryOnDataManager.setCarryData(player, new CarryOnData());
		return isPlaced;
	}

	@Override
	public String getItemStackDisplayName(ItemStack stack)
	{
		return stack.hasTagCompound() ? this.getContentName(stack.getTagCompound()) : super.getItemStackDisplayName(stack);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag)
	{
		if (stack.hasTagCompound())
			tooltip.add(I18n.format("carryon.legacy_item.tooltip"));
	}
}
