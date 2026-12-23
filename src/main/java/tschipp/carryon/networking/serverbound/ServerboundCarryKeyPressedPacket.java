package tschipp.carryon.networking.serverbound;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tschipp.carryon.common.carry.CarryOnDataManager;

public class ServerboundCarryKeyPressedPacket implements IMessage
{
	private boolean pressed;

	public ServerboundCarryKeyPressedPacket()
	{
	}

	public ServerboundCarryKeyPressedPacket(boolean pressed)
	{
		this.pressed = pressed;
	}

	@Override
	public void toBytes(ByteBuf buf)
	{
		buf.writeBoolean(this.pressed);
	}

	@Override
	public void fromBytes(ByteBuf buf)
	{
		this.pressed = buf.readBoolean();
	}

	public static class Handler implements IMessageHandler<ServerboundCarryKeyPressedPacket, IMessage>
	{
		@Override
		public IMessage onMessage(ServerboundCarryKeyPressedPacket message, MessageContext ctx)
		{
			NetHandlerPlayServer handler = ctx.getServerHandler();
			// The player is looked up again in the task, because respawning replaces it
			handler.player.getServerWorld().addScheduledTask(() -> CarryOnDataManager.setKeyPressed(handler.player, message.pressed));
			return null;
		}
	}
}
