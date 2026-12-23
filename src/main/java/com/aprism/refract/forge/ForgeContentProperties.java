package com.aprism.refract.forge;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import com.aprism.loader.AprismRuntime;
import com.aprism.loader.contentbind.OfficialMappings;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Reads item/block properties from a real official-named Minecraft instance
 * constructed by a Forge mod, translating official Mojang names through the
 * active runtime mappings (v26.10-Alpha.5/6).
 *
 * <p>Supports both the 1.21.4 named methods ({@code getDefaultMaxStackSize},
 * {@code defaultDestroyTime}) and the 1.20.1 named/SRG layouts
 * ({@code getMaxStackSize} and the {@code BlockBehaviour.properties} /
 * {@code destroyTime} field pair). When mappings or the expected MC object
 * are absent (for example raw token probes or no-remap profiles), callers
 * keep their defaults.
 */
public final class ForgeContentProperties {

    private static final String ITEM = "net.minecraft.world.item.Item";
    private static final String BLOCK = "net.minecraft.world.level.block.Block";
    private static final String BLOCK_BEHAVIOUR =
            "net.minecraft.world.level.block.state.BlockBehaviour";
    private static final String BLOCK_PROPERTIES =
            "net.minecraft.world.level.block.state.BlockBehaviour$Properties";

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
        for (String officialMethod : new String[] {
                "getDefaultMaxStackSize", "getMaxStackSize"}) {
            try {
                String methodName = mappings.runtimeMethodName(
                        ITEM, officialMethod, new String[0]);
                Method method = value.getClass().getMethod(methodName);
                Object result = method.invoke(value);
                if (result instanceof Integer maxStack
                        && maxStack >= 1 && maxStack <= 64) {
                    return maxStack;
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Try the next known version layout, then fall back.
            }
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
        boolean hardnessRead = false;
        try {
            String methodName = mappings.runtimeMethodName(
                    BLOCK_BEHAVIOUR, "defaultDestroyTime", new String[0]);
            Object result = value.getClass().getMethod(methodName).invoke(value);
            if (result instanceof Float f) {
                hardness = f;
                hardnessRead = true;
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Fall back to the 1.20.1 properties.destroyTime field layout.
        }
        if (!hardnessRead) {
            try {
                ClassLoader loader = value.getClass().getClassLoader();
                Class<?> behaviour = Class.forName(
                        mappings.runtimeName(BLOCK_BEHAVIOUR), false, loader);
                Field propertiesField = behaviour.getDeclaredField(
                        mappings.runtimeFieldName(BLOCK_BEHAVIOUR, "properties"));
                propertiesField.setAccessible(true);
                Object properties = propertiesField.get(value);
                if (properties != null) {
                    Class<?> propertiesType = Class.forName(
                            mappings.runtimeName(BLOCK_PROPERTIES), false, loader);
                    Field destroyTime = propertiesType.getDeclaredField(
                            mappings.runtimeFieldName(BLOCK_PROPERTIES,
                                    "destroyTime"));
                    destroyTime.setAccessible(true);
                    hardness = destroyTime.getFloat(properties);
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Keep fallback hardness.
            }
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