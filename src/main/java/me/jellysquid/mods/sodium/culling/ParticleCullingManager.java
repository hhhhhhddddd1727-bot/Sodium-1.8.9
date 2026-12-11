package me.jellysquid.mods.sodium.culling;

import me.jellysquid.mods.sodium.config.SodiumConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.AxisAlignedBB;

import java.lang.reflect.Field;
import java.util.Iterator;
import java.util.List;

public class ParticleCullingManager {
    private static Field fxLayersField = null;
    private static boolean fieldSearched = false;
    private static int activeParticleCount = 0;

    @SuppressWarnings("unchecked")
    public static void onClientTick() {
        if (!SodiumConfig.useParticleCulling) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.effectRenderer == null) {
            return;
        }

        if (!fieldSearched) {
            fieldSearched = true;
            try {
                // MCP: fxLayers, SRG: field_78876_b
                for (Field f : EffectRenderer.class.getDeclaredFields()) {
                    if (f.getType().isArray() && List.class.isAssignableFrom(f.getType().getComponentType())) {
                        f.setAccessible(true);
                        fxLayersField = f;
                        break;
                    }
                }
            } catch (Throwable t) {
                fxLayersField = null;
            }
        }

        if (fxLayersField == null) {
            return;
        }

        try {
            List<EntityFX>[][] fxLayers = (List<EntityFX>[][]) fxLayersField.get(mc.effectRenderer);
            if (fxLayers == null) return;

            int total = 0;
            for (int i = 0; i < fxLayers.length; i++) {
                for (int j = 0; j < fxLayers[i].length; j++) {
                    List<EntityFX> list = fxLayers[i][j];
                    if (list != null) {
                        total += list.size();
                    }
                }
            }
            activeParticleCount = total;

            int budget = SodiumConfig.maxParticleBudget;
            if (total > budget) {
                int toRemove = total - budget;
                for (int i = 0; i < fxLayers.length && toRemove > 0; i++) {
                    for (int j = 0; j < fxLayers[i].length && toRemove > 0; j++) {
                        List<EntityFX> list = fxLayers[i][j];
                        if (list != null && !list.isEmpty()) {
                            Iterator<EntityFX> iter = list.iterator();
                            while (iter.hasNext() && toRemove > 0) {
                                iter.next();
                                iter.remove();
                                toRemove--;
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static int getActiveParticleCount() {
        return activeParticleCount;
    }
}
