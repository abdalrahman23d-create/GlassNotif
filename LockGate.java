package dev.flexy.controlcenter;

import java.lang.reflect.Method;

public final class LockGate {
    private LockGate() {
    }

    public static void ask(final String name, final boolean value) {
        Runnable run = new Runnable() {
            @Override
            public void run() {
                try {
                    Method method = Controls.class.getDeclaredMethod(name, Boolean.TYPE);
                    method.setAccessible(true);
                    method.invoke(null, Boolean.valueOf(value));
                } catch (Throwable ignored) {
                }
            }
        };
        try {
            Object starter = Launch.starter;
            if (starter != null) {
                starter.getClass().getMethod("postQSRunnableDismissingKeyguard", Runnable.class).invoke(starter, run);
            }
        } catch (Throwable ignored) {
        }
    }
}
