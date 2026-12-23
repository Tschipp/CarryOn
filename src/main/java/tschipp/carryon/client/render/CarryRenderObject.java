package tschipp.carryon.client.render;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import tschipp.carryon.client.modeloverride.ModelOverride;
import tschipp.carryon.client.modeloverride.ModelOverrideHandler;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnData.CarryType;
import tschipp.carryon.common.scripting.CarryOnScript;
import tschipp.carryon.common.scripting.CarryOnScript.ScriptRender;
import tschipp.carryon.utils.ItemHelper;

@SideOnly(Side.CLIENT)
public class CarryRenderObject
{
	@Nullable
	public final IBlockState state;
	// If this is empty, the block itself is rendered
	public final ItemStack stack;
	@Nullable
	public final Entity entity;
	public final float width;
	public final float height;
	public boolean isBroken = false;

	private CarryRenderObject(@Nullable IBlockState state, ItemStack stack, @Nullable Entity entity, float width, float height)
	{
		this.state = state;
		this.stack = stack;
		this.entity = entity;
		this.width = width;
		this.height = height;
	}

	public static CarryRenderObject create(EntityPlayer player, CarryOnData carry)
	{
		if (carry.isCarrying(CarryType.BLOCK))
			return createBlock(player, carry);
		if (carry.isCarrying(CarryType.ENTITY))
			return createEntity(player.world, carry);
		return new CarryRenderObject(null, ItemStack.EMPTY, null, 1, 1);
	}

	@SuppressWarnings("deprecation")
	private static CarryRenderObject createBlock(EntityPlayer player, CarryOnData carry)
	{
		IBlockState state = withDefaultOrientation(carry.getBlock());

		CarryOnScript script = carry.getActiveScript().orElse(null);
		if (script != null && script.scriptRender.renderNameBlock != null)
		{
			Block block = Block.getBlockFromName(script.scriptRender.renderNameBlock.toString());
			if (block != null)
			{
				state = block.getStateFromMeta(script.scriptRender.renderMeta);
				ItemStack stack = ItemHelper.getItem(state, null);
				if (!stack.isEmpty() && !script.scriptRender.renderNBT.hasNoTags())
					stack.setTagCompound(script.scriptRender.renderNBT.copy());
				return createBlock(player, state, stack);
			}
		}

		ModelOverride override = ModelOverrideHandler.getModelOverride(state, carry.getTileNbt()).orElse(null);
		if (override != null && override.getRenderObject() instanceof ItemStack)
			return new CarryRenderObject(state, (ItemStack) override.getRenderObject(), null, 0.8F, 0.5F);
		if (override != null)
			return createBlock(player, (IBlockState) override.getRenderObject(), ItemStack.EMPTY);

		return createBlock(player, state, ItemHelper.getItem(state, carry.getTileNbt()));
	}

	private static CarryRenderObject createBlock(EntityPlayer player, IBlockState state, ItemStack stack)
	{
		float width = 1;
		float height = 1;
		try
		{
			AxisAlignedBB box = state.getBoundingBox(player.world, player.getPosition());
			if (box.maxX > box.minX && box.maxY > box.minY)
			{
				width = (float) (box.maxX - box.minX);
				height = (float) (box.maxY - box.minY);
			}
		}
		catch (RuntimeException e)
		{
			// Some blocks can't tell their size when they aren't in the world
		}

		return new CarryRenderObject(state, stack, null, width, height);
	}

	private static IBlockState withDefaultOrientation(IBlockState state)
	{
		IBlockState defaultState = state.getBlock().getDefaultState();
		for (IProperty<?> prop : state.getPropertyKeys())
		{
			if (prop.getValueClass() == EnumFacing.class || prop.getValueClass() == EnumFacing.Axis.class)
				state = copyProperty(defaultState, state, prop);
		}
		return state;
	}

	private static <T extends Comparable<T>> IBlockState copyProperty(IBlockState from, IBlockState to, IProperty<T> prop)
	{
		return to.withProperty(prop, from.getValue(prop));
	}

	private static CarryRenderObject createEntity(World world, CarryOnData carry)
	{
		Entity entity = carry.getEntity(world);
		// Old scripts were written for the size of the carried entity, even if they show another one
		Entity sizeEntity = null;

		if (carry.getActiveScript().isPresent())
		{
			CarryOnScript script = carry.getActiveScript().get();
			ScriptRender render = script.scriptRender;
			if (script.legacy)
				sizeEntity = entity;

			Entity otherEntity = render.renderNameEntity == null ? null : EntityList.createEntityByIDFromName(render.renderNameEntity, world);
			if (otherEntity != null)
				entity = otherEntity;

			if (entity != null && !render.renderNBT.hasNoTags())
			{
				NBTTagCompound tag = entity.writeToNBT(new NBTTagCompound());
				tag.merge(render.renderNBT);
				entity.readFromNBT(tag);
			}
		}

		if (entity == null)
			return new CarryRenderObject(null, ItemStack.EMPTY, null, 1, 1);

		// Without a real id, so that nothing confuses it with an entity in the world
		entity.setEntityId(-1);
		entity.setAlwaysRenderNameTag(false);
		entity.rotationYaw = 0;
		entity.prevRotationYaw = 0;
		entity.rotationPitch = 0;
		entity.prevRotationPitch = 0;
		if (entity instanceof EntityLivingBase)
		{
			EntityLivingBase living = (EntityLivingBase) entity;
			living.renderYawOffset = 0;
			living.prevRenderYawOffset = 0;
			living.rotationYawHead = 0;
			living.prevRotationYawHead = 0;
			living.hurtTime = 0;
		}
		if (sizeEntity == null)
			sizeEntity = entity;
		return new CarryRenderObject(null, ItemStack.EMPTY, entity, sizeEntity.width, sizeEntity.height);
	}
}
