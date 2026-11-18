package tschipp.carryon.platform;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import tschipp.carryon.CarryOnFabricClientMod;
import tschipp.carryon.CarryOnFabricMod;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.config.BuiltConfig;
import tschipp.carryon.config.fabric.ConfigLoaderImpl;
import tschipp.carryon.networking.PacketBase;
import tschipp.carryon.platform.services.IPlatformHelper;

import java.util.function.BiConsumer;
import java.util.function.Function;

public class FabricPlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public boolean isModLoaded(String modId) {

        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {

        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public void registerConfig(BuiltConfig cfg) {
        ConfigLoaderImpl.registerConfig(cfg);
    }

    @Override
    public <T extends PacketBase> void registerServerboundPacket(ResourceLocation id, int numericalId, Class<T> clazz, BiConsumer<T, FriendlyByteBuf> writer, Function<FriendlyByteBuf, T> reader, BiConsumer<T, Player> handler)
    {
        ServerPlayNetworking.registerGlobalReceiver(id, (server, player, packetHandler, buf, responseSender) -> {
            T packet = reader.apply(buf);
            server.execute(() -> {
                handler.accept(packet, player);
            });
        });
    }

    @Override
    public <T extends PacketBase> void registerClientboundPacket(ResourceLocation id, int numericalId, Class<T> clazz, BiConsumer<T, FriendlyByteBuf> writer, Function<FriendlyByteBuf, T> reader, BiConsumer<T, Player> handler)
    {
        CarryOnFabricClientMod.registerClientboundPacket(id, reader, handler);
    }

    @Override
    public void sendPacketToServer(ResourceLocation id, PacketBase packet)
    {
        CarryOnFabricClientMod.sendPacketToServer(id, packet);
    }

    @Override
    public void sendPacketToPlayer(ResourceLocation id, PacketBase packet, ServerPlayer player)
    {
        FriendlyByteBuf buf = PacketByteBufs.create();
        packet.toBytes(buf);
        ServerPlayNetworking.send(player, id, buf);
    }

    @Override
    public void sendPacketToTrackingAndSelf(ResourceLocation id, PacketBase packet, ServerPlayer player)
    {
        sendPacketToPlayer(id, packet, player);
        for (ServerPlayer tracking : PlayerLookup.tracking(player))
        {
            if (tracking != player)
                sendPacketToPlayer(id, packet, tracking);
        }
    }

    @Override
    public double getReachScale(Player player, boolean entityReach)
    {
        // Vanilla 1.20.1 and Fabric API have no reach attributes
        return 1;
    }

    @Override
    public CarryOnData getCarryData(Player player)
    {
        CarryOnData data = player.getAttached(CarryOnFabricMod.CARRY_ON_DATA_ATTACHMENT_TYPE);
        return data == null ? new CarryOnData(new CompoundTag()) : data.clone();
    }

    @Override
    public void setCarryData(Player player, CarryOnData data)
    {
        player.setAttached(CarryOnFabricMod.CARRY_ON_DATA_ATTACHMENT_TYPE, data.clone());
    }
}
