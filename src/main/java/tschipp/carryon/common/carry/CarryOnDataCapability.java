package tschipp.carryon.common.carry;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import tschipp.carryon.Constants;

public class CarryOnDataCapability implements ICarryOnDataCapability
{
	public static final ResourceLocation ID = new ResourceLocation(Constants.MOD_ID, "carry_on_data");

	@CapabilityInject(ICarryOnDataCapability.class)
	public static Capability<ICarryOnDataCapability> CAPABILITY = null;

	private CarryOnData data = new CarryOnData();

	public static void register()
	{
		CapabilityManager.INSTANCE.register(ICarryOnDataCapability.class, new Storage(), CarryOnDataCapability::new);
	}

	@Override
	public CarryOnData getCarryData()
	{
		return this.data;
	}

	@Override
	public void setCarryData(CarryOnData data)
	{
		this.data = data;
	}

	public static class Storage implements Capability.IStorage<ICarryOnDataCapability>
	{
		@Override
		public NBTBase writeNBT(Capability<ICarryOnDataCapability> capability, ICarryOnDataCapability instance, @Nullable EnumFacing side)
		{
			return instance.getCarryData().getNbt();
		}

		@Override
		public void readNBT(Capability<ICarryOnDataCapability> capability, ICarryOnDataCapability instance, @Nullable EnumFacing side, NBTBase nbt)
		{
			instance.setCarryData(new CarryOnData(((NBTTagCompound) nbt).copy()));
		}
	}
}
