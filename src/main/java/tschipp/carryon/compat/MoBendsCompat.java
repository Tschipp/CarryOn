package tschipp.carryon.compat;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import goblinbob.mobends.core.bender.EntityBender;
import goblinbob.mobends.core.bender.EntityBenderRegistry;
import goblinbob.mobends.core.client.model.ModelPartTransform;
import goblinbob.mobends.core.math.SmoothOrientation;
import goblinbob.mobends.standard.data.PlayerData;
import goblinbob.mobends.standard.mutators.PlayerMutator;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import tschipp.carryon.Constants;
import tschipp.carryon.client.render.CarryRenderHelper;
import tschipp.carryon.common.carry.CarryOnDataManager;

// Mo Bends ignores the angles of the vanilla player model and draws players with its own ones
@SideOnly(Side.CLIENT)
public class MoBendsCompat
{
	private static final Map<Entity, PlayerPose> POSES = new HashMap<>();
	private static boolean isUnsupported;

	public static void init()
	{
		if (Loader.isModLoaded("mobends"))
			MinecraftForge.EVENT_BUS.register(MoBendsCompat.class);
	}

	// Mo Bends animates the player in the same event, but with normal priority
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void beforeRender(RenderLivingEvent.Pre<?> event)
	{
		if (isUnsupported || !(event.getEntity() instanceof AbstractClientPlayer))
			return;

		AbstractClientPlayer player = (AbstractClientPlayer) event.getEntity();
		if (!CarryOnDataManager.viewCarryData(player).isCarrying())
			return;

		try
		{
			PlayerPose pose = PlayerPose.apply(event.getRenderer(), player);
			if (pose != null)
				POSES.put(player, pose);
		}
		catch (LinkageError e)
		{
			isUnsupported = true;
			Constants.LOG.error("This version of Mo Bends is not supported. The arms of players are not posed while carrying", e);
		}
	}

	@SubscribeEvent
	public static void afterRender(RenderLivingEvent.Post<?> event)
	{
		PlayerPose pose = POSES.remove(event.getEntity());
		if (pose != null)
			pose.restore();
	}

	public static void followBody(EntityPlayer player)
	{
		PlayerPose pose = POSES.get(player);
		if (pose != null)
			pose.followBody();
	}

	// Everything that needs classes of Mo Bends, so that they are only loaded when it is there
	private static class PlayerPose
	{
		private static final float SCALE = 0.0625F;

		private final PlayerData data;
		private final SmoothOrientation leftArm = new SmoothOrientation();
		private final SmoothOrientation leftForeArm = new SmoothOrientation();
		private final SmoothOrientation rightArm = new SmoothOrientation();
		private final SmoothOrientation rightForeArm = new SmoothOrientation();

		private PlayerPose(PlayerData data)
		{
			this.data = data;
			leftArm.set(data.leftArm.rotation);
			leftForeArm.set(data.leftForeArm.rotation);
			rightArm.set(data.rightArm.rotation);
			rightForeArm.set(data.rightForeArm.rotation);
		}

		@Nullable
		private static PlayerPose apply(RenderLivingBase<?> renderer, AbstractClientPlayer player)
		{
			EntityBender<AbstractClientPlayer> bender = EntityBenderRegistry.instance.getForEntity(player);
			if (bender == null || !bender.isAnimated() || !(bender.getMutator(renderer) instanceof PlayerMutator))
				return null;

			PlayerMutator mutator = (PlayerMutator) bender.getMutator(renderer);
			PlayerData data = mutator.getData(player);
			if (data == null)
				return null;

			PlayerPose pose = new PlayerPose(data);
			setArm(data.leftArm, data.leftForeArm, CarryRenderHelper.getArmRotation(player, EnumHandSide.LEFT));
			setArm(data.rightArm, data.rightForeArm, CarryRenderHelper.getArmRotation(player, EnumHandSide.RIGHT));
			// The model has its own copy, armor reads the data
			mutator.syncUpWithData(data);
			return pose;
		}

		private static void setArm(ModelPartTransform arm, ModelPartTransform foreArm, @Nullable Vec3d rotation)
		{
			if (rotation == null)
				return;

			arm.rotation.orientInstantX((float) Math.toDegrees(rotation.x));
			arm.rotation.rotateInstantY((float) Math.toDegrees(rotation.y));
			arm.rotation.rotateInstantZ((float) Math.toDegrees(rotation.z));
			foreArm.rotation.orientInstantX(0);
		}

		// Otherwise Mo Bends would continue its animation from the pose for carrying
		private void restore()
		{
			data.leftArm.rotation.set(leftArm);
			data.leftForeArm.rotation.set(leftForeArm);
			data.rightArm.rotation.set(rightArm);
			data.rightForeArm.rotation.set(rightForeArm);
		}

		private void followBody()
		{
			data.body.applyCharacterTransform(SCALE);
			// The body rotates around the hip, which is 12 pixels below the origin of the model
			GlStateManager.translate(0, -12 * SCALE, 0);
		}
	}
}
