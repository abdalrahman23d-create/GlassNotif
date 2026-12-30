package dev.flexy.controlcenter;

import android.content.Context;
import android.hardware.camera2.CameraManager;
import android.os.Handler;
import android.os.Looper;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;

public final class TorchSync {
    static final HashMap<String, Boolean> ON = new HashMap<>();
    private static Handler handler;

    private TorchSync() {
    }

    static boolean isOn(String id) {
        Boolean b = ON.get(id);
        return b != null && b.booleanValue();
    }

    static boolean any() {
        return isOn("0") || isOn("1");
    }

    private static void log(String m) {
        try {
            android.util.Log.e("TorchSync", m);
        } catch (Throwable ignored) {
        }
    }

    // called at the start of Controls$4.onTorchModeChanged(String, boolean)
    public static void on(String id, boolean enabled) {
        try {
            if (id == null) {
                return;
            }
            ON.put(id, Boolean.valueOf(enabled));
            if (handler == null) {
                handler = new Handler(Looper.getMainLooper());
            }
            handler.post(new Runnable() {
                @Override
                public void run() {
                    sync();
                }
            });
        } catch (Throwable t) {
            log("on: " + t);
        }
    }

    // make the tile reflect any torch (rear, front or both)
    static void sync() {
        try {
            Class<?> controls = Class.forName("dev.flexy.controlcenter.Controls");
            Field torch = controls.getDeclaredField("torch");
            torch.setAccessible(true);
            torch.setBoolean(null, any());
            Class<?> lambda = Class.forName("dev.flexy.controlcenter.Controls$4$$Lambda$1");
            Field inst = lambda.getDeclaredField("instance");
            inst.setAccessible(true);
            Object patch = inst.get(null);
            for (Method m : controls.getDeclaredMethods()) {
                if (m.getName().equals("patch") && m.getParameterTypes().length == 1) {
                    m.setAccessible(true);
                    m.invoke(null, patch);
                    break;
                }
            }
        } catch (Throwable t) {
            log("sync: " + t);
        }
    }

    // called at the start of Controls.setTorch(boolean); true = handled here
    public static boolean intercept(boolean enable) {
        try {
            if (enable || !any()) {
                return false;
            }
            Class<?> controls = Class.forName("dev.flexy.controlcenter.Controls");
            Field f = controls.getDeclaredField("ctx");
            f.setAccessible(true);
            Context ctx = (Context) f.get(null);
            CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
            if (isOn("0")) {
                cm.setTorchMode("0", false);
            }
            if (isOn("1")) {
                cm.setTorchMode("1", false);
            }
            return true;
        } catch (Throwable t) {
            log("intercept: " + t);
            return false;
        }
    }
}
