package tschipp.carryon.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.PacketDistributor;
import tschipp.carryon.CarryOnCommonClient;
import tschipp.carryon.CarryOnForge;
import tschipp.carryon.carry.CarryOnDataCapabilityProvider;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.config.BuiltConfig;
import tschipp.carryon.config.forge.ConfigLoaderImpl;
import tschipp.carryon.networking.PacketBase;
import tschipp.carryon.platform.services.IPlatformHelper;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class ForgePlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {

        return "Forge";
    }

    @Override
    public boolean isModLoaded(String modId) {

        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {

        return !FMLLoader.isProduction();
    }

    @Override
    public void registerConfig(BuiltConfig cfg) {
        ConfigLoaderImpl.registerConfig(cfg);
    }

    @Override
    public <T extends PacketBase> void registerServerboundPacket(ResourceLocation id, int numericalId, Class<T> clazz, BiConsumer<T, FriendlyByteBuf> writer, Function<FriendlyByteBuf, T> reader, BiConsumer<T, Player> handler)
    {
        BiConsumer<T, Supplier<Context>> serverHandler = (packet, ctx) -> {
            if(ctx.get().getDirection().getReceptionSide().isServer())
            {
                ctx.get().setPacketHandled(true);
                ctx.get().enqueueWork(() -> {
                   handler.accept(packet, ctx.get().getSender());
                });
            }
        };

        CarryOnForge.network.registerMessage(numericalId, clazz, writer, reader, serverHandler, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    @Override
    public <T extends PacketBase> void registerClientboundPacket(ResourceLocation id, int numericalId, Class<T> clazz, BiConsumer<T, FriendlyByteBuf> writer, Function<FriendlyByteBuf, T> reader, BiConsumer<T, Player> handler)
    {
        BiConsumer<T, Supplier<Context>> clientHandler = (packet, ctx) -> {
            if(ctx.get().getDirection().getReceptionSide().isClient())
            {
                ctx.get().setPacketHandled(true);
                ctx.get().enqueueWork(() -> {
                    handler.accept(packet, CarryOnCommonClient.getPlayer());
                });
            }
        };

        CarryOnForge.network.registerMessage(numericalId, clazz, writer, reader, clientHandler, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }


    @Override
    public void sendPacketToServer(ResourceLocation id, PacketBase packet)
    {
        CarryOnForge.network.sendToServer(packet);
    }

    @Override
    public void sendPacketToPlayer(ResourceLocation id, PacketBase packet, ServerPlayer player)
    {
        CarryOnForge.network.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    @Override
    public void sendPacketToTrackingAndSelf(ResourceLocation id, PacketBase packet, ServerPlayer player)
    {
        CarryOnForge.network.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet);
    }

    @Override
    public double getReachScale(Player player, boolean entityReach)
    {
        Attribute reach = entityReach ? ForgeMod.ENTITY_REACH.get() : ForgeMod.BLOCK_REACH.get();
        double base = player.getAttributeBaseValue(reach);
        if (base <= 0)
            return 1;
        return player.getAttributeValue(reach) / base;
    }

    @Override
    public CarryOnData getCarryData(Player player)
    {
        return player.getCapability(CarryOnDataCapabilityProvider.CARRY_ON_DATA_CAPABILITY)
                .map(cap -> cap.getCarryData().clone())
                .orElseGet(() -> new CarryOnData(new CompoundTag()));
    }

    @Override
    public void setCarryData(Player player, CarryOnData data)
    {
        player.getCapability(CarryOnDataCapabilityProvider.CARRY_ON_DATA_CAPABILITY).ifPresent(cap -> cap.setCarryData(data.clone()));
    }
}
