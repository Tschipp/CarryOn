package tschipp.carryon.platform.services;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.config.BuiltConfig;
import tschipp.carryon.networking.PacketBase;

import java.util.function.BiConsumer;
import java.util.function.Function;

public interface IPlatformHelper {

    /**
     * Gets the name of the current platform
     *
     * @return The name of the current platform.
     */
    String getPlatformName();

    /**
     * Checks if a mod with the given id is loaded.
     *
     * @param modId The mod to check if it is loaded.
     * @return True if the mod is loaded, false otherwise.
     */
    boolean isModLoaded(String modId);

    /**
     * Check if the game is currently in a development environment.
     *
     * @return True if in a development environment, false otherwise.
     */
    boolean isDevelopmentEnvironment();

    void registerConfig(BuiltConfig cfg);

    <T extends PacketBase> void  registerServerboundPacket(ResourceLocation id, int numericalId, Class<T> clazz, BiConsumer<T, FriendlyByteBuf> writer, Function<FriendlyByteBuf, T> reader, BiConsumer<T, Player> handler);

    <T extends PacketBase> void  registerClientboundPacket(ResourceLocation id, int numericalId, Class<T> clazz, BiConsumer<T, FriendlyByteBuf> writer, Function<FriendlyByteBuf, T> reader, BiConsumer<T, Player> handler);

    void sendPacketToServer(ResourceLocation id, PacketBase packet);

    void sendPacketToPlayer(ResourceLocation id, PacketBase packet, ServerPlayer player);

    /**
     * Sends the packet to the player and all players tracking them.
     */
    void sendPacketToTrackingAndSelf(ResourceLocation id, PacketBase packet, ServerPlayer player);

    /**
     * Returns how much the player's reach is increased compared to the default reach, e.g. 2 for double the reach.
     * Returns 1 if the platform has no reach attributes.
     */
    double getReachScale(Player player, boolean entityReach);

    /**
     * Returns a copy of the carry data stored on the player.
     */
    CarryOnData getCarryData(Player player);

    /**
     * Stores (a copy of) the carry data on the player, without syncing it. Use {@link tschipp.carryon.common.carry.CarryOnDataManager#setCarryData} instead.
     */
    void setCarryData(Player player, CarryOnData data);

}
