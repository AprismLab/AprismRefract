package net.minecraft.resources;

import net.minecraft.core.Registry;

/**
 * Compile/test-only named Minecraft stub for Forge shim descriptors. Never
 * packaged into the extension jar.
 */
public final class ResourceKey<T> {

    private final ResourceLocation registryName;
    private final ResourceLocation location;

    public ResourceKey(ResourceLocation registryName, ResourceLocation location) {
        this.registryName = registryName;
        this.location = location;
    }

    public static <T> ResourceKey<T> create(ResourceKey<? extends Registry<T>> registryKey,
            ResourceLocation location) {
        return new ResourceKey<>(registryKey.registry(), location);
    }

    public ResourceLocation location() {
        return location;
    }

    public ResourceLocation registry() {
        return registryName;
    }

    @Override
    public String toString() {
        return "ResourceKey[" + registryName + " / " + location + "]";
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ResourceKey<?> key
                && registryName.equals(key.registryName)
                && location.equals(key.location);
    }

    @Override
    public int hashCode() {
        return 31 * registryName.hashCode() + location.hashCode();
    }
}