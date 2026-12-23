package tschipp.carryon.common.scripting;

import javax.annotation.Nullable;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import tschipp.carryon.Constants;
import tschipp.carryon.common.scripting.Matchables.AdvancementCondition;
import tschipp.carryon.common.scripting.Matchables.EffectsCondition;
import tschipp.carryon.common.scripting.Matchables.GamestageCondition;
import tschipp.carryon.common.scripting.Matchables.NBTCondition;
import tschipp.carryon.common.scripting.Matchables.NumberBoundCondition;
import tschipp.carryon.common.scripting.Matchables.OptionalVec3;
import tschipp.carryon.common.scripting.Matchables.PositionCondition;
import tschipp.carryon.common.scripting.Matchables.ScoreboardCondition;

public class CarryOnScript
{
	private final JsonObject source;

	public final int priority;
	public final ScriptObject scriptObject;
	public final ScriptConditions scriptConditions;
	public final ScriptRender scriptRender;
	public final ScriptEffects scriptEffects;
	public final boolean overrideChecks;
	// Scripts from before override_checks existed. They always replaced the pickup checks, and some conditions and
	// transformations work differently
	public final boolean legacy;

	private CarryOnScript(JsonObject json)
	{
		this.source = json;
		this.legacy = !json.has("override_checks");
		this.overrideChecks = JsonUtils.getBoolean(json, "override_checks", false);
		this.priority = JsonUtils.getInt(json, "priority", 0);
		this.scriptObject = new ScriptObject(JsonUtils.getJsonObject(json, "object"), this.legacy);
		this.scriptConditions = new ScriptConditions(JsonUtils.getJsonObject(json, "conditions", new JsonObject()), this.legacy);
		this.scriptRender = new ScriptRender(JsonUtils.getJsonObject(json, "render", new JsonObject()));
		this.scriptEffects = new ScriptEffects(JsonUtils.getJsonObject(json, "effects", new JsonObject()));

		if (this.isBlock() == this.isEntity())
			throw new JsonSyntaxException("Expected object to contain either block or entity");
		if (!json.has("conditions") && !json.has("render") && !json.has("effects") && !this.overrideChecks)
			throw new JsonSyntaxException("Expected conditions, render, effects or override_checks");
	}

	public static CarryOnScript fromJson(JsonObject json)
	{
		return new CarryOnScript(json);
	}

	@Nullable
	public static CarryOnScript fromString(String json)
	{
		try
		{
			return fromJson(JsonUtils.getJsonObject(new JsonParser().parse(json), "script"));
		}
		catch (JsonParseException e)
		{
			Constants.LOG.error("Could not read saved script {}", json, e);
			return null;
		}
	}

	@Override
	public String toString()
	{
		return this.source.toString();
	}

	public boolean isBlock()
	{
		return this.scriptObject.block != null;
	}

	public boolean isEntity()
	{
		return this.scriptObject.entity != null;
	}

	public boolean fulfillsConditions(EntityPlayerMP player)
	{
		ScriptConditions cond = this.scriptConditions;

		boolean achievement = cond.conditionAchievement.matches(player);
		boolean gamemode = cond.conditionGamemode.matches(player.interactionManager.getGameType().getID());
		boolean gamestage = cond.conditionGamestage.matches(player);
		boolean position = cond.conditionPosition.matches(player);
		boolean xp = cond.conditionXp.matches(player.experienceLevel);
		boolean scoreboard = cond.conditionScoreboard.matches(player);
		boolean effects = cond.conditionEffects.matches(player);

		return achievement && gamemode && gamestage && position && xp && scoreboard && effects;
	}

	@Nullable
	private static ResourceLocation getName(JsonObject json, String key)
	{
		return json.has(key) ? new ResourceLocation(JsonUtils.getString(json, key)) : null;
	}

	private static NumberBoundCondition getNumberCondition(JsonObject json, String key)
	{
		return new NumberBoundCondition(JsonUtils.getString(json, key, ""));
	}

	private static OptionalVec3 getVector(JsonObject json, String key)
	{
		return new OptionalVec3(JsonUtils.getString(json, key, ""));
	}

	private static NBTTagCompound getNbt(JsonObject json)
	{
		try
		{
			return JsonToNBT.getTagFromJson(JsonUtils.getJsonObject(json, "nbt", new JsonObject()).toString());
		}
		catch (NBTException e)
		{
			throw new JsonSyntaxException("Invalid nbt", e);
		}
	}

	public static class ScriptObject
	{
		@Nullable
		public final ScriptObjectBlock block;
		@Nullable
		public final ScriptObjectEntity entity;

		private ScriptObject(JsonObject json, boolean legacy)
		{
			this.block = json.has("block") ? new ScriptObjectBlock(JsonUtils.getJsonObject(json, "block"), legacy) : null;
			this.entity = json.has("entity") ? new ScriptObjectEntity(JsonUtils.getJsonObject(json, "entity"), legacy) : null;
		}
	}

	public static class ScriptObjectBlock
	{
		public final String typeNameBlock;
		public final NumberBoundCondition typeMeta;
		public final String typeMaterial;
		public final NumberBoundCondition typeHardness;
		public final NumberBoundCondition typeResistance;
		public final NBTCondition typeBlockTag;

		private ScriptObjectBlock(JsonObject json, boolean legacy)
		{
			this.typeNameBlock = JsonUtils.getString(json, "name", "");
			this.typeMeta = getNumberCondition(json, "meta");
			this.typeMaterial = JsonUtils.getString(json, "material", "");
			this.typeHardness = getNumberCondition(json, "hardness");
			this.typeResistance = getNumberCondition(json, "resistance");
			this.typeBlockTag = new NBTCondition(getNbt(json), legacy);
		}
	}

	public static class ScriptObjectEntity
	{
		@Nullable
		public final ResourceLocation typeNameEntity;
		public final NumberBoundCondition typeHealth;
		public final NumberBoundCondition typeHeight;
		public final NumberBoundCondition typeWidth;
		public final NBTCondition typeEntityTag;

		private ScriptObjectEntity(JsonObject json, boolean legacy)
		{
			this.typeNameEntity = getName(json, "name");
			this.typeHealth = getNumberCondition(json, "health");
			this.typeHeight = getNumberCondition(json, "height");
			this.typeWidth = getNumberCondition(json, "width");
			this.typeEntityTag = new NBTCondition(getNbt(json), legacy);
		}
	}

	public static class ScriptConditions
	{
		public final GamestageCondition conditionGamestage;
		public final AdvancementCondition conditionAchievement;
		public final NumberBoundCondition conditionXp;
		public final NumberBoundCondition conditionGamemode;
		public final ScoreboardCondition conditionScoreboard;
		public final PositionCondition conditionPosition;
		public final EffectsCondition conditionEffects;

		private ScriptConditions(JsonObject json, boolean legacy)
		{
			this.conditionGamestage = new GamestageCondition(JsonUtils.getString(json, "gamestage", ""));
			this.conditionAchievement = new AdvancementCondition(JsonUtils.getString(json, "advancement", ""));
			this.conditionXp = getNumberCondition(json, "xp");
			this.conditionGamemode = getNumberCondition(json, "gamemode");
			this.conditionScoreboard = new ScoreboardCondition(JsonUtils.getString(json, "scoreboard", ""), legacy);
			this.conditionPosition = new PositionCondition(JsonUtils.getString(json, "position", ""));
			this.conditionEffects = new EffectsCondition(JsonUtils.getString(json, "effects", ""), legacy);
		}
	}

	public static class ScriptRender
	{
		@Nullable
		public final ResourceLocation renderNameBlock;
		public final int renderMeta;
		@Nullable
		public final ResourceLocation renderNameEntity;
		public final NBTTagCompound renderNBT;
		public final OptionalVec3 renderTranslation;
		public final OptionalVec3 renderRotation;
		public final OptionalVec3 renderScale;
		public final OptionalVec3 renderRotationLeftArm;
		public final OptionalVec3 renderRotationRightArm;
		public final boolean renderLeftArm;
		public final boolean renderRightArm;

		private ScriptRender(JsonObject json)
		{
			this.renderNameBlock = getName(json, "name_block");
			this.renderMeta = JsonUtils.getInt(json, "meta", 0);
			this.renderNameEntity = getName(json, "name_entity");
			this.renderNBT = getNbt(json);
			this.renderTranslation = getVector(json, "translation");
			this.renderRotation = getVector(json, "rotation");
			this.renderScale = getVector(json, "scale");
			this.renderRotationLeftArm = getVector(json, "rotation_left_arm");
			this.renderRotationRightArm = getVector(json, "rotation_right_arm");
			this.renderLeftArm = JsonUtils.getBoolean(json, "render_left_arm", true);
			this.renderRightArm = JsonUtils.getBoolean(json, "render_right_arm", true);
		}
	}

	public static class ScriptEffects
	{
		public final String commandInit;
		public final String commandLoop;
		public final String commandPlace;

		private ScriptEffects(JsonObject json)
		{
			this.commandInit = JsonUtils.getString(json, "commandPickup", "");
			this.commandLoop = JsonUtils.getString(json, "commandLoop", "");
			this.commandPlace = JsonUtils.getString(json, "commandPlace", "");
		}
	}
}
