package dev.flexy.controlcenter;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class LockShade {
    private static boolean forced;

    private LockShade() {
    }

    private static Object controller() throws Exception {
        Field field = Class.forName("dev.flexy.controlcenter.CCHost").getDeclaredField("statusBarState");
        field.setAccessible(true);
        return field.get(null);
    }

    private static void setState(Object controller, int state) throws Exception {
        Method method = controller.getClass().getMethod("setState", Integer.TYPE);
        method.invoke(controller, Integer.valueOf(state));
    }

    private static void log(String m) {
        try {
            android.util.Log.e("LockShade", m);
        } catch (Throwable ignored) {
        }
    }

    public static void on(float expansion) {
        try {
            Object controller = controller();
            if (controller == null) {
                return;
            }
            Method get = controller.getClass().getMethod("getState", new Class[0]);
            int state = ((Integer) get.invoke(controller, new Object[0])).intValue();
            if (expansion > 0.0f) {
                if (!forced) {
                    log("open, state=" + state);
                }
                if (state == 1 && !forced) {
                    forced = true;
                    setState(controller, 2);
                    log("forced SHADE_LOCKED");
                }
            } else if (forced) {
                forced = false;
                if (state == 2) {
                    setState(controller, 1);
                }
            }
        } catch (Throwable t) {
            forced = false;
            log("error: " + t);
        }
    }
}
