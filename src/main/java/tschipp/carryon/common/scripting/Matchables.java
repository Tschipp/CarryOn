package tschipp.carryon.common.scripting;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTPrimitive;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import tschipp.carryon.Constants;
import tschipp.carryon.compat.GamestageCompat;

public final class Matchables
{
	public interface Matchable<T>
	{
		boolean matches(T elem);
	}

	@Nullable
	private static Double getValueFromString(String toGetFrom, String key)
	{
		for (String entry : toGetFrom.split(","))
		{
			String[] parts = entry.split("=", 2);
			if (parts.length == 2 && parts[0].trim().equals(key))
			{
				try
				{
					return Double.parseDouble(parts[1]);
				}
				catch (NumberFormatException e)
				{
					Constants.LOG.error("Invalid number in script: {}", entry);
					return null;
				}
			}
		}

		return null;
	}

	public static class NumberBoundCondition implements Matchable<Number>
	{
		private static final String[] OPERATORS = { "<=", ">=", "<", ">", "=" };

		private final boolean isEmpty;
		private String operator = "=";
		private double bound = Double.NaN;

		public NumberBoundCondition(String bounds)
		{
			this.isEmpty = bounds.isEmpty();
			if (this.isEmpty)
				return;

			for (String possibleOperator : OPERATORS)
			{
				if (bounds.contains(possibleOperator))
				{
					this.operator = possibleOperator;
					bounds = bounds.replace(possibleOperator, "");
					break;
				}
			}

			try
			{
				this.bound = Double.parseDouble(bounds);
			}
			catch (NumberFormatException e)
			{
				// Stays NaN, which nothing matches
				Constants.LOG.error("Invalid number in script: {}", bounds);
			}
		}

		@Override
		public boolean matches(Number num)
		{
			if (this.isEmpty)
				return true;

			double number = num.doubleValue();
			switch (this.operator)
			{
			case "<=":
				return number <= this.bound;
			case ">=":
				return number >= this.bound;
			case "<":
				return number < this.bound;
			case ">":
				return number > this.bound;
			default:
				return number == this.bound;
			}
		}
	}

	public static class AdvancementCondition implements Matchable<EntityPlayerMP>
	{
		private final String advancement;

		public AdvancementCondition(String advancement)
		{
			this.advancement = advancement;
		}

		@Override
		public boolean matches(EntityPlayerMP player)
		{
			Advancement adv = this.advancement.isEmpty() ? null : player.getServerWorld().getAdvancementManager().getAdvancement(new ResourceLocation(this.advancement));
			return adv == null || player.getAdvancements().getProgress(adv).isDone();
		}
	}

	public static class GamestageCondition implements Matchable<EntityPlayerMP>
	{
		private final String gamestage;

		public GamestageCondition(String gamestage)
		{
			this.gamestage = gamestage;
		}

		@Override
		public boolean matches(EntityPlayerMP player)
		{
			return this.gamestage.isEmpty() || GamestageCompat.hasStage(player, this.gamestage);
		}
	}

	// For example kills>=10
	public static class ScoreboardCondition implements Matchable<EntityPlayerMP>
	{
		private static final Pattern FORMAT = Pattern.compile("([^<>=]+)([<>=].*)");

		private final boolean legacy;
		private final boolean isEmpty;
		private String objective = "";
		private NumberBoundCondition points;

		public ScoreboardCondition(String cond, boolean legacy)
		{
			this.legacy = legacy;
			this.isEmpty = cond.isEmpty();
			if (this.isEmpty)
				return;

			Matcher matcher = FORMAT.matcher(cond);
			if (matcher.matches())
			{
				this.objective = matcher.group(1).trim();
				this.points = new NumberBoundCondition(matcher.group(2));
			}
			else
				Constants.LOG.error("Invalid scoreboard condition in script: {}", cond);
		}

		@Override
		public boolean matches(EntityPlayerMP player)
		{
			if (this.isEmpty)
				return true;
			if (this.points == null)
				return false;

			Scoreboard scoreboard = player.getWorldScoreboard();
			Score score = scoreboard.getObjectivesForEntity(player.getName()).get(scoreboard.getObjective(this.objective));
			if (score == null)
				return !this.legacy && this.points.matches(0);

			return this.points.matches(score.getScorePoints());
		}
	}

	// For example x=10,y=60,z=10,dx=5,dy=5,dz=5. A coordinate of 0 matches everywhere
	public static class PositionCondition implements Matchable<EntityPlayerMP>
	{
		private final BlockPos corner;
		private final BlockPos size;

		public PositionCondition(String cond)
		{
			this.corner = new BlockPos(new OptionalVec3(cond, "x", "y", "z").getVec());
			this.size = new BlockPos(new OptionalVec3(cond, "dx", "dy", "dz").getVec());
		}

		@Override
		public boolean matches(EntityPlayerMP player)
		{
			BlockPos pos = player.getPosition();
			return matches(pos.getX(), this.corner.getX(), this.size.getX()) && matches(pos.getY(), this.corner.getY(), this.size.getY()) && matches(pos.getZ(), this.corner.getZ(), this.size.getZ());
		}

		private static boolean matches(int position, int start, int size)
		{
			return start == 0 || position >= start && position <= start + size;
		}
	}

	// For example minecraft:strength#1,minecraft:speed
	public static class EffectsCondition implements Matchable<EntityPlayerMP>
	{
		private final Map<String, Integer> effects = new HashMap<>();
		private final boolean legacy;

		public EffectsCondition(String effects, boolean legacy)
		{
			this.legacy = legacy;
			if (effects.isEmpty())
				return;

			for (String effect : effects.split(","))
			{
				String[] parts = effect.split("#", 2);
				int level = 0;
				try
				{
					if (parts.length == 2)
						level = Integer.parseInt(parts[1].trim());
				}
				catch (NumberFormatException e)
				{
					Constants.LOG.error("Invalid effect level in script: {}", effect);
				}
				this.effects.put(parts[0].trim(), level);
			}
		}

		@Override
		public boolean matches(EntityPlayerMP player)
		{
			int matches = 0;
			for (PotionEffect effect : player.getActivePotionEffects())
			{
				Integer level = this.effects.get(String.valueOf(effect.getPotion().getRegistryName()));
				if (level != null && (this.legacy ? level == effect.getAmplifier() : level <= effect.getAmplifier()))
					matches++;
			}

			return matches == this.effects.size();
		}
	}

	public static class NBTCondition implements Matchable<NBTTagCompound>
	{
		private final NBTTagCompound tag;
		private final boolean legacy;

		public NBTCondition(NBTTagCompound tag, boolean legacy)
		{
			this.tag = tag;
			this.legacy = legacy;
		}

		@Override
		public boolean matches(NBTTagCompound other)
		{
			if (!this.legacy)
				return contains(other, this.tag);

			for (String key : this.tag.getKeySet())
			{
				if (!this.tag.getTag(key).equals(other.getTag(key)))
					return false;
			}
			return true;
		}

		// Like NBTUtil#areNBTEquals, but JSON doesn't have different number types, so numbers only need the same value
		private static boolean contains(@Nullable NBTBase tag, NBTBase expected)
		{
			if (expected instanceof NBTPrimitive && tag instanceof NBTPrimitive)
			{
				NBTPrimitive number = (NBTPrimitive) tag;
				NBTPrimitive expectedNumber = (NBTPrimitive) expected;
				return number.getDouble() == expectedNumber.getDouble() || number instanceof NBTTagFloat && number.getFloat() == expectedNumber.getFloat();
			}

			if (expected instanceof NBTTagCompound && tag instanceof NBTTagCompound)
			{
				for (String key : ((NBTTagCompound) expected).getKeySet())
				{
					if (!contains(((NBTTagCompound) tag).getTag(key), ((NBTTagCompound) expected).getTag(key)))
						return false;
				}
				return true;
			}

			if (expected instanceof NBTTagList && tag instanceof NBTTagList)
			{
				for (NBTBase expectedEntry : (NBTTagList) expected)
				{
					boolean found = false;
					for (NBTBase entry : (NBTTagList) tag)
						found |= contains(entry, expectedEntry);
					if (!found)
						return false;
				}
				return !expected.hasNoTags() || tag.hasNoTags();
			}

			return expected.equals(tag);
		}
	}

	public static class OptionalVec3
	{
		@Nullable
		private final Double x, y, z;

		public OptionalVec3(String source)
		{
			this(source, "x", "y", "z");
		}

		private OptionalVec3(String source, String keyX, String keyY, String keyZ)
		{
			this.x = getValueFromString(source, keyX);
			this.y = getValueFromString(source, keyY);
			this.z = getValueFromString(source, keyZ);
		}

		public boolean isEmpty()
		{
			return this.x == null && this.y == null && this.z == null;
		}

		/**
		 * Missing numbers are set to 0.
		 */
		public Vec3d getVec()
		{
			return this.getVec(0, 0, 0);
		}

		public Vec3d getVec(double defaultX, double defaultY, double defaultZ)
		{
			return new Vec3d(this.x == null ? defaultX : this.x, this.y == null ? defaultY : this.y, this.z == null ? defaultZ : this.z);
		}
	}
}
