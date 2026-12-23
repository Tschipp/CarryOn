package tschipp.carryon.hooks;

import javax.annotation.Nullable;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import tschipp.carryon.client.render.CarryRenderHelper;

// Called from the code that CarryOnTransformer inserts, so anything renamed here has to be renamed there as well
@SideOnly(Side.CLIENT)
public class ClientHooks
{
	@Nullable
	private static ModelBiped model;
	@Nullable
	private static EntityPlayer player;

	public static void beginArmPose(ModelBiped modelBiped, @Nullable Entity entity)
	{
		model = modelBiped;
		player = entity instanceof EntityPlayer ? (EntityPlayer) entity : null;
	}

	public static void endArmPose()
	{
		if (model != null && player != null)
			CarryRenderHelper.applyArmPose(model, player);

		model = null;
		player = null;
	}
}
