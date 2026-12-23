package tschipp.carryon.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import tschipp.carryon.Constants;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnData.CarryType;
import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.common.scripting.CarryOnScript.ScriptRender;
import tschipp.carryon.compat.MoBendsCompat;

@SideOnly(Side.CLIENT)
public class CarriedObjectRender
{
	// Returns true if the hand should be hidden
	public static boolean drawFirstPerson(EnumHand hand, float partialTicks)
	{
		EntityPlayer player = Minecraft.getMinecraft().player;
		if (player == null || CarryRenderHelper.isFirstPersonModLoaded())
			return false;

		CarryOnData carry = CarryOnDataManager.viewCarryData(player);
		if (hand == EnumHand.MAIN_HAND)
			draw(player, carry, partialTicks, true);

		// Old scripts never showed the hand in first person
		if (carry.getActiveScript().isPresent() && !carry.getActiveScript().get().legacy)
		{
			ScriptRender render = carry.getActiveScript().get().scriptRender;
			if (!(player.getPrimaryHand() == EnumHandSide.LEFT ? render.renderLeftArm : render.renderRightArm))
				return false;
		}

		return carry.isCarrying();
	}

	public static void drawThirdPerson(EntityPlayer player, float partialTicks)
	{
		CarryOnData carry = CarryOnDataManager.viewCarryData(player);
		if (!carry.isCarrying())
			return;

		GlStateManager.pushMatrix();
		MoBendsCompat.followBody(player);
		draw(player, carry, partialTicks, false);
		GlStateManager.popMatrix();

		// This is how the renderer of the player expects it
		GlStateManager.disableCull();
		GlStateManager.enableRescaleNormal();
	}

	private static void draw(EntityPlayer player, CarryOnData carry, float partialTicks, boolean firstPerson)
	{
		if (!carry.isCarrying(CarryType.BLOCK) && !carry.isCarrying(CarryType.ENTITY))
			return;

		CarryRenderObject object = CarryRenderHelper.getRenderObject(player);
		if (object.isBroken)
			return;

		GlStateManager.pushMatrix();
		try
		{
			if (object.state != null)
				drawBlock(player, carry, object, firstPerson);
			else if (object.entity != null)
				drawEntity(player, carry, object, partialTicks, firstPerson);
		}
		catch (RuntimeException e)
		{
			Constants.LOG.error("Could not render what {} is carrying: {}", player.getName(), carry.getContentNbt(), e);
			object.isBroken = true;
		}
		GlStateManager.popMatrix();
		GlStateManager.color(1, 1, 1, 1);
	}

	private static void drawBlock(EntityPlayer player, CarryOnData carry, CarryRenderObject object, boolean firstPerson)
	{
		if (firstPerson)
			CarryRenderHelper.applyFirstPersonBlockTransformations(carry);
		else
			CarryRenderHelper.applyThirdPersonBlockTransformations(player, carry, object);

		Minecraft mc = Minecraft.getMinecraft();
		if (!object.stack.isEmpty())
		{
			mc.getRenderItem().renderItem(object.stack, ItemCameraTransforms.TransformType.NONE);
			return;
		}

		mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		GlStateManager.translate(-0.5F, -0.5F, -0.5F);
		// Undoes the rotation that renderBlockBrightness adds
		GlStateManager.rotate(-90, 0, 1, 0);
		mc.getBlockRendererDispatcher().renderBlockBrightness(object.state, 1);
	}

	private static void drawEntity(EntityPlayer player, CarryOnData carry, CarryRenderObject object, float partialTicks, boolean firstPerson)
	{
		if (firstPerson)
			CarryRenderHelper.applyFirstPersonEntityTransformations(carry, object);
		else
			CarryRenderHelper.applyThirdPersonEntityTransformations(player, carry, object);

		// The position only matters for the brightness
		Entity entity = object.entity;
		Vec3d pos = player.getPositionEyes(partialTicks);
		entity.setPosition(pos.x, pos.y - player.getEyeHeight(), pos.z);
		entity.prevPosX = entity.lastTickPosX = entity.posX;
		entity.prevPosY = entity.lastTickPosY = entity.posY;
		entity.prevPosZ = entity.lastTickPosZ = entity.posZ;

		RenderManager manager = Minecraft.getMinecraft().getRenderManager();
		boolean isRenderShadow = manager.isRenderShadow();
		manager.setRenderShadow(false);
		try
		{
			manager.renderEntity(entity, 0, 0, 0, 0, 0, true);
		}
		finally
		{
			manager.setRenderShadow(isRenderShadow);
		}
	}
}
