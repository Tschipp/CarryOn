package tschipp.carryon.client.compat;

import tschipp.carryon.Constants;
import tschipp.carryon.platform.Services;

import java.lang.reflect.Method;

public class RealCameraCompat {
    private static Method RealCameraCore_isRendering;
    private static boolean isInit = false;

    /**
     * Returns true if Real Camera is currently rendering the player's own body in first person.
     */
    public static boolean isRendering() {
        if (!isInit) {
            isInit = true;
            if (Services.PLATFORM.isModLoaded("realcamera")) {
                try {
                    Class<?> realCameraCore = Class.forName("com.xtracr.realcamera.RealCameraCore");
                    RealCameraCore_isRendering = realCameraCore.getDeclaredMethod("isRendering");
                } catch (Exception e) {
                    Constants.LOG.warn("Real Camera is installed, but Carry On could not find RealCameraCore#isRendering", e);
                }
            }
        }

        if (RealCameraCore_isRendering == null)
            return false;

        try {
            return (boolean) RealCameraCore_isRendering.invoke(null);
        } catch (Exception e) {
            Constants.LOG.warn("Failed to check if Real Camera is rendering, disabling compatibility", e);
            RealCameraCore_isRendering = null;
            return false;
        }
    }
}
