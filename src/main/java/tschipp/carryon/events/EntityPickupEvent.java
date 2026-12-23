package tschipp.carryon.events;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.Cancelable;

@Cancelable
public class EntityPickupEvent extends PlayerEvent
{
	private final Entity target;

	public EntityPickupEvent(EntityPlayerMP player, Entity target)
	{
		super(player);
		this.target = target;
	}

	public Entity getTarget()
	{
		return this.target;
	}
}
