package net.minecraftforge.registries;

import java.util.List;
import java.util.Objects;

import com.aprism.loader.hostinterop.AdapterReport;
import com.aprism.refract.forge.ForgeContentProperties;
import com.aprism.refract.forge.ForgeCoverageBridge;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Shared registry-kind resolution and host registration for Forge shims
 * (v26.10-Alpha.8). The class is compiled against compile-only named
 * Minecraft stubs; at runtime AprismClassLoader remaps its descriptors and
 * member references to the running obfuscated Minecraft classes.
 *
 * <p>Only item, block and entity registries are accepted. Anything else maps
 * to {@code unknown} and fails closed at registration time.
 *
 * @author AprismLab@StarsailsClover
 */
final class RegistryKindSupport {

    private RegistryKindSupport() {
    }

    static String kindFor(ResourceKey<? extends Registry<?>> key) {
        if (key == null) {
            return "unknown";
        }
        if (key == Registries.ITEM) {
            return "item";
        }
        if (key == Registries.BLOCK) {
            return "block";
        }
        if (key == Registries.ENTITY_TYPE) {
            return "entity";
        }
        ResourceLocation location;
        try {
            location = key.location();
        } catch (RuntimeException ignored) {
            return "unknown";
        }
        if (location == null) {
            return "unknown";
        }
        return kindForPath(location.getPath());
    }

    static String kindFor(ResourceLocation registryId) {
        if (registryId == null) {
            return "unknown";
        }
        return kindForPath(registryId.getPath());
    }

    private static String kindForPath(String path) {
        if ("item".equals(path) || "items".equals(path)) {
            return "item";
        }
        if ("block".equals(path) || "blocks".equals(path)) {
            return "block";
        }
        if ("entity_type".equals(path) || "entity_types".equals(path)
                || "entity".equals(path)) {
            return "entity";
        }
        return "unknown";
    }

    static ResourceKey<?> keyForKind(String kind) {
        return switch (kind == null ? "" : kind) {
            case "item" -> Registries.ITEM;
            case "block" -> Registries.BLOCK;
            case "entity" -> Registries.ENTITY_TYPE;
            default -> null;
        };
    }

    static List<ResourceKey<? extends Registry<?>>> supportedKeys() {
        return List.of(Registries.ITEM, Registries.BLOCK, Registries.ENTITY_TYPE);
    }

    static IForgeRegistry<?> forgeRegistryForKind(String kind) {
        return ForgeRegistries.forKind(kind);
    }

    static Registry<?> vanillaRegistryForKind(String kind) {
        return switch (kind == null ? "" : kind) {
            case "item" -> BuiltInRegistries.ITEM;
            case "block" -> BuiltInRegistries.BLOCK;
            case "entity" -> BuiltInRegistries.ENTITY_TYPE;
            default -> null;
        };
    }

    static AdapterReport register(String kind, String namespace, String name,
            Object value) {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(name, "name");
        return switch (kind == null ? "" : kind) {
            case "item" -> ForgeCoverageBridge.registerItem(namespace, name,
                    ForgeContentProperties.itemMaxStack(value, 64), value);
            case "block" -> {
                float[] strength = ForgeContentProperties.blockStrength(
                        value, 1.5f, 6.0f);
                yield ForgeCoverageBridge.registerBlock(namespace, name,
                        strength[0], strength[1], 0, value);
            }
            case "entity" -> ForgeCoverageBridge.registerEntity(namespace, name,
                    value == null ? "unknown" : value.getClass().getName(), true);
            default -> new AdapterReport(List.of(), List.of(
                    new AdapterReport.Refusal(namespace + ":" + name,
                            AdapterReport.Code.CAPABILITY_UNAVAILABLE,
                            "unsupported Forge registry kind: " + kind)));
        };
    }

    static void registerOrThrow(String kind, String namespace, String name,
            Object value) {
        AdapterReport report = register(kind, namespace, name, value);
        if (!report.clean()) {
            throw new IllegalStateException("Forge registration refused for "
                    + namespace + ":" + name + ": " + report.refusals());
        }
    }
}