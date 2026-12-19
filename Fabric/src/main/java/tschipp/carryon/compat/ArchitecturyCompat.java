package tschipp.carryon.compat;

import net.fabricmc.fabric.api.event.Event;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import tschipp.carryon.Constants;
import tschipp.carryon.platform.Services;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public class ArchitecturyCompat {

    private static Object INVOKER_INSTANCE;
    private static Method PLACE_BLOCK;
    private static Method IS_FALSE;

    private static void setup( ) {
        try {
            Class BlockEvent = Class.forName("dev.architectury.event.events.common.BlockEvent");
            Field PLACE = BlockEvent.getField("PLACE");
            Method invoker = Class.forName("dev.architectury.event.Event").getMethod("invoker");
            INVOKER_INSTANCE = invoker.invoke(PLACE.get(BlockEvent));
            Class PlaceClass = Class.forName("dev.architectury.event.events.common.BlockEvent$Place");
            PLACE_BLOCK = PlaceClass.getMethod("placeBlock", Level.class, BlockPos.class, BlockState.class, Entity.class);
            Class EventResult = Class.forName("dev.architectury.event.EventResult");
            IS_FALSE = EventResult.getMethod("isFalse");

        } catch (Exception e) {
            Constants.LOG.warn("Error while initializing Architectury Compat: " + e);
        }
    }

    public static boolean active() {
        return Services.PLATFORM.isModLoaded("architectury");
    }

    public static boolean sendPlaceEvent(Level level, BlockPos pos, BlockState state, Player player) {
        if(!active())
            return true;

        if(INVOKER_INSTANCE == null || PLACE_BLOCK == null)
            setup();

        if(INVOKER_INSTANCE != null && PLACE_BLOCK != null && IS_FALSE != null) {
            try {
                Object eventResult = PLACE_BLOCK.invoke(INVOKER_INSTANCE, level, pos, state, player);
                boolean canceled = (boolean) IS_FALSE.invoke(eventResult);

                return !canceled;

            } catch (InvocationTargetException e) {
                throw new RuntimeException(e);
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }

        return true;
    }

    private static Object BREAK_INVOKER_INSTANCE;
    private static Method BREAK_BLOCK;
    private static boolean breakSetupDone = false;

    private static void setupBreak() {
        breakSetupDone = true;
        try {
            Class<?> blockEvent = Class.forName("dev.architectury.event.events.common.BlockEvent");
            Field breakField = blockEvent.getField("BREAK");
            Method invoker = Class.forName("dev.architectury.event.Event").getMethod("invoker");
            BREAK_INVOKER_INSTANCE = invoker.invoke(breakField.get(null));
            Class<?> breakClass = Class.forName("dev.architectury.event.events.common.BlockEvent$Break");
            Class<?> intValue = Class.forName("dev.architectury.utils.value.IntValue");
            BREAK_BLOCK = breakClass.getMethod("breakBlock", Level.class, BlockPos.class, BlockState.class, ServerPlayer.class, intValue);
        } catch (Exception e) {
            Constants.LOG.warn("Error while initializing Architectury Compat: " + e);
        }
    }

    /**
     * Mods using Architectury (e.g. FTB Chunks) protect blocks with Architectury's break event, which isn't fired by Fabric's break event.
     * Returns false if picking up the block should be prevented.
     */
    public static boolean sendBreakEvent(Level level, BlockPos pos, BlockState state, ServerPlayer player) {
        if(!active())
            return true;

        if(!breakSetupDone)
            setupBreak();

        if(IS_FALSE == null)
            setup();

        if(BREAK_INVOKER_INSTANCE != null && BREAK_BLOCK != null && IS_FALSE != null) {
            try {
                Object eventResult = BREAK_BLOCK.invoke(BREAK_INVOKER_INSTANCE, level, pos, state, player, null);
                return !(boolean) IS_FALSE.invoke(eventResult);
            } catch (Exception e) {
                Constants.LOG.warn("Error while sending Architectury break event: " + e);
            }
        }

        return true;
    }

}
