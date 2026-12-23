package tschipp.carryon.client.render;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class CarryingItemRenderLayer implements LayerRenderer<AbstractClientPlayer>
{
	@Override
	public void doRenderLayer(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale)
	{
		CarriedObjectRender.drawThirdPerson(player, partialTicks);
	}

	@Override
	public boolean shouldCombineTextures()
	{
		return false;
	}
}
