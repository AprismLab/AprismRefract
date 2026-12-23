package net.minecraft.resources;

/**
 * Compile/test-only named Minecraft stub for Forge shim descriptors. Never
 * packaged into the extension jar; at runtime the loader bytecode remapper
 * rewrites these descriptors to obfuscated Minecraft classes.
 */
public final class ResourceLocation {

    private final String namespace;
    private final String path;

    private ResourceLocation(String namespace, String path) {
        this.namespace = namespace;
        this.path = path;
    }

    public static ResourceLocation tryParse(String id) {
        if (id == null) {
            return null;
        }
        int colon = id.indexOf(':');
        if (colon < 0) {
            return new ResourceLocation("minecraft", id);
        }
        String ns = id.substring(0, colon);
        String path = id.substring(colon + 1);
        if (ns.isEmpty() || path.isEmpty()) {
            return null;
        }
        return new ResourceLocation(ns, path);
    }

    public String getNamespace() {
        return namespace;
    }

    public String getPath() {
        return path;
    }

    @Override
    public String toString() {
        return namespace + ":" + path;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ResourceLocation r
                && namespace.equals(r.namespace) && path.equals(r.path);
    }

    @Override
    public int hashCode() {
        return 31 * namespace.hashCode() + path.hashCode();
    }
}