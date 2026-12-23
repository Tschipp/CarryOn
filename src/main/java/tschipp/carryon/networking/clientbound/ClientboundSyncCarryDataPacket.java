package tschipp.carryon.networking.clientbound;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import tschipp.carryon.CarryOnCommonClient;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnDataManager;

public class ClientboundSyncCarryDataPacket implements IMessage
{
	private static final int MAX_SIZE = 1000000;

	private int entityId;
	private byte[] data;

	public ClientboundSyncCarryDataPacket()
	{
	}

	public ClientboundSyncCarryDataPacket(EntityPlayer player)
	{
		this.entityId = player.getEntityId();

		NBTTagCompound nbt = CarryOnDataManager.viewCarryData(player).getNbt();
		this.data = compress(nbt);
		if (this.data.length > MAX_SIZE)
		{
			// Clients only need the tile entity for model overrides
			nbt.removeTag("tile");
			this.data = compress(nbt);
		}
	}

	private static byte[] compress(NBTTagCompound nbt)
	{
		try
		{
			ByteArrayOutputStream stream = new ByteArrayOutputStream();
			CompressedStreamTools.writeCompressed(nbt, stream);
			return stream.toByteArray();
		}
		catch (IOException e)
		{
			throw new EncoderException(e);
		}
	}

	@Override
	public void toBytes(ByteBuf buf)
	{
		buf.writeInt(this.entityId);
		buf.writeInt(this.data.length);
		buf.writeBytes(this.data);
	}

	@Override
	public void fromBytes(ByteBuf buf)
	{
		this.entityId = buf.readInt();
		this.data = new byte[buf.readInt()];
		buf.readBytes(this.data);
	}

	public int getEntityId()
	{
		return this.entityId;
	}

	public CarryOnData readCarryData()
	{
		try
		{
			// Not PacketBuffer#readCompoundTag, because that refuses the large tile entities of some mods
			return new CarryOnData(CompressedStreamTools.readCompressed(new ByteArrayInputStream(this.data)));
		}
		catch (IOException e)
		{
			throw new DecoderException(e);
		}
	}

	public static class Handler implements IMessageHandler<ClientboundSyncCarryDataPacket, IMessage>
	{
		@Override
		public IMessage onMessage(ClientboundSyncCarryDataPacket message, MessageContext ctx)
		{
			CarryOnCommonClient.onCarryDataReceived(message);
			return null;
		}
	}
}
