package net.minecraft.core.registries;

import net.minecraft.core.DefaultedRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Compile/test-only named Minecraft stub for Forge shim descriptors. The field
 * names and declared {@link DefaultedRegistry} types match real Minecraft
 * 1.20.1/1.21.4 and are remapped at runtime.
 */
public final class BuiltInRegistries {

    public static final DefaultedRegistry<Item> ITEM = null;
    public static final DefaultedRegistry<Block> BLOCK = null;
    public static final DefaultedRegistry<EntityType<?>> ENTITY_TYPE = null;

    private BuiltInRegistries() {
    }
}