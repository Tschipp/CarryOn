package tschipp.carryon.utils;

import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBanner;
import net.minecraft.block.BlockSkull;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBanner;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

public class ItemHelper
{
	public static ItemStack getItem(IBlockState state, @Nullable NBTTagCompound tileData)
	{
		Block block = state.getBlock();
		if (block instanceof BlockSkull && tileData != null)
		{
			ItemStack skull = new ItemStack(Items.SKULL, 1, tileData.getByte("SkullType"));
			if (tileData.hasKey("Owner", 10))
				skull.setTagInfo("SkullOwner", tileData.getCompoundTag("Owner").copy());
			return skull;
		}

		if (block instanceof BlockBanner && tileData != null)
			return ItemBanner.makeBanner(EnumDyeColor.byDyeDamage(tileData.getInteger("Base")), tileData.getTagList("Patterns", 10).copy());

		ItemStack stack = new ItemStack(Item.getItemFromBlock(block), 1, block.damageDropped(state));
		if (!stack.isEmpty())
			return stack;

		// Cauldrons, repeaters and others belong to a separate item that isn't linked to the block
		return new ItemStack(block.getItemDropped(state, new Random(), 0), 1, block.damageDropped(state));
	}
}
