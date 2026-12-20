/*
 * GNU Lesser General Public License v3
 * Copyright (C) 2024 Tschipp
 * mrtschipp@gmail.com
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301, USA.
 */

package tschipp.carryon.events;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.InteractionResult;
import tschipp.carryon.CarryOnCommon;
import tschipp.carryon.Constants;
import tschipp.carryon.client.modeloverride.ModelOverrideHandler;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnData.CarryType;
import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.common.carry.PickupHandler;
import tschipp.carryon.common.carry.PlacementHandler;
import tschipp.carryon.common.scripting.ScriptReloadListener;
import tschipp.carryon.compat.ArchitecturyCompat;
import tschipp.carryon.config.ConfigLoader;
import tschipp.carryon.networking.clientbound.ClientboundSyncCarryDataPacket;
import tschipp.carryon.platform.Services;
import tschipp.carryon.scripting.IdentifiableScriptReloadListener;

public class CommonEvents {

    // Runs after other mods, so that land claim mods can prevent the interaction first
    private static final ResourceLocation LATE_PHASE = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "late");

    public static void registerEvents() {

        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> {
            if(client)
                ModelOverrideHandler.initModelOverrides(registries);
            else
                ConfigLoader.onConfigLoaded(registries);
        });

        UseBlockCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, LATE_PHASE);
        UseEntityCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, LATE_PHASE);

        UseBlockCallback.EVENT.register(LATE_PHASE, (player, world, hand, hitResult) -> {

            if(world.isClientSide)
                return InteractionResult.PASS;

            BlockPos pos = hitResult.getBlockPos();
            Direction facing = hitResult.getDirection();

            CarryOnData carry = CarryOnDataManager.getCarryData(player);
            if(!carry.isCarrying())
            {
                if (PickupHandler.tryPickUpBlock((ServerPlayer) player, pos, world, (pState, pPos) -> {
                    boolean success = PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(world, player, pPos, pState, world.getBlockEntity(pPos));
                    return success && ArchitecturyCompat.sendBreakEvent(world, pPos, pState, (ServerPlayer) player);
                }))
                    return InteractionResult.SUCCESS;
                return InteractionResult.PASS;
            }
            else
            {
                if(carry.isCarrying(CarryOnData.CarryType.BLOCK))
                {
                    if(PlacementHandler.tryPlaceBlock((ServerPlayer) player, pos, facing, hitResult.getLocation(), (pState, pPos) -> {
                        return ArchitecturyCompat.sendPlaceEvent(world, pState, pPos, player);
                    }))
                        return InteractionResult.SUCCESS;
                }
                else
                {
                    if(PlacementHandler.tryPlaceEntity((ServerPlayer) player, pos, facing, null))
                        return InteractionResult.SUCCESS;
                }

                //Fail here, so that we don't interact with placed things
                return InteractionResult.FAIL;
            }
        });




        UseEntityCallback.EVENT.register(LATE_PHASE, (player, level, hand, entity, hitResult) -> {

            CarryOnData carry = CarryOnDataManager.getCarryData(player);
            boolean carryingEntity = carry.isCarrying(CarryType.ENTITY) || carry.isCarrying(CarryType.PLAYER);

            if(level.isClientSide)
                return carryingEntity ? InteractionResult.SUCCESS : InteractionResult.PASS;

            if (!carry.isCarrying()) {
                if (PickupHandler.tryPickupEntity((ServerPlayer) player, entity, null)) {
                    return InteractionResult.SUCCESS;
                }
            }
            else if(carryingEntity)
            {
                PlacementHandler.tryStackEntity((ServerPlayer) player, entity);
                return InteractionResult.SUCCESS;
            }

            return InteractionResult.PASS;
        });


        CommandRegistrationCallback.EVENT.register(((dispatcher, registryAccess, environment) -> {
            CarryOnCommon.registerCommands(dispatcher);
        }));


        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new IdentifiableScriptReloadListener());


        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            ScriptReloadListener.syncScriptsWithClient(player);
        });


        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for(ServerPlayer player : server.getPlayerList().getPlayers())
                CarryOnCommon.onCarryTick(player);
        });


        ServerPlayerEvents.COPY_FROM.register(((oldPlayer, newPlayer, alive) -> {
            PlacementHandler.placeCarriedOnDeath(oldPlayer, newPlayer, !alive);
        }));


        PlayerBlockBreakEvents.BEFORE.register(((world, player, pos, state, blockEntity) -> {
            if(!CarryOnCommon.onTryBreakBlock(player))
                return false;
            return true;
        }));

        AttackBlockCallback.EVENT.register(((player, world, hand, pos, direction) -> {
            if(!CarryOnCommon.onTryBreakBlock(player))
                return InteractionResult.SUCCESS;
            return InteractionResult.PASS;
        }));

        AttackEntityCallback.EVENT.register(((player, world, hand, entity, hitResult) -> {
            if(!CarryOnCommon.onAttackedByPlayer(player))
                return InteractionResult.SUCCESS;
            return InteractionResult.PASS;
        }));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            CarryOnCommon.onPlayerDisconnected(handler.getPlayer());
        });

        EntityTrackingEvents.START_TRACKING.register(((trackedEntity, player) -> {
            if(trackedEntity instanceof ServerPlayer sp) {
                Services.PLATFORM.sendPacketToPlayer(Constants.PACKET_ID_SYNC_CARRY_ON_DATA, new ClientboundSyncCarryDataPacket(sp.getId(), CarryOnDataManager.getCarryData(sp)), player);
            }
        }));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if(handler.getPlayer() instanceof  ServerPlayer sp) {
                Services.PLATFORM.sendPacketToPlayer(Constants.PACKET_ID_SYNC_CARRY_ON_DATA, new ClientboundSyncCarryDataPacket(sp.getId(), CarryOnDataManager.getCarryData(sp)), sp);
            }
        });

        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, damageSource, damageAmount) -> {
            if(entity instanceof ServerPlayer sp) {
                CarryOnCommon.onRiderDisconnected(sp);
            }
            return true;
        });
    }

}
