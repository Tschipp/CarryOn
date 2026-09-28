package tschipp.carryon.mixin;

import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tschipp.carryon.common.carry.CarryOnDataManager;

@Mixin(ServerEntity.class)
public class ServerEntityMixin
{
	@Shadow
	@Final
	private Entity entity;

	/**
	 * Sends the carry data of a player to everyone that starts tracking them.
	 * Fabric's START_TRACKING event fires before the spawn packet is sent, so the client wouldn't know the player yet.
	 */
	@Inject(method = "addPairing(Lnet/minecraft/server/level/ServerPlayer;)V", at = @At("TAIL"))
	private void onAddPairing(ServerPlayer tracker, CallbackInfo ci)
	{
		if (this.entity instanceof ServerPlayer tracked)
			CarryOnDataManager.sendCarryData(tracked, tracker);
	}
}
