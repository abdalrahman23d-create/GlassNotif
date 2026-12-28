package dev.flexy.controlcenter;

import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraManager;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.reflect.Method;
import java.util.HashMap;

public final class TorchMenu {
    private static final HashMap<String, Boolean> ON = new HashMap<>();
    private static boolean watching;

    private static void log(String m) {
        try {
            android.util.Log.e("TorchMenu", m);
        } catch (Throwable ignored) {
        }
    }

    private static boolean on(String id) {
        Boolean b = ON.get(id);
        return b != null && b;
    }

    private static void watch(final CameraManager cm) {
        if (watching) return;
        watching = true;
        cm.registerTorchCallback(new CameraManager.TorchCallback() {
            @Override
            public void onTorchModeChanged(String id, boolean enabled) {
                ON.put(id, enabled);
            }
        }, new Handler(Looper.getMainLooper()));
    }

    private static void set(CameraManager cm, String id, boolean value) {
        try {
            cm.setTorchMode(id, value);
            ON.put(id, value);
        } catch (Throwable t) {
            log("setTorchMode " + id + " " + value + ": " + t);
        }
    }

    private static void rear(CameraManager cm) {
        if (on("0") && !on("1")) {
            set(cm, "0", false);
            return;
        }
        set(cm, "1", false);
        set(cm, "0", true);
    }

    private static void front(CameraManager cm) {
        if (on("1") && !on("0")) {
            set(cm, "1", false);
            return;
        }
        set(cm, "0", false);
        set(cm, "1", true);
    }

    private static void both(CameraManager cm) {
        if (on("0") && on("1")) {
            set(cm, "0", false);
            set(cm, "1", false);
            return;
        }
        set(cm, "0", true);
        set(cm, "1", true);
    }

    private static int dp(Context c, int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    private static TextView button(Context c, String text, int fill) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 8), dp(c, 18), dp(c, 8), dp(c, 18));
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, 18));
        t.setBackground(g);
        return t;
    }

    private static LinearLayout.LayoutParams cell(Context c) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p.setMargins(dp(c, 5), dp(c, 5), dp(c, 5), dp(c, 5));
        return p;
    }

    // called from the flashlight tile on a long press; first two arguments are the stock view and module
    public static void show(final Object cc, final Object module, final String key) {
        try {
            final Context base = ((View) cc).getContext();
            final CameraManager cm = (CameraManager) base.getSystemService(Context.CAMERA_SERVICE);
            watch(cm);

            final Dialog d = new Dialog(new ContextWrapper(base) {
                @Override
                public Object getSystemService(String name) {
                    return base.getSystemService(name);
                }
            }, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar);

            LinearLayout root = new LinearLayout(base);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            root.setPadding(dp(base, 14), dp(base, 14), dp(base, 14), dp(base, 14));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xF2202020);
            bg.setCornerRadius(dp(base, 28));
            root.setBackground(bg);

            TextView title = new TextView(base);
            title.setText("الكشاف");
            title.setTextColor(Color.WHITE);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
            title.setPadding(dp(base, 10), dp(base, 6), dp(base, 10), dp(base, 10));
            root.addView(title);

            LinearLayout row1 = new LinearLayout(base);
            LinearLayout row2 = new LinearLayout(base);
            row1.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            row2.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

            TextView bRear = button(base, "خلفي", 0xFF3A3A3C);
            TextView bFront = button(base, "أمامي", 0xFF3A3A3C);
            TextView bBoth = button(base, "٣٦٠ درجة", 0xFF3A3A3C);
            TextView bBright = button(base, "السطوع", 0xFF3A3A3C);
            row1.addView(bRear, cell(base));
            row1.addView(bFront, cell(base));
            row2.addView(bBoth, cell(base));
            row2.addView(bBright, cell(base));
            root.addView(row1);
            root.addView(row2);

            bRear.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    rear(cm);
                    d.dismiss();
                }
            });
            bFront.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    front(cm);
                    d.dismiss();
                }
            });
            bBoth.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    both(cm);
                    d.dismiss();
                }
            });
            bBright.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    d.dismiss();
                    try {
                        Class<?> k = Class.forName("dev.flexy.controlcenter.FeatureDisplaySound");
                        for (Method m : k.getDeclaredMethods()) {
                            if (m.getName().equals("onLongPress") && m.getParameterTypes().length == 3) {
                                m.setAccessible(true);
                                m.invoke(null, cc, module, key);
                                return;
                            }
                        }
                    } catch (Throwable t) {
                        log("brightness: " + t);
                    }
                }
            });

            d.setContentView(root);
            d.setCanceledOnTouchOutside(true);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
                w.setType(WindowManager.LayoutParams.TYPE_SYSTEM_DIALOG);
                WindowManager.LayoutParams lp = w.getAttributes();
                lp.width = dp(base, 320);
                lp.dimAmount = 0.4f;
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                w.setAttributes(lp);
            }
            d.show();
        } catch (Throwable t) {
            log("show: " + t);
        }
    }
}
