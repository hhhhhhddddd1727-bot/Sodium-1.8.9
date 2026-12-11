package me.jellysquid.mods.sodium.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class OptiFineCompat {
    private static final boolean PRESENT;
    private static Field shadersField = null;

    static {
        boolean found = false;
        try {
            Class.forName("optifine.OptiFineClassTransformer");
            found = true;
        } catch (ClassNotFoundException e1) {
            try {
                Class.forName("Config");
                found = true;
            } catch (ClassNotFoundException e2) {
                found = false;
            }
        }
        PRESENT = found;

        if (PRESENT) {
            try {
                Class<?> configClass = Class.forName("Config");
                shadersField = configClass.getField("isShaders");
            } catch (Throwable ignored) {
            }
        }
    }

    public static boolean isPresent() {
        return PRESENT;
    }

    public static boolean isShadersActive() {
        if (!PRESENT || shadersField == null) {
            return false;
        }
        try {
            return shadersField.getBoolean(null);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isFastRender() {
        if (!PRESENT) return false;
        try {
            Class<?> configClass = Class.forName("Config");
            Method method = configClass.getMethod("isFastRender");
            return (Boolean) method.invoke(null);
        } catch (Throwable t) {
            return false;
        }
    }
}
