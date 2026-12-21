package net.minecraftforge.registries;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge registry handle shim (v26.10-Alpha.2). Only the minimal surface
 * required by {@link DeferredRegister#create} is provided; ForgeRegistries
 * constants identify item/block/entity registries to the Aprism bridge.
 *
 * @param <T> the registry value type
 * @author AprismLab@StarsailsClover
 */
public interface IForgeRegistry<T> {

    /** @return the Aprism bridge registry kind: item, block, entity or unknown */
    default String getRegistryKind() {
        return "unknown";
    }

    /** @return a human-readable registry name */
    default String getRegistryName() {
        return getRegistryKind();
    }
}