package com.aprism.refract.forge;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import com.aprism.loader.AprismRuntime;
import com.aprism.loader.contentbind.OfficialMappings;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Reads item/block properties from a real official-named Minecraft instance
 * constructed by a Forge mod, translating official Mojang names through the
 * active runtime mappings (v26.10-Alpha.5).
 *
 * <p>This is property extraction for the host's typed-content records, not an
 * exact-instance handoff: the host still constructs its own live item/block
 * from the extracted values. When mappings or the expected MC object are
 * absent (for example raw token probes or no-remap profiles), callers keep
 * their defaults.
 */
public final class ForgeContentProperties {

    private static final String ITEM = "net.minecraft.world.item.Item";
    private static final String BLOCK = "net.minecraft.world.level.block.Block";
    private static final String BLOCK_BEHAVIOUR =
            "net.minecraft.world.level.block.state.BlockBehaviour";

    private ForgeContentProperties() {
    }

    public static int itemMaxStack(Object value, int fallback) {
        if (value == null) {
            return fallback;
        }
        OfficialMappings mappings = AprismRuntime.instance().getOfficialMappings();
        if (mappings == null || !isA(value.getClass(), mappings.runtimeName(ITEM))) {
            return fallback;
        }
        try {
            String methodName = mappings.runtimeMethodName(
                    ITEM, "getDefaultMaxStackSize");
            Method method = value.getClass().getMethod(methodName);
            Object result = method.invoke(value);
            if (result instanceof Integer maxStack
                    && maxStack >= 1 && maxStack <= 64) {
                return maxStack;
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Fall back to the probe default when reflective readback fails.
        }
        return fallback;
    }

    public static float[] blockStrength(Object value, float fallbackHardness,
            float fallbackResistance) {
        if (value == null) {
            return new float[] {fallbackHardness, fallbackResistance};
        }
        OfficialMappings mappings = AprismRuntime.instance().getOfficialMappings();
        if (mappings == null || !isA(value.getClass(), mappings.runtimeName(BLOCK))) {
            return new float[] {fallbackHardness, fallbackResistance};
        }
        float hardness = fallbackHardness;
        float resistance = fallbackResistance;
        try {
            String methodName = mappings.runtimeMethodName(
                    BLOCK_BEHAVIOUR, "defaultDestroyTime");
            Object result = value.getClass().getMethod(methodName).invoke(value);
            if (result instanceof Float f) {
                hardness = f;
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Keep fallback hardness.
        }
        try {
            ClassLoader loader = value.getClass().getClassLoader();
            Class<?> behaviour = Class.forName(
                    mappings.runtimeName(BLOCK_BEHAVIOUR), false, loader);
            Field field = behaviour.getDeclaredField(
                    mappings.runtimeFieldName(BLOCK_BEHAVIOUR, "explosionResistance"));
            field.setAccessible(true);
            resistance = field.getFloat(value);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Keep fallback resistance.
        }
        return new float[] {hardness, resistance};
    }

    private static boolean isA(Class<?> type, String runtimeClassName) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            if (current.getName().equals(runtimeClassName)) {
                return true;
            }
        }
        return false;
    }
}