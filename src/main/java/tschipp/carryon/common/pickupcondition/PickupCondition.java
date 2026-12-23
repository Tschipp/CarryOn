package tschipp.carryon.common.pickupcondition;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import tschipp.carryon.common.config.ListHandler;
import tschipp.carryon.compat.GamestageCompat;
import tschipp.carryon.utils.StringHelper;

public class PickupCondition
{
	// For example minecraft:wool;5(stage), where the metadata is optional
	private static final Pattern FORMAT = Pattern.compile("([^;()]+)(?:;(\\d+))?\\(([^()]+)\\)");
	private static final int ANY_META = -1;

	private final String name;
	private final int meta;
	private final String condition;

	private PickupCondition(String name, int meta, String condition)
	{
		this.name = name;
		this.meta = meta;
		this.condition = condition;
	}

	@Nullable
	public static PickupCondition of(String str)
	{
		Matcher matcher = FORMAT.matcher(str.trim());
		if (!matcher.matches())
			return null;

		int meta = matcher.group(2) == null ? ANY_META : Integer.parseInt(matcher.group(2));
		return new PickupCondition(matcher.group(1).trim(), meta, matcher.group(3).trim());
	}

	public boolean matches(IBlockState state)
	{
		return (this.meta == ANY_META || this.meta == state.getBlock().getMetaFromState(state)) && this.matchesName(ListHandler.getName(state.getBlock()));
	}

	public boolean matches(Entity entity)
	{
		return this.matchesName(ListHandler.getName(entity));
	}

	private boolean matchesName(String toMatch)
	{
		return this.name.contains("*") ? StringHelper.matchesWildcards(toMatch, this.name) : this.name.equals(toMatch);
	}

	public boolean hasMeta()
	{
		return this.meta != ANY_META;
	}

	public String getCondition()
	{
		return this.condition;
	}

	public boolean isFulfilled(EntityPlayer player)
	{
		return GamestageCompat.hasStage(player, this.condition);
	}
}
