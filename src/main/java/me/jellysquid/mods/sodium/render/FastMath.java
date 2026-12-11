package me.jellysquid.mods.sodium.render;

import me.jellysquid.mods.sodium.compat.OptiFineCompat;
import me.jellysquid.mods.sodium.config.SodiumConfig;
import net.minecraft.util.MathHelper;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

public class FastMath {
    private static final float[] SIN_TABLE_FAST = new float[4096];
    private static final float RAD_TO_INDEX = 4096.0f / ((float) Math.PI * 2.0f);
    private static boolean patched = false;

    static {
        for (int i = 0; i < 4096; ++i) {
            SIN_TABLE_FAST[i] = (float) Math.sin(((double) i + 0.5D) / 4096.0D * (Math.PI * 2.0D));
        }
    }

    public static void install() {
        if (!SodiumConfig.useFastMath || patched) {
            return;
        }

        // If OptiFine is present with its own fast math, do not interfere
        if (OptiFineCompat.isPresent()) {
            return;
        }

        try {
            Field tableField = null;
            for (Field f : MathHelper.class.getDeclaredFields()) {
                if (f.getType() == float[].class) {
                    f.setAccessible(true);
                    tableField = f;
                    break;
                }
            }

            if (tableField != null) {
                // Ensure field is not final
                Field modifiersField = Field.class.getDeclaredField("modifiers");
                modifiersField.setAccessible(true);
                modifiersField.setInt(tableField, tableField.getModifiers() & ~Modifier.FINAL);

                float[] table = (float[]) tableField.get(null);
                if (table != null && table.length == 65536) {
                    for (int i = 0; i < 65536; ++i) {
                        table[i] = (float) Math.sin((double) i * Math.PI * 2.0D / 65536.0D);
                    }
                    patched = true;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static float sin(float rad) {
        if (!SodiumConfig.useFastMath) {
            return MathHelper.sin(rad);
        }
        return SIN_TABLE_FAST[(int) (rad * RAD_TO_INDEX) & 4095];
    }

    public static float cos(float rad) {
        if (!SodiumConfig.useFastMath) {
            return MathHelper.cos(rad);
        }
        return SIN_TABLE_FAST[(int) ((rad + ((float) Math.PI * 0.5f)) * RAD_TO_INDEX) & 4095];
    }
}
