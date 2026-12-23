package net.minecraft.core.registries;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Compile/test-only named Minecraft stub for Forge shim descriptors. Only the
 * registry keys used by the shim for supported kind resolution are declared;
 * these field names match the real Minecraft registries and are remapped by
 * the runtime bytecode remapper.
 */
public final class Registries {

    public static final ResourceKey<Registry<Item>> ITEM =
            key("item", "item");
    public static final ResourceKey<Registry<Block>> BLOCK =
            key("block", "block");
    public static final ResourceKey<Registry<EntityType<?>>> ENTITY_TYPE =
            key("entity_type", "entity_type");

    private Registries() {
    }

    private static <T> ResourceKey<Registry<T>> key(String registryName, String path) {
        ResourceLocation registryId = ResourceLocation.tryParse("minecraft:" + registryName);
        ResourceLocation location = ResourceLocation.tryParse("minecraft:" + path);
        return new ResourceKey<>(registryId, location);
    }
}