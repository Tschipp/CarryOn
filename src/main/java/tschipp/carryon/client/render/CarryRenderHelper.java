package tschipp.carryon.client.render;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnData.CarryType;
import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.common.config.CarryOnConfig;
import tschipp.carryon.common.scripting.CarryOnScript;
import tschipp.carryon.common.scripting.CarryOnScript.ScriptRender;
import tschipp.carryon.common.scripting.Matchables.OptionalVec3;

@SideOnly(Side.CLIENT)
public class CarryRenderHelper
{
	private static final boolean IS_REAL_RENDER_LOADED = Loader.isModLoaded("realrender") || Loader.isModLoaded("rfpr");
	private static final boolean IS_FIRST_PERSON_MOD_LOADED = IS_REAL_RENDER_LOADED || Loader.isModLoaded("firstperson") || Loader.isModLoaded("firstpersonmod");

	private static final Map<UUID, CachedRenderObject> RENDER_OBJECTS = new HashMap<>();

	private static class CachedRenderObject
	{
		private final CarryOnData carry;
		private final CarryRenderObject renderObject;

		private CachedRenderObject(CarryOnData carry, CarryRenderObject renderObject)
		{
			this.carry = carry;
			this.renderObject = renderObject;
		}
	}

	public static CarryRenderObject getRenderObject(EntityPlayer player)
	{
		// The client gets a new data object whenever something changes
		CarryOnData carry = CarryOnDataManager.viewCarryData(player);
		CachedRenderObject cached = RENDER_OBJECTS.get(player.getUniqueID());
		if (cached == null || cached.carry != carry)
		{
			cached = new CachedRenderObject(carry, CarryRenderObject.create(player, carry));
			RENDER_OBJECTS.put(player.getUniqueID(), cached);
		}
		return cached.renderObject;
	}

	public static void clearRenderObjects()
	{
		RENDER_OBJECTS.clear();
	}

	public static float getRenderWidth(EntityPlayer player)
	{
		CarryRenderObject object = getRenderObject(player);
		if (object.entity == null)
			return object.width;
		if (CarryOnConfig.settings.rotateEntitiesSideways)
			return object.width - object.width * object.width * 0.35F;
		return object.width * 0.9F;
	}

	public static void applyArmPose(ModelBiped model, EntityPlayer player)
	{
		changeRotation(model.bipedLeftArm, getArmRotation(player, EnumHandSide.LEFT));
		changeRotation(model.bipedRightArm, getArmRotation(player, EnumHandSide.RIGHT));
	}

	// Null if the arm should stay as it is
	@Nullable
	public static Vec3d getArmRotation(EntityPlayer player, EnumHandSide side)
	{
		CarryOnData carry = CarryOnDataManager.viewCarryData(player);
		if (!carry.isCarrying() || !CarryOnConfig.settings.renderArms || player.isElytraFlying())
			return null;

		boolean isLeft = side == EnumHandSide.LEFT;
		float x = 1.0F + (isSneaking(player) ? 0.2F : 0.0F) + (carry.isCarrying(CarryType.BLOCK) ? 0.0F : 0.3F);
		float z = 0.05F;
		float offset = Math.min((getRenderWidth(player) - 1) / 1.5F, 0.2F);
		Vec3d rotation = isLeft ? new Vec3d(-x, -offset, z) : new Vec3d(-x, offset, -z);

		if (!carry.getActiveScript().isPresent())
			return rotation;

		CarryOnScript script = carry.getActiveScript().get();
		ScriptRender render = script.scriptRender;
		if (!(isLeft ? render.renderLeftArm : render.renderRightArm))
			return null;
		return getScriptRotation(isLeft ? render.renderRotationLeftArm : render.renderRotationRightArm, rotation, script.legacy);
	}

	private static Vec3d getScriptRotation(OptionalVec3 rotation, Vec3d defaultRotation, boolean legacy)
	{
		if (!legacy)
			return rotation.getVec(defaultRotation.x, defaultRotation.y, defaultRotation.z);
		if (rotation.isEmpty())
			return defaultRotation;

		// Arms used to be drawn separately from the player model, which was upside down in comparison
		Vec3d vec = rotation.getVec();
		return new Vec3d(vec.x - Math.PI, 0, -vec.z);
	}

	private static void changeRotation(ModelRenderer part, @Nullable Vec3d rotation)
	{
		if (rotation == null)
			return;

		part.rotateAngleX = (float) rotation.x;
		part.rotateAngleY = (float) rotation.y;
		part.rotateAngleZ = (float) rotation.z;
	}

	private static void applyGeneralTransformations(EntityPlayer player)
	{
		GlStateManager.scale(0.6F, 0.6F, 0.6F);
		GlStateManager.translate(0, 0, -1.35F);

		if (isSneaking(player))
			GlStateManager.translate(0, -0.4F, 0);

		if (player.isElytraFlying())
		{
			GlStateManager.translate(0, 0, 2.5F);
			GlStateManager.rotate(90, 1, 0, 0);
		}

		GlStateManager.translate(0, -0.5F, 0.65F);
	}

	public static void applyFirstPersonBlockTransformations(CarryOnData carry)
	{
		GlStateManager.scale(2.5F, 2.5F, 2.5F);
		GlStateManager.translate(0, -0.5F, -1);

		if (CarryOnConfig.settings.facePlayer != isChest(carry.getBlock().getBlock()))
		{
			GlStateManager.rotate(180, 0, 1, 0);
			GlStateManager.rotate(-8, 1, 0, 0);
		}
		else
			GlStateManager.rotate(8, 1, 0, 0);

		performScriptTransformation(carry);
	}

	public static void applyThirdPersonBlockTransformations(EntityPlayer player, CarryOnData carry, CarryRenderObject object)
	{
		GlStateManager.rotate(-180, 0, 0, 1);
		applyGeneralTransformations(player);

		if (isRealRenderView(player))
			GlStateManager.translate(0, 0, 0.4F);

		if (CarryOnConfig.settings.facePlayer != isChest(carry.getBlock().getBlock()))
			GlStateManager.rotate(180, 0, 1, 0);

		GlStateManager.translate(0, -(object.height - 1) / 1.2F, 0);
		performScriptTransformation(carry);
	}

	public static void applyFirstPersonEntityTransformations(CarryOnData carry, CarryRenderObject object)
	{
		GlStateManager.rotate(180, 0, 1, 0);
		GlStateManager.scale(0.8F, 0.8F, 0.8F);
		GlStateManager.translate(0, -object.height - 0.2F, object.width * 1.3F + 0.1F);
		performScriptTransformation(carry);

		if (CarryOnConfig.settings.rotateEntitiesSideways)
			GlStateManager.rotate(90, 0, 1, 0);
	}

	public static void applyThirdPersonEntityTransformations(EntityPlayer player, CarryOnData carry, CarryRenderObject object)
	{
		applyGeneralTransformations(player);

		GlStateManager.rotate(180, 1, 0, 0);
		GlStateManager.translate(0, -3.1F, -0.65F);
		GlStateManager.scale(1.666F, 1.666F, 1.666F);

		// Capped, otherwise very large entities are scaled to zero or rendered inverted
		float scale = (10 - Math.min(9.9F, object.height * object.width)) * 0.08F;
		GlStateManager.scale(scale, scale, scale);
		GlStateManager.translate(0, object.height / 4 + 1, Math.max(0.7F, object.width - 0.1F));

		if (isRealRenderView(player))
			GlStateManager.translate(0, 0, -0.3F);

		if (isSneaking(player))
			GlStateManager.translate(0, -0.4F, 0);

		if (player.isElytraFlying())
		{
			GlStateManager.rotate(-180, 1, 0, 0);
			GlStateManager.translate(0, 0.2F * object.height - 2, -0.5F);
		}

		if (CarryOnConfig.settings.rotateEntitiesSideways)
			GlStateManager.rotate(90, 0, 1, 0);

		performScriptTransformation(carry);
	}

	private static void performScriptTransformation(CarryOnData carry)
	{
		if (!carry.getActiveScript().isPresent())
			return;

		CarryOnScript script = carry.getActiveScript().get();
		Vec3d translation = script.scriptRender.renderTranslation.getVec();
		Vec3d scale = script.scriptRender.renderScale.getVec(1, 1, 1);

		if (script.legacy)
		{
			GlStateManager.translate(translation.x, translation.y, translation.z);
			rotate(script.scriptRender.renderRotation.getVec());
		}
		else
		{
			boolean isMirrored = Minecraft.getMinecraft().gameSettings.thirdPersonView == 1 && script.isBlock();
			rotate(script.scriptRender.renderRotation.getVec());
			GlStateManager.translate(translation.x, translation.y, isMirrored ? -translation.z : translation.z);
		}

		GlStateManager.scale(scale.x, scale.y, scale.z);
	}

	private static void rotate(Vec3d degrees)
	{
		GlStateManager.rotate((float) degrees.x, 1, 0, 0);
		GlStateManager.rotate((float) degrees.y, 0, 1, 0);
		GlStateManager.rotate((float) degrees.z, 0, 0, 1);
	}

	public static boolean isFirstPersonModLoaded()
	{
		return IS_FIRST_PERSON_MOD_LOADED;
	}

	private static boolean isRealRenderView(EntityPlayer player)
	{
		return IS_REAL_RENDER_LOADED && Minecraft.getMinecraft().gameSettings.thirdPersonView == 0 && player == Minecraft.getMinecraft().player;
	}

	private static boolean isSneaking(EntityPlayer player)
	{
		return !player.capabilities.isFlying && player.isSneaking();
	}

	private static boolean isChest(Block block)
	{
		return block == Blocks.ENDER_CHEST || block instanceof BlockChest;
	}
}
