package tschipp.carryon.common.item;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockAir;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.scripting.ScriptManager;

public class ItemTile extends LegacyCarryItem
{
	public ItemTile()
	{
		super("tile_item");
	}

	@Override
	protected String getContentName(NBTTagCompound tag)
	{
		return tag.getString("block");
	}

	@Override
	@Nullable
	protected CarryOnData createCarryData(NBTTagCompound tag, World world, BlockPos pos)
	{
		Block block = Block.getBlockFromName(tag.getString("block"));
		// Forge replaces the blocks of missing mods with copies of air
		if (block == null || block instanceof BlockAir)
			return null;

		IBlockState state = getState(tag, block);
		// Blocks without tile entity have an empty tag here
		NBTTagCompound tileData = tag.getCompoundTag("tileData").copy();

		CarryOnData data = new CarryOnData();
		data.setBlock(state, tileData.hasNoTags() ? null : tileData);
		ScriptManager.inspectBlock(state, world, pos, tileData).ifPresent(data::setActiveScript);
		return data;
	}

	@SuppressWarnings("deprecation")
	private static IBlockState getState(NBTTagCompound tag, Block block)
	{
		// "meta" is the damage of the item that the block drops, so it's only good enough if there is nothing else
		if (!tag.hasKey("stateid"))
			return block.getStateFromMeta(tag.getInteger("meta"));

		// The id could be from a different world, where blocks have other numbers
		int stateId = tag.getInteger("stateid");
		IBlockState state = Block.getStateById(stateId);
		return state.getBlock() == block ? state : block.getStateFromMeta(stateId >> 12 & 15);
	}
}
