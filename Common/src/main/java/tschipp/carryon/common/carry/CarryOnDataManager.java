package tschipp.carryon.common.carry;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import tschipp.carryon.Constants;
import tschipp.carryon.networking.clientbound.ClientboundSyncCarryDataPacket;
import tschipp.carryon.platform.Services;

public class CarryOnDataManager {

    /**
     * Returns a copy of the player's carry data. Changes only take effect after calling {@link #setCarryData}.
     */
    public static CarryOnData getCarryData(Player player)
    {
        return Services.PLATFORM.getCarryData(player);
    }

    /**
     * Stores the carry data on the player. On the server, the data is also sent to the player and everyone tracking them.
     */
    public static void setCarryData(Player player, CarryOnData data)
    {
        data.setSelected(player.getInventory().selected);
        data.setTick(player.tickCount);
        Services.PLATFORM.setCarryData(player, data);

        if(player instanceof ServerPlayer serverPlayer)
            syncCarryData(serverPlayer);
    }

    /**
     * Sends the player's carry data to the player themselves and everyone tracking them.
     */
    public static void syncCarryData(ServerPlayer player)
    {
        // Fake players of other mods may not have a connection
        if(player.connection == null)
            return;
        Services.PLATFORM.sendPacketToTrackingAndSelf(Constants.PACKET_ID_SYNC_CARRY_ON_DATA, new ClientboundSyncCarryDataPacket(player.getId(), getCarryData(player)), player);
    }

    /**
     * Sends the carry data of {@code carrier} to {@code receiver} only.
     */
    public static void sendCarryData(ServerPlayer carrier, ServerPlayer receiver)
    {
        if(receiver.connection == null)
            return;
        Services.PLATFORM.sendPacketToPlayer(Constants.PACKET_ID_SYNC_CARRY_ON_DATA, new ClientboundSyncCarryDataPacket(carrier.getId(), getCarryData(carrier)), receiver);
    }

}
