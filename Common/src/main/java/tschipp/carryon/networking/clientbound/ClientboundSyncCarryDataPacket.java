package tschipp.carryon.networking.clientbound;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.networking.PacketBase;
import tschipp.carryon.platform.Services;

public class ClientboundSyncCarryDataPacket extends PacketBase
{
	int entityId;
	CompoundTag data;

	public ClientboundSyncCarryDataPacket(FriendlyByteBuf buf)
	{
		this.entityId = buf.readInt();
		this.data = buf.readAnySizeNbt();
	}

	// Custom payloads are limited to 1 MiB. The client only needs the block entity data for rendering, so drop it if it is huge.
	private static final int MAX_SYNC_SIZE = 1000000;

	public ClientboundSyncCarryDataPacket(int entityId, CarryOnData data)
	{
		this.entityId = entityId;
		this.data = data.getNbt();
		if(this.data.contains("tile") && this.data.sizeInBytes() > MAX_SYNC_SIZE)
			this.data.remove("tile");
	}

	@Override
	public void toBytes(FriendlyByteBuf buf)
	{
		buf.writeInt(entityId);
		buf.writeNbt(data);
	}

	@Override
	public void handle(Player player)
	{
		if(player == null)
			return;

		Entity entity = player.level().getEntity(this.entityId);
		if(entity instanceof Player carrier)
		{
			CarryOnData carry = new CarryOnData(this.data == null ? new CompoundTag() : this.data);
			if(carry.isCarrying())
				carrier.getInventory().selected = carry.getSelected();
			// Store directly: the client must not overwrite the server's tick and selected slot
			Services.PLATFORM.setCarryData(carrier, carry);
		}
	}
}
