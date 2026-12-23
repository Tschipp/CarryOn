package tschipp.carryon.common.carry;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTBase;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;

public class CarryOnDataCapabilityProvider implements ICapabilitySerializable<NBTBase>
{
	private final ICarryOnDataCapability impl = new CarryOnDataCapability();

	@Override
	public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing)
	{
		return capability == CarryOnDataCapability.CAPABILITY;
	}

	@Override
	@Nullable
	public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing)
	{
		return capability == CarryOnDataCapability.CAPABILITY ? CarryOnDataCapability.CAPABILITY.cast(this.impl) : null;
	}

	@Override
	public NBTBase serializeNBT()
	{
		return CarryOnDataCapability.CAPABILITY.writeNBT(this.impl, null);
	}

	@Override
	public void deserializeNBT(NBTBase nbt)
	{
		CarryOnDataCapability.CAPABILITY.readNBT(this.impl, null, nbt);
	}
}
