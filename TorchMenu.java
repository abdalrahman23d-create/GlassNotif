package dev.flexy.controlcenter;

import android.content.Context;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.view.View;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class TorchMenu {
    private TorchMenu() {
    }

    private static void log(String m) {
        try {
            android.util.Log.e("TorchMenu", m);
        } catch (Throwable ignored) {
        }
    }

    private static void set(CameraManager cm, String id, boolean value) {
        try {
            cm.setTorchMode(id, value);
        } catch (Throwable t) {
            log("setTorchMode " + id + " " + value + ": " + t);
        }
    }

    private static void rear(CameraManager cm) {
        if (TorchSync.isOn("0") && !TorchSync.isOn("1")) {
            set(cm, "0", false);
            return;
        }
        set(cm, "1", false);
        set(cm, "0", true);
    }

    private static void front(CameraManager cm) {
        if (TorchSync.isOn("1") && !TorchSync.isOn("0")) {
            set(cm, "1", false);
            return;
        }
        set(cm, "0", false);
        set(cm, "1", true);
    }

    private static void both(CameraManager cm) {
        if (TorchSync.isOn("0") && TorchSync.isOn("1")) {
            set(cm, "0", false);
            set(cm, "1", false);
            return;
        }
        set(cm, "0", true);
        set(cm, "1", true);
    }

    // rear flash at its strongest level (Android 13+ torch strength API)
    private static void bright(CameraManager cm) {
        try {
            set(cm, "1", false);
            int max = 1;
            try {
                Field f = CameraCharacteristics.class.getField("FLASH_INFO_STRENGTH_MAXIMUM_LEVEL");
                Object key = f.get(null);
                Object v = cm.getCameraCharacteristics("0").get((CameraCharacteristics.Key<?>) key);
                if (v instanceof Integer) {
                    max = ((Integer) v).intValue();
                }
            } catch (Throwable t) {
                log("max level: " + t);
            }
            log("rear max strength = " + max);
            if (max > 1) {
                Method m = CameraManager.class.getMethod("turnOnTorchWithStrengthLevel", String.class, Integer.TYPE);
                m.invoke(cm, "0", Integer.valueOf(max));
            } else {
                set(cm, "0", true);
            }
        } catch (Throwable t) {
            log("bright: " + t);
        }
    }

    private static Object call(Object target, String name, Object... args) throws Exception {
        for (Method m : target.getClass().getMethods()) {
            if (!m.getName().equals(name) || m.getParameterTypes().length != args.length) {
                continue;
            }
            Class<?>[] p = m.getParameterTypes();
            boolean ok = true;
            for (int i = 0; i < p.length; i++) {
                Object a = args[i];
                if (p[i].isPrimitive()) {
                    if (a == null) {
                        ok = false;
                    }
                } else if (a != null && !p[i].isInstance(a)) {
                    ok = false;
                }
            }
            if (ok) {
                return m.invoke(target, args);
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static Runnable act(final CameraManager cm, final int which) {
        return new Runnable() {
            @Override
            public void run() {
                if (which == 0) {
                    rear(cm);
                } else if (which == 1) {
                    front(cm);
                } else if (which == 2) {
                    both(cm);
                } else {
                    bright(cm);
                }
            }
        };
    }

    // called from the flashlight tile on a long press: opens a native iCC glass menu above the control center
    public static void show(Object cc, Object module, String key) {
        try {
            Context ctx = ((View) cc).getContext();
            CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
            Object menu = Class.forName("dev.flexy.controlcenter.Menu").getConstructor().newInstance();
            call(menu, "from", cc, module);
            call(menu, "width", Float.valueOf(250.0f));
            boolean r = TorchSync.isOn("0") && !TorchSync.isOn("1");
            boolean f = TorchSync.isOn("1") && !TorchSync.isOn("0");
            boolean b = TorchSync.isOn("0") && TorchSync.isOn("1");
            call(menu, "item", r ? "flashlight.on" : "flashlight", "\u062e\u0644\u0641\u064a", act(cm, 0));
            call(menu, "item", f ? "flashlight.on" : "flashlight", "\u0623\u0645\u0627\u0645\u064a", act(cm, 1));
            call(menu, "item", b ? "flashlight.on" : "flashlight", "\u0663\u0666\u0660 \u062f\u0631\u062c\u0629", act(cm, 2));
            call(menu, "item", "sun", "\u062e\u0644\u0641\u064a \u0623\u0633\u0637\u0639", act(cm, 3));
            call(menu, "show", cc);
        } catch (Throwable t) {
            log("show: " + t);
        }
    }
}
