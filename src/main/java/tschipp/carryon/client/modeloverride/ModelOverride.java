package tschipp.carryon.client.modeloverride;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;

public class ModelOverride
{
	// For example minecraft:chest;2{Lock:""}->(block)minecraft:wool;5, where only the two names are required
	private static final Pattern FORMAT = Pattern.compile("(?<from>.+?)->\\s*(\\((?<type>\\w+)\\))?(?<to>.+)");
	private static final Pattern OBJECT_FORMAT = Pattern.compile("\\s*(?<name>[^;{\\s]+)\\s*(;\\s*(?<meta>\\d+))?\\s*(?<nbt>\\{.*\\})?\\s*");

	private final IBlockState block;
	private final boolean hasMeta;
	@Nullable
	private final NBTTagCompound tag;
	private final Object renderObject;

	private ModelOverride(IBlockState block, boolean hasMeta, @Nullable NBTTagCompound tag, Object renderObject)
	{
		this.block = block;
		this.hasMeta = hasMeta;
		this.tag = tag;
		this.renderObject = renderObject;
	}

	@Nullable
	public static ModelOverride of(String str)
	{
		Matcher matcher = FORMAT.matcher(str);
		if (!matcher.matches())
			throw new IllegalArgumentException("it must look like \"block->item\"");

		ParsedObject from = new ParsedObject(matcher.group("from"));
		ParsedObject to = new ParsedObject(matcher.group("to"));
		if (!from.isModLoaded() || !to.isModLoaded())
			return null;

		Object renderObject = "block".equals(matcher.group("type")) ? to.getBlockState() : to.getItemStack();
		return new ModelOverride(from.getBlockState(), from.meta != 0, from.tag, renderObject);
	}

	public boolean hasMeta()
	{
		return this.hasMeta;
	}

	public boolean matches(IBlockState state, @Nullable NBTTagCompound tileData)
	{
		if (this.hasMeta ? state != this.block : state.getBlock() != this.block.getBlock())
			return false;

		if (this.tag == null)
			return true;

		for (String key : this.tag.getKeySet())
		{
			if (tileData == null || !NBTUtil.areNBTEquals(this.tag.getTag(key), tileData.getTag(key), true))
				return false;
		}
		return true;
	}

	// Either an ItemStack or an IBlockState
	public Object getRenderObject()
	{
		return this.renderObject;
	}

	private static class ParsedObject
	{
		private final String name;
		private final int meta;
		@Nullable
		private final NBTTagCompound tag;

		private ParsedObject(String str)
		{
			Matcher matcher = OBJECT_FORMAT.matcher(str);
			if (!matcher.matches())
				throw new IllegalArgumentException("\"" + str + "\" must look like \"name;meta{nbt}\"");

			try
			{
				this.name = matcher.group("name");
				this.meta = matcher.group("meta") == null ? 0 : Integer.parseInt(matcher.group("meta"));
				this.tag = matcher.group("nbt") == null ? null : JsonToNBT.getTagFromJson(matcher.group("nbt"));
			}
			catch (NumberFormatException | NBTException e)
			{
				throw new IllegalArgumentException(e.getMessage(), e);
			}
		}

		private boolean isModLoaded()
		{
			return Loader.isModLoaded(new ResourceLocation(this.name).getResourceDomain());
		}

		@SuppressWarnings("deprecation")
		private IBlockState getBlockState()
		{
			Block block = Block.getBlockFromName(this.name);
			if (block == null)
				throw new IllegalArgumentException("there is no block called " + this.name);

			return this.meta == 0 ? block.getDefaultState() : block.getStateFromMeta(this.meta);
		}

		private ItemStack getItemStack()
		{
			Item item = Item.getByNameOrId(this.name);
			if (item == null)
				throw new IllegalArgumentException("there is no item called " + this.name);

			ItemStack stack = new ItemStack(item, 1, this.meta);
			stack.setTagCompound(this.tag);
			return stack;
		}
	}
}
