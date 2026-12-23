package tschipp.carryon.common.carry;

import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.block.BlockAir;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import tschipp.carryon.Constants;
import tschipp.carryon.common.scripting.CarryOnScript;

public class CarryOnData
{
	private CarryType type = CarryType.INVALID;
	private NBTTagCompound nbt;
	private boolean keyPressed;
	@Nullable
	private CarryOnScript activeScript;
	private int selectedSlot;

	public CarryOnData()
	{
		this(new NBTTagCompound());
	}

	public CarryOnData(NBTTagCompound data)
	{
		this(data, null);

		if (this.nbt.hasKey("activeScript"))
		{
			this.activeScript = CarryOnScript.fromString(this.nbt.getString("activeScript"));
			if (this.activeScript == null)
				this.nbt.removeTag("activeScript");
		}
	}

	private CarryOnData(NBTTagCompound data, @Nullable CarryOnScript activeScript)
	{
		this.nbt = data;

		if (data.hasKey("type"))
		{
			try
			{
				this.type = CarryType.valueOf(data.getString("type"));
			}
			catch (IllegalArgumentException e)
			{
				Constants.LOG.error("Unknown carry type {}, discarding carry data", data.getString("type"));
				this.nbt = new NBTTagCompound();
			}
		}

		this.keyPressed = this.nbt.getBoolean("keyPressed");
		this.selectedSlot = this.nbt.getInteger("selected");
		this.activeScript = activeScript;
	}

	public NBTTagCompound getNbt()
	{
		return this.nbt.copy();
	}

	// Not a copy, must not be modified
	@Nullable
	public NBTTagCompound getContentNbt()
	{
		if (this.type == CarryType.BLOCK && this.nbt.hasKey("block"))
			return this.nbt.getCompoundTag("block");
		if (this.type == CarryType.ENTITY && this.nbt.hasKey("entity"))
			return this.nbt.getCompoundTag("entity");
		return null;
	}

	// Not a copy, must not be modified
	@Nullable
	public NBTTagCompound getTileNbt()
	{
		return this.type == CarryType.BLOCK && this.nbt.hasKey("tile") ? this.nbt.getCompoundTag("tile") : null;
	}

	public void setBlock(IBlockState state, @Nullable TileEntity tile)
	{
		this.setBlock(state, tile == null ? null : tile.writeToNBT(new NBTTagCompound()));
	}

	public void setBlock(IBlockState state, @Nullable NBTTagCompound tileData)
	{
		this.type = CarryType.BLOCK;
		this.nbt.setString("type", this.type.toString());
		this.nbt.setTag("block", NBTUtil.writeBlockState(new NBTTagCompound(), state));

		if (tileData != null)
			this.nbt.setTag("tile", tileData);

		this.nbt.setFloat("weight", this.nbt.toString().length() / 500.0F);
	}

	public IBlockState getBlock()
	{
		if (this.type != CarryType.BLOCK)
			throw new IllegalStateException("Called getBlock on data that contained " + this.type);

		IBlockState state = NBTUtil.readBlockState(this.nbt.getCompoundTag("block"));
		// Forge replaces the blocks of missing mods with copies of air
		return state.getBlock() instanceof BlockAir ? Blocks.AIR.getDefaultState() : state;
	}

	public boolean setEntity(Entity entity)
	{
		NBTTagCompound entityData = new NBTTagCompound();
		if (!entity.writeToNBTAtomically(entityData))
			return false;

		this.setEntity(entityData, entity.width, entity.height);
		return true;
	}

	public void setEntity(NBTTagCompound entityData, float width, float height)
	{
		this.type = CarryType.ENTITY;
		this.nbt.setString("type", this.type.toString());
		this.nbt.setTag("entity", entityData);
		this.nbt.setFloat("weight", height * width);
	}

	@Nullable
	public Entity getEntity(World world)
	{
		if (this.type != CarryType.ENTITY)
			throw new IllegalStateException("Called getEntity on data that contained " + this.type);

		NBTTagCompound entityData = this.nbt.getCompoundTag("entity");
		Entity entity = EntityList.createEntityFromNBT(entityData, world);
		if (entity == null)
		{
			Constants.LOG.error("Could not create the carried entity {}", entityData.getString("id"));
			return null;
		}

		// Restore saved health, so they are not healed after being recreated (tamed wolves)
		if (entity instanceof EntityLivingBase && entityData.hasKey("Health", 99))
			((EntityLivingBase) entity).setHealth(entityData.getFloat("Health"));

		return entity;
	}

	public void setCarryingPlayer(EntityPlayer player)
	{
		this.type = CarryType.PLAYER;
		this.nbt.setString("type", this.type.toString());
		this.nbt.setString("player", player.getUniqueID().toString());
	}

	@Nullable
	public EntityPlayer getCarryingPlayer(World world)
	{
		if (this.type != CarryType.PLAYER)
			throw new IllegalStateException("Called getCarryingPlayer on data that contained " + this.type);

		if (!this.nbt.hasKey("player") || world.getMinecraftServer() == null)
			return null;

		return world.getMinecraftServer().getPlayerList().getPlayerByUUID(UUID.fromString(this.nbt.getString("player")));
	}

	// Saved at pickup, so that the entity doesn't have to be recreated every tick
	public float getWeight()
	{
		return this.nbt.getFloat("weight");
	}

	public Optional<CarryOnScript> getActiveScript()
	{
		return Optional.ofNullable(this.activeScript);
	}

	public void setActiveScript(@Nullable CarryOnScript script)
	{
		this.activeScript = script;
		if (script != null)
			this.nbt.setString("activeScript", script.toString());
		else
			this.nbt.removeTag("activeScript");
	}

	public CarryType getType()
	{
		return this.type;
	}

	public boolean isCarrying()
	{
		return this.type != CarryType.INVALID;
	}

	public boolean isCarrying(CarryType type)
	{
		return this.type == type;
	}

	public boolean isKeyPressed()
	{
		return this.keyPressed;
	}

	public void setKeyPressed(boolean keyPressed)
	{
		this.keyPressed = keyPressed;
		this.nbt.setBoolean("keyPressed", keyPressed);
	}

	public int getSelected()
	{
		return this.selectedSlot;
	}

	public void setSelected(int selectedSlot)
	{
		this.selectedSlot = selectedSlot;
		this.nbt.setInteger("selected", selectedSlot);
	}

	public int getTick()
	{
		return this.nbt.hasKey("tick") ? this.nbt.getInteger("tick") : -1;
	}

	public void setTick(int tick)
	{
		this.nbt.setInteger("tick", tick);
	}

	public void clear()
	{
		this.type = CarryType.INVALID;
		this.nbt = new NBTTagCompound();
		this.activeScript = null;
		// The key state belongs to the player, not the carried object
		this.nbt.setBoolean("keyPressed", this.keyPressed);
	}

	@Override
	public CarryOnData clone()
	{
		return new CarryOnData(this.nbt.copy(), this.activeScript);
	}

	public enum CarryType
	{
		BLOCK,
		ENTITY,
		PLAYER,
		INVALID
	}
}
