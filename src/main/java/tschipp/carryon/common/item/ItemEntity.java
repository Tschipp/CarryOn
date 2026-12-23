package tschipp.carryon.common.item;

import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.scripting.ScriptManager;

public class ItemEntity extends LegacyCarryItem
{
	public ItemEntity()
	{
		super("entity_item");
	}

	@Override
	protected String getContentName(NBTTagCompound tag)
	{
		return tag.getString("entity");
	}

	@Override
	@Nullable
	protected CarryOnData createCarryData(NBTTagCompound tag, World world, BlockPos pos)
	{
		String name = this.getContentName(tag);
		if (name.isEmpty() || EntityList.getClass(new ResourceLocation(name)) == null)
			return null;

		NBTTagCompound entityData = tag.getCompoundTag("entityData").copy();
		entityData.setString("id", name);
		Entity entity = EntityList.createEntityFromNBT(entityData, world);
		if (entity == null)
			return null;

		CarryOnData data = new CarryOnData();
		data.setEntity(entityData, entity.width, entity.height);
		ScriptManager.inspectEntity(entity, true).ifPresent(data::setActiveScript);
		return data;
	}
}
